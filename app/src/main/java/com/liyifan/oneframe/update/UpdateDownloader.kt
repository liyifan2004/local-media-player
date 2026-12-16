/*
[INPUT]: 依赖 android.content.Context、PackageInfo、PackageManager、Build、BuildConfig、java.io.File、java.net.HttpURLConnection/URL、kotlinx.coroutines.Dispatchers/withContext、同包 UpdateVerification 与 UpdateModels（UpdateErrorKind/UpdateDownloadException）
[OUTPUT]: 导出 UpdateDownloader.download(release, onProgress)（分块下载 APK 到 filesDir/updates、按字节节流回调已下载/总字节、校验 GitHub HTTPS 下载地址与重定向、校验包名/版本名/versionCode/签名证书摘要与当前应用一致、清理旧包；失败时抛出携带 UpdateErrorKind 与原中文文案的 UpdateDownloadException）与内部纯函数 shouldReportProgress
[POS]: update 包的 APK 下载器。UpdateManager 在后台协程或 WorkManager 中调用它并订阅下载进度；只使用白名单内的 GitHub HTTPS 公开资产地址，不修改系统或其它应用数据；校验失败抛出结构化错误类型供 UI 映射本地化资源。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.update

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import com.liyifan.oneframe.BuildConfig
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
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
            tempFile.delete()
            throw error
        }
    }

    private fun updatesDirectory(): File = File(appContext.filesDir, UPDATES_DIRECTORY)

    private fun downloadToFile(
        url: String,
        destination: File,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit,
    ) {
        var currentUrl = url
        var redirects = 0
        while (true) {
            if (!UpdateVerification.isAllowedDownloadUrl(currentUrl)) {
                throw UpdateDownloadException(
                    kind = UpdateErrorKind.DOWNLOAD_URL_INSECURE,
                    message = "更新下载地址不安全：仅支持 GitHub HTTPS 链接",
                )
            }
            val connection = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "oneframe-player-updater")
                setRequestProperty("Accept", "application/octet-stream")
            }
            try {
                connection.connect()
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
                    currentUrl = runCatching { URL(URL(currentUrl), location).toString() }
                        .getOrElse {
                            throw UpdateDownloadException(
                                kind = UpdateErrorKind.DOWNLOAD_REDIRECT_INVALID,
                                message = "更新下载跳转地址无效",
                            )
                        }
                    continue
                }
                if (code !in 200..299) {
                    throw UpdateDownloadException(
                        kind = UpdateErrorKind.DOWNLOAD_HTTP_STATUS,
                        message = "下载服务器返回 HTTP $code",
                        detail = code.toString(),
                    )
                }
                val totalBytes = connection.contentLengthLong
                val buffer = ByteArray(DOWNLOAD_BUFFER_BYTES)
                var downloadedBytes = 0L
                var lastReportedBytes = 0L
                var lastReportedAtMs = System.nanoTime() / NANOS_PER_MILLI
                connection.inputStream.use { input ->
                    destination.outputStream().use { output ->
                        while (true) {
                            val read = input.read(buffer)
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
                    }
                }
                onProgress(downloadedBytes, totalBytes)
                return
            } finally {
                connection.disconnect()
            }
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
        directory.listFiles()?.forEach { file ->
            if (file != keepFile && (file.name.endsWith(".apk") || file.name.endsWith(".tmp"))) {
                file.delete()
            }
        }
    }

    companion object {
        const val UPDATES_DIRECTORY = "updates"
        private const val MAX_REDIRECTS = 5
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
    }
}
