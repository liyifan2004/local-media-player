/*
[INPUT]: 依赖 domain.MediaFolderTree、ImportFolderTreeNode；仅依赖 Kotlin 标准库（不依赖 Android）
[OUTPUT]: 导出 ImportBrowseState、ImportBrowseStateCodec（encode/decode 与上限常量）、ImportBrowseRestorePolicy.restore
[POS]: ui/importflow 的浏览状态纯规则层。ImportBrowseState 是上次浏览目录与已选路径的快照；ImportBrowseStateCodec 以单行转义文本在 v1|当前路径|数量|已选路径... 格式与字符串间互转并限制长度与条目数；ImportBrowseRestorePolicy 在新扫描树中过滤失效路径并用 MediaFolderTree.normalizeSelection 归一化已选集合。供 ImportViewModel 与 ImportBrowseStateStore 调用。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.importflow

import com.liyifan.oneframe.domain.ImportFolderTreeNode
import com.liyifan.oneframe.domain.MediaFolderTree

data class ImportBrowseState(
    val currentPath: String = "",
    val selectedPaths: Set<String> = emptySet(),
)

object ImportBrowseStateCodec {
    const val MAX_SELECTED_PATHS: Int = 500
    const val MAX_PATH_LENGTH: Int = 4096
    const val MAX_ENCODED_LENGTH: Int = 64 * 1024

    private const val VERSION = "v1"
    private const val SEPARATOR = '|'

    /** 编码为单行文本：`v1|转义当前路径|已选数量|转义已选路径...`。去重、去超出条目的尾部路径，并保证结果不超过最大长度。 */
    fun encode(state: ImportBrowseState): String {
        val currentPath = clampPath(state.currentPath)
        val selected = state.selectedPaths
            .map(::clampPath)
            .distinct()
            .take(MAX_SELECTED_PATHS)
        var entries = selected
        while (true) {
            val encoded = buildEncoded(currentPath, entries)
            if (encoded.length <= MAX_ENCODED_LENGTH || entries.isEmpty()) {
                return encoded
            }
            entries = entries.dropLast(1)
        }
    }

    /** 解码 encode 的输出；空、超长、版本不符、字段数不符或转义非法时回退空状态。 */
    fun decode(raw: String?): ImportBrowseState {
        if (raw.isNullOrEmpty() || raw.length > MAX_ENCODED_LENGTH) return ImportBrowseState()
        val fields = splitEscaped(raw) ?: return ImportBrowseState()
        if (fields.size < 3 || fields[0] != VERSION) return ImportBrowseState()
        val currentPath = fields[1]
        if (currentPath.length > MAX_PATH_LENGTH) return ImportBrowseState()
        val count = fields[2].toIntOrNull() ?: return ImportBrowseState()
        if (count < 0 || fields.size != 3 + count) return ImportBrowseState()
        val selected = mutableSetOf<String>()
        for (index in 3 until fields.size) {
            if (selected.size >= MAX_SELECTED_PATHS) break
            val path = fields[index]
            if (path.length > MAX_PATH_LENGTH) return ImportBrowseState()
            selected += path
        }
        return ImportBrowseState(
            currentPath = currentPath,
            selectedPaths = selected,
        )
    }

    private fun buildEncoded(currentPath: String, selected: List<String>): String =
        buildString {
            append(VERSION)
            append(SEPARATOR)
            append(escape(currentPath))
            append(SEPARATOR)
            append(selected.size)
            for (path in selected) {
                append(SEPARATOR)
                append(escape(path))
            }
        }

    private fun clampPath(path: String): String =
        if (path.length <= MAX_PATH_LENGTH) path else path.take(MAX_PATH_LENGTH)

    private fun escape(value: String): String = buildString(value.length) {
        for (char in value) {
            when (char) {
                '\\' -> append("\\\\")
                SEPARATOR -> append("\\p")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                else -> append(char)
            }
        }
    }

    /** 按未转义的 `|` 切分字段并还原转义；未知转义、结尾悬空反斜杠返回 null。 */
    private fun splitEscaped(raw: String): List<String>? {
        val fields = mutableListOf<String>()
        val current = StringBuilder()
        var escaped = false
        for (char in raw) {
            when {
                escaped -> {
                    when (char) {
                        '\\' -> current.append('\\')
                        'p' -> current.append(SEPARATOR)
                        'n' -> current.append('\n')
                        'r' -> current.append('\r')
                        else -> return null
                    }
                    escaped = false
                }

                char == '\\' -> escaped = true
                char == SEPARATOR -> {
                    fields += current.toString()
                    current.clear()
                }

                else -> current.append(char)
            }
        }
        if (escaped) return null
        fields += current.toString()
        return fields
    }
}

object ImportBrowseRestorePolicy {
    /** 在新树中恢复保存状态：不存在的目录回落根目录，失效选择丢弃，剩余选择归一化为互不嵌套集合。 */
    fun restore(saved: ImportBrowseState, root: ImportFolderTreeNode): ImportBrowseState {
        val normalizedCurrent = MediaFolderTree.normalizePath(saved.currentPath)
        val currentPath = if (MediaFolderTree.findNode(root, normalizedCurrent) != null) {
            normalizedCurrent
        } else {
            ""
        }
        val validSelection = saved.selectedPaths
            .map { MediaFolderTree.normalizePath(it) }
            .filter { MediaFolderTree.findNode(root, it) != null }
            .toSet()
        return ImportBrowseState(
            currentPath = currentPath,
            selectedPaths = MediaFolderTree.normalizeSelection(validSelection),
        )
    }
}
