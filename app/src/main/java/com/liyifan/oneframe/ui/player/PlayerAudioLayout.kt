/*
[INPUT]: 依赖 Compose foundation（background、clickable、layout、rememberScrollState、verticalScroll）、material3（Icon、Text、MaterialTheme）、ui.platform.LocalDensity、ui.components（MediaThumbnail、LocalThumbnailStore、rememberTelevisionOverscanHorizontal/Vertical）、同包 rememberPlayerFoldPosture/PlayerFoldPosture、ui.res.stringResource、ui.semantics.Role、data.MediaItemEntity、domain.LrcLine、同包 AudioLyricsView、resolvePortraitAudioContentBudget 与 ui.theme（AppComponentTokens、AppIconSize、AppIcons、AppPlayerLayout、Spacing、appColors）、R.string.player_open_directory
[OUTPUT]: 导出 AudioPlayerLayout 可组合函数（音频页竖屏自适应内容区布局、横屏左封面布局与折叠屏 tabletop 上下分区布局，通过插槽接收中心控制组与底部控制栏，可选参数接收外挂歌词行、延迟读取的当前播放位置 lambda 与 onOpenDirectory 回调；私有 TabletopAudioLayout 在 HALF_OPENED 水平铰链（tabletop）时按 PlayerFoldPosture 顶部封面信息区与底部控制区上下分区并避开铰链带，顶部内容经 resolveTabletopAudioContentBudget 按两行标题、目录行与两段歌词实际高度收缩封面与歌词行数，仍不足时仅对歌词块按预算剩余视口高度启用垂直滚动（封面/标题保持固定，避免整区滚动覆盖手势层）；TabletopAudioContentBudget 与 resolveTabletopAudioContentBudget 纯规则；私有 PortraitAudioLayout 外层 Column 水平居中，固定控制区在加权内容区之外，中心控制组包在 fillMaxWidth Box 内以 contentAlignment Center 居中并保留 contentHorizontal 加 TV 过扫描水平安全边距，按宽度与最大 256dp 请求封面尺寸后交剩余高度预算收缩封面与限制歌词行数，内容列在加权区垂直居中使顶部与控制组上方留白均衡；横屏左侧封面按 resolveLandscapeAudioContentBudget 计入标题/目录与字体倍率的剩余高度预算收缩封面并限制歌词行数，右侧中心控制组容器同样保留 contentHorizontal 加 TV 过扫描水平内边距；AudioArtwork 无可用缩略图时显示柔和 surfaceElevated 底与 accentContainer 圆形 tonal 徽章大音符图标；导出 portraitArtworkRequestDp、portraitArtworkMedallionSizeDp 与 LandscapeAudioContentBudget/resolveLandscapeAudioContentBudget 纯规则）
[POS]: ui/player 的音频页布局（读取 WindowLayoutInfo 折叠姿态，tabletop 半折态将封面信息与控制区分置上下并避让铰链，上区按两行标题/目录行/两段歌词实际高度收缩封面与歌词行数并在仍不足时仅于歌词块内垂直滚动，其余姿态保持既有横竖屏布局；顶部使用 appTopSafeInsets，TV 叠加过扫描安全边距；封面使用 extraLarge 圆角无描边，标题竖屏 headlineSmall 横屏 titleLarge，目录行取 textSecondary 颜色，元数据间距紧凑）。PlayerScreen 在非视频媒体时调用它；竖屏在加权 BoxWithConstraints 内容区按宽度减边距与 256dp 上限确定封面请求尺寸，再经 resolvePortraitAudioContentBudget 约束封面尺寸与歌词行数，内容列在加权区内垂直居中使封面/信息区与顶部、控制组之间留白均衡；中心控制组与底部控制栏固定在加权区之外，中心控制组经 fillMaxWidth Box(contentAlignment = Center) 与 AppPlayerLayout.contentHorizontal + tvOverscanHorizontal 水平内边距水平居中且保留窄屏 24dp 安全边距，保证小屏大字号下控制栏始终可达；横屏左侧展示封面与标题信息、右侧居中控制组（左右两侧均保留 contentHorizontal + tvOverscanHorizontal 水平内边距）、底部进度栏横跨全宽，左侧封面高度预算经 resolveLandscapeAudioContentBudget 计入两行标题、目录行 48dp 触达与字体倍率并优先收缩封面与歌词行数（最多两行），避免大字体与歌词溢出挤压控件；封面缩略图可用时复用 MediaThumbnail 淡入真实封面，不可用或仍在读取时以柔和 tonal 徽章占位避免大空方框；目录行在提供 onOpenDirectory 时是可点击的 48dp 宽高按钮（role=Button，onClickLabel 为打开所在文件夹），外部媒体传 null；仅有歌词行时在竖屏标题下方、横屏左侧封面信息下方渲染 AudioLyricsView；播放位置经 lambda 透传给歌词视图，不在本布局组合期读取进度状态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import com.liyifan.oneframe.ui.components.appTopSafeInsets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.liyifan.oneframe.ui.components.LocalThumbnailStore
import com.liyifan.oneframe.ui.components.MediaThumbnail
import com.liyifan.oneframe.ui.components.rememberTelevisionOverscanHorizontal
import com.liyifan.oneframe.ui.components.rememberTelevisionOverscanVertical
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppPlayerLayout
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.rememberAppFocusIndicationForShape
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppIconSize

/** 竖屏音频封面请求上限：控制占位封面体量，同时受宽度减边距与高度预算约束。 */
internal const val PORTRAIT_AUDIO_MAX_ARTWORK_DP: Int = 256

