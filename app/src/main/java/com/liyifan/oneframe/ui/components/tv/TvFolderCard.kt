/*
[INPUT]: 依赖 Compose foundation（background、layout.Box/BoxScope/Column/Spacer/aspectRatio/fillMaxWidth/height/heightIn/padding/size、shape clip）、Material3（Icon、Text、MaterialTheme 别名 M3MaterialTheme）、runtime Composable、ui（Alignment、Modifier、draw.clip、text.style.TextOverflow、unit.Dp）、icons AppIcons、ui.theme（AppComponentTokens、AppIconSize、AppSpacing、Spacing、appColors、tabular）与同包 TvCard
[OUTPUT]: 导出内部组合函数 TvFolderCard（首页文件夹卡：封面槽 + 标题 + 路径 + 页脚槽）与 TvSubfolderGridCard（目录子文件夹网格卡：图标瓦片 + 标题 + 计数元信息 + enabled 禁用态）
[POS]: ui/components/tv 的 TV 文件夹卡片组件，经 TvCard 映射 tv-material Card。首页文件夹卡沿用 16:9（单文件夹宽屏 2.8:1）封面、titleMedium 两行最小高度、路径 bodySmall 与页脚槽；子文件夹网格卡沿用 surface 底色 shapes.medium、surfaceElevated 图标瓦片、titleMedium 两行最小高度与大字号码两行预留，禁用时仅切换 textTertiary 文本色并把焦点排除；两者经 TvCard 获得 Role.Button、打开文件夹标签、48dp 最小触控与 TV 焦点缩放/3dp accent 焦点描边。不持有业务状态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.tabular
import androidx.compose.material3.MaterialTheme as M3MaterialTheme

@Composable
internal fun TvFolderCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cardModifier: Modifier = Modifier,
    onClickLabel: String? = null,
    titleMinHeight: Dp = Spacing.none,
    coverAspectRatio: Float = 16f / 9f,
    cover: @Composable BoxScope.() -> Unit,
    footer: @Composable () -> Unit,
) {
    TvCard(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        cardModifier = cardModifier,
        onClickLabel = onClickLabel,
        shape = M3MaterialTheme.shapes.medium,
        containerColor = appColors.surface,
        contentColor = appColors.textPrimary,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(coverAspectRatio),
        ) {
            cover()
        }
        Column(modifier = Modifier.padding(Spacing.s12)) {
            Text(
                text = title,
                style = M3MaterialTheme.typography.titleMedium,
                color = appColors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.heightIn(min = titleMinHeight),
            )
            Spacer(Modifier.height(Spacing.s4))
            Text(
                text = subtitle,
                style = M3MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(Spacing.s8))
            footer()
        }
    }
}

@Composable
internal fun TvSubfolderGridCard(
    title: String,
    meta: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClickLabel: String? = null,
    titleMinHeight: Dp = Spacing.none,
    metaMaxLines: Int = 1,
    metaMinHeight: Dp = Spacing.none,
) {
    TvCard(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        onClickLabel = onClickLabel,
        shape = M3MaterialTheme.shapes.medium,
        containerColor = appColors.surface,
        contentColor = appColors.textPrimary,
    ) {
        Column(modifier = Modifier.padding(Spacing.s12)) {
            Box(
                modifier = Modifier
                    .size(AppIconSize.s40)
                    .clip(M3MaterialTheme.shapes.small)
                    .background(appColors.surfaceElevated),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = AppIcons.FolderOpen,
                    contentDescription = null,
                    tint = if (enabled) appColors.textSecondary else appColors.textTertiary,
                    modifier = Modifier.size(AppIconSize.s22),
                )
            }
            Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
            Text(
                text = title,
                style = M3MaterialTheme.typography.titleMedium,
                color = if (enabled) appColors.textPrimary else appColors.textTertiary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.heightIn(min = titleMinHeight),
            )
            Spacer(Modifier.height(Spacing.s4))
            Text(
                text = meta,
                style = M3MaterialTheme.typography.bodySmall.tabular(),
                color = appColors.textTertiary,
                maxLines = metaMaxLines,
                overflow = TextOverflow.Ellipsis,
                modifier = if (metaMaxLines > 1) {
                    Modifier.heightIn(min = metaMinHeight)
                } else {
                    Modifier
                },
            )
        }
    }
}
