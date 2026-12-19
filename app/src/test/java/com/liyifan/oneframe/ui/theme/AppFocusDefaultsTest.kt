/*
[INPUT]: 依赖 JUnit 4；依赖 ui.theme 的 AppFocusDefaults、AppShapes、AppComponentTokens 与 ui.graphics（RectangleShape、RoundedCornerShape）、unit.dp
[OUTPUT]: 导出 AppFocusDefaultsTest（焦点环圆角随 shapes.extraSmall/small/medium/large/extraLarge 对齐对应半径，RectangleShape 推导 0dp，未匹配形状回退默认 12dp，按钮圆角与形状 token 同源，AppShapes 与 AppComponentTokens 圆角 token 一致）
[POS]: ui/theme 的焦点环圆角推导单测。锁定 AppTextButton/AppPrimaryButton/AppSecondaryButton/AppClickableSurface/AppDropdownMenu/ChoiceChip/BreadcrumbBar 使用形状圆角对齐焦点环时的映射规则，防止圆角错位回归。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class AppFocusDefaultsTest {
    @Test
    fun cornerRadiusFor_maps_material_shapes_to_theme_tokens() {
        assertEquals(
            AppComponentTokens.ShapeCornerRadiusExtraSmall,
            AppFocusDefaults.cornerRadiusFor(AppShapes.extraSmall, AppShapes),
        )
        assertEquals(
            AppComponentTokens.ShapeCornerRadiusSmall,
            AppFocusDefaults.cornerRadiusFor(AppShapes.small, AppShapes),
        )
        assertEquals(
            AppComponentTokens.ShapeCornerRadiusMedium,
            AppFocusDefaults.cornerRadiusFor(AppShapes.medium, AppShapes),
        )
        assertEquals(
            AppComponentTokens.ShapeCornerRadiusLarge,
            AppFocusDefaults.cornerRadiusFor(AppShapes.large, AppShapes),
        )
        assertEquals(
            AppComponentTokens.ShapeCornerRadiusExtraLarge,
            AppFocusDefaults.cornerRadiusFor(AppShapes.extraLarge, AppShapes),
        )
    }

    @Test
    fun cornerRadiusFor_falls_back_to_default_for_unknown_shapes() {
        assertEquals(
            AppFocusDefaults.CornerRadius,
            AppFocusDefaults.cornerRadiusFor(RoundedCornerShape(3.dp), AppShapes),
        )
    }

    @Test
    fun cornerRadiusFor_rectangle_shape_uses_zero_radius() {
        assertEquals(
            0.dp,
            AppFocusDefaults.cornerRadiusFor(RectangleShape, AppShapes),
        )
    }

    @Test
    fun app_shapes_match_component_corner_radius_tokens() {
        assertEquals(AppComponentTokens.ShapeCornerRadiusExtraSmall, 8.dp)
        assertEquals(AppComponentTokens.ShapeCornerRadiusSmall, 12.dp)
        assertEquals(AppComponentTokens.ShapeCornerRadiusMedium, 16.dp)
        assertEquals(AppComponentTokens.ShapeCornerRadiusLarge, 24.dp)
        assertEquals(AppComponentTokens.ShapeCornerRadiusExtraLarge, 24.dp)
        assertEquals(RoundedCornerShape(8.dp), AppShapes.extraSmall)
        assertEquals(RoundedCornerShape(12.dp), AppShapes.small)
        assertEquals(RoundedCornerShape(16.dp), AppShapes.medium)
        assertEquals(RoundedCornerShape(24.dp), AppShapes.large)
        assertEquals(RoundedCornerShape(24.dp), AppShapes.extraLarge)
        assertEquals(AppComponentTokens.ShapeCornerRadiusSmall, AppComponentTokens.ButtonCornerRadius)
        assertEquals(
            AppComponentTokens.ShapeCornerRadiusSmall,
            AppFocusDefaults.cornerRadiusFor(AppShapes.small, AppShapes),
        )
        assertEquals(
            AppComponentTokens.ShapeCornerRadiusMedium,
            AppFocusDefaults.cornerRadiusFor(AppShapes.medium, AppShapes),
        )
    }
}