private const val LANDSCAPE_AUDIO_TITLE_LINE_HEIGHT_DP: Float = 26f
private const val LANDSCAPE_AUDIO_TITLE_MAX_LINES: Int = 2
private const val LANDSCAPE_AUDIO_LYRICS_LINE_HEIGHT_DP: Float = 32f
private const val LANDSCAPE_AUDIO_MAX_LYRICS_LINES: Int = 2

internal data class LandscapeAudioContentBudget(
    val artworkSizeDp: Int,
    val lyricsMaxLines: Int,
)

/**
 * 横屏音频左侧内容预算：按加权内容区可用高度计入两行标题、目录行触达高度、间隔与字体倍率，
 * 收缩封面并优先将歌词从两行降为一行；高度非法时回退按字体倍率收缩后的封面与请求歌词行数。
 */
internal fun resolveLandscapeAudioContentBudget(
    artworkSizeDp: Int,
    fontScale: Float,
    availableHeightDp: Float,
    hasLyrics: Boolean,
    hasDirectory: Boolean,
): LandscapeAudioContentBudget {
    val safeFontScale = fontScale.takeIf { it.isFinite() && it > 0f }?.coerceAtLeast(1f) ?: 1f
    val minArtworkDp = AppPlayerLayout.landscapeArtworkMinSize.value.toInt()
    val baseArtwork = (artworkSizeDp.coerceAtLeast(1) / safeFontScale).toInt()
        .coerceAtLeast(minArtworkDp)
    val requestedLyricsLines = if (hasLyrics) LANDSCAPE_AUDIO_MAX_LYRICS_LINES else 0
    val availableHeight = availableHeightDp.takeIf { it.isFinite() && it > 0f }
        ?: return LandscapeAudioContentBudget(
            artworkSizeDp = baseArtwork,
            lyricsMaxLines = requestedLyricsLines,
        )
    val chromeReserve = Spacing.s12.value +
        LANDSCAPE_AUDIO_TITLE_LINE_HEIGHT_DP * safeFontScale * LANDSCAPE_AUDIO_TITLE_MAX_LINES +
        if (hasDirectory) Spacing.s4.value + AppComponentTokens.TouchTarget.value else 0f
    fun lyricsReserve(lines: Int): Float =
        if (lines <= 0) {
            0f
        } else {
            Spacing.s12.value + lines * LANDSCAPE_AUDIO_LYRICS_LINE_HEIGHT_DP * safeFontScale * 2f
        }
    fun artworkRoom(lines: Int): Float = availableHeight - chromeReserve - lyricsReserve(lines)
    var lyricsLines = requestedLyricsLines
    var room = artworkRoom(lyricsLines)
    if (hasLyrics && room < baseArtwork && lyricsLines > 1) {
        lyricsLines = 1
        room = artworkRoom(lyricsLines)
    }
    val artwork = if (room >= baseArtwork) {
        baseArtwork
    } else {
        room.toInt().coerceAtLeast(minArtworkDp)
    }
    return LandscapeAudioContentBudget(
        artworkSizeDp = artwork,
        lyricsMaxLines = lyricsLines,
    )
}

