/*
[INPUT]: 依赖 Compose foundation 布局（FlowRow）/background/clickable、Material3（Surface、Icon、Text、MaterialTheme、minimumInteractiveComponentSize）、语义（Role、contentDescription、semantics）、runtime Composable、ui.res.stringResource、R.string 的 media_* 与 components_* 资源；依赖 domain（MediaWatchStatus、MediaWatchStatusPolicy、TagSummary）、ui.theme（tabular、AppComponentTokens、AppIconSize、Spacing、appColors）
[OUTPUT]: 导出 WatchStatusBadge（文本单行省略号兜底）、MediaTagChips（FlowRow 窄列自动换行）、watchStatusLabel 可组合函数与 internal resolveWatchStatusBadgeStatus 纯规则（均接受可选 lastPlayedAt 委托 MediaWatchStatusPolicy）
[POS]: ui/components 的媒体状态标注原子。目录、搜索、收藏与首页卡片统一用它按 MediaWatchStatusPolicy 与可选 lastPlayedAt 显示「观看中 N%/已看完」等宽数字徽标与最多 2 个自定义标签：未看为默认态由 resolveWatchStatusBadgeStatus 返回 null 不渲染徽标以降低视觉噪音（调用方不依赖徽标表达未看，目录进度排序文案另有 folder_list_meta_unwatched）；已完看使用 accentContainer 容器 + onAccentContainer 文字与 Check 图标，不再用实底 accent 稀释主操作强调色；观看中为 surfaceElevated + textPrimary + PlayArrow 图标；徽标与可点击标签均带 controlBorder 描边保证边界可读；点击标签区打开直接打标签弹层；标签行经 FlowRow 在窄列换行不裁切，徽标文案单行 Ellipsis；可点击标签的 onClickLabel 说明「编辑标签：{标签名}」，已有标签时添加入口使用 AppIcons.Add 图标且可访问名称为「添加标签」，外层热区 ≥48dp 且相邻可点控件间距 8dp。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.MediaWatchStatus
import com.liyifan.oneframe.domain.MediaWatchStatusPolicy
import com.liyifan.oneframe.domain.TagSummary
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.controlBorder
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.tabular

@Composable
fun watchStatusLabel(
    positionMs: Long,
    durationMs: Long,
    lastPlayedAt: Long? = null,
): String {
    return when (MediaWatchStatusPolicy.status(positionMs, durationMs, lastPlayedAt)) {
        MediaWatchStatus.WATCHED -> stringResource(R.string.media_status_watched)
        MediaWatchStatus.UNWATCHED -> stringResource(R.string.media_status_unwatched)
        MediaWatchStatus.IN_PROGRESS -> {
            val percent = MediaWatchStatusPolicy.progressPercent(positionMs, durationMs) ?: 0
            stringResource(R.string.media_status_in_progress_format, percent)
        }
    }
}

/**
 * 徽标展示状态：未看是媒体库默认态返回 null（不渲染徽标），其余返回对应状态供徽标渲染；
 * 抽出为纯函数便于 JVM 单测锁定隐藏逻辑。
 */
internal fun resolveWatchStatusBadgeStatus(
    positionMs: Long,
    durationMs: Long,
    lastPlayedAt: Long? = null,
): MediaWatchStatus? = MediaWatchStatusPolicy
    .status(positionMs, durationMs, lastPlayedAt)
    .takeUnless { it == MediaWatchStatus.UNWATCHED }

