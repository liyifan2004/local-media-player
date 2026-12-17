/*
[INPUT]: 依赖 android.content.Context、android.content.pm.PackageManager、android.os.Build、androidx.core.content.ContextCompat、domain.MediaType
[OUTPUT]: 导出 MediaPermissions（所需权限清单、授权判断、视频/音频分类授权判断、按媒体类型授权判断 hasAccessForMediaType、完整授权判断与部分视频授权判断）
[POS]: ui/importflow 的权限工具。ImportScreen 用它申请权限、判断授权状态与限制访问横幅；扫描前视频或音频任一类别获授权即可进入（MediaStoreScanner 对未授权集合按 SecurityException 跳过）。Android 13+ 分别判断视频与音频权限；Android 14+ 视频授权接受 READ_MEDIA_VIDEO 或部分授权 READ_MEDIA_VISUAL_USER_SELECTED。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.importflow

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.liyifan.oneframe.domain.MediaType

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

    /** 视频或音频任一类别可读即可进入导入页；未授权类别由 MediaStoreScanner 跳过。 */
    fun hasPermission(context: Context): Boolean =
        hasVisualAccess(context) || hasAudioAccess(context)

    /** 按媒体类型判断读取权限：Android 13+ 视频与音频权限独立授予。 */
    fun hasAccessForMediaType(context: Context, mediaType: MediaType): Boolean = when (mediaType) {
        MediaType.VIDEO -> hasVisualAccess(context)
        MediaType.AUDIO -> hasAudioAccess(context)
    }

    /** 视频读取权限：Android 14+ 全量视频或部分视频授权均视为可读。 */
    fun hasVisualAccess(context: Context): Boolean = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE ->
            isGranted(context, android.Manifest.permission.READ_MEDIA_VIDEO) ||
                isGranted(context, android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)

        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
            isGranted(context, android.Manifest.permission.READ_MEDIA_VIDEO)

        else -> isGranted(context, android.Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    /** 音频读取权限：Android 13+ 独立于视频权限判断。 */
    fun hasAudioAccess(context: Context): Boolean = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
            isGranted(context, android.Manifest.permission.READ_MEDIA_AUDIO)

        else -> isGranted(context, android.Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    /** 视频与音频均获完整授权。 */
    fun hasFullAccess(context: Context): Boolean = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
            isGranted(context, android.Manifest.permission.READ_MEDIA_VIDEO) &&
                isGranted(context, android.Manifest.permission.READ_MEDIA_AUDIO)

        else -> isGranted(context, android.Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    /** 存在部分授权或未授权媒体类别，需在导入页展示限制访问提示。 */
    fun hasLimitedAccess(context: Context): Boolean = !hasFullAccess(context)

    /** Android 14+ 用户只授予了部分照片/视频访问权限。 */
    fun hasLimitedVisualAccess(context: Context): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            !isGranted(context, android.Manifest.permission.READ_MEDIA_VIDEO) &&
            isGranted(context, android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)

    private fun isGranted(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}