private const val TABLETOP_AUDIO_TITLE_LINE_HEIGHT_DP: Float = 28f
private const val TABLETOP_AUDIO_TITLE_MAX_LINES: Int = 2
private const val TABLETOP_AUDIO_DIRECTORY_LINE_HEIGHT_DP: Float = 17f
private const val TABLETOP_AUDIO_LYRICS_CURRENT_LINE_HEIGHT_DP: Float = 22f
private const val TABLETOP_AUDIO_LYRICS_UPCOMING_LINE_HEIGHT_DP: Float = 20f
private const val TABLETOP_AUDIO_MIN_ARTWORK_DP: Int = 72
private const val TABLETOP_AUDIO_MAX_LYRICS_LINES: Int = 2
private const val TABLETOP_AUDIO_METADATA_GAP_DP: Float = 16f
private const val TABLETOP_AUDIO_LYRICS_GAP_DP: Float = 12f
private const val TABLETOP_AUDIO_DIRECTORY_GAP_DP: Float = 4f
private const val TABLETOP_AUDIO_LYRIC_LINES_GAP_DP: Float = 4f

internal data class TabletopAudioContentBudget(
    val artworkSizeDp: Int,
    val lyricsMaxLines: Int,
    val needsScroll: Boolean,
    val lyricsViewportHeightDp: Float = 0f,
)

/**
 * 折叠屏 tabletop 上区音频内容预算：按两行标题、目录行触达高度与当前/下一段两段歌词在字体倍率下的
 * 实际高度计算固定占用，剩余高度依次尝试两行歌词、一行歌词并收缩封面至最小边长；仍不足时保持当前歌词
 * 并标记 needsScroll 并给出歌词块剩余视口高度 lyricsViewportHeightDp，仅歌词块垂直滚动兜底，
 * 封面与标题保持固定不拦截手势层，保证目录行与当前歌词不被裁切且播放手势可用。
 */
internal fun resolveTabletopAudioContentBudget(
    artworkSizeDp: Int,
    fontScale: Float,
    availableHeightDp: Float,
    hasLyrics: Boolean,
    hasDirectory: Boolean = true,
): TabletopAudioContentBudget {
    val safeFontScale = fontScale.takeIf { it.isFinite() && it > 0f }?.coerceAtLeast(1f) ?: 1f
    val baseArtwork = (artworkSizeDp.coerceAtLeast(1) / safeFontScale).toInt()
        .coerceAtLeast(TABLETOP_AUDIO_MIN_ARTWORK_DP)
    val requestedLyricsLines = if (hasLyrics) TABLETOP_AUDIO_MAX_LYRICS_LINES else 0
    val availableHeight = availableHeightDp.takeIf { it.isFinite() && it > 0f }
        ?: return TabletopAudioContentBudget(
            artworkSizeDp = baseArtwork,
            lyricsMaxLines = requestedLyricsLines,
            needsScroll = false,
        )
    val titleReserve = safeFontScale * TABLETOP_AUDIO_TITLE_LINE_HEIGHT_DP * TABLETOP_AUDIO_TITLE_MAX_LINES
    val directoryReserve = if (hasDirectory) {
        TABLETOP_AUDIO_DIRECTORY_GAP_DP + maxOf(
            AppComponentTokens.TouchTarget.value,
            safeFontScale * TABLETOP_AUDIO_DIRECTORY_LINE_HEIGHT_DP,
        )
    } else {
        0f
    }
    fun lyricsReserve(lines: Int): Float = if (lines <= 0 || !hasLyrics) {
        0f
    } else {
        TABLETOP_AUDIO_LYRICS_GAP_DP +
            TABLETOP_AUDIO_LYRIC_LINES_GAP_DP +
            lines * safeFontScale *
            (TABLETOP_AUDIO_LYRICS_CURRENT_LINE_HEIGHT_DP + TABLETOP_AUDIO_LYRICS_UPCOMING_LINE_HEIGHT_DP)
    }
    fun artworkRoom(lines: Int): Float =
        availableHeight - TABLETOP_AUDIO_METADATA_GAP_DP - titleReserve - directoryReserve - lyricsReserve(lines)
    var lyricsLines = requestedLyricsLines
    var room = artworkRoom(lyricsLines)
    if (hasLyrics && room < baseArtwork && lyricsLines > 1) {
        lyricsLines = 1
        room = artworkRoom(lyricsLines)
    }
    val fitsWithMinArtwork = room >= TABLETOP_AUDIO_MIN_ARTWORK_DP
    val artwork = when {
        room >= baseArtwork -> baseArtwork
        fitsWithMinArtwork -> room.toInt()
        else -> TABLETOP_AUDIO_MIN_ARTWORK_DP
    }
    // 预算不足时仅把剩余高度留给歌词块滚动，封面与标题保持固定以便手势层继续接收播放手势。
    val lyricsViewportHeightDp = if (!fitsWithMinArtwork && hasLyrics && lyricsLines > 0) {
        (availableHeight -
            TABLETOP_AUDIO_METADATA_GAP_DP -
            titleReserve -
            directoryReserve -
            TABLETOP_AUDIO_LYRICS_GAP_DP -
            artwork).coerceAtLeast(0f)
    } else {
        0f
    }
    return TabletopAudioContentBudget(
        artworkSizeDp = artwork,
        lyricsMaxLines = lyricsLines,
        needsScroll = !fitsWithMinArtwork,
        lyricsViewportHeightDp = lyricsViewportHeightDp,
    )
}

