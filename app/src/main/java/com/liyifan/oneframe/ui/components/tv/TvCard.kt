/*
[INPUT]: 依赖 androidx.tv.material3 的 Card、CardDefaults、Border；依赖 Compose foundation（BorderStroke、layout.Box/ColumnScope/fillMaxWidth/heightIn）、runtime Composable、ui（Modifier、focus.focusProperties、graphics.Color/Shape）、semantics（Role.Button、contentDescription、disabled、onClick、onLongClick、role、selected、semantics）；依赖 ui.theme（AppComponentTokens、Spacing、appColors）与同包 TvComponentPolicy、TvTheme
[OUTPUT]: 导出内部组合函数 TvCard(onClick, modifier, cardModifier, onLongClick, enabled, onClickLabel, onLongClickLabel, selected, contentDescription, shape, containerColor, contentColor, content)
[POS]: ui/components/tv 的 TV 可点击卡片基础容器，映射 tv-material Card。外层 Box 以 mergeDescendants 声明 Role.Button、可选 onClick 标签与长按标签、selected 与 disabled 语义；内层 Card 使用 focusedScale 取自 resolveTvComponentVisualPolicy 的焦点缩放与 3dp accent 焦点描边，48dp 最小高度，enabled=false 时经 focusProperties 退出 D-pad 焦点遍历；局部经 TvMaterialThemeScope 提供 tv-material 主题，不替换全局主题。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components.tv

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import androidx.compose.material3.MaterialTheme as M3MaterialTheme

@Composable
internal fun TvCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cardModifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    onClickLabel: String? = null,
    onLongClickLabel: String? = null,
    selected: Boolean? = null,
    contentDescription: String? = null,
    shape: Shape = M3MaterialTheme.shapes.medium,
    containerColor: Color = appColors.surface,
    contentColor: Color = appColors.textPrimary,
    content: @Composable ColumnScope.() -> Unit,
) {
    val policy = resolveTvComponentVisualPolicy()
    val focusBorder = Border(
        border = BorderStroke(policy.focusedBorderWidth, appColors.accent),
        inset = Spacing.none,
        shape = shape,
    )
    val selectedBorder = Border(
        border = BorderStroke(AppComponentTokens.SelectionBorderWidth, appColors.accent),
        inset = Spacing.none,
        shape = shape,
    )
    val performClick = onClick
    val performLongClick = onLongClick
    TvMaterialThemeScope {
        Box(
            modifier = modifier.semantics(mergeDescendants = true) {
                role = Role.Button
                if (!enabled) disabled()
                if (selected != null) this.selected = selected
                if (contentDescription != null) this.contentDescription = contentDescription
                if (enabled && onClickLabel != null) {
                    onClick(label = onClickLabel) {
                        performClick()
                        true
                    }
                }
                if (enabled && performLongClick != null && onLongClickLabel != null) {
                    onLongClick(label = onLongClickLabel) {
                        performLongClick()
                        true
                    }
                }
            },
        ) {
            Card(
                onClick = { if (enabled) performClick() },
                modifier = cardModifier
                    .fillMaxWidth()
                    .heightIn(min = AppComponentTokens.TouchTarget)
                    .focusProperties { canFocus = enabled },
                onLongClick = performLongClick?.let { longClick -> { if (enabled) longClick() } },
                shape = CardDefaults.shape(shape = shape),
                colors = CardDefaults.colors(
                    containerColor = containerColor,
                    contentColor = contentColor,
                    focusedContainerColor = containerColor,
                    focusedContentColor = contentColor,
                    pressedContainerColor = appColors.surfaceElevated,
                    pressedContentColor = contentColor,
                ),
                scale = CardDefaults.scale(focusedScale = policy.focusedScale),
                border = CardDefaults.border(
                    border = if (selected == true) selectedBorder else Border.None,
                    focusedBorder = focusBorder,
                    pressedBorder = focusBorder,
                ),
                glow = CardDefaults.glow(),
                content = content,
            )
        }
    }
}
