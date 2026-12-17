/*
[INPUT]: 依赖 Compose foundation 的 horizontalScroll、clickable、rememberScrollState、LocalIndication、layout、shape、ui.res.stringResource 与 R.string.components_breadcrumb_open_format；依赖 material3 图标 ChevronRight、Text、MaterialTheme；依赖 runtime（CompositionLocalProvider）；依赖 LocalLayoutDirection 与 LayoutDirection 判断 RTL；依赖 domain.Breadcrumb；依赖 ui.theme（Spacing、AppIconSize、MotionDuration、MotionSpring、appColors、rememberAppFocusIndicationForShape）
[OUTPUT]: 导出 BreadcrumbBar 可组合函数（横向滚动路径，当前层级高亮，父级可点击跳转并自动滚到末尾并声明 Role.Button，父级每级最小 48dp 宽高触控热区，焦点环按 extraSmall 圆角逐项对齐，分隔箭头随布局方向镜像）
[POS]: ui/components 的路径导航统一组件。目录浏览页与导入页共用，可点父级统一 48dp 最小宽高触控热区、Role.Button 与 8dp 水平内边距，经 rememberAppFocusIndicationForShape 按 extraSmall 形状（6dp）绘制焦点环并与芯片裁切圆角一致；ChevronRight 在 RTL 下用 scaleX 水平镜像。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.MotionDuration
import com.liyifan.oneframe.ui.theme.MotionSpring
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.Breadcrumb
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.rememberAppFocusIndicationForShape
import kotlinx.coroutines.delay
import com.liyifan.oneframe.ui.theme.AppComponentTokens

@Composable
fun BreadcrumbBar(
    crumbs: List<Breadcrumb>,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (crumbs.isEmpty()) return
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val scrollState = rememberScrollState()
    val crumbFocusIndication = rememberAppFocusIndicationForShape(
        shape = MaterialTheme.shapes.extraSmall,
        drawPressOverlay = true,
    )
    val lastPath = crumbs.last().path
    LaunchedEffect(lastPath) {
        delay(MotionDuration.BreadcrumbScroll.toLong())
        scrollState.animateScrollTo(
            value = scrollState.maxValue,
            animationSpec = MotionSpring.Smooth,
        )
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
            .heightIn(min = AppComponentTokens.TouchTarget),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        crumbs.forEachIndexed { index, crumb ->
            val isCurrent = index == crumbs.lastIndex
            val openLabel = stringResource(R.string.components_breadcrumb_open_format, crumb.label)
            CompositionLocalProvider(LocalIndication provides crumbFocusIndication) {
                Box(
                    modifier = Modifier
                        .heightIn(min = AppComponentTokens.TouchTarget)
                        .clip(MaterialTheme.shapes.extraSmall)
                        .then(
                            if (isCurrent) {
                                Modifier
                            } else {
                                Modifier
                                    .widthIn(min = AppComponentTokens.TouchTarget)
                                    .clickable(
                                        role = Role.Button,
                                        onClickLabel = openLabel,
                                    ) {
                                        onNavigate(crumb.path)
                                    }
                            },
                        )
                        .padding(horizontal = Spacing.s8),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = crumb.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isCurrent) appColors.textPrimary else appColors.textSecondary,
                        maxLines = 1,
                    )
                }
            }
            if (!isCurrent) {
                Icon(
                    imageVector = AppIcons.ChevronRight,
                    contentDescription = null,
                    tint = appColors.textTertiary,
                    modifier = Modifier
                        .size(AppIconSize.s14)
                        .scale(scaleX = if (isRtl) -1f else 1f, scaleY = 1f),
                )
            }
            if (index < crumbs.lastIndex) {
                Spacer(Modifier.width(Spacing.s4))
            }
        }
    }
}
