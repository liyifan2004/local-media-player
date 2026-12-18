/*
[INPUT]: 依赖 android.content.Context、PackageInfo、PackageManager、Build、BuildConfig、java.io（File/FileOutputStream/InputStream）、java.net（HttpURLConnection/URL/SocketTimeoutException/SocketException/ConnectException）、java.util.concurrent.atomic.AtomicReference、util.AppLog、kotlinx.coroutines（Dispatchers、delay、withContext、coroutineScope、currentCoroutineContext、ensureActive、awaitCancellation、launch、CancellationException）、同包 UpdateVerification 与 UpdateModels（UpdateErrorKind/UpdateDownloadException）
[OUTPUT]: 导出 UpdateDownloader.download(release, onProgress)（4 次自动重试、30s 连接 / 60s 读取超时、HTTP Range 断点续传且 206 校验 Content-Range 起点匹配请求偏移、不匹配或 416 丢弃临时文件重新全量下载、读循环每块检查取消并经取消监听关闭连接与输入流、取消时清理临时与目标文件、按字节节流进度、GitHub HTTPS 白名单与重定向校验、APK 包名/版本/签名校验与旧包清理；超时映射 DOWNLOAD_TIMEOUT；重试、失败与重定向解析异常记录 AppLog）与内部纯函数 shouldReportProgress、parseContentRangeTotal、parseContentRangeStart
[POS]: update 包的 APK 下载器。UpdateManager 在后台协程或 WorkManager 中调用它并订阅下载进度；网络超时、连接失败与 5xx 自动退避重试并从已下载字节续传，206 起点不匹配时重新全量下载，取消时立即中断阻塞读取并清理半成品；校验失败抛出结构化错误类型供 UI 映射本地化资源。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.update

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import com.liyifan.oneframe.BuildConfig
import com.liyifan.oneframe.util.AppLog
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.URL
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class UpdateDownloader(private val context: Context) {
    private val appContext = context.applicationContext

    suspend fun download(
        release: ReleaseInfo,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit = { _, _ -> },
    ): File = withContext(Dispatchers.IO) {
        val directory = updatesDirectory().apply { mkdirs() }
        val tempFile = File(directory, "download-${release.versionName}.tmp")
        val targetFile = File(directory, "update-${release.versionName}.apk")
        try {
            var lastError: Exception? = null
            for (attempt in 1..MAX_ATTEMPTS) {
                try {
                    currentCoroutineContext().ensureActive()
                    downloadToFile(release.apkUrl, tempFile, onProgress)
                    validateDownloadedApk(tempFile, release.versionName)
                    if (targetFile.exists()) targetFile.delete()
                    if (!tempFile.renameTo(targetFile)) {
                        tempFile.copyTo(targetFile, overwrite = true)
                        tempFile.delete()
                    }
                    cleanupOldFiles(directory, targetFile)
                    return@withContext targetFile
                } catch (error: Exception) {
                    if (error is CancellationException) throw error
                    // 取消可能让阻塞读取以 IOException 形式返回，先确认协程状态再进入重试。
                    currentCoroutineContext().ensureActive()
                    lastError = error
                    if (!isRetryable(error) || attempt == MAX_ATTEMPTS) {
                        AppLog.e(TAG, "下载更新失败 version=${release.versionName} attempt=$attempt", error)
                        tempFile.delete()
                        throw normalizeFinalError(error)
                    }
                    AppLog.w(
                        TAG,
                        "下载更新暂失败将重试 version=${release.versionName} attempt=$attempt",
                        error,
                    )
                    delay(RETRY_BASE_DELAY_MS * attempt)
                }
            }
            tempFile.delete()
            throw normalizeFinalError(lastError ?: IOException("下载失败"))
        } catch (cancelled: CancellationException) {
            runCatching { tempFile.delete() }
            runCatching { targetFile.delete() }
            throw cancelled
        }
    }

    private fun updatesDirectory(): File = File(appContext.filesDir, UPDATES_DIRECTORY)

    private suspend fun downloadToFile(
        url: String,
        destination: File,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit,
    ) {
        var currentUrl = url
        var redirects = 0
        while (true) {
            currentCoroutineContext().ensureActive()
            if (!UpdateVerification.isAllowedDownloadUrl(currentUrl)) {
                throw UpdateDownloadException(
                    kind = UpdateErrorKind.DOWNLOAD_URL_INSECURE,
                    message = "更新下载地址不安全：仅支持 GitHub HTTPS 链接",
                )
            }
            val existingBytes = if (destination.exists()) destination.length().coerceAtLeast(0L) else 0L
            val connection = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "oneframe-player-updater")
                setRequestProperty("Accept", "application/octet-stream")
                setRequestProperty("Accept-Encoding", "identity")
                if (existingBytes > 0L) {
                    setRequestProperty("Range", "bytes=$existingBytes-")
                }
            }
            try {
                connection.connect()
                currentCoroutineContext().ensureActive()
                val finalUrl = connection.url?.toString().orEmpty()
                if (!UpdateVerification.isAllowedDownloadUrl(finalUrl)) {
                    throw UpdateDownloadException(
                        kind = UpdateErrorKind.DOWNLOAD_REDIRECT_INSECURE,
                        message = "更新下载被重定向到不安全地址",
                    )
                }
                val code = connection.responseCode
                if (code in 300..399) {
                    val location = connection.getHeaderField("Location")
                        ?: throw UpdateDownloadException(
                            kind = UpdateErrorKind.DOWNLOAD_REDIRECT_MISSING,
                            message = "下载服务器未返回跳转地址",
                        )
                    redirects++
                    if (redirects > MAX_REDIRECTS) {
                        throw UpdateDownloadException(
                            kind = UpdateErrorKind.DOWNLOAD_TOO_MANY_REDIRECTS,
                            message = "更新下载重定向次数过多",
                        )
                    }
                    currentUrl = try {
                        URL(URL(currentUrl), location).toString()
                    } catch (error: Exception) {
                        AppLog.w(
                            TAG,
                            "解析更新下载重定向地址失败 currentUrl=$currentUrl location=$location",
                            error,
                        )
                        throw UpdateDownloadException(
                            kind = UpdateErrorKind.DOWNLOAD_REDIRECT_INVALID,
                            message = "更新下载跳转地址无效",
                        )
                    }
                    continue
                }
                if (code == 416 && existingBytes > 0L) {
                    // 本地临时文件长度超出服务器资源，丢弃后从头下载。
                    destination.delete()
                    continue
                }
                if (code !in 200..299) {
                    throw UpdateDownloadException(
                        kind = UpdateErrorKind.DOWNLOAD_HTTP_STATUS,
                        message = "下载服务器返回 HTTP $code",
                        detail = code.toString(),
                    )
                }
                if (code == 206 && existingBytes > 0L &&
                    !isPartialContentRangeValid(connection.getHeaderField("Content-Range"), existingBytes)
                ) {
                    AppLog.w(
                        TAG,
                        "续传响应 Content-Range 起点不匹配，改为重新全量下载 expected=$existingBytes",
                    )
                    destination.delete()
                    continue
                }
                val isPartial = code == 206 && existingBytes > 0L
                val contentLength = connection.contentLengthLong
                val totalBytes = when {
                    isPartial -> {
                        val rangeTotal = parseContentRangeTotal(connection.getHeaderField("Content-Range"))
                        when {
                            rangeTotal != null -> rangeTotal
                            contentLength >= 0L -> existingBytes + contentLength
                            else -> -1L
                        }
                    }
                    else -> contentLength
                }
                val downloadedBytes = readBody(
                    connection = connection,
                    destination = destination,
                    isPartial = isPartial,
                    totalBytes = totalBytes,
                    initialDownloadedBytes = if (isPartial) existingBytes else 0L,
                    onProgress = onProgress,
                )
                onProgress(downloadedBytes, totalBytes)
                if (totalBytes > 0L && downloadedBytes < totalBytes) {
                    throw IOException("下载不完整：$downloadedBytes/$totalBytes")
                }
                return
            } finally {
                connection.disconnect()
            }
        }
    }

    /**
     * 读取响应体并写入目标文件；读循环每块检查协程取消状态，
     * 同时在取消时由监听协程关闭输入流并断开连接，立即唤醒阻塞读取。
     */
    private suspend fun readBody(
        connection: HttpURLConnection,
        destination: File,
        isPartial: Boolean,
        totalBytes: Long,
        initialDownloadedBytes: Long,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit,
    ): Long = coroutineScope {
        val activeInput = AtomicReference<InputStream?>(null)
        val cancellationCloser = launch {
            try {
                awaitCancellation()
            } finally {
                runCatching { activeInput.getAndSet(null)?.close() }
                runCatching { connection.disconnect() }
            }
        }
        try {
            currentCoroutineContext().ensureActive()
            val input = connection.inputStream
            activeInput.set(input)
            input.use { stream ->
                FileOutputStream(destination, isPartial).use { output ->
                    var downloadedBytes = initialDownloadedBytes
                    var lastReportedBytes = downloadedBytes
                    var lastReportedAtMs = System.nanoTime() / NANOS_PER_MILLI
                    if (isPartial) {
                        onProgress(downloadedBytes, totalBytes)
                    }
                    val buffer = ByteArray(DOWNLOAD_BUFFER_BYTES)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = stream.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        downloadedBytes += read
                        val nowMs = System.nanoTime() / NANOS_PER_MILLI
                        if (shouldReportProgress(
                                downloadedBytes = downloadedBytes,
                                lastReportedBytes = lastReportedBytes,
                                elapsedSinceLastReportMs = nowMs - lastReportedAtMs,
                            )
                        ) {
                            onProgress(downloadedBytes, totalBytes)
                            lastReportedBytes = downloadedBytes
                            lastReportedAtMs = nowMs
                        }
                    }
                    downloadedBytes
                }
            }
        } finally {
            activeInput.set(null)
            cancellationCloser.cancel()
        }
    }

    private fun validateDownloadedApk(file: File, expectedVersionName: String) {
        if (file.length() <= 0L) {
            throw UpdateDownloadException(
                kind = UpdateErrorKind.DOWNLOAD_APK_EMPTY,
                message = "下载的更新包为空",
            )
        }
        val archiveInfo = loadArchiveInfo(file) ?: throw UpdateDownloadException(
            kind = UpdateErrorKind.DOWNLOAD_APK_UNPARSEABLE,
            message = "下载的更新包无法解析",
        )
        if (archiveInfo.packageName != appContext.packageName) {
            throw UpdateDownloadException(
                kind = UpdateErrorKind.PACKAGE_NAME_MISMATCH,
                message = "更新包与应用包名不匹配",
            )
        }
        val archiveVersionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            archiveInfo.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            archiveInfo.versionCode.toLong()
        }
        if (archiveVersionCode <= BuildConfig.VERSION_CODE.toLong()) {
            throw UpdateDownloadException(
                kind = UpdateErrorKind.VERSION_CODE_NOT_NEWER,
                message = "更新包 versionCode 不高于当前版本",
            )
        }
        if (archiveInfo.versionName != null && archiveInfo.versionName != expectedVersionName) {
            throw UpdateDownloadException(
                kind = UpdateErrorKind.VERSION_NAME_MISMATCH,
                message = "更新包版本名与发布标签不一致",
            )
        }
        val archiveSignatures = signingDigests(archiveInfo)
        if (archiveSignatures.isEmpty()) {
            throw UpdateDownloadException(
                kind = UpdateErrorKind.READ_PACKAGE_SIGNATURE_FAILED,
                message = "无法读取更新包签名",
            )
        }
        val installedSignatures = installedSigningDigests()
        if (installedSignatures.isEmpty()) {
            throw UpdateDownloadException(
                kind = UpdateErrorKind.READ_INSTALLED_SIGNATURE_FAILED,
                message = "无法读取当前应用签名",
            )
        }
        if (archiveSignatures != installedSignatures) {
            throw UpdateDownloadException(
                kind = UpdateErrorKind.SIGNATURE_MISMATCH,
                message = "更新包签名与应用不一致",
            )
        }
    }

    private fun isRetryable(error: Exception): Boolean = when (error) {
        is UpdateDownloadException -> error.kind == UpdateErrorKind.DOWNLOAD_HTTP_STATUS &&
            error.detail?.toIntOrNull()?.let { it == 408 || it == 429 || it in 500..599 } == true
        is SocketTimeoutException,
        is ConnectException,
        is SocketException,
        -> true
        is IOException -> true
        else -> false
    }

    private fun normalizeFinalError(error: Exception): Exception {
        if (error is SocketTimeoutException) {
            return UpdateDownloadException(
                kind = UpdateErrorKind.DOWNLOAD_TIMEOUT,
                message = "下载更新超时，请检查网络后重试",
                detail = error.message,
            )
        }
        if (error.message?.contains("timeout", ignoreCase = true) == true &&
            error !is UpdateDownloadException
        ) {
            return UpdateDownloadException(
                kind = UpdateErrorKind.DOWNLOAD_TIMEOUT,
                message = "下载更新超时，请检查网络后重试",
                detail = error.message,
            )
        }
        return error
    }

    private fun loadArchiveInfo(file: File): PackageInfo? {
        val packageManager = appContext.packageManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getPackageArchiveInfo(
                file.absolutePath,
                PackageManager.PackageInfoFlags.of(signatureFlag().toLong()),
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.getPackageArchiveInfo(file.absolutePath, signatureFlag())
        }
    }

    private fun installedSigningDigests(): Set<String> {
        val packageManager = appContext.packageManager
        val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getPackageInfo(
                appContext.packageName,
                PackageManager.PackageInfoFlags.of(signatureFlag().toLong()),
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(appContext.packageName, signatureFlag())
        }
        return signingDigests(packageInfo)
    }

    @Suppress("DEPRECATION")
    private fun signatureFlag(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            PackageManager.GET_SIGNATURES
        }

    @Suppress("DEPRECATION")
    private fun signingDigests(packageInfo: PackageInfo): Set<String> {
        val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            packageInfo.signingInfo?.apkContentsSigners
        } else {
            packageInfo.signatures
        } ?: return emptySet()
        return signatures.mapNotNull { signature ->
            signature?.toByteArray()?.let(UpdateVerification::sha256Hex)
        }.toSet()
    }

    private fun cleanupOldFiles(directory: File, keepFile: File) {
        val keepTemp = File(directory, "download-${keepFile.name.removePrefix("update-").removeSuffix(".apk")}.tmp")
        directory.listFiles()?.forEach { file ->
            if (file != keepFile && file != keepTemp &&
                (file.name.endsWith(".apk") || file.name.endsWith(".tmp"))
            ) {
                file.delete()
            }
        }
    }

    companion object {
        private const val TAG = "UpdateDownloader"
        const val UPDATES_DIRECTORY = "updates"
        private const val MAX_REDIRECTS = 5
        private const val MAX_ATTEMPTS = 4
        private const val CONNECT_TIMEOUT_MS = 30_000
        private const val READ_TIMEOUT_MS = 60_000
        private const val RETRY_BASE_DELAY_MS = 1_000L
        private const val DOWNLOAD_BUFFER_BYTES = 32 * 1024
        private const val PROGRESS_THROTTLE_MS = 100L
        private const val PROGRESS_THROTTLE_BYTES = 64L * 1024L
        private const val NANOS_PER_MILLI = 1_000_000L

        internal fun shouldReportProgress(
            downloadedBytes: Long,
            lastReportedBytes: Long,
            elapsedSinceLastReportMs: Long,
        ): Boolean =
            elapsedSinceLastReportMs >= PROGRESS_THROTTLE_MS ||
                downloadedBytes - lastReportedBytes >= PROGRESS_THROTTLE_BYTES

        /** 解析 Content-Range 的完整长度（如 bytes 100-999/1000 → 1000）；缺失或非法返回 null。 */
        internal fun parseContentRangeTotal(header: String?): Long? {
            val slash = header?.lastIndexOf('/') ?: return null
            if (slash < 0 || slash == header.lastIndex) return null
            return header.substring(slash + 1).trim().toLongOrNull()?.takeIf { it > 0L }
        }

        /** 解析 Content-Range 起始偏移（如 bytes 100-999/1000 → 100）；缺失或非法返回 null。 */
        internal fun parseContentRangeStart(header: String?): Long? {
            val value = header?.trim().orEmpty()
            if (!value.startsWith("bytes ", ignoreCase = true)) return null
            val range = value.substringAfter(' ', "").substringBefore('/')
            val dash = range.indexOf('-')
            if (dash <= 0 || dash == range.lastIndex) return null
            val start = range.substring(0, dash).trim().toLongOrNull() ?: return null
            val end = range.substring(dash + 1).trim().toLongOrNull() ?: return null
            return start.takeIf { it >= 0L && end >= it }
        }

        /** 206 续传响应必须携带与请求偏移一致的 Content-Range 起点，否则需重新全量下载。 */
        internal fun isPartialContentRangeValid(header: String?, requestedOffset: Long): Boolean =
            parseContentRangeStart(header) == requestedOffset
    }
}
