/*
[INPUT]: 依赖 android.content（BroadcastReceiver、Context、Intent）、android.view.KeyEvent、androidx.core.content.ContextCompat；依赖 util.AppLog 与同包 PlaybackService（isRunning、createMediaButtonIntent）
[OUTPUT]: 导出 PlaybackMediaButtonReceiver（非导出清单接收器：仅处理系统 ACTION_MEDIA_BUTTON 广播，过滤非按下/长按重复与不支持的键码，服务未运行时经 ContextCompat.startForegroundService 转发带私有令牌的媒体按键命令 Intent）与 internal 纯规则 isSupportedMediaButtonKeyCode、shouldForwardMediaButtonEvent
[POS]: playback 层的系统媒体按键冷启动受控入口。PlaybackService 停止后蓝牙/耳机媒体键广播由此转入 PlaybackService（同进程私有命令令牌 + 非导出组件拒绝第三方显式 Intent）；服务运行中由 MediaSession 会话直接路由媒体键，不重复转发。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.playback

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import com.liyifan.oneframe.util.AppLog

/** 受控支持的媒体按键：播放/暂停/切换/播放/暂停/停止/上一首/下一首与耳机线控钩键。 */
internal fun isSupportedMediaButtonKeyCode(keyCode: Int): Boolean = when (keyCode) {
    KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
    KeyEvent.KEYCODE_MEDIA_TOGGLE,
    KeyEvent.KEYCODE_HEADSETHOOK,
    KeyEvent.KEYCODE_MEDIA_PLAY,
    KeyEvent.KEYCODE_MEDIA_PAUSE,
    KeyEvent.KEYCODE_MEDIA_STOP,
    KeyEvent.KEYCODE_MEDIA_NEXT,
    KeyEvent.KEYCODE_MEDIA_PREVIOUS,
    -> true

    else -> false
}

/** 仅转发系统媒体键动作的首次按下事件，忽略抬起与长按重复事件避免重复切换。 */
internal fun shouldForwardMediaButtonEvent(
    action: String?,
    keyAction: Int,
    repeatCount: Int,
): Boolean = action == Intent.ACTION_MEDIA_BUTTON &&
    keyAction == KeyEvent.ACTION_DOWN &&
    repeatCount == 0

class PlaybackMediaButtonReceiver : BroadcastReceiver() {
    @Suppress("DEPRECATION")
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action
        val keyEvent = intent?.getParcelableExtra<KeyEvent>(Intent.EXTRA_KEY_EVENT)
            ?: return
        if (!shouldForwardMediaButtonEvent(action, keyEvent.action, keyEvent.repeatCount)) return
        if (!isSupportedMediaButtonKeyCode(keyEvent.keyCode)) return
        // 服务运行中 MediaSession 会话直接接收系统媒体键；接收器只负责服务停止后的冷启动拉起。
        if (PlaybackService.isRunning()) return
        val serviceIntent = PlaybackService.createMediaButtonIntent(context, keyEvent.keyCode)
        try {
            ContextCompat.startForegroundService(context.applicationContext, serviceIntent)
        } catch (error: IllegalStateException) {
            AppLog.w(TAG, "媒体按键无法在前台拉起播放服务 keyCode=${keyEvent.keyCode}", error)
        } catch (error: SecurityException) {
            AppLog.w(TAG, "媒体按键无权限拉起播放服务 keyCode=${keyEvent.keyCode}", error)
        }
    }

    private companion object {
        const val TAG = "PlaybackMediaButtonReceiver"
    }
}
