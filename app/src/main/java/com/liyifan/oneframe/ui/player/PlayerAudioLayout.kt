/*
[INPUT]: 依赖 Compose foundation.layout、material3.Text/MaterialTheme、ui.components（MediaThumbnail、rememberTelevisionOverscanHorizontal/Vertical）、data.MediaItemEntity、domain.LrcLine、同包 AudioLyricsView 与 ui.theme 颜色/间距
[OUTPUT]: 导出 AudioPlayerLayout 可组合函数（音频页竖屏居中封面布局与横屏左封面布局，通过插槽接收中心控制组与底部控制栏，可选参数接收外挂歌词行与延迟读取的当前播放位置 lambda；TV 下标题/封面/歌词额外叠加 32dp 横向与 24dp 顶部过扫描边距）
[POS]: ui/player 的音频页布局（顶部使用 appTopSafeInsets，TV 叠加过扫描安全内边距）。PlayerScreen 在非视频媒体时调用它；竖屏把封面、标题、控制组与进度/工具行作为一组在可用区域内整体居中；横屏左侧展示封面与标题信息、右侧居中控制组、底部进度栏横跨全宽，并按可用高度收缩封面；仅有歌词行时在竖屏标题下方、横屏左侧封面信息下方渲染 AudioLyricsView（无歌词时布局与节点完全不变）；播放位置经 lambda 透传给歌词视图，不在本布局组合期读取进度状态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import com.liyifan.oneframe.ui.components.appTopSafeInsets
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.LrcLine
import com.liyifan.oneframe.ui.components.MediaThumbnail
import com.liyifan.oneframe.ui.components.rememberTelevisionOverscanHorizontal
import com.liyifan.oneframe.ui.components.rememberTelevisionOverscanVertical
import com.liyifan.oneframe.ui.theme.AppPlayerLayout
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors

@Composable
fun AudioPlayerLayout(
    item: MediaItemEntity,
    artworkSizeDp: Int,
    isLandscape: Boolean,
    controlsShown: Boolean,
    centerControls: @Composable () -> Unit,
    bottomControls: @Composable () -> Unit,
    lyricsLines: List<LrcLine> = emptyList(),
    lyricsPositionProvider: () -> Long = { 0L },
) {
    val tvOverscanHorizontal = rememberTelevisionOverscanHorizontal()
    val tvOverscanVertical = rememberTelevisionOverscanVertical()
    if (isLandscape) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(appTopSafeInsets()),
        ) {
            Spacer(Modifier.height(AppPlayerLayout.topClearance + tvOverscanVertical))
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                val lyricsReserveDp = if (lyricsLines.isNotEmpty()) 72f else 0f
                val safeArtworkSize = minOf(
                    artworkSizeDp,
                    (maxHeight.value - 64f - lyricsReserveDp).toInt().coerceAtLeast(72),
                )
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.44f)
                            .padding(
                                start = AppPlayerLayout.contentHorizontal + tvOverscanHorizontal,
                                end = Spacing.s8,
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        AudioArtwork(
                            item = item,
                            artworkSizeDp = safeArtworkSize,
                            isLandscape = true,
                        )
                        if (lyricsLines.isNotEmpty()) {
                            Spacer(Modifier.height(Spacing.s12))
                            AudioLyricsView(
                                lines = lyricsLines,
                                positionMs = lyricsPositionProvider,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(0.56f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (controlsShown) {
                            centerControls()
                        }
                    }
                }
            }
            if (controlsShown) {
                Box(Modifier.navigationBarsPadding()) {
                    bottomControls()
                }
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(appTopSafeInsets())
                .navigationBarsPadding(),
        ) {
            Spacer(Modifier.height(AppPlayerLayout.topClearance + tvOverscanVertical))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AudioArtwork(
                        item = item,
                        artworkSizeDp = artworkSizeDp,
                        isLandscape = false,
                        modifier = Modifier.padding(
                            horizontal = AppPlayerLayout.contentHorizontal + tvOverscanHorizontal,
                        ),
                    )
                    if (lyricsLines.isNotEmpty()) {
                        Spacer(Modifier.height(Spacing.s16))
                        AudioLyricsView(
                            lines = lyricsLines,
                            positionMs = lyricsPositionProvider,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = AppPlayerLayout.contentHorizontal + tvOverscanHorizontal,
                                ),
                        )
                    }
                    if (controlsShown) {
                        Spacer(Modifier.height(Spacing.s24))
                        centerControls()
                        Spacer(Modifier.height(Spacing.s12))
                        bottomControls()
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioArtwork(
    item: MediaItemEntity,
    artworkSizeDp: Int,
    isLandscape: Boolean,
    modifier: Modifier = Modifier,
) {
    val directory = item.displayDirectory()
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        MediaThumbnail(
            uri = item.uri,
            mediaType = item.mediaType,
            modifier = Modifier.size(artworkSizeDp.dp),
            shape = MaterialTheme.shapes.medium,
            iconSize = if (isLandscape) 40.dp else 48.dp,
        )
        Spacer(Modifier.height(if (isLandscape) Spacing.s12 else Spacing.s16))
        Text(
            text = item.title,
            style = if (isLandscape) {
                MaterialTheme.typography.titleMedium
            } else {
                MaterialTheme.typography.headlineSmall
            },
            color = appColors.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (directory.isNotEmpty()) {
            Spacer(Modifier.height(Spacing.s4))
            Text(
                text = directory,
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
