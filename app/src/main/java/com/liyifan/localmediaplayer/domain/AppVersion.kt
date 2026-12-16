/*
[INPUT]: 不依赖任何模块，仅使用 Kotlin 标准库
[OUTPUT]: 导出 AppVersion（版本标签规范化与语义版本比较）
[POS]: domain 层的版本比较规则。update 包用于比较 GitHub Release 标签与当前应用版本，避免把同版本或旧版本识别为更新。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.domain

object AppVersion {
    /** 去掉标签前缀 v/V 与首尾空白，返回纯版本号。 */
    fun normalizeTag(tag: String): String =
        tag.trim().removePrefix("v").removePrefix("V")

    /** candidate 是否严格新于 current；任一方无法解析时返回 false。 */
    fun isNewer(candidate: String, current: String): Boolean {
        val candidateParts = parse(candidate) ?: return false
        val currentParts = parse(current) ?: return false
        for (index in 0 until 3) {
            if (candidateParts[index] != currentParts[index]) {
                return candidateParts[index] > currentParts[index]
            }
        }
        return false
    }

    private fun parse(raw: String): List<Int>? {
        val base = normalizeTag(raw).substringBefore('-').substringBefore('+')
        if (base.isEmpty()) return null
        val parts = base.split('.')
        if (parts.size > 3 || parts.any { it.isEmpty() || it.any { ch -> !ch.isDigit() } }) return null
        val numbers = parts.map { it.toIntOrNull() ?: return null }
        return List(3) { index -> numbers.getOrElse(index) { 0 } }
    }
}
