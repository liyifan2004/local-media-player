/*
[INPUT]: 依赖 Compose foundation（clickable、layout）、material3 Text/MaterialTheme、ui.platform.LocalDensity、ui.components（MediaThumbnail、rememberTelevisionOverscanHorizontal/Vertical）、ui.res.stringResource、ui.semantics.Role、data.MediaItemEntity、domain.LrcLine、同包 AudioLyricsView、resolvePortraitAudioContentBudget 与 ui.theme（AppComponentTokens、AppIconSize、AppPlayerLayout、Spacing、appColors）、R.string.player_open_directory
[OUTPUT]: 导出 AudioPlayerLayout 可组合函数（音频页竖屏自适应内容区布局与横屏左封面布局，通过插槽接收中心控制组与底部控制栏，可选参数接收外挂歌词行、延迟读取的当前播放位置 lambda 与 onOpenDirectory 回调；私有 PortraitAudioLayout 外层 Column 水平居中，固定控制区在加权内容区之外，中心控制组包在 fillMaxWidth Box 内以 contentAlignment Center 居中并保留 contentHorizontal 加 TV 过扫描水平安全边距，按剩余高度预算收缩封面与限制歌词行数；大字体时按组合字体倍率收缩封面与扩大横屏歌词预留高度，横屏歌词预留与元数据/最小封面留白全部引用 Spacing 语义 token（s72/s64））
[POS]: ui/player 的音频页布局（顶部使用 appTopSafeInsets，TV 叠加过扫描安全边距；封面使用 extraLarge 圆角无描边占位，标题竖屏 headlineSmall 横屏 titleLarge，目录行取 textSecondary 颜色）。PlayerScreen 在非视频媒体时调用它；竖屏在加权 BoxWithConstraints 内容区按 resolvePortraitAudioContentBudget 约束封面尺寸与歌词行数，中心控制组与底部控制栏固定在加权区之外，中心控制组经 fillMaxWidth Box(contentAlignment = Center) 与 AppPlayerLayout.contentHorizontal + tvOverscanHorizontal 水平内边距水平居中且保留窄屏 24dp 安全边距，保证小屏大字号下控制栏始终可达；横屏左侧展示封面与标题信息、右侧居中控制组、底部进度栏横跨全宽，并按可用高度与字体倍率收缩封面，避免大字体下歌词与控件被挤压；目录行在提供 onOpenDirectory 时是可点击的 48dp 宽高按钮（role=Button，onClickLabel 为打开所在文件夹），外部媒体传 null；仅有歌词行时在竖屏标题下方、横屏左侧封面信息下方渲染 AudioLyricsView；播放位置经 lambda 透传给歌词视图，不在本布局组合期读取进度状态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import com.liyifan.oneframe.ui.components.appTopSafeInsets
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.LrcLine
import com.liyifan.oneframe.ui.components.MediaThumbnail
import com.liyifan.oneframe.ui.components.rememberTelevisionOverscanHorizontal
import com.liyifan.oneframe.ui.components.rememberTelevisionOverscanVertical
import com.liyifan.oneframe.ui.theme.AppPlayerLayout
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.rememberAppFocusIndicationForShape
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppIconSize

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
    onOpenDirectory: (() -> Unit)? = null,
) {
    val tvOverscanHorizontal = rememberTelevisionOverscanHorizontal()
    val tvOverscanVertical = rememberTelevisionOverscanVertical()
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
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
                val lyricsReserve = if (lyricsLines.isNotEmpty()) {
                    Spacing.s72 * fontScale
                } else {
                    Spacing.none
                }
                val safeArtworkSize = minOf(
                    artworkSizeDp,
                    (maxHeight - Spacing.s64 - lyricsReserve).value.toInt()
                        .coerceAtLeast(Spacing.s72.value.toInt()),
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
                            onOpenDirectory = onOpenDirectory,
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
        PortraitAudioLayout(
            item = item,
            artworkSizeDp = artworkSizeDp,
            fontScale = fontScale,
            controlsShown = controlsShown,
            centerControls = centerControls,
            bottomControls = bottomControls,
            lyricsLines = lyricsLines,
            lyricsPositionProvider = lyricsPositionProvider,
            onOpenDirectory = onOpenDirectory,
            tvOverscanHorizontal = tvOverscanHorizontal,
            tvOverscanVertical = tvOverscanVertical,
        )
    }
}

@Composable
private fun PortraitAudioLayout(
    item: MediaItemEntity,
    artworkSizeDp: Int,
    fontScale: Float,
    controlsShown: Boolean,
    centerControls: @Composable () -> Unit,
    bottomControls: @Composable () -> Unit,
    lyricsLines: List<LrcLine>,
    lyricsPositionProvider: () -> Long,
    onOpenDirectory: (() -> Unit)?,
    tvOverscanHorizontal: Dp,
    tvOverscanVertical: Dp,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(appTopSafeInsets())
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(AppPlayerLayout.topClearance + tvOverscanVertical))
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds(),
        ) {
            val contentBudget = resolvePortraitAudioContentBudget(
                artworkSizeDp = artworkSizeDp,
                fontScale = fontScale,
                availableHeightDp = maxHeight.value,
                hasLyrics = lyricsLines.isNotEmpty(),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = AppPlayerLayout.contentHorizontal + tvOverscanHorizontal),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                AudioArtwork(
                    item = item,
                    artworkSizeDp = contentBudget.artworkSizeDp,
                    isLandscape = false,
                    onOpenDirectory = onOpenDirectory,
                )
                if (lyricsLines.isNotEmpty()) {
                    Spacer(Modifier.height(Spacing.s16))
                    AudioLyricsView(
                        lines = lyricsLines,
                        positionMs = lyricsPositionProvider,
                        maxLines = contentBudget.lyricsMaxLines,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        if (controlsShown) {
            Spacer(Modifier.height(Spacing.s16))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppPlayerLayout.contentHorizontal + tvOverscanHorizontal),
                contentAlignment = Alignment.Center,
            ) {
                centerControls()
            }
            Spacer(Modifier.height(Spacing.s12))
            bottomControls()
        }
    }
}

@Composable
private fun AudioArtwork(
    item: MediaItemEntity,
    artworkSizeDp: Int,
    isLandscape: Boolean,
    onOpenDirectory: (() -> Unit)? = null,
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
            shape = MaterialTheme.shapes.extraLarge,
            iconSize = if (isLandscape) AppIconSize.s40 else AppIconSize.s48,
            showBorder = false,
        )
        Spacer(Modifier.height(if (isLandscape) Spacing.s12 else Spacing.s20))
        Text(
            text = item.title,
            style = if (isLandscape) {
                MaterialTheme.typography.titleLarge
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
            val directoryShape = MaterialTheme.shapes.extraSmall
            val directoryInteractionSource = remember { MutableInteractionSource() }
            val directoryFocusIndication = rememberAppFocusIndicationForShape(directoryShape)
            val directoryModifier = if (onOpenDirectory != null) {
                Modifier
                    .clip(directoryShape)
                    .clickable(
                        interactionSource = directoryInteractionSource,
                        indication = directoryFocusIndication,
                        role = Role.Button,
                        onClickLabel = stringResource(R.string.player_open_directory),
                        onClick = onOpenDirectory,
                    )
                    .heightIn(min = AppComponentTokens.TouchTarget)
                    .widthIn(min = AppComponentTokens.TouchTarget)
                    .padding(horizontal = Spacing.s8)
            } else {
                Modifier
            }
            Box(
                modifier = directoryModifier,
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = directory,
                    style = MaterialTheme.typography.bodySmall,
                    color = appColors.textSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
