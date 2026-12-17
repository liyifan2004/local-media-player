/*
[INPUT]: 依赖 Compose foundation（background、clip、layout）、shape.RoundedCornerShape、material3.Text/MaterialTheme、semantics（progressBarRangeInfo、semantics）；依赖 ui.formatDuration、ui.theme 的 MediaOverlayTokens、AppComponentTokens、Spacing 与等宽数字扩展 tabular()
[OUTPUT]: 导出 DurationBadge（时长角标）与 PlaybackProgressBar（续播进度条）
[POS]: ui/components 的媒体卡片叠加信息组件。首页最近观看/最近播放、目录网格与列表卡片共用，统一角标底色 MediaOverlayTokens.BadgeScrim 与形状 extraSmall；媒体图上的进度条使用 ProgressHeight 4dp 胶囊形、MediaOverlayTokens.ProgressTrack（55% 黑底轨）与 ProgressFill（固定白填充），并暴露 progressBarRangeInfo(0..1) 供 TalkBack 播报进度；trackColor 为可选叠加色，叠在固定深色底轨之上。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import com.liyifan.oneframe.ui.formatDuration
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.MediaOverlayTokens
import com.liyifan.oneframe.ui.theme.tabular

@Composable
fun DurationBadge(
    durationMs: Long,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .background(
                color = MediaOverlayTokens.BadgeScrim,
                shape = MaterialTheme.shapes.extraSmall,
            )
            .padding(horizontal = Spacing.s8, vertical = Spacing.s4),
    ) {
        Text(
            text = formatDuration(durationMs),
            style = MaterialTheme.typography.labelSmall.tabular(),
            color = MediaOverlayTokens.OverlayTextPrimary,
        )
    }
}

@Composable
fun PlaybackProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    trackColor: Color = Color.Transparent,
) {
    val clamped = progress.coerceIn(0f, 1f)
    val barShape = RoundedCornerShape(percent = 50)
    val barHeight = AppComponentTokens.ProgressHeight
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(barHeight)
            .clip(barShape)
            .background(MediaOverlayTokens.ProgressTrack)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo(clamped, 0f..1f) },
    ) {
        if (trackColor != Color.Transparent) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(trackColor),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth(clamped)
                .height(barHeight)
                .background(MediaOverlayTokens.ProgressFill),
        )
    }
}
