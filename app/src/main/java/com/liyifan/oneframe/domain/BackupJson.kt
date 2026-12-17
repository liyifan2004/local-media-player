/*
[INPUT]: 仅使用 Kotlin 标准库（不依赖 Android org.json）
[OUTPUT]: 导出内部 BackupJsonValue 密封类型（BackupJsonString、BackupJsonNumber、BackupJsonBoolean、BackupJsonNull、BackupJsonObject、BackupJsonArray）、BackupJsonFormatException、BackupJson.parse/parseObject/quote
[POS]: domain 层的共享手写 JSON 编解码基础设施。AppSettingsBackup 与 LibraryBackup 复用同一解析器、字符串转义、深度上限 16 与数字语法校验；各备份格式独立保留字段类型与值错误分类。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

internal sealed interface BackupJsonValue

internal data class BackupJsonString(val value: String) : BackupJsonValue

internal data class BackupJsonNumber(val value: Double) : BackupJsonValue

internal data class BackupJsonBoolean(val value: Boolean) : BackupJsonValue

internal data object BackupJsonNull : BackupJsonValue

internal data class BackupJsonObject(val entries: Map<String, BackupJsonValue>) : BackupJsonValue

internal data class BackupJsonArray(val items: List<BackupJsonValue>) : BackupJsonValue

internal class BackupJsonFormatException : Exception()

internal object BackupJson {
    const val MAX_DEPTH: Int = 16

    /** 解析完整 JSON 文本；语法错误、尾部残留或深度超过上限抛出 BackupJsonFormatException。 */
    fun parse(text: String): BackupJsonValue {
        val parser = Parser(text)
        parser.skipWhitespace()
        val value = parser.readValue(depth = 0)
        parser.skipWhitespace()
        if (!parser.atEnd()) throw BackupJsonFormatException()
        return value
    }

    /** 解析根节点必须为 JSON 对象的文本。 */
    fun parseObject(text: String): Map<String, BackupJsonValue> {
        val value = parse(text)
        if (value !is BackupJsonObject) throw BackupJsonFormatException()
        return value.entries
    }

    /** 生成带转义的 JSON 字符串字面量。 */
    fun quote(value: String): String = buildString {
        append('"')
        value.forEach { char ->
            when (char) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (char < ' ') {
                    append("\\u").append(char.code.toString(16).padStart(4, '0'))
                } else {
                    append(char)
                }
            }
        }
        append('"')
    }

    private class Parser(private val text: String) {
        private var index = 0

        fun atEnd(): Boolean = index == text.length

        fun readValue(depth: Int): BackupJsonValue {
            if (index >= text.length) throw BackupJsonFormatException()
            return when (text[index]) {
                '{' -> readObject(depth)
                '[' -> readArray(depth)
                '"' -> BackupJsonString(readString())
                't' -> {
                    expectLiteral("true")
                    BackupJsonBoolean(true)
                }
                'f' -> {
                    expectLiteral("false")
                    BackupJsonBoolean(false)
                }
                'n' -> {
                    expectLiteral("null")
                    BackupJsonNull
                }
                else -> BackupJsonNumber(readNumber())
            }
        }

        private fun readObject(depth: Int): BackupJsonObject {
            if (depth > MAX_DEPTH) throw BackupJsonFormatException()
            expect('{')
            val entries = LinkedHashMap<String, BackupJsonValue>()
            skipWhitespace()
            if (peek() == '}') {
                index++
                return BackupJsonObject(entries)
            }
            while (true) {
                skipWhitespace()
                val key = readString()
                skipWhitespace()
                expect(':')
                skipWhitespace()
                entries[key] = readValue(depth + 1)
                skipWhitespace()
                when (next()) {
                    ',' -> continue
                    '}' -> return BackupJsonObject(entries)
                    else -> throw BackupJsonFormatException()
                }
            }
        }

        private fun readArray(depth: Int): BackupJsonArray {
            if (depth > MAX_DEPTH) throw BackupJsonFormatException()
            expect('[')
            val items = ArrayList<BackupJsonValue>()
            skipWhitespace()
            if (peek() == ']') {
                index++
                return BackupJsonArray(items)
            }
            while (true) {
                skipWhitespace()
                items += readValue(depth + 1)
                skipWhitespace()
                when (next()) {
                    ',' -> continue
                    ']' -> return BackupJsonArray(items)
                    else -> throw BackupJsonFormatException()
                }
            }
        }

        private fun readString(): String {
            expect('"')
            val builder = StringBuilder()
            while (index < text.length) {
                val char = text[index++]
                when {
                    char == '"' -> return builder.toString()
                    char == '\\' -> {
                        if (index >= text.length) throw BackupJsonFormatException()
                        when (val escaped = text[index++]) {
                            '"' -> builder.append('"')
                            '\\' -> builder.append('\\')
                            '/' -> builder.append('/')
                            'b' -> builder.append('\b')
                            'f' -> builder.append('\u000C')
                            'n' -> builder.append('\n')
                            'r' -> builder.append('\r')
                            't' -> builder.append('\t')
                            'u' -> {
                                if (index + 4 > text.length) throw BackupJsonFormatException()
                                val hex = text.substring(index, index + 4)
                                val code = hex.toIntOrNull(16) ?: throw BackupJsonFormatException()
                                builder.append(code.toChar())
                                index += 4
                            }
                            else -> throw BackupJsonFormatException()
                        }
                    }
                    char < ' ' -> throw BackupJsonFormatException()
                    else -> builder.append(char)
                }
            }
            throw BackupJsonFormatException()
        }

        private fun readNumber(): Double {
            val start = index
            if (peek() == '-') index++
            if (index >= text.length) throw BackupJsonFormatException()
            if (text[index] == '0') {
                index++
            } else if (text[index] in '1'..'9') {
                while (index < text.length && text[index] in '0'..'9') index++
            } else {
                throw BackupJsonFormatException()
            }
            if (index < text.length && text[index] == '.') {
                index++
                val fractionStart = index
                while (index < text.length && text[index] in '0'..'9') index++
                if (index == fractionStart) throw BackupJsonFormatException()
            }
            if (index < text.length && (text[index] == 'e' || text[index] == 'E')) {
                index++
                if (index < text.length && (text[index] == '+' || text[index] == '-')) index++
                val exponentStart = index
                while (index < text.length && text[index] in '0'..'9') index++
                if (index == exponentStart) throw BackupJsonFormatException()
            }
            val raw = text.substring(start, index)
            return raw.toDoubleOrNull() ?: throw BackupJsonFormatException()
        }

        private fun expectLiteral(literal: String) {
            if (!text.startsWith(literal, index)) throw BackupJsonFormatException()
            index += literal.length
        }

        private fun expect(expected: Char) {
            if (index >= text.length || text[index] != expected) throw BackupJsonFormatException()
            index++
        }

        private fun peek(): Char? = if (index < text.length) text[index] else null

        private fun next(): Char {
            if (index >= text.length) throw BackupJsonFormatException()
            return text[index++]
        }

        fun skipWhitespace() {
            while (index < text.length && text[index].let { it == ' ' || it == '\n' || it == '\r' || it == '\t' }) {
                index++
            }
        }
    }
}