@Composable
fun WatchStatusBadge(
    positionMs: Long,
    durationMs: Long,
    modifier: Modifier = Modifier,
    lastPlayedAt: Long? = null,
) {
    val status = resolveWatchStatusBadgeStatus(positionMs, durationMs, lastPlayedAt) ?: return
    val label = watchStatusLabel(positionMs, durationMs, lastPlayedAt)
    val container = when (status) {
        MediaWatchStatus.WATCHED -> appColors.accentContainer
        MediaWatchStatus.IN_PROGRESS -> appColors.surfaceElevated
        MediaWatchStatus.UNWATCHED -> return
    }
    val content = when (status) {
        MediaWatchStatus.WATCHED -> appColors.onAccentContainer
        MediaWatchStatus.IN_PROGRESS -> appColors.textPrimary
        MediaWatchStatus.UNWATCHED -> return
    }
    Surface(
        shape = MaterialTheme.shapes.extraSmall,
        color = container,
        contentColor = content,
        border = BorderStroke(AppComponentTokens.CardBorderWidth, appColors.controlBorder),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.s4, vertical = AppComponentTokens.BadgePaddingVertical),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = when (status) {
                    MediaWatchStatus.WATCHED -> AppIcons.Check
                    MediaWatchStatus.IN_PROGRESS,
                    MediaWatchStatus.UNWATCHED -> AppIcons.PlayArrow
                },
                contentDescription = null,
                modifier = Modifier.size(AppIconSize.s12),
            )
            Spacer(Modifier.width(AppComponentTokens.BadgeContentGap))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.tabular(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MediaTagChips(
    tags: List<TagSummary>,
    onEditTags: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val visibleTags = tags.take(MAX_VISIBLE_TAGS)
    val moreCount = (tags.size - visibleTags.size).coerceAtLeast(0)
    val addTagLabel = stringResource(R.string.components_tags_add)
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(
            if (onEditTags != null) Spacing.s8 else Spacing.s4,
        ),
        verticalArrangement = Arrangement.spacedBy(Spacing.s4),
    ) {
        visibleTags.forEach { tag ->
            val editTagsLabel = stringResource(R.string.components_edit_tags_named, tag.name)
            TagChipHitTarget(onClick = onEditTags, onClickLabel = editTagsLabel) {
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = appColors.accentContainer,
                    contentColor = appColors.onAccentContainer,
                ) {
                    Row(
                        modifier = Modifier
                            .widthIn(max = AppComponentTokens.BadgeMaxWidth)
                            .padding(horizontal = Spacing.s4, vertical = AppComponentTokens.BadgePaddingVertical),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = AppIcons.Sell,
                            contentDescription = null,
                            modifier = Modifier.size(AppIconSize.s12),
                        )
                        Spacer(Modifier.width(AppComponentTokens.BadgeContentGap))
                        Text(
                            text = tag.name,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        if (moreCount > 0) {
            Text(
                text = stringResource(R.string.media_tags_more_format, moreCount),
                style = MaterialTheme.typography.labelSmall,
                color = appColors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (onEditTags != null && tags.isEmpty()) {
            TagChipHitTarget(onClick = onEditTags, descriptionText = addTagLabel) {
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = appColors.surfaceElevated,
                    contentColor = appColors.textSecondary,
                    border = BorderStroke(AppComponentTokens.CardBorderWidth, appColors.controlBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = Spacing.s4, vertical = AppComponentTokens.BadgePaddingVertical),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = AppIcons.Sell,
                            contentDescription = null,
                            modifier = Modifier.size(AppIconSize.s12),
                        )
                        Spacer(Modifier.width(AppComponentTokens.BadgeContentGap))
                        Text(
                            text = stringResource(R.string.media_tags_add),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        } else if (onEditTags != null) {
            TagChipHitTarget(onClick = onEditTags, descriptionText = addTagLabel) {
                Surface(
                    shape = CircleShape,
                    color = appColors.surfaceElevated,
                    contentColor = appColors.textSecondary,
                    border = BorderStroke(AppComponentTokens.CardBorderWidth, appColors.controlBorder),
                ) {
                    Box(
                        modifier = Modifier.padding(
                            horizontal = Spacing.s4,
                            vertical = AppComponentTokens.BadgePaddingVertical,
                        ),
                    ) {
                        Icon(
                            imageVector = AppIcons.Add,
                            contentDescription = null,
                            modifier = Modifier.size(AppIconSize.s12),
                        )
                    }
                }
            }
        }
    }
}

/**
 * 小胶囊标签的可点击热区槽：视觉内容保持原尺寸居中，外层保证至少 48dp 触控热区。
 * 不可点击时直接渲染视觉内容，不改变非交互标签的布局密度。
 */
@Composable
private fun TagChipHitTarget(
    onClick: (() -> Unit)?,
    onClickLabel: String? = null,
    descriptionText: String? = null,
    content: @Composable () -> Unit,
) {
    if (onClick == null) {
        content()
        return
    }
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .then(
                if (descriptionText != null) {
                    Modifier.semantics { this.contentDescription = descriptionText }
                } else {
                    Modifier
                },
            )
            .clickable(role = Role.Button, onClickLabel = onClickLabel, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

private const val MAX_VISIBLE_TAGS = 2
