/*
[INPUT]: 依赖 android.content、android.content.pm、android.os.Build、androidx.core.content.ContextCompat
[OUTPUT]: 导出 MediaPermissions（所需权限清单、授权判断、部分视频授权判断）与 Context.findActivity 扩展
[POS]: ui/importflow 的权限工具。ImportScreen 用它申请权限与判断授权状态；扫描前必须返回已授权。Android 14+ 兼容部分照片/视频授权（READ_MEDIA_VISUAL_USER_SELECTED）。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.ui.importflow

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

object MediaPermissions {
    fun requiredPermissions(): Array<String> = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
            android.Manifest.permission.READ_MEDIA_VIDEO,
            android.Manifest.permission.READ_MEDIA_AUDIO,
            android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
        )

        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
            android.Manifest.permission.READ_MEDIA_VIDEO,
            android.Manifest.permission.READ_MEDIA_AUDIO,
        )

        else -> arrayOf(android.Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    fun hasPermission(context: Context): Boolean = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE ->
            isGranted(context, android.Manifest.permission.READ_MEDIA_AUDIO) &&
                (isGranted(context, android.Manifest.permission.READ_MEDIA_VIDEO) ||
                    isGranted(context, android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED))

        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
            isGranted(context, android.Manifest.permission.READ_MEDIA_VIDEO) &&
                isGranted(context, android.Manifest.permission.READ_MEDIA_AUDIO)

        else -> isGranted(context, android.Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    /** Android 14+ 用户只授予了部分照片/视频访问权限。 */
    fun hasLimitedVisualAccess(context: Context): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            !isGranted(context, android.Manifest.permission.READ_MEDIA_VIDEO) &&
            isGranted(context, android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)

    private fun isGranted(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