private const val PORTRAIT_AUDIO_PLACEHOLDER_LARGE_ICON_MIN_DP: Int = 120
private const val PORTRAIT_AUDIO_MEDALLION_MIN_DP: Int = 48
private const val PORTRAIT_AUDIO_MEDALLION_MAX_DP: Int = 144
private const val PORTRAIT_AUDIO_MEDALLION_RATIO: Float = 0.42f

/** 竖屏封面请求尺寸：基准与 256dp 上限取大，再受可用宽度减左右边距约束。 */
internal fun portraitArtworkRequestDp(
    availableWidthDp: Float,
    horizontalInsetDp: Float,
    baseArtworkSizeDp: Int,
): Int {
    val base = baseArtworkSizeDp.coerceAtLeast(1)
    val usableWidth = availableWidthDp - horizontalInsetDp * 2f
    if (!usableWidth.isFinite() || usableWidth <= 0f) return base
    val widthBound = usableWidth.toInt().coerceAtLeast(1)
    return minOf(widthBound, maxOf(base, minOf(PORTRAIT_AUDIO_MAX_ARTWORK_DP, widthBound)))
}

/** 无封面占位 tonal 圆形徽章边长：随封面等比放大并夹在 48–144dp。 */
internal fun portraitArtworkMedallionSizeDp(artworkSizeDp: Int): Int =
    (artworkSizeDp.coerceAtLeast(1) * PORTRAIT_AUDIO_MEDALLION_RATIO).toInt()
        .coerceIn(PORTRAIT_AUDIO_MEDALLION_MIN_DP, PORTRAIT_AUDIO_MEDALLION_MAX_DP)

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
    val hasDirectory = item.displayDirectory().isNotEmpty()
    val foldPosture = rememberPlayerFoldPosture()
    if (foldPosture.isTabletop) {
        TabletopAudioLayout(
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
            foldPosture = foldPosture,
        )
    } else if (isLandscape) {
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
                val contentBudget = resolveLandscapeAudioContentBudget(
                    artworkSizeDp = artworkSizeDp,
                    fontScale = fontScale,
                    availableHeightDp = maxHeight.value,
                    hasLyrics = lyricsLines.isNotEmpty(),
                    hasDirectory = hasDirectory,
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
                            artworkSizeDp = contentBudget.artworkSizeDp,
                            isLandscape = true,
                            onOpenDirectory = onOpenDirectory,
                        )
                        if (lyricsLines.isNotEmpty()) {
                            Spacer(Modifier.height(Spacing.s12))
                            AudioLyricsView(
                                lines = lyricsLines,
                                positionMs = lyricsPositionProvider,
                                maxLines = contentBudget.lyricsMaxLines,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(0.56f)
                            .fillMaxHeight()
                            .padding(horizontal = AppPlayerLayout.contentHorizontal + tvOverscanHorizontal),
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
private fun TabletopAudioLayout(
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
    foldPosture: PlayerFoldPosture,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(foldPosture.topPaneHeight)
                .windowInsetsPadding(appTopSafeInsets())
                .clipToBounds(),
            contentAlignment = Alignment.Center,
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = AppPlayerLayout.contentHorizontal + tvOverscanHorizontal,
                        end = AppPlayerLayout.contentHorizontal + tvOverscanHorizontal,
                        top = AppPlayerLayout.topClearance + tvOverscanVertical,
                    ),
            ) {
                val contentBudget = resolveTabletopAudioContentBudget(
                    artworkSizeDp = portraitArtworkRequestDp(
                        availableWidthDp = maxWidth.value,
                        horizontalInsetDp = 0f,
                        baseArtworkSizeDp = artworkSizeDp,
                    ),
                    fontScale = fontScale,
                    availableHeightDp = maxHeight.value,
                    hasLyrics = lyricsLines.isNotEmpty(),
                    hasDirectory = item.displayDirectory().isNotEmpty(),
                )
                val lyricsScrollState = rememberScrollState()
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    AudioArtwork(
                        item = item,
                        artworkSizeDp = contentBudget.artworkSizeDp,
                        isLandscape = false,
                        onOpenDirectory = onOpenDirectory,
                    )
                    if (lyricsLines.isNotEmpty() && contentBudget.lyricsMaxLines > 0) {
                        Spacer(Modifier.height(Spacing.s12))
                        val lyricsModifier = if (contentBudget.needsScroll) {
                            Modifier
                                .fillMaxWidth()
                                .heightIn(max = contentBudget.lyricsViewportHeightDp.dp)
                                .verticalScroll(lyricsScrollState)
                        } else {
                            Modifier.fillMaxWidth()
                        }
                        AudioLyricsView(
                            lines = lyricsLines,
                            positionMs = lyricsPositionProvider,
                            maxLines = contentBudget.lyricsMaxLines,
                            modifier = lyricsModifier,
                        )
                    }
                }
            }
        }
        if (foldPosture.hingeBottom > foldPosture.hingeTop) {
            Spacer(Modifier.height(foldPosture.hingeBottom - foldPosture.hingeTop))
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (controlsShown) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = AppPlayerLayout.contentHorizontal + tvOverscanHorizontal),
                    contentAlignment = Alignment.Center,
                ) {
                    centerControls()
                }
                bottomControls()
            }
        }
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
                artworkSizeDp = portraitArtworkRequestDp(
                    availableWidthDp = maxWidth.value,
                    horizontalInsetDp = (AppPlayerLayout.contentHorizontal + tvOverscanHorizontal).value,
                    baseArtworkSizeDp = artworkSizeDp,
                ),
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
                    Spacer(Modifier.height(Spacing.s12))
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
    val thumbnailStore = LocalThumbnailStore.current
    var hasThumbnail by remember(item.uri, item.mediaType) {
        mutableStateOf(thumbnailStore.peek(item.uri) != null)
    }
    LaunchedEffect(item.uri, item.mediaType) {
        if (!hasThumbnail && thumbnailStore.load(item.uri, item.mediaType) != null) {
            hasThumbnail = true
        }
    }
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (hasThumbnail) {
            MediaThumbnail(
                uri = item.uri,
                mediaType = item.mediaType,
                modifier = Modifier.size(artworkSizeDp.dp),
                shape = MaterialTheme.shapes.extraLarge,
                iconSize = if (isLandscape) AppIconSize.s40 else AppIconSize.s48,
                showBorder = false,
            )
        } else {
            AudioArtworkPlaceholder(artworkSizeDp = artworkSizeDp)
        }
        Spacer(Modifier.height(if (isLandscape) Spacing.s12 else Spacing.s16))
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

@Composable
private fun AudioArtworkPlaceholder(artworkSizeDp: Int) {
    val shape = MaterialTheme.shapes.extraLarge
    val medallionSizeDp = portraitArtworkMedallionSizeDp(artworkSizeDp)
    Box(
        modifier = Modifier
            .size(artworkSizeDp.dp)
            .clip(shape)
            .background(appColors.surfaceElevated),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(medallionSizeDp.dp)
                .clip(CircleShape)
                .background(appColors.accentContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = AppIcons.MusicNote,
                contentDescription = null,
                tint = appColors.onAccentContainer,
                modifier = Modifier.size(
                    if (artworkSizeDp >= PORTRAIT_AUDIO_PLACEHOLDER_LARGE_ICON_MIN_DP) {
                        AppIconSize.s48
                    } else {
                        AppIconSize.s24
                    },
                ),
            )
        }
    }
}
