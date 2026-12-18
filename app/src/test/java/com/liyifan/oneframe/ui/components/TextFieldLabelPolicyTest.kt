/*
[INPUT]: 依赖 JUnit 4 与主源码 ui.components 的 shouldShowTextFieldLabel、textFieldEmptyHint、textFieldEmptyInputOffsetPx 纯规则
[OUTPUT]: 导出 TextFieldLabelPolicyTest（空值与非空值 label 显隐矩阵、空值提示 placeholder 优先与 label 回退、空白裁剪、空值输入区垂直居中校正位移，3 个用例）
[POS]: test/ui/components 的输入框标签显隐纯 JVM 测试。锁定空值仅显示一行 placeholder（缺省回退 label）、非空值才显示浮动小标签，避免 label 与 placeholder 同时常显造成语义重复。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TextFieldLabelPolicyTest {
    @Test
    fun floating_label_is_visible_only_when_value_is_non_empty_and_label_present() {
        assertFalse(shouldShowTextFieldLabel(label = "搜索标签", value = ""))
        assertFalse(shouldShowTextFieldLabel(label = null, value = "关键词"))
        assertFalse(shouldShowTextFieldLabel(label = "   ", value = "关键词"))
        assertTrue(shouldShowTextFieldLabel(label = "搜索标签", value = "关键词"))
    }

    @Test
    fun empty_hint_prefers_placeholder_and_falls_back_to_label() {
        assertEquals("输入标签名称", textFieldEmptyHint(label = "搜索标签", placeholder = "输入标签名称"))
        assertEquals("标签名称", textFieldEmptyHint(label = "标签名称", placeholder = null))
        assertEquals("标签名称", textFieldEmptyHint(label = "标签名称", placeholder = "   "))
        assertEquals("输入网址", textFieldEmptyHint(label = null, placeholder = "输入网址"))
        assertNull(textFieldEmptyHint(label = " ", placeholder = " "))
        assertNull(textFieldEmptyHint(label = null, placeholder = null))
    }

    @Test
    fun empty_input_offset_centers_input_in_row_while_floating_label_keeps_zero_offset() {
        assertEquals(0, textFieldEmptyInputOffsetPx(labelHeightPx = 32, showFloatingLabel = true))
        assertEquals(0, textFieldEmptyInputOffsetPx(labelHeightPx = 0, showFloatingLabel = false))
        assertEquals(0, textFieldEmptyInputOffsetPx(labelHeightPx = 1, showFloatingLabel = false))
        assertEquals(-16, textFieldEmptyInputOffsetPx(labelHeightPx = 32, showFloatingLabel = false))
        assertEquals(-21, textFieldEmptyInputOffsetPx(labelHeightPx = 42, showFloatingLabel = false))
    }
}
