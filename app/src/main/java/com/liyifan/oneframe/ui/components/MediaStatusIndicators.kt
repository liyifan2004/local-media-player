/*
[INPUT]: 依赖 Compose foundation 布局/background/clickable、Material3（Surface、Icon、Text、MaterialTheme）、语义 Role、runtime Composable、ui.res.stringResource、R.string 的 media_* 资源；依赖 domain（MediaWatchStatus、MediaWatchStatusPolicy、TagSummary）、ui.theme（AppColors、AppIconSize、Spacing、appColors）
[OUTPUT]: 导出 WatchStatusBadge、MediaTagChips 与 watchStatusText 可组合/纯函数
[POS]: ui/components 的媒体状态标注原子。目录、搜索、收藏与首页卡片统一用它显示「未看/观看中 N%/已看完」徽标与最多 2 个自定义标签，点击标签区打开直接打标签弹层。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.MediaWatchStatus
import com.liyifan.oneframe.domain.MediaWatchStatusPolicy
import com.liyifan.oneframe.domain.TagSummary
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.controlBorder
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors

@Composable
fun watchStatusLabel(positionMs: Long, durationMs: Long): String {
    return when (MediaWatchStatusPolicy.status(positionMs, durationMs)) {
        MediaWatchStatus.WATCHED -> stringResource(R.string.media_status_watched)
        MediaWatchStatus.UNWATCHED -> stringResource(R.string.media_status_unwatched)
        MediaWatchStatus.IN_PROGRESS -> {
            val percent = MediaWatchStatusPolicy.progressPercent(positionMs, durationMs) ?: 0
            stringResource(R.string.media_status_in_progress_format, percent)
        }
    }
}

@Composable
fun WatchStatusBadge(
    positionMs: Long,
    durationMs: Long,
    modifier: Modifier = Modifier,
) {
    val status = MediaWatchStatusPolicy.status(positionMs, durationMs)
    val label = watchStatusLabel(positionMs, durationMs)
    val container = when (status) {
        MediaWatchStatus.WATCHED -> appColors.accent
        MediaWatchStatus.IN_PROGRESS -> appColors.surfaceElevated
        MediaWatchStatus.UNWATCHED -> appColors.surfaceElevated
    }
    val content = when (status) {
        MediaWatchStatus.WATCHED -> appColors.onAccent
        MediaWatchStatus.IN_PROGRESS -> appColors.textPrimary
        MediaWatchStatus.UNWATCHED -> appColors.textSecondary
    }
    Surface(
        shape = MaterialTheme.shapes.extraSmall,
        color = container,
        contentColor = content,
        border = if (status == MediaWatchStatus.WATCHED) null else BorderStroke(1.dp, appColors.controlBorder),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.s4, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when (status) {
                MediaWatchStatus.WATCHED -> Icon(
                    imageVector = AppIcons.Check,
                    contentDescription = null,
                    modifier = Modifier.size(AppIconSize.s12),
                )
                MediaWatchStatus.IN_PROGRESS -> Icon(
                    imageVector = AppIcons.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(AppIconSize.s12),
                )
                MediaWatchStatus.UNWATCHED -> Spacer(
                    modifier = Modifier
                        .size(6.dp)
                        .padding(0.dp),
                )
            }
            if (status != MediaWatchStatus.UNWATCHED) {
                Spacer(Modifier.width(2.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun MediaTagChips(
    tags: List<TagSummary>,
    onEditTags: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val visibleTags = tags.take(MAX_VISIBLE_TAGS)
    val moreCount = (tags.size - visibleTags.size).coerceAtLeast(0)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        visibleTags.forEach { tag ->
            Surface(
                shape = MaterialTheme.shapes.extraSmall,
                color = appColors.accentContainer,
                contentColor = appColors.onAccentContainer,
                modifier = if (onEditTags != null) {
                    Modifier.clickable(role = Role.Button, onClick = onEditTags)
                } else {
                    Modifier
                },
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 96.dp)
                        .padding(horizontal = Spacing.s4, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = AppIcons.Sell,
                        contentDescription = null,
                        modifier = Modifier.size(AppIconSize.s12),
                    )
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = tag.name,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (moreCount > 0) {
            Text(
                text = stringResource(R.string.media_tags_more_format, moreCount),
                style = MaterialTheme.typography.labelSmall,
                color = appColors.textTertiary,
            )
        }
        if (onEditTags != null && tags.isEmpty()) {
            Surface(
                shape = MaterialTheme.shapes.extraSmall,
                color = appColors.surfaceElevated,
                contentColor = appColors.textSecondary,
                border = BorderStroke(1.dp, appColors.controlBorder),
                modifier = Modifier.clickable(role = Role.Button, onClick = onEditTags),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = Spacing.s4, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = AppIcons.Sell,
                        contentDescription = null,
                        modifier = Modifier.size(AppIconSize.s12),
                    )
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = stringResource(R.string.media_tags_add),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                    )
                }
            }
        } else if (onEditTags != null) {
            Surface(
                shape = CircleShape,
                color = appColors.surfaceElevated,
                contentColor = appColors.textSecondary,
                border = BorderStroke(1.dp, appColors.controlBorder),
                modifier = Modifier.clickable(role = Role.Button, onClick = onEditTags),
            ) {
                Text(
                    text = "+",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = Spacing.s4, vertical = 2.dp),
                )
            }
        }
    }
}

private const val MAX_VISIBLE_TAGS = 2
