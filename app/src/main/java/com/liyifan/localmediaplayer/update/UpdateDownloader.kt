/*
[INPUT]: 依赖 android.content.Context、PackageManager、Build、BuildConfig、java.io.File/IOException、java.net.HttpURLConnection/URL、kotlinx.coroutines.Dispatchers/withContext
[OUTPUT]: 导出 UpdateDownloader.download(release)（下载 APK 到 filesDir/updates、校验包名/版本名/versionCode 新于当前版本、清理旧包）
[POS]: update 包的 APK 下载器。UpdateManager 在后台协程或 WorkManager 中调用它；只使用 HTTPS 公开资产地址，不修改系统或其它应用数据。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.update

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.liyifan.localmediaplayer.BuildConfig
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class UpdateDownloader(private val context: Context) {
    private val appContext = context.applicationContext

    suspend fun download(release: ReleaseInfo): File = withContext(Dispatchers.IO) {
        val directory = File(appContext.filesDir, UPDATES_DIRECTORY).apply { mkdirs() }
        val tempFile = File(directory, "download-${release.versionName}.tmp")
        val targetFile = File(directory, "update-${release.versionName}.apk")
        try {
            downloadToFile(release.apkUrl, tempFile)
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

    private fun downloadToFile(url: String, destination: File) {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "local-media-player-updater")
            setRequestProperty("Accept", "application/octet-stream")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw IOException("下载服务器返回 HTTP $code")
            connection.inputStream.use { input ->
                destination.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun validateDownloadedApk(file: File, expectedVersionName: String) {
        if (file.length() <= 0L) throw IOException("下载的更新包为空")
        val archiveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            appContext.packageManager.getPackageArchiveInfo(
                file.absolutePath,
                PackageManager.PackageInfoFlags.of(0),
            )
        } else {
            @Suppress("DEPRECATION")
            appContext.packageManager.getPackageArchiveInfo(file.absolutePath, 0)
        } ?: throw IOException("下载的更新包无法解析")
        if (archiveInfo.packageName != appContext.packageName) {
            throw IOException("更新包与应用包名不匹配")
        }
        val archiveVersionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            archiveInfo.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            archiveInfo.versionCode.toLong()
        }
        if (archiveVersionCode <= BuildConfig.VERSION_CODE.toLong()) {
            throw IOException("更新包 versionCode 不高于当前版本")
        }
        if (archiveInfo.versionName != null && archiveInfo.versionName != expectedVersionName) {
            throw IOException("更新包版本名与发布标签不一致")
        }
    }

    private fun cleanupOldFiles(directory: File, keepFile: File) {
        directory.listFiles()?.forEach { file ->
            if (file != keepFile && (file.name.endsWith(".apk") || file.name.endsWith(".tmp"))) {
                file.delete()
            }
        }
    }

    private companion object {
        const val UPDATES_DIRECTORY = "updates"
    }
}
