/*
[INPUT]: 依赖 Compose foundation（background/layout）、material3（MaterialTheme/Text）、runtime（Composable）、ui（Alignment/Modifier/TextOverflow）、data.MediaItemEntity、ui.components（appTopSafeInsets/rememberTelevisionOverscanHorizontal/rememberTelevisionOverscanVertical）、ui.theme（AppComponentTokens/AppPlayerLayout/AppSpacing/MediaOverlayTokens/Spacing）与同包 overlayScrimBrush、PlayerScreenState
[OUTPUT]: 导出 internal PersistentChromeHost 与私有 PersistentTitleOverlay、PersistentProgressBar
[POS]: ui/player 的常驻标题与进度条层：控制层隐藏时叠加两行标题（标题与相对路径各单行省略）与底部细进度条，无痕徽标经调用方插槽纳入标题流。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.ui.components.appTopSafeInsets
import com.liyifan.oneframe.ui.components.rememberTelevisionOverscanHorizontal
import com.liyifan.oneframe.ui.components.rememberTelevisionOverscanVertical
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppPlayerLayout
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.MediaOverlayTokens
import com.liyifan.oneframe.ui.theme.Spacing

@Composable
internal fun BoxScope.PersistentChromeHost(
    item: MediaItemEntity,
    ui: PlayerScreenState,
    incognitoBadge: @Composable () -> Unit = {},
) {
    PersistentTitleOverlay(item = item, ui = ui, incognitoBadge = incognitoBadge)
    PersistentProgressBar(ui = ui)
}

@Composable
private fun BoxScope.PersistentTitleOverlay(
    item: MediaItemEntity,
    ui: PlayerScreenState,
    incognitoBadge: @Composable () -> Unit = {},
) {
    if (ui.controlsVisible) return
    val tvOverscanHorizontal = rememberTelevisionOverscanHorizontal()
    val tvOverscanVertical = rememberTelevisionOverscanVertical()
    Box(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .background(overlayScrimBrush(MediaOverlayTokens.PersistentTitleScrimStops))
            .windowInsetsPadding(appTopSafeInsets())
            .padding(
                horizontal = AppSpacing.screenHorizontal + tvOverscanHorizontal,
                vertical = Spacing.s8 + tvOverscanVertical,
            ),
    ) {
        Column {
            val title = item.title.ifBlank { item.fileName }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MediaOverlayTokens.OverlayTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val path = item.relativePath.ifBlank { item.displayDirectory() }
            if (path.isNotEmpty()) {
                Spacer(Modifier.height(AppPlayerLayout.titleLineGap))
                Text(
                    text = path,
                    style = MaterialTheme.typography.bodySmall,
                    color = MediaOverlayTokens.OverlayTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            incognitoBadge()
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun BoxScope.PersistentProgressBar(ui: PlayerScreenState) {
    val durationMs = ui.durationMs
    val fraction = if (durationMs > 0L) {
        (ui.displayedPositionMs().toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val tvOverscanHorizontal = rememberTelevisionOverscanHorizontal()
    val tvOverscanVertical = rememberTelevisionOverscanVertical()
    Box(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
            .navigationBarsPadding()
            .padding(horizontal = tvOverscanHorizontal)
            .padding(bottom = tvOverscanVertical)
            .height(AppComponentTokens.ProgressThinHeight)
            .background(MediaOverlayTokens.ProgressTrack),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .height(AppComponentTokens.ProgressThinHeight)
                .background(MediaOverlayTokens.ProgressFill),
        )
    }
}
