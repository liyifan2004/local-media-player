/*
[INPUT]: 依赖 Compose foundation（clickable、combinedClickable、interaction.MutableInteractionSource、FlowRow、heightIn、background、border、布局）、Material3.MaterialTheme、runtime.remember、domain.MediaType、ui.components（DurationBadge、HighlightedText、MediaThumbnail、PlaybackProgressBar）、ui.theme（AppSpacing、Spacing、AppComponentTokens、AppList、AppIconSize、MediaOverlayTokens、appColors、rememberAppFocusIndicationForShape、tvFocusScale）与同包 InputDeviceFocus.interactivePointerIcon
[OUTPUT]: 导出 MediaListRow 共享平铺媒体行（可选前导槽、112×63 无描边缩略图、行内边距、时长角标、续播进度条、标题高亮与尾部装饰、副标题/元数据/进度/状态徽标/标签插槽、可长按与选中态、尾部操作插槽、可访问名称与 onClickLabel、共享形状焦点环、TV/键盘焦点缩放、桌面手型指针、48dp 最小行高、紧凑堆叠）
[POS]: ui/components 的六页共享平铺媒体行。搜索、收藏、历史、隐藏与目录页统一经由它渲染无描边缩略图、8dp 行内边距、48dp 最小行高、Role.Button 点击语义与 onClickLabel、经 rememberAppFocusIndicationForShape 按 small 圆角对齐的共享焦点环与标题两行省略；整行外层经 tvFocusScale 在 TV/键盘输入下按主体行实际焦点态放大 1.05×（触屏保持 1.0），选中底色、描边与焦点环同步缩放并以 interactivePointerIcon 显示桌面手型指针；progressFraction 大于 0 时在缩略图底部叠加 MediaOverlayTokens.ProgressTrack 进度条；stackActions 为 true 时尾部操作右对齐移至正文下方；onLongClick 启用长按（目录页长按开菜单或切换选择），selected 非空时声明选中语义并在选中态叠加 accentContainer 底与紧凑 accent 描边，leading 承载目录选择标记；调用方以插槽保留页面特有内容（星标、文件名提示、位置高亮、进度文案、菜单与恢复按钮），不持有业务状态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.ui.theme.AppList
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.MediaOverlayTokens
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.rememberAppFocusIndicationForShape
import com.liyifan.oneframe.ui.theme.tvFocusScale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MediaListRow(
    title: String,
    uri: String,
    mediaType: MediaType,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    durationMs: Long = 0L,
    progressFraction: Float = 0f,
    stackActions: Boolean = false,
    onClickLabel: String? = null,
    contentDescription: String? = null,
    highlightQuery: String = "",
    titleAdornment: (@Composable () -> Unit)? = null,
    subtitle: (@Composable () -> Unit)? = null,
    metadata: (@Composable () -> Unit)? = null,
    progressLabel: (@Composable () -> Unit)? = null,
    status: (@Composable () -> Unit)? = null,
    tags: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    mainRowModifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
    selected: Boolean? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val clampedProgress = progressFraction.coerceIn(0f, 1f)
    val rowShape = MaterialTheme.shapes.small
    val selectionModifier = if (selected != null) {
        Modifier
            .fillMaxWidth()
            // 选中底色与描边已按 rowShape 绘制，不再 clip 外层：否则 TV/键盘焦点缩放后的行与焦点环会被裁掉。
            .then(
                if (selected) {
                    Modifier
                        .background(appColors.accentContainer, rowShape)
                        .border(
                            AppComponentTokens.SelectionBorderWidthCompact,
                            appColors.accent,
                            rowShape,
                        )
                } else {
                    Modifier
                },
            )
    } else {
        Modifier.fillMaxWidth()
    }
    val mainRow: @Composable (Modifier) -> Unit = { rowModifier ->
        MediaListRowMain(
            title = title,
            uri = uri,
            mediaType = mediaType,
            durationMs = durationMs,
            progressFraction = clampedProgress,
            highlightQuery = highlightQuery,
            onClick = onClick,
            onClickLabel = onClickLabel,
            onLongClick = onLongClick,
            onLongClickLabel = onLongClickLabel,
            selected = selected,
            contentDescription = contentDescription,
            interactionSource = interactionSource,
            leading = leading,
            titleAdornment = titleAdornment,
            subtitle = subtitle,
            metadata = metadata,
            progressLabel = progressLabel,
            status = status,
            tags = tags,
            modifier = rowModifier.then(mainRowModifier),
        )
    }
    // 缩放层必须在选中底色与描边之前（外层），底色、描边、内容与焦点环才会进入同一缩放层。
    Box(modifier = modifier.tvFocusScale(interactionSource).then(selectionModifier)) {
        if (stackActions) {
            Column(modifier = Modifier.fillMaxWidth()) {
                mainRow(Modifier.fillMaxWidth())
                if (trailing != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        trailing()
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                mainRow(Modifier.weight(1f))
                trailing?.invoke()
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun MediaListRowMain(
    title: String,
    uri: String,
    mediaType: MediaType,
    durationMs: Long,
    progressFraction: Float,
    highlightQuery: String,
    onClick: (() -> Unit)?,
    onClickLabel: String?,
    onLongClick: (() -> Unit)?,
    onLongClickLabel: String?,
    selected: Boolean?,
    contentDescription: String?,
    leading: (@Composable () -> Unit)?,
    titleAdornment: (@Composable () -> Unit)?,
    subtitle: (@Composable () -> Unit)?,
    metadata: (@Composable () -> Unit)?,
    progressLabel: (@Composable () -> Unit)?,
    status: (@Composable () -> Unit)?,
    tags: (@Composable () -> Unit)?,
    interactionSource: MutableInteractionSource,
    modifier: Modifier = Modifier,
) {
    val shape = MaterialTheme.shapes.small
    val focusIndication = rememberAppFocusIndicationForShape(shape)
    val interactionModifier = when {
        onLongClick != null ->
            Modifier
                .clip(shape)
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = focusIndication,
                    onClickLabel = onClickLabel,
                    onLongClickLabel = onLongClickLabel,
                    role = Role.Button,
                    onClick = onClick ?: {},
                    onLongClick = onLongClick,
                )
        onClick != null ->
            Modifier
                .clip(shape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = focusIndication,
                    onClickLabel = onClickLabel,
                    role = Role.Button,
                    onClick = onClick,
                )
        else -> Modifier.clip(shape)
    }
    Row(
        modifier = modifier
            .interactivePointerIcon()
            .heightIn(min = AppComponentTokens.TouchTarget)
            .then(interactionModifier)
            .semantics(mergeDescendants = onClick != null) {
                if (contentDescription != null) {
                    this.contentDescription = contentDescription
                }
                if (selected != null) {
                    this.selected = selected
                }
            }
            .padding(
                horizontal = AppList.rowPaddingHorizontal,
                vertical = AppList.rowPaddingVertical,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading?.invoke()
        Box(
            modifier = Modifier
                .width(AppList.mediaThumbWidth)
                .height(AppList.mediaThumbHeight)
                .clip(shape),
        ) {
            MediaThumbnail(
                uri = uri,
                mediaType = mediaType,
                modifier = Modifier.matchParentSize(),
                shape = shape,
                iconSize = AppIconSize.s24,
                showBorder = false,
            )
            if (durationMs > 0L) {
                DurationBadge(
                    durationMs = durationMs,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(Spacing.s4),
                )
            }
            if (progressFraction > 0f) {
                PlaybackProgressBar(
                    progress = progressFraction,
                    trackColor = MediaOverlayTokens.ProgressTrack,
                    modifier = Modifier.align(Alignment.BottomStart),
                )
            }
        }
        Spacer(Modifier.width(AppSpacing.sectionHeaderGap))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HighlightedText(
                    text = title,
                    query = highlightQuery,
                    style = MaterialTheme.typography.titleMedium,
                    color = appColors.textPrimary,
                    highlightColor = appColors.accent,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                titleAdornment?.invoke()
            }
            if (subtitle != null) {
                Spacer(Modifier.height(Spacing.s4))
                subtitle()
            }
            if (metadata != null) {
                Spacer(Modifier.height(Spacing.s4))
                metadata()
            }
            if (progressLabel != null) {
                Spacer(Modifier.height(Spacing.s4))
                progressLabel()
            }
            if (status != null || tags != null) {
                Spacer(Modifier.height(Spacing.s4))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s4),
                ) {
                    status?.invoke()
                    tags?.invoke()
                }
            }
        }
    }
}
