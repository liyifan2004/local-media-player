/*
[INPUT]: Kotlin 标准库（不依赖 Android org.json）；复用同包 TagPolicy 的名称校验/规范化与 NaturalOrder 自然排序
[OUTPUT]: 导出 LibraryBackupEntry（含 tags、isHidden）、MergeStats（含 tagsAdded/tagFailures，默认 0）与 object LibraryBackup（VERSION=3、MAX_BYTES=512KB、MAX_TAGS_PER_MEDIA=32、encode/decode、sanitizeEntry、sanitizeTags、shouldExport、mergeIntoExisting；DecodeResult.Failure 携带 BackupDecodeError 结构化错误类型与可选 fieldName/position）
[POS]: domain 层的媒体库备份纯规则。v3 JSON 记录 uri、positionMs、lastPlayedAt、isFavorite、tags 与 isHidden（始终输出 tags 数组与 isHidden），不包含文件名与路径；decode 兼容 v1/v2（tags 为空或按规则解析，isHidden 缺失默认 false）与 v3（isHidden 必须为布尔），内置解析器忽略未知字段、校验版本与字段类型/整数范围、夹取负进度；mergeIntoExisting 按 URI 匹配现有条目、重复 URI 合并标签并保留最近播放时间、跳过未知/空 URI；shouldExport 判定进度、收藏、标签或隐藏任一存在的导出范围。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

data class LibraryBackupEntry(
    val uri: String,
    val positionMs: Long = 0L,
    val lastPlayedAt: Long? = null,
    val isFavorite: Boolean = false,
    val tags: List<String> = emptyList(),
    val isHidden: Boolean = false,
)

data class MergeStats(
    val updated: Int,
    val skipped: Int,
    val tagsAdded: Int = 0,
    val tagFailures: Int = 0,
)

object LibraryBackup {
    const val VERSION: Int = 3
    const val MAX_BYTES: Int = 512 * 1024
    const val MAX_TAGS_PER_MEDIA: Int = 32

    sealed interface DecodeResult {
        data class Success(val entries: List<LibraryBackupEntry>) : DecodeResult
        data class Failure(
            val message: String,
            val errorKind: BackupDecodeError = BackupDecodeError.UNKNOWN,
            val fieldName: String? = null,
            val position: Int? = null,
        ) : DecodeResult
    }

    data class MergePlan(
        val entries: List<LibraryBackupEntry>,
        val stats: MergeStats,
    )

    fun encode(items: List<LibraryBackupEntry>): String = buildString {
        append('{')
        append("\"version\":").append(VERSION)
        append(",\"items\":[")
        items.forEachIndexed { index, raw ->
            if (index > 0) append(',')
            val entry = sanitizeEntry(raw)
            append('{')
            append("\"uri\":").append(quote(entry.uri))
            append(",\"positionMs\":").append(entry.positionMs)
            append(",\"lastPlayedAt\":").append(entry.lastPlayedAt?.toString() ?: "null")
            append(",\"isFavorite\":").append(entry.isFavorite)
            append(",\"tags\":[")
            entry.tags.forEachIndexed { tagIndex, tag ->
                if (tagIndex > 0) append(',')
                append(quote(tag))
            }
            append(']')
            append(",\"isHidden\":").append(entry.isHidden)
            append('}')
        }
        append("]}")
    }

    fun decode(raw: String): DecodeResult {
        if (raw.isBlank()) {
            return DecodeResult.Failure("备份文件为空", BackupDecodeError.EMPTY)
        }
        if (raw.length > MAX_BYTES || raw.toByteArray(Charsets.UTF_8).size > MAX_BYTES) {
            return DecodeResult.Failure("备份文件超过 512KB 上限", BackupDecodeError.FILE_TOO_LARGE)
        }
        val root = try {
            JsonParser(raw).parse()
        } catch (error: LibraryJsonFormatException) {
            return DecodeResult.Failure("备份文件不是有效的 JSON", BackupDecodeError.INVALID_JSON)
        }
        if (root !is LibraryJsonObjectValue) {
            return DecodeResult.Failure(
                "备份文件不是有效的 JSON：根节点必须是对象",
                BackupDecodeError.INVALID_JSON_ROOT,
            )
        }
        val version = (root.entries["version"] as? LibraryJsonNumber)?.value
        if (version == null || (version != 1.0 && version != 2.0 && version != 3.0)) {
            return DecodeResult.Failure(
                "不支持的备份版本，仅支持 v1–v$VERSION",
                BackupDecodeError.UNSUPPORTED_VERSION,
            )
        }
        val versionNumber = version.toInt()
        val itemsValue = root.entries["items"]
            ?: return DecodeResult.Failure("备份文件缺少条目列表", BackupDecodeError.MISSING_ITEMS)
        val items = itemsValue as? LibraryJsonArrayValue
            ?: return DecodeResult.Failure(
                message = "备份字段类型错误：items",
                errorKind = BackupDecodeError.FIELD_TYPE_ERROR,
                fieldName = "items",
            )
        return try {
            DecodeResult.Success(decodeEntries(items.items, versionNumber))
        } catch (error: LibraryFieldTypeException) {
            DecodeResult.Failure(
                message = "备份字段类型错误：${error.field}",
                errorKind = BackupDecodeError.FIELD_TYPE_ERROR,
                fieldName = error.field,
            )
        } catch (error: LibraryFieldValueException) {
            DecodeResult.Failure(
                message = "备份字段值无效：${error.field}",
                errorKind = BackupDecodeError.FIELD_VALUE_INVALID,
                fieldName = error.field,
            )
        } catch (error: LibraryEntryStructureException) {
            DecodeResult.Failure(
                message = error.message ?: "备份条目格式错误",
                errorKind = error.kind,
                position = error.position,
            )
        }
    }

    fun sanitizeEntry(entry: LibraryBackupEntry): LibraryBackupEntry = entry.copy(
        positionMs = entry.positionMs.coerceAtLeast(0L),
        lastPlayedAt = entry.lastPlayedAt?.takeIf { it > 0L },
        tags = sanitizeTags(entry.tags),
    )

    /** 规范化标签名：忽略空/非法/超长名称，去重后按自然序排序并截断到每媒体上限。 */
    fun sanitizeTags(rawTags: List<String>): List<String> {
        val normalized = LinkedHashSet<String>()
        for (raw in rawTags) {
            if (TagPolicy.validateName(raw) != null) continue
            normalized += TagPolicy.normalizeName(raw)
        }
        return normalized.sortedWith(NaturalOrder).take(MAX_TAGS_PER_MEDIA)
    }

    /** 导出范围：有播放进度、已收藏或至少有一个合法标签的条目。 */
    fun shouldExport(entry: LibraryBackupEntry): Boolean {
        val sanitized = sanitizeEntry(entry)
        return sanitized.positionMs > 0L || sanitized.isFavorite || sanitized.tags.isNotEmpty() || sanitized.isHidden
    }

    fun mergeIntoExisting(
        backupEntries: List<LibraryBackupEntry>,
        existingUris: Set<String>,
    ): MergePlan {
        val unique = LinkedHashMap<String, LibraryBackupEntry>()
        val tagsByUri = HashMap<String, MutableSet<String>>()
        var invalid = 0
        for (raw in backupEntries) {
            val entry = sanitizeEntry(raw)
            if (entry.uri.isBlank()) {
                invalid++
                continue
            }
            tagsByUri.getOrPut(entry.uri) { LinkedHashSet() } += entry.tags
            val previous = unique[entry.uri]
            if (previous == null || isAtLeastAsRecent(entry, previous)) {
                unique[entry.uri] = entry
            }
        }
        val matched = ArrayList<LibraryBackupEntry>()
        var skipped = invalid
        for (entry in unique.values) {
            if (entry.uri in existingUris) {
                matched += entry.copy(tags = sanitizeTags(tagsByUri[entry.uri].orEmpty().toList()))
            } else {
                skipped++
            }
        }
        skipped += backupEntries.size - invalid - unique.size
        return MergePlan(
            entries = matched,
            stats = MergeStats(updated = matched.size, skipped = skipped),
        )
    }

    private fun isAtLeastAsRecent(candidate: LibraryBackupEntry, previous: LibraryBackupEntry): Boolean =
        (candidate.lastPlayedAt ?: Long.MIN_VALUE) >= (previous.lastPlayedAt ?: Long.MIN_VALUE)

    private fun decodeEntries(items: List<LibraryJsonValue>, version: Int): List<LibraryBackupEntry> {
        val entries = ArrayList<LibraryBackupEntry>(items.size)
        items.forEachIndexed { index, item ->
            val position = index + 1
            val obj = item as? LibraryJsonObjectValue
                ?: throw LibraryEntryStructureException(
                    kind = BackupDecodeError.ENTRY_NOT_OBJECT,
                    position = position,
                    message = "备份条目格式错误：第 $position 条不是对象",
                )
            val uri = when (val rawUri = obj.entries["uri"]) {
                null -> throw LibraryEntryStructureException(
                    kind = BackupDecodeError.ENTRY_MISSING_URI,
                    position = position,
                    message = "备份条目缺少 uri：第 $position 条",
                )
                is LibraryJsonString -> rawUri.value
                else -> throw LibraryFieldTypeException("uri")
            }
            if (uri.isBlank()) {
                throw LibraryEntryStructureException(
                    kind = BackupDecodeError.ENTRY_EMPTY_URI,
                    position = position,
                    message = "备份条目 uri 为空：第 $position 条",
                )
            }
            val positionMs = obj.entries["positionMs"].optionalWholeLong("positionMs") ?: 0L
            val lastPlayedAt = when (val rawPlayedAt = obj.entries["lastPlayedAt"]) {
                null, LibraryJsonNull -> null
                is LibraryJsonNumber -> rawPlayedAt.wholeLong("lastPlayedAt")
                else -> throw LibraryFieldTypeException("lastPlayedAt")
            }
            val isFavorite = when (val rawFavorite = obj.entries["isFavorite"]) {
                null -> false
                is LibraryJsonBoolean -> rawFavorite.value
                else -> throw LibraryFieldTypeException("isFavorite")
            }
            val tags = if (version >= 2) decodeTags(obj.entries["tags"]) else emptyList()
            val isHidden = when (val rawHidden = obj.entries["isHidden"]) {
                null -> false
                is LibraryJsonBoolean -> rawHidden.value
                else -> throw LibraryFieldTypeException("isHidden")
            }
            entries += sanitizeEntry(
                LibraryBackupEntry(
                    uri = uri,
                    positionMs = positionMs,
                    lastPlayedAt = lastPlayedAt,
                    isFavorite = isFavorite,
                    tags = tags,
                    isHidden = isHidden,
                ),
            )
        }
        return entries
    }

    private fun decodeTags(value: LibraryJsonValue?): List<String> = when (value) {
        null, LibraryJsonNull -> emptyList()
        is LibraryJsonArrayValue -> {
            val rawTags = value.items.map { item ->
                (item as? LibraryJsonString)?.value ?: throw LibraryFieldTypeException("tags")
            }
            sanitizeTags(rawTags)
        }
        else -> throw LibraryFieldTypeException("tags")
    }
}

