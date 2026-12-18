/*
[INPUT]: 依赖 Compose foundation.layout、shape、material3.Icon/Text/MaterialTheme、graphics.vector.ImageVector、semantics（LiveRegionMode、heading、liveRegion、semantics）；依赖 ui.theme.appColors 与 AppSpacing
[OUTPUT]: 导出 EmptyState 空状态/错误状态统一组件（图标容器 + 带标题语义的标题 + 说明 + 可选操作区；标题与说明合并为单一 polite liveRegion 语义节点，操作区独立于朗读节点）
[POS]: ui/components 的空状态统一组件。首页空库、目录空状态/不存在、导入权限与空扫描、播放器加载失败共用，保证间距与层级一致；图标默认 textSecondary 中性色，强调色只留给主操作。标题+说明在内部合并节点以 polite liveRegion 单次播报，操作区独立于朗读节点，调用方 modifier 只承载布局与调用方语义。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    iconTint: Color = appColors.textSecondary,
    iconContainer: Color = appColors.surfaceElevated,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.s24),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {
                    liveRegion = LiveRegionMode.Polite
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(AppComponentTokens.EmptyStateIconContainerSize)
                    .clip(MaterialTheme.shapes.medium)
                    .background(iconContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(AppIconSize.s28),
                )
            }
            Spacer(Modifier.height(AppSpacing.blockGap))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = appColors.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(AppSpacing.inlineGap))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = appColors.textSecondary,
                textAlign = TextAlign.Center,
            )
        }
        if (action != null) {
            Spacer(Modifier.height(AppSpacing.sectionGap))
            action()
        }
    }
}
