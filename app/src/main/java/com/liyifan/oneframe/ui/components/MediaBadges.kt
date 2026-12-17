/*
[INPUT]: 依赖 Compose foundation（background、clip、layout）、shape.CircleShape、material3.Text/MaterialTheme、semantics（progressBarRangeInfo、semantics）；依赖 ui.formatDuration、ui.theme 的 MediaOverlayTokens、AppComponentTokens、Spacing、appColors、controlBorder 与等宽数字扩展 tabular()
[OUTPUT]: 导出 DurationBadge（时长角标）、AppLinearProgress（线性进度条基础组件，默认 surface 场景 trackColor 取 controlBorder、progressColor 取 accent）与 PlaybackProgressBar（续播进度条）
[POS]: ui/components 的媒体卡片叠加信息组件。首页最近观看/最近播放、目录网格与列表卡片共用，统一角标底色 MediaOverlayTokens.BadgeScrim 与形状 extraSmall；主题表面上的线性进度条默认用 controlBorder 轨道 + accent 填充，保证未填充轨道对表面 ≥3:1；PlaybackProgressBar 复用 AppLinearProgress 基础组件（ProgressHeight 4dp 胶囊形、CircleShape、MediaOverlayTokens.ProgressTrack 55% 黑底轨 + ProgressFill 固定白填充 + 可选叠加轨色），并暴露 progressBarRangeInfo(0..1) 供 TalkBack 播报进度；后续更新卡片/播放器细条可直接复用 AppLinearProgress 与 ProgressThinHeight。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import com.liyifan.oneframe.ui.formatDuration
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.MediaOverlayTokens
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.controlBorder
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

/** 线性进度条统一基础组件：胶囊形、可配置高度/轨道/填充色，并暴露无障碍进度语义。 */
@Composable
fun AppLinearProgress(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = AppComponentTokens.ProgressHeight,
    trackColor: Color = appColors.controlBorder,
    progressColor: Color = appColors.accent,
    trackOverlayColor: Color = Color.Transparent,
    shape: Shape = CircleShape,
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(trackColor)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo(clamped, 0f..1f) },
    ) {
        if (trackOverlayColor != Color.Transparent) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(trackOverlayColor),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth(clamped)
                .height(height)
                .background(progressColor),
        )
    }
}

@Composable
fun PlaybackProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    trackColor: Color = Color.Transparent,
) {
    AppLinearProgress(
        progress = progress,
        modifier = modifier,
        trackColor = MediaOverlayTokens.ProgressTrack,
        progressColor = MediaOverlayTokens.ProgressFill,
        trackOverlayColor = trackColor,
    )
}