private const val MAX_SAFE_INTEGER = 9_007_199_254_740_991.0
private const val JSON_MAX_DEPTH = 16

private sealed interface LibraryJsonValue

private data class LibraryJsonString(val value: String) : LibraryJsonValue

private data class LibraryJsonNumber(val value: Double) : LibraryJsonValue

private data class LibraryJsonBoolean(val value: Boolean) : LibraryJsonValue

private data object LibraryJsonNull : LibraryJsonValue

private data class LibraryJsonObjectValue(val entries: Map<String, LibraryJsonValue>) : LibraryJsonValue

private data class LibraryJsonArrayValue(val items: List<LibraryJsonValue>) : LibraryJsonValue

private class LibraryJsonFormatException : Exception()

private class LibraryFieldTypeException(val field: String) : Exception()

private class LibraryFieldValueException(val field: String) : Exception()

private class LibraryEntryStructureException(
    val kind: BackupDecodeError,
    val position: Int? = null,
    message: String,
) : Exception(message)

private fun LibraryJsonValue?.optionalWholeLong(field: String): Long? = when (this) {
    null -> null
    is LibraryJsonNumber -> wholeLong(field)
    else -> throw LibraryFieldTypeException(field)
}

private fun LibraryJsonNumber.wholeLong(field: String): Long {
    val number = value
    if (!number.isFinite() || number != kotlin.math.floor(number) ||
        number < -MAX_SAFE_INTEGER || number > MAX_SAFE_INTEGER
    ) {
        throw LibraryFieldValueException(field)
    }
    return number.toLong()
}

