/*
[INPUT]: 依赖 Compose foundation（background、Canvas、clip、layout）、geometry（Offset、Size）、shape.CircleShape、material3.Text/MaterialTheme、semantics（progressBarRangeInfo、semantics）、platform.LocalLayoutDirection 与 ui.unit.LayoutDirection；依赖 ui.formatDuration、ui.theme 的 MediaOverlayTokens、AppComponentTokens、Spacing、appColors、inactiveTrack、inactiveTrackSeparator 与等宽数字扩展 tabular()
[OUTPUT]: 导出 DurationBadge（时长角标）、AppLinearProgress（线性进度条基础组件，默认 surface 场景 trackColor 取 inactiveTrack、progressColor 取 accent、separatorColor 取 inactiveTrackSeparator、showSeparator 可关闭）与 PlaybackProgressBar（续播进度条）及 internal shouldDrawTrackOverlay、resolveProgressBoundaryX、clampProgressSeparatorLeft 纯规则
[POS]: ui/components 的媒体卡片叠加信息组件。首页最近观看/最近播放、目录网格与列表卡片共用，统一角标底色 MediaOverlayTokens.BadgeScrim 与形状 extraSmall；主题表面上的线性进度条默认用高对比 inactiveTrack 轨道（对 surface/background/surfaceElevated ≥3:1）+ accent 填充，并在已播与未激活之间绘制 1dp inactiveTrackSeparator（=surface）双色分隔带，使分隔带对两侧均 ≥3:1，调用方无需覆写即可受益；分隔带边界经 resolveProgressBoundaryX 按 LocalLayoutDirection 与填充段同源计算（LTR 取 width × fraction，RTL 取 width × (1 - fraction)），再经 clampProgressSeparatorLeft 居中夹取在条内；PlaybackProgressBar 复用 AppLinearProgress 基础组件（ProgressHeight 4dp 胶囊形、CircleShape、MediaOverlayTokens.ProgressTrack 55% 黑底轨 + ProgressFill 固定白填充 + 可选叠加轨色，分隔带透明），叠加轨仅在与底轨不同且非透明时绘制（shouldDrawTrackOverlay 判定，调用方传同色 ProgressTrack 不形成双重半透明轨道），并暴露 progressBarRangeInfo(0..1) 供 TalkBack 播报进度；后续更新卡片/播放器细条可直接复用 AppLinearProgress 与 ProgressThinHeight。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import com.liyifan.oneframe.ui.formatDuration
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.MediaOverlayTokens
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.inactiveTrackSeparator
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
    trackColor: Color = appColors.inactiveTrack,
    progressColor: Color = appColors.accent,
    trackOverlayColor: Color = Color.Transparent,
    separatorColor: Color = appColors.inactiveTrackSeparator,
    showSeparator: Boolean = true,
    shape: Shape = CircleShape,
) {
    val clamped = progress.coerceIn(0f, 1f)
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(trackColor)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo(clamped, 0f..1f) },
    ) {
        if (shouldDrawTrackOverlay(trackColor, trackOverlayColor)) {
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
        if (showSeparator && separatorColor.alpha > 0f && clamped > 0f && clamped < 1f) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val separatorWidth = AppComponentTokens.ProgressSeparatorWidth.toPx()
                val boundary = resolveProgressBoundaryX(
                    widthPx = size.width,
                    fraction = clamped,
                    isRtl = isRtl,
                )
                val left = clampProgressSeparatorLeft(
                    boundaryX = boundary,
                    widthPx = size.width,
                    separatorWidthPx = separatorWidth,
                )
                drawRect(
                    color = separatorColor,
                    topLeft = Offset(left, 0f),
                    size = Size(separatorWidth, size.height),
                )
            }
        }
    }
}

/** 仅在叠加轨非透明且与底轨不同色时绘制，避免同色半透明轨叠两层形成双重轨道。 */
internal fun shouldDrawTrackOverlay(trackColor: Color, trackOverlayColor: Color): Boolean =
    trackOverlayColor != Color.Transparent && trackOverlayColor != trackColor

/** 线性进度条已播段与未激活段的物理边界 x：与 fillMaxWidth 起始边同源，RTL 时镜像到 width * (1 - fraction)。 */
internal fun resolveProgressBoundaryX(
    widthPx: Float,
    fraction: Float,
    isRtl: Boolean,
): Float = if (isRtl) widthPx * (1f - fraction) else widthPx * fraction

/** 将分隔带居中于边界并夹取在条宽内。 */
internal fun clampProgressSeparatorLeft(
    boundaryX: Float,
    widthPx: Float,
    separatorWidthPx: Float,
): Float = (boundaryX - separatorWidthPx / 2f)
    .coerceIn(0f, (widthPx - separatorWidthPx).coerceAtLeast(0f))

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
        showSeparator = false,
    )
}
