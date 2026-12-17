/*
[INPUT]: 依赖 domain.MediaFolderTree、ImportFolderTreeNode；仅依赖 Kotlin 标准库（不依赖 Android）
[OUTPUT]: 导出 ImportBrowseState、ImportBrowseStateCodec（encode/decode 与上限常量）、ImportBrowseRestoreResult 与 ImportBrowseRestorePolicy.restore/restoreWithReport
[POS]: ui/importflow 的浏览状态纯规则层。ImportBrowseStateCodec 在单行转义文本与状态间互转并限制路径长度与条目数；ImportBrowseRestorePolicy.restoreWithReport 在新树中过滤失效路径、归一化选择并返回失效选择数量，restore 委托返回其状态。供 ImportViewModel 与 ImportBrowseStateStore 调用。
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

/** 恢复结果：归一化后的状态与在新树中失效而被丢弃的已选路径数量。 */
data class ImportBrowseRestoreResult(
    val state: ImportBrowseState,
    val droppedSelectionCount: Int = 0,
)

object ImportBrowseRestorePolicy {
    /** 在新树中恢复保存状态：不存在的目录回落根目录，失效选择丢弃，剩余选择归一化为互不嵌套集合。 */
    fun restore(saved: ImportBrowseState, root: ImportFolderTreeNode): ImportBrowseState =
        restoreWithReport(saved, root).state

    /** 与 restore 相同，同时返回失效选择数量供页面提示用户。 */
    fun restoreWithReport(saved: ImportBrowseState, root: ImportFolderTreeNode): ImportBrowseRestoreResult {
        val normalizedCurrent = MediaFolderTree.normalizePath(saved.currentPath)
        val currentPath = if (MediaFolderTree.findNode(root, normalizedCurrent) != null) {
            normalizedCurrent
        } else {
            ""
        }
        val normalizedSaved = saved.selectedPaths
            .map { MediaFolderTree.normalizePath(it) }
            .distinct()
        val validSelection = normalizedSaved.filter { MediaFolderTree.findNode(root, it) != null }.toSet()
        val droppedCount = normalizedSaved.size - validSelection.size
        return ImportBrowseRestoreResult(
            state = ImportBrowseState(
                currentPath = currentPath,
                selectedPaths = MediaFolderTree.normalizeSelection(validSelection),
            ),
            droppedSelectionCount = droppedCount,
        )
    }
}