private fun quote(value: String): String = buildString {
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

private class JsonParser(private val text: String) {
    private var index = 0

    fun parse(): LibraryJsonValue {
        skipWhitespace()
        val value = readValue(depth = 0)
        skipWhitespace()
        if (index != text.length) throw LibraryJsonFormatException()
        return value
    }

    private fun readValue(depth: Int): LibraryJsonValue {
        if (index >= text.length) throw LibraryJsonFormatException()
        return when (text[index]) {
            '{' -> readObject(depth)
            '[' -> readArray(depth)
            '"' -> LibraryJsonString(readString())
            't' -> {
                expectLiteral("true")
                LibraryJsonBoolean(true)
            }
            'f' -> {
                expectLiteral("false")
                LibraryJsonBoolean(false)
            }
            'n' -> {
                expectLiteral("null")
                LibraryJsonNull
            }
            else -> LibraryJsonNumber(readNumber())
        }
    }

    private fun readObject(depth: Int): LibraryJsonObjectValue {
        if (depth > JSON_MAX_DEPTH) throw LibraryJsonFormatException()
        expect('{')
        val entries = LinkedHashMap<String, LibraryJsonValue>()
        skipWhitespace()
        if (peek() == '}') {
            index++
            return LibraryJsonObjectValue(entries)
        }
        while (true) {
            skipWhitespace()
            if (peek() != '"') throw LibraryJsonFormatException()
            val key = readString()
            skipWhitespace()
            expect(':')
            skipWhitespace()
            entries[key] = readValue(depth + 1)
            skipWhitespace()
            when (next()) {
                ',' -> continue
                '}' -> return LibraryJsonObjectValue(entries)
                else -> throw LibraryJsonFormatException()
            }
        }
    }

    private fun readArray(depth: Int): LibraryJsonArrayValue {
        if (depth > JSON_MAX_DEPTH) throw LibraryJsonFormatException()
        expect('[')
        val items = ArrayList<LibraryJsonValue>()
        skipWhitespace()
        if (peek() == ']') {
            index++
            return LibraryJsonArrayValue(items)
        }
        while (true) {
            skipWhitespace()
            items += readValue(depth + 1)
            skipWhitespace()
            when (next()) {
                ',' -> continue
                ']' -> return LibraryJsonArrayValue(items)
                else -> throw LibraryJsonFormatException()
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
                    if (index >= text.length) throw LibraryJsonFormatException()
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
                            if (index + 4 > text.length) throw LibraryJsonFormatException()
                            val hex = text.substring(index, index + 4)
                            val code = hex.toIntOrNull(16) ?: throw LibraryJsonFormatException()
                            builder.append(code.toChar())
                            index += 4
                        }
                        else -> throw LibraryJsonFormatException()
                    }
                }
                char < ' ' -> throw LibraryJsonFormatException()
                else -> builder.append(char)
            }
        }
        throw LibraryJsonFormatException()
    }

    private fun readNumber(): Double {
        val start = index
        if (peek() == '-') index++
        if (index >= text.length) throw LibraryJsonFormatException()
        if (text[index] == '0') {
            index++
        } else if (text[index] in '1'..'9') {
            while (index < text.length && text[index] in '0'..'9') index++
        } else {
            throw LibraryJsonFormatException()
        }
        if (index < text.length && text[index] == '.') {
            index++
            val fractionStart = index
            while (index < text.length && text[index] in '0'..'9') index++
            if (index == fractionStart) throw LibraryJsonFormatException()
        }
        if (index < text.length && (text[index] == 'e' || text[index] == 'E')) {
            index++
            if (index < text.length && (text[index] == '+' || text[index] == '-')) index++
            val exponentStart = index
            while (index < text.length && text[index] in '0'..'9') index++
            if (index == exponentStart) throw LibraryJsonFormatException()
        }
        val raw = text.substring(start, index)
        return raw.toDoubleOrNull() ?: throw LibraryJsonFormatException()
    }

    private fun expectLiteral(literal: String) {
        if (!text.startsWith(literal, index)) throw LibraryJsonFormatException()
        index += literal.length
    }

    private fun expect(expected: Char) {
        if (index >= text.length || text[index] != expected) throw LibraryJsonFormatException()
        index++
    }

    private fun peek(): Char? = if (index < text.length) text[index] else null

    private fun next(): Char {
        if (index >= text.length) throw LibraryJsonFormatException()
        return text[index++]
    }

    private fun skipWhitespace() {
        while (index < text.length && text[index].let { it == ' ' || it == '\n' || it == '\r' || it == '\t' }) {
            index++
        }
    }
}
