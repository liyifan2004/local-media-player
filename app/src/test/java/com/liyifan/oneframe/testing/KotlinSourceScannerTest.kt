/*
[INPUT]: 依赖 JUnit 4 与同包 KotlinSourceScanner
[OUTPUT]: 导出 KotlinSourceScannerTest（注释/字符串词法剥离、调用块括号与尾随 lambda 解析、声明跳过、contentDescription 空值判定、semantics 块判定与顶层命名参数测试）
[POS]: test/testing 的扫描器自测。以正反例锁定门禁工具本身，防止注释误报、字符串括号错切与空描述漏检回归。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.testing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KotlinSourceScannerTest {
    @Test
    fun strip_comments_removes_line_and_nested_block_comments_but_keeps_strings() {
        val source = listOf(
            "val a = 1 // Color(0xFFFF0000)",
            "val b = \"http://example.test /* not comment */\"",
            "/* outer /* nested */ Color(0xFF000000) */",
            "val c = 'a'",
        ).joinToString("\n")
        val stripped = KotlinSourceScanner.stripComments(source)
        assertFalse(stripped.contains("Color(0xFF"))
        assertTrue(stripped.contains("\"http://example.test /* not comment */\""))
        assertTrue(stripped.contains("val c = 'a'"))
        assertEquals(source.count { it == '\n' }, stripped.count { it == '\n' })
        assertEquals(source.length, stripped.length)
    }

    @Test
    fun mask_non_code_preserves_length_and_hides_strings_and_comments() {
        val source = "foo(\")\", /* ) */ note = \"a // b\")"
        val masked = KotlinSourceScanner.maskNonCode(source)
        assertEquals(source.length, masked.length)
        assertEquals(1, masked.count { it == ')' })
        assertFalse(masked.contains("\""))
        assertFalse(masked.contains("//"))
        assertTrue(masked.startsWith("foo("))
        assertTrue(masked.contains("note ="))
    }

    @Test
    fun nested_string_templates_do_not_break_balance_or_masking() {
        val dollar = '$'
        val source = "val marker = \"${dollar}{if (true) \")\" else \"(\"}\"\nval c = Color(0xFFFF0000)"
        val masked = KotlinSourceScanner.maskNonCode(source)
        assertTrue(masked.contains("Color(0xFFFF0000)"))
        assertFalse(masked.substringBefore("\n").contains(')'))
        val calls = KotlinSourceScanner.callBlocks(
            "foo(\"${dollar}{if (true) \")\" else \"(\"}\", bar(1)) + tail",
            "foo",
        )
        assertEquals(1, calls.size)
        assertTrue(calls.single().text.endsWith("bar(1))"))
    }

    @Test
    fun call_blocks_ignore_string_parentheses_comments_and_declarations() {
        val source = listOf(
            "fun Sample(onClick: () -> Unit) {",
            "    Sample(text = \"a)\", onClick = { inner(1) }) {",
            "        Text(\"hi )\")",
            "    }",
            "    // Sample(commented = true)",
            "}",
        ).joinToString("\n")
        val blocks = KotlinSourceScanner.callBlocks(source, "Sample")
        assertEquals(1, blocks.size)
        assertTrue(blocks.single().text.startsWith("Sample(text = \"a)\""))
        assertTrue(blocks.single().text.endsWith("}"))
        assertEquals(2, KotlinSourceScanner.lineOf(source, blocks.single().start))
    }

    @Test
    fun trailing_lambda_blocks_parse_semantics_blocks() {
        val source = "Modifier.semantics { contentDescription = label } + other"
        val blocks = KotlinSourceScanner.trailingLambdaBlocks(source, "semantics")
        assertEquals(1, blocks.size)
        assertTrue(blocks.single().text.endsWith("contentDescription = label }"))
    }

    @Test
    fun content_description_must_be_present_and_non_blank() {
        assertFalse(KotlinSourceScanner.hasNonEmptyContentDescription("Icon(contentDescription = null)"))
        assertFalse(KotlinSourceScanner.hasNonEmptyContentDescription("Icon(contentDescription = \"\")"))
        assertFalse(KotlinSourceScanner.hasNonEmptyContentDescription("Icon(contentDescription = \"   \")"))
        assertFalse(KotlinSourceScanner.hasNonEmptyContentDescription("Icon(contentDescription = \"\"\" \"\"\")"))
        assertFalse(KotlinSourceScanner.hasNonEmptyContentDescription("// Icon(contentDescription = \"x\")"))
        assertTrue(KotlinSourceScanner.hasNonEmptyContentDescription("Icon(contentDescription = \"播放\")"))
        assertTrue(KotlinSourceScanner.hasNonEmptyContentDescription("Icon(contentDescription = description)"))
    }

    @Test
    fun semantics_block_requires_non_blank_content_description() {
        assertTrue(
            KotlinSourceScanner.hasSemanticsContentDescription(
                "Modifier.semantics { contentDescription = label }",
            ),
        )
        assertFalse(
            KotlinSourceScanner.hasSemanticsContentDescription(
                "Modifier.semantics { contentDescription = \"\" }",
            ),
        )
        assertFalse(
            KotlinSourceScanner.hasSemanticsContentDescription(
                "Modifier.semantics { stateDescription = \"已选中\" }",
            ),
        )
    }

    @Test
    fun top_level_named_argument_skips_nested_lambdas_and_icon_button_named_argument_wins() {
        assertTrue(KotlinSourceScanner.hasTopLevelNamedArgument("Surface(onClick = {}) { }", "onClick"))
        assertFalse(
            KotlinSourceScanner.hasTopLevelNamedArgument(
                "Surface(color = x, content = { onClick = 1 })",
                "onClick",
            ),
        )
        assertTrue(
            KotlinSourceScanner.hasTopLevelNamedArgument(
                "foo(\"onClick = false\", onClick = { bar(\")\") })",
                "onClick",
            ),
        )
    }
}
