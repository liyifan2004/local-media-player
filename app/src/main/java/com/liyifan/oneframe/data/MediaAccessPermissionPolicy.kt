/*
[INPUT]: 无外部依赖（纯 Kotlin）
[OUTPUT]: 导出 MediaAccessPermissionPolicy（媒体读取权限名常量、SDK 阈值 TIRAMISU/UPSIDE_DOWN_CAKE、hasVisualReadAccess、hasAudioReadAccess、hasRequiredMediaReadAccess、hasFullMediaReadAccess）
[POS]: data 层的媒体读取权限判定纯规则。ContentResolverMediaAccessChecker 与 ui/importflow/MediaPermissions 共用其 SDK 分支：Android 14+ 部分视频授权 READ_MEDIA_VISUAL_USER_SELECTED 计入视频可读能力，扫描预检要求视频与音频均可读；完整授权仅限 READ_MEDIA_VIDEO && READ_MEDIA_AUDIO。不依赖 Android，可直接单元测试。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

object MediaAccessPermissionPolicy {
    const val READ_MEDIA_VIDEO = "android.permission.READ_MEDIA_VIDEO"
    const val READ_MEDIA_AUDIO = "android.permission.READ_MEDIA_AUDIO"
    const val READ_MEDIA_VISUAL_USER_SELECTED = "android.permission.READ_MEDIA_VISUAL_USER_SELECTED"
    const val READ_EXTERNAL_STORAGE = "android.permission.READ_EXTERNAL_STORAGE"
    const val SDK_TIRAMISU = 33
    const val SDK_UPSIDE_DOWN_CAKE = 34

    /** 视频读取能力：Android 14+ 完整视频或部分用户选择授权均视为可读。 */
    fun hasVisualReadAccess(sdkInt: Int, isGranted: (String) -> Boolean): Boolean = when {
        sdkInt >= SDK_UPSIDE_DOWN_CAKE ->
            isGranted(READ_MEDIA_VIDEO) || isGranted(READ_MEDIA_VISUAL_USER_SELECTED)
        sdkInt >= SDK_TIRAMISU -> isGranted(READ_MEDIA_VIDEO)
        else -> isGranted(READ_EXTERNAL_STORAGE)
    }

    /** 音频读取能力：Android 13+ 独立判断 READ_MEDIA_AUDIO。 */
    fun hasAudioReadAccess(sdkInt: Int, isGranted: (String) -> Boolean): Boolean = when {
        sdkInt >= SDK_TIRAMISU -> isGranted(READ_MEDIA_AUDIO)
        else -> isGranted(READ_EXTERNAL_STORAGE)
    }

    /** 失效媒体扫描预检：视频（Android 14+ 含部分授权）与音频均可读才允许扫描。 */
    fun hasRequiredMediaReadAccess(sdkInt: Int, isGranted: (String) -> Boolean): Boolean =
        hasVisualReadAccess(sdkInt, isGranted) && hasAudioReadAccess(sdkInt, isGranted)

    /** 完整媒体授权判定：Android 14+ 仅部分视频授权不算完整授权。 */
    fun hasFullMediaReadAccess(sdkInt: Int, isGranted: (String) -> Boolean): Boolean = when {
        sdkInt >= SDK_TIRAMISU ->
            isGranted(READ_MEDIA_VIDEO) && isGranted(READ_MEDIA_AUDIO)
        else -> isGranted(READ_EXTERNAL_STORAGE)
    }
}
