/*
[INPUT]: 依赖 Compose foundation.background/layout/shape、material3.Text/MaterialTheme；依赖 ui.formatDuration、ui.theme 的 MediaOverlayTokens、Spacing 与等宽数字扩展 tabular()
[OUTPUT]: 导出 DurationBadge（时长角标）与 PlaybackProgressBar（续播进度条）
[POS]: ui/components 的媒体卡片叠加信息组件。首页最近观看/最近播放、目录网格与列表卡片共用，统一角标配色、圆角与进度条高度；媒体图上的进度条全主题统一使用 MediaOverlayTokens.ProgressTrack（55% 黑底轨）与 ProgressFill（固定白填充），在任意亮/暗缩略图上填充与底轨对比 ≥3:1；trackColor 为可选叠加色，叠在固定深色底轨之上。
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.ui.formatDuration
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
                color = Color.Black.copy(alpha = 0.64f),
                shape = RoundedCornerShape(6.dp),
            )
            .padding(horizontal = Spacing.s8, vertical = Spacing.s4),
    ) {
        Text(
            text = formatDuration(durationMs),
            style = MaterialTheme.typography.labelSmall.tabular(),
            color = Color.White,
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
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(4.dp)
            .background(MediaOverlayTokens.ProgressTrack),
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
                .height(4.dp)
                .background(MediaOverlayTokens.ProgressFill),
        )
    }
}
