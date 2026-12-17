/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.BackupJson 共享解析器与 BackupJsonFormatException/BackupJsonValue 类型
[OUTPUT]: 导出 BackupJsonTest（对象/数组/嵌套解析、字符串转义与代理对、数字语法、深度上限、畸形输入与长字符串测试）
[POS]: domain 层共享手写 JSON 解析器与转义工具的纯 JVM 单元测试，锁定 AppSettingsBackup 与 LibraryBackup 共用的语法边界。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupJsonTest {
    @Test
    fun parses_nested_object_and_all_scalar_types() {
        val value = BackupJson.parse(
            """
            {
              "text": "hello",
              "number": -12.5e2,
              "flag": true,
              "off": false,
              "nothing": null,
              "list": [1, "two", false],
              "nested": {"a": 0}
            }
            """.trimIndent(),
        )
        val root = value as BackupJsonObject
        assertEquals(BackupJsonString("hello"), root.entries["text"])
        assertEquals(BackupJsonNumber(-1250.0), root.entries["number"])
        assertEquals(BackupJsonBoolean(true), root.entries["flag"])
        assertEquals(BackupJsonBoolean(false), root.entries["off"])
        assertEquals(BackupJsonNull, root.entries["nothing"])
        val list = root.entries["list"] as BackupJsonArray
        assertEquals(
            listOf(BackupJsonNumber(1.0), BackupJsonString("two"), BackupJsonBoolean(false)),
            list.items,
        )
        val nested = root.entries["nested"] as BackupJsonObject
        assertEquals(BackupJsonNumber(0.0), nested.entries["a"])
    }

    @Test
    fun decodes_escapes_and_unicode_surrogate_pairs() {
        val root = BackupJson.parseObject(
            """{"s":"line\n\t\"q\"\\\/\b\f\u4e2d\uD83D\uDE00"}""",
        )
        assertEquals("line\n\t\"q\"\\/\b\u000C中\uD83D\uDE00", (root["s"] as BackupJsonString).value)
        assertEquals("😀", (root["s"] as BackupJsonString).value.takeLast(2))
    }

    @Test
    fun quote_escapes_control_and_special_characters_round_trip() {
        val original = "a\"b\\c\nd\re\tf\u0001中😀"
        val quoted = BackupJson.quote(original)
        assertTrue(quoted.startsWith("\"") && quoted.endsWith("\""))
        assertTrue(quoted.contains("\\u0001"))
        val parsed = BackupJson.parse(quoted) as BackupJsonString
        assertEquals(original, parsed.value)
    }

    @Test
    fun parses_long_strings_without_truncation() {
        val payload = "x".repeat(100_000)
        val root = BackupJson.parseObject("""{"long":"$payload"}""")
        assertEquals(payload.length, (root["long"] as BackupJsonString).value.length)
    }

    @Test
    fun duplicate_object_keys_keep_last_value() {
        val root = BackupJson.parseObject("""{"a":1,"a":2}""")
        assertEquals(BackupJsonNumber(2.0), root["a"])
    }

    @Test
    fun enforces_maximum_nesting_depth() {
        val allowed = "[".repeat(BackupJson.MAX_DEPTH + 1) + "0" + "]".repeat(BackupJson.MAX_DEPTH + 1)
        assertTrue(BackupJson.parse(allowed) is BackupJsonArray)
        val tooDeep = "[".repeat(BackupJson.MAX_DEPTH + 2) + "0" + "]".repeat(BackupJson.MAX_DEPTH + 2)
        assertThrows(BackupJsonFormatException::class.java) { BackupJson.parse(tooDeep) }
    }

    @Test
    fun rejects_malformed_json_forms() {
        val malformed = listOf(
            "",
            " ",
            "{",
            "{\"a\":}",
            "{\"a\" 1}",
            "{\"a\":1,}",
            "[1,]",
            "tru",
            "nul",
            "\"unterminated",
            "\"bad\\x\"",
            "\"bad\\u12\"",
            "\"bad\\uZZZZ\"",
            "\"control\u0001char\"",
            "01",
            "-",
            "1.",
            "1e",
            "1e+",
            "{\"a\":1} trailing",
            "NaN",
        )
        for (raw in malformed) {
            assertThrows(raw, BackupJsonFormatException::class.java) { BackupJson.parse(raw) }
        }
    }

    @Test
    fun parse_object_requires_object_root() {
        assertEquals(mapOf("a" to BackupJsonNumber(1.0)), BackupJson.parseObject(" {\"a\":1} "))
        assertThrows(BackupJsonFormatException::class.java) { BackupJson.parseObject("[]") }
        assertThrows(BackupJsonFormatException::class.java) { BackupJson.parseObject("\"text\"") }
        assertThrows(BackupJsonFormatException::class.java) { BackupJson.parseObject("null") }
    }
}
