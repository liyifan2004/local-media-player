/*
[INPUT]: 依赖 Kotlin 标准库与 java.util.Locale；依赖 domain.PlaybackSpeedPolicy 提供倍速取整与显示格式
[OUTPUT]: 导出 formatDuration、formatFileSize、formatPlaybackSpeed（委托 PlaybackSpeedPolicy.format，与弹层/HUD 倍速文案一致）
[POS]: ui 层的纯展示格式化工具，被首页、导入、目录浏览和播放器界面共享。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui

import com.liyifan.oneframe.domain.PlaybackSpeedPolicy
import java.util.Locale

fun formatDuration(durationMs: Long): String {
    if (durationMs <= 0L) return "--:--"
    val totalSeconds = durationMs / 1_000L
    val hours = totalSeconds / 3_600L
    val minutes = (totalSeconds % 3_600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

fun formatPlaybackTime(positionMs: Long): String {
    val safePosition = positionMs.coerceAtLeast(0L)
    val totalSeconds = safePosition / 1_000L
    val hours = totalSeconds / 3_600L
    val minutes = (totalSeconds % 3_600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

fun formatFileSize(sizeBytes: Long): String {
    val megabytes = sizeBytes / (1024.0 * 1024.0)
    return if (megabytes >= 1024.0) {
        String.format(Locale.US, "%.2f GB", megabytes / 1024.0)
    } else {
        String.format(Locale.US, "%.1f MB", megabytes)
    }
}

fun formatPlaybackSpeed(speed: Float): String = PlaybackSpeedPolicy.format(speed)
