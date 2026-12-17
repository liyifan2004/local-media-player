/*
[INPUT]: 依赖 android.content（Context、Intent、pm.PackageManager）、android.net.Uri、android.provider.Settings、androidx.core.content.FileProvider 与 java.io.File
[OUTPUT]: 导出 UpdateInstaller（canRequestInstall、buildPermissionSettingsIntent、buildInstallIntent）
[POS]: update 包的安装权限与安装器 Intent 构造器。UpdateManager 在 IO 协程调用 canRequestInstall/buildInstallIntent 将包管理 IPC、FileProvider 与文件校验移出主线程，权限设置与启动安装器 Intent 仅在主线程 startActivity。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.update

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File

internal class UpdateInstaller(private val appContext: Context) {
    fun canRequestInstall(): Boolean =
        appContext.packageManager.canRequestPackageInstalls()

    fun buildPermissionSettingsIntent(): Intent =
        Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${appContext.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun buildInstallIntent(apkFile: File): Result<Intent> = runCatching {
        val uri = FileProvider.getUriForFile(
            appContext,
            "${appContext.packageName}.fileprovider",
            apkFile,
        )
        Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, APK_MIME_TYPE)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            .apply { clipData = ClipData.newRawUri("update", uri) }
    }

    private companion object {
        const val APK_MIME_TYPE = "application/vnd.android.package-archive"
    }
}
