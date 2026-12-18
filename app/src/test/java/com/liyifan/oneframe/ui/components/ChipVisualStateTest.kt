/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；依赖主源码 ui.components（resolveChipVisualState、ChipVisualState）；读取 ui/components/ChoiceChip.kt 源码
[OUTPUT]: 导出 ChipVisualStateTest（resolveChipVisualState 禁用优先于选中/未选的纯规则、shouldShowChipSelectedMark 禁用优先于选中的纯规则，ChoiceChip tonal 选中态/未选态/禁用态配色与 1dp 描边及选中 14dp Check 勾选图标非颜色线索源码门禁，FilterToggleChip 复用同一勾选线索、内边距与 Switch 语义源码门禁，4 个用例）
[POS]: test/ui/components 的芯片视觉状态门禁。锁定 ChoiceChip 与 FilterToggleChip 共享容器的 tonal 选中语义，防止回退为实色 accent 大块选中底。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ChipVisualStateTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun codeOnly(path: String): String {
        val file = KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
        return KotlinSourceScanner.maskNonCode(file.readText(Charsets.UTF_8))
    }

    @Test
    fun chip_visual_state_prefers_disabled_then_selected_then_unselected() {
        assertEquals(ChipVisualState.DISABLED, resolveChipVisualState(selected = true, enabled = false))
        assertEquals(ChipVisualState.DISABLED, resolveChipVisualState(selected = false, enabled = false))
        assertEquals(ChipVisualState.SELECTED, resolveChipVisualState(selected = true, enabled = true))
        assertEquals(ChipVisualState.UNSELECTED, resolveChipVisualState(selected = false, enabled = true))
    }

    @Test
    fun chip_selected_mark_shows_only_for_enabled_selected_chips() {
        assertEquals(true, shouldShowChipSelectedMark(selected = true, enabled = true))
        assertEquals(false, shouldShowChipSelectedMark(selected = false, enabled = true))
        assertEquals(false, shouldShowChipSelectedMark(selected = true, enabled = false))
        assertEquals(false, shouldShowChipSelectedMark(selected = false, enabled = false))
    }

    @Test
    fun choice_chip_uses_tonal_selection_and_always_draws_hairline_border() {
        val code = codeOnly("ui/components/ChoiceChip.kt")
        assertTrue(
            "选中态必须为 accentContainer 底、onAccentContainer 文字与 accent 描边",
            code.contains("ChipVisualState.SELECTED -> appColors.accentContainer") &&
                code.contains("ChipVisualState.SELECTED -> appColors.onAccentContainer") &&
                code.contains("ChipVisualState.SELECTED -> appColors.accent"),
        )
        assertFalse(
            "选中态不得再使用实色 accent 底或 onAccent 文字抢占视觉",
            code.contains("selected -> appColors.accent") || code.contains("selected -> appColors.onAccent"),
        )
        assertTrue(
            "未选态保持 surfaceElevated 底、textSecondary 文字与 controlBorder 3:1 描边",
            code.contains("ChipVisualState.UNSELECTED -> appColors.surfaceElevated") &&
                code.contains("ChipVisualState.UNSELECTED -> appColors.textSecondary") &&
                code.contains("ChipVisualState.UNSELECTED -> appColors.controlBorder"),
        )
        assertTrue(
            "禁用态保持 surface 底、textTertiary 文字与 borderSubtle 描边",
            code.contains("ChipVisualState.DISABLED -> appColors.surface") &&
                code.contains("ChipVisualState.DISABLED -> appColors.textTertiary") &&
                code.contains("ChipVisualState.DISABLED -> appColors.borderSubtle"),
        )
        assertTrue(
            "共享容器对选中与未选态统一绘制 1dp 描边",
            code.contains(".border(AppComponentTokens.CardBorderWidth, colors.border, shape)") &&
                !code.contains("if (selected && enabled)"),
        )
        assertTrue(
            "选中芯片必须渲染左侧 14dp AppIcons.Check 勾选图标作为非颜色线索且不参与语义",
            code.contains("shouldShowChipSelectedMark(selected = selected, enabled = enabled)") &&
                code.contains("AppIcons.Check") &&
                code.contains("contentDescription = null") &&
                code.contains("AppIconSize.s14") &&
                code.contains("if (showSelectedMark)"),
        )
    }

    @Test
    fun filter_toggle_chip_shares_selected_check_mark_with_choice_chip() {
        val choice = codeOnly("ui/components/ChoiceChip.kt")
        val filter = codeOnly("ui/components/FilterChips.kt")
        val filterToggle = filter.substringBefore("fun TagFilterChip(")
        assertTrue(
            "ChoiceChip 与 FilterToggleChip 必须共用 shouldShowChipSelectedMark 规则",
            choice.contains("shouldShowChipSelectedMark(selected = selected, enabled = enabled)") &&
                filterToggle.contains("shouldShowChipSelectedMark(selected = checked, enabled = enabled)"),
        )
        assertTrue(
            "FilterToggleChip 选中时必须在文字左侧显示 14dp Check 勾选图标作为非颜色线索且不参与语义",
            filterToggle.contains("AppIcons.Check") &&
                filterToggle.contains("contentDescription = null") &&
                filterToggle.contains("AppIconSize.s14") &&
                filterToggle.contains("if (showSelectedMark)"),
        )
        assertTrue(
            "FilterToggleChip 选中态水平内边距收窄为 Spacing.s8 抵消图标占位，未选态保持 Spacing.s16",
            filterToggle.contains("val horizontalPadding = if (showSelectedMark) Spacing.s8 else Spacing.s16") &&
                filterToggle.contains("padding(horizontal = horizontalPadding, vertical = Spacing.s8)"),
        )
        assertTrue(
            "FilterToggleChip 保持 toggleable Role.Switch 与 Row 垂直居中布局",
            filterToggle.contains(".toggleable(") &&
                filterToggle.contains("role = role") &&
                filterToggle.contains("Row(") &&
                filterToggle.contains("verticalAlignment = Alignment.CenterVertically"),
        )
    }
}
