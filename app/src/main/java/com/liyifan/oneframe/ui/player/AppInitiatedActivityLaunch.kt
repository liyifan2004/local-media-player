/*
[INPUT]: 依赖 android.content.Context、android.content.Intent、android.net.Uri、androidx.activity.result.contract.ActivityResultContracts（OpenDocument、OpenDocumentTree 与 RequestPermission）与同包 PipModeState
[OUTPUT]: 导出 internal object AppInitiatedOpenDocumentContract、internal object AppInitiatedOpenDocumentTreeContract、internal object AppInitiatedRequestPermissionContract、internal fun markAppInitiatedExternalIntent(intent: Intent): Intent、internal fun launchAppInitiatedExternalActivity(launch: () -> Unit): Boolean（默认结果型，抑制 PiP 与短窗口暂停）与重载 launchAppInitiatedExternalActivity(suppressPause: Boolean, launch: () -> Unit): Boolean
[POS]: ui/player 的应用内主动启动外部 Activity 守卫。播放页外挂字幕/歌词选择器与 SAF 目录授权器、录屏与通知权限等结果型启动在启动系统 Activity 前经 PipModeState 标记抑制自动画中画并抑制短窗口内后台暂停；媒体分享/外部打开/浏览器打开/系统通知设置等单向启动传 suppressPause=false，仅抑制自动画中画、不抑制暂停以免关闭后台播放后仍长期后台播放；全部 Intent（含 OpenDocument、OpenDocumentTree 与 RequestPermission 自定义契约创建的 Intent）叠加 FLAG_ACTIVITY_NO_USER_ACTION 防止 Android 8–11 的 onUserLeaveHint 误触发自动画中画；启动失败立即清除抑制标记，正常返回后由 MainActivity.onResume 清除。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts

internal object AppInitiatedOpenDocumentContract : ActivityResultContracts.OpenDocument() {
    override fun createIntent(context: Context, input: Array<String>): Intent = super.createIntent(context, input).addFlags(Intent.FLAG_ACTIVITY_NO_USER_ACTION)
}

internal object AppInitiatedOpenDocumentTreeContract : ActivityResultContracts.OpenDocumentTree() {
    override fun createIntent(context: Context, input: Uri?): Intent = super.createIntent(context, input).addFlags(Intent.FLAG_ACTIVITY_NO_USER_ACTION)
}

internal object AppInitiatedRequestPermissionContract : ActivityResultContract<String, Boolean>() {
    private val delegate = ActivityResultContracts.RequestPermission()

    override fun createIntent(context: Context, input: String): Intent = delegate.createIntent(context, input).addFlags(Intent.FLAG_ACTIVITY_NO_USER_ACTION)

    override fun parseResult(resultCode: Int, intent: Intent?): Boolean = delegate.parseResult(resultCode, intent)
}

internal fun markAppInitiatedExternalIntent(intent: Intent): Intent = intent.addFlags(Intent.FLAG_ACTIVITY_NO_USER_ACTION)

/** 标记应用内主动启动并执行外部 Activity 启动；默认抑制自动画中画与短窗口内后台暂停，同步失败立即清除标记。 */
internal fun launchAppInitiatedExternalActivity(launch: () -> Unit): Boolean = launchAppInitiatedExternalActivity(suppressPause = true, launch = launch)

/**
 * 标记应用内主动启动并执行外部 Activity 启动：suppressPause=false 用于分享/外部打开/浏览器/系统设置等
 * 一去不返的单向启动，仅抑制自动画中画；suppressPause=true 保留文档选择器/权限授权结果型场景的暂停抑制。
 */
internal fun launchAppInitiatedExternalActivity(
    suppressPause: Boolean,
    launch: () -> Unit,
): Boolean {
    if (suppressPause) {
        PipModeState.markAppInitiatedActivityLaunch()
    } else {
        PipModeState.markAppInitiatedActivityLaunch(pauseSuppression = false)
    }
    val launched = runCatching(launch).isSuccess
    if (!launched) {
        PipModeState.clearAppInitiatedActivityLaunch()
    }
    return launched
}
