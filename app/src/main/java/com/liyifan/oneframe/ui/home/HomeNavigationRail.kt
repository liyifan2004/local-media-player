/*
[INPUT]: 依赖 Compose foundation（background、selectable、selectableGroup、InteractionSource/MutableInteractionSource、布局、shape.CircleShape、clip、verticalScroll、rememberScrollState）、Material3（Icon、MaterialTheme、Text）、ui.graphics.vector.ImageVector、ui.graphics.Color、ui.text.style.TextOverflow、ui.text.style.TextAlign、ui.semantics.Role、ui.platform.LocalDensity、ui.res.stringResource、domain.FontScaleOption、R.string（home_nav_library、home_nav_search、home_nav_history、home_nav_favorites、home_nav_settings）、ui.components.interactivePointerIcon、ui.theme（appColors、AppComponentTokens、AppIcons、AppIconSize、Spacing、rememberAppFocusIndicationForShape、tvFocusScale）
[OUTPUT]: 导出 internal HomeNavigationRail、HomeNavigationBarItem、HomeNavigationRailItem 可组合函数与 internal 纯规则 shouldWrapNavigationLabel、navigationLabelMaxLines、navigationLabelSoftWrap（字体倍率 ≥ FontScaleOption.XLARGE.scale 即 1.3× 时标签允许两行，常规字号单行不换行）
[POS]: ui/home 的导航容器与自定义导航项唯一实现。HomeNavigationRail 在中等及以上宽度（≥600dp）于网格左侧展示，支持外部 modifier 控制上下与起始安全区并以 surface 底色、80dp 宽、selectableGroup 渲染五个目的地；HomeNavigationBarItem 与 HomeNavigationRailItem 是非 Material3 导航项，经共享 MutableInteractionSource 与 rememberAppFocusIndicationForShape(shapes.small, drawPressOverlay = true) 的 selectable(role = Role.Tab) 统一绘制焦点环、16% accent + 12% onAccent 按压覆盖层与选中语义，不叠加 Material3 ripple；两项保留 64dp/56dp 最小高度、48dp 触达、accent 胶囊指示器（onAccent 图标、textPrimary 选中文字）与 textSecondary 未选项、AppIconSize.s22 图标及 home_nav_* 短标签（labelSmall，居中对齐、fillMaxWidth 加 4dp 水平内边距避免长标签贴边，常规单行不换行、≥1.3× 字体倍率允许两行省略）；两项外层经 tvFocusScale 在 TV/键盘输入下按实际焦点态放大 1.05×（触屏保持 1.0）并经 interactivePointerIcon 显示桌面手型指针；标签换行阈值纯规则由两个导航项共用；手机宽度不显示侧栏，点击回调由 HomeScreen 透传。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.FontScaleOption
import com.liyifan.oneframe.ui.components.interactivePointerIcon
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppSize
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.rememberAppFocusIndicationForShape
import com.liyifan.oneframe.ui.theme.tvFocusScale

/** 字体倍率 ≥ FontScaleOption.XLARGE.scale（1.3×）时导航标签允许两行，避免 200% 字号裁切。 */
internal fun shouldWrapNavigationLabel(fontScale: Float): Boolean = fontScale >= FontScaleOption.XLARGE.scale

/** 导航标签最大行数：常规字号单行，大字号两行。 */
internal fun navigationLabelMaxLines(fontScale: Float): Int = if (shouldWrapNavigationLabel(fontScale)) 2 else 1

/** 导航标签是否允许软换行：仅大字号允许。 */
internal fun navigationLabelSoftWrap(fontScale: Float): Boolean = shouldWrapNavigationLabel(fontScale)

@Composable
internal fun HomeNavigationRail(
    onSearchClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onFavoritesClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .width(AppSize.NavigationRailWidth)
            .fillMaxHeight()
            .background(appColors.surface)
            .verticalScroll(rememberScrollState())
            .selectableGroup(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HomeNavigationRailItem(
            selected = true,
            onClick = {},
            icon = AppIcons.FolderOpen,
            label = stringResource(R.string.home_nav_library),
        )
        HomeNavigationRailItem(
            selected = false,
            onClick = onSearchClick,
            icon = AppIcons.Search,
            label = stringResource(R.string.home_nav_search),
        )
        HomeNavigationRailItem(
            selected = false,
            onClick = onHistoryClick,
            icon = AppIcons.History,
            label = stringResource(R.string.home_nav_history),
        )
        HomeNavigationRailItem(
            selected = false,
            onClick = onFavoritesClick,
            icon = AppIcons.Star,
            label = stringResource(R.string.home_nav_favorites),
        )
        HomeNavigationRailItem(
            selected = false,
            onClick = onSettingsClick,
            icon = AppIcons.Settings,
            label = stringResource(R.string.home_nav_settings),
        )
    }
}

@Composable
internal fun HomeNavigationBarItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focusIndication = rememberAppFocusIndicationForShape(
        shape = MaterialTheme.shapes.small,
        drawPressOverlay = true,
    )
    val focusScale = Modifier.tvFocusScale(interactionSource)
    Column(
        modifier = modifier
            .heightIn(min = AppSize.NavigationBarMinHeight)
            .widthIn(min = AppComponentTokens.TouchTarget)
            .then(focusScale)
            .interactivePointerIcon()
            .clip(MaterialTheme.shapes.small)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = focusIndication,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(vertical = Spacing.s4),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        NavigationItemContent(
            selected = selected,
            icon = icon,
            label = label,
            indicatorWidth = AppSize.NavigationBarIndicatorWidth,
            indicatorHeight = AppSize.NavigationIndicatorHeight,
        )
    }
}

@Composable
internal fun HomeNavigationRailItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focusIndication = rememberAppFocusIndicationForShape(
        shape = MaterialTheme.shapes.small,
        drawPressOverlay = true,
    )
    val focusScale = Modifier.tvFocusScale(interactionSource)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = AppSize.NavigationRailItemMinHeight)
            .then(focusScale)
            .interactivePointerIcon()
            .clip(MaterialTheme.shapes.small)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = focusIndication,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(horizontal = Spacing.s8),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        NavigationItemContent(
            selected = selected,
            icon = icon,
            label = label,
            indicatorWidth = AppSize.NavigationRailIndicatorWidth,
            indicatorHeight = AppSize.NavigationIndicatorHeight,
        )
    }
}

@Composable
private fun NavigationItemContent(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    indicatorWidth: Dp,
    indicatorHeight: Dp,
) {
    Box(
        modifier = Modifier
            .size(width = indicatorWidth, height = indicatorHeight)
            .clip(CircleShape)
            .then(if (selected) Modifier.background(appColors.accent) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) appColors.onAccent else appColors.textSecondary,
            modifier = Modifier.size(AppIconSize.s22),
        )
    }
    Spacer(Modifier.height(Spacing.s4))
    NavigationLabel(text = label, selected = selected)
}

@Composable
private fun NavigationLabel(text: String, selected: Boolean) {
    val fontScale = LocalDensity.current.fontScale
    Text(
        text = text,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.s4),
        style = MaterialTheme.typography.labelSmall,
        color = if (selected) appColors.textPrimary else appColors.textSecondary,
        maxLines = navigationLabelMaxLines(fontScale),
        softWrap = navigationLabelSoftWrap(fontScale),
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
    )
}
