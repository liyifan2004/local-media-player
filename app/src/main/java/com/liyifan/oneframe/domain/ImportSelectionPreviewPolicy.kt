/*
[INPUT]: 依赖同包的 MediaFolderTree（normalizeSelection、findNode）与 ImportFolderTreeNode
[OUTPUT]: 导出 ImportSelectionPreviewPolicy（totalSelectedSizeBytes、formatSelectionSize）
[POS]: domain 层的导入选择预览纯规则。按归一化后的互不嵌套选中路径累加子树内媒体大小，并把字节数格式化为 B/KB/MB/GB 文案，供导入页底部汇总栏展示预计占用大小。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import kotlin.math.roundToLong

object ImportSelectionPreviewPolicy {
    private val UNITS = listOf("KB", "MB", "GB")

    /** 累加选中文件夹子树内所有直属媒体的大小（负值按 0 计），嵌套选择已由 normalizeSelection 归一。 */
    fun totalSelectedSizeBytes(root: ImportFolderTreeNode, selectedPaths: Set<String>): Long {
        return MediaFolderTree.normalizeSelection(selectedPaths).sumOf { path ->
            val node = MediaFolderTree.findNode(root, path) ?: return@sumOf 0L
            sumSubtreeSize(node)
        }
    }

    /** 0 与负数返回 "0 B"；不足 1024 B 取整数 B；KB/MB/GB 保留 1 位小数并去除尾部 .0。 */
    fun formatSelectionSize(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        if (bytes < 1024L) return "$bytes B"
        var scaled = bytes / 1024.0
        var unitIndex = 0
        while (unitIndex < UNITS.lastIndex && scaled >= 1023.95) {
            scaled /= 1024.0
            unitIndex += 1
        }
        val tenths = (scaled * 10.0).roundToLong()
        val number = if (tenths % 10L == 0L) {
            (tenths / 10L).toString()
        } else {
            "${tenths / 10L}.${tenths % 10L}"
        }
        return "$number ${UNITS[unitIndex]}"
    }

    private fun sumSubtreeSize(node: ImportFolderTreeNode): Long {
        var total = 0L
        for (media in node.directMedia) {
            total += media.sizeBytes.coerceAtLeast(0L)
        }
        for (child in node.children) {
            total += sumSubtreeSize(child)
        }
        return total
    }
}
