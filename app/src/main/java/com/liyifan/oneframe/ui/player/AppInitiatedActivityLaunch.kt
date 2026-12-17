/*
[INPUT]: 依赖 android.content.Context、android.content.Intent、androidx.activity.result.contract.ActivityResultContracts（OpenDocument 与 RequestPermission）与同包 PipModeState
[OUTPUT]: 导出 internal object AppInitiatedOpenDocumentContract、internal object AppInitiatedRequestPermissionContract、internal fun markAppInitiatedExternalIntent(intent: Intent): Intent 与 internal fun launchAppInitiatedExternalActivity(launch: () -> Unit): Boolean
[POS]: ui/player 的应用内主动启动外部 Activity 守卫。播放页外挂字幕/歌词选择器、媒体分享/外部打开/浏览器打开、录屏与通知权限/系统设置入口在启动系统 Activity 前经 PipModeState 标记抑制标记并给 Intent（含 OpenDocument 与 RequestPermission 自定义契约创建的 Intent）叠加 FLAG_ACTIVITY_NO_USER_ACTION，防止 Android 8–11 的 onUserLeaveHint 误触发自动画中画；启动失败立即清除抑制标记，正常返回后由 MainActivity.onResume 清除。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts

internal object AppInitiatedOpenDocumentContract : ActivityResultContracts.OpenDocument() {
    override fun createIntent(context: Context, input: Array<String>): Intent =
        super.createIntent(context, input).addFlags(Intent.FLAG_ACTIVITY_NO_USER_ACTION)
}

internal object AppInitiatedRequestPermissionContract : ActivityResultContract<String, Boolean>() {
    private val delegate = ActivityResultContracts.RequestPermission()

    override fun createIntent(context: Context, input: String): Intent =
        delegate.createIntent(context, input).addFlags(Intent.FLAG_ACTIVITY_NO_USER_ACTION)

    override fun parseResult(resultCode: Int, intent: Intent?): Boolean =
        delegate.parseResult(resultCode, intent)
}

internal fun markAppInitiatedExternalIntent(intent: Intent): Intent =
    intent.addFlags(Intent.FLAG_ACTIVITY_NO_USER_ACTION)

/** 标记应用内主动启动并执行外部 Activity 启动；同步失败立即清除标记避免后续误抑制自动画中画。 */
internal fun launchAppInitiatedExternalActivity(launch: () -> Unit): Boolean {
    PipModeState.markAppInitiatedActivityLaunch()
    val launched = runCatching(launch).isSuccess
    if (!launched) {
        PipModeState.clearAppInitiatedActivityLaunch()
    }
    return launched
}
