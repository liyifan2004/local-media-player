/*
[INPUT]: 不依赖任何模块，仅使用 Kotlin 标准库
[OUTPUT]: 导出 NaturalOrder（文件名/文件夹名的自然排序比较器）
[POS]: domain 层的排序规则。数字段按数值大小比较（Ep2 排在 Ep10 前），字母不区分大小写。供导入树、目录浏览、续播与播放队列共用。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.domain

object NaturalOrder : Comparator<String> {
    override fun compare(first: String, second: String): Int {
        var firstIndex = 0
        var secondIndex = 0
        while (firstIndex < first.length && secondIndex < second.length) {
            val firstChar = first[firstIndex]
            val secondChar = second[secondIndex]
            if (firstChar.isDigit() && secondChar.isDigit()) {
                var firstEnd = firstIndex
                while (firstEnd < first.length && first[firstEnd].isDigit()) firstEnd++
                var secondEnd = secondIndex
                while (secondEnd < second.length && second[secondEnd].isDigit()) secondEnd++
                val firstNumber = first.substring(firstIndex, firstEnd).trimStart('0').ifEmpty { "0" }
                val secondNumber = second.substring(secondIndex, secondEnd).trimStart('0').ifEmpty { "0" }
                if (firstNumber.length != secondNumber.length) {
                    return firstNumber.length - secondNumber.length
                }
                val numberComparison = firstNumber.compareTo(secondNumber)
                if (numberComparison != 0) return numberComparison
                firstIndex = firstEnd
                secondIndex = secondEnd
            } else {
                val charComparison = firstChar.lowercaseChar().compareTo(secondChar.lowercaseChar())
                if (charComparison != 0) return charComparison
                firstIndex++
                secondIndex++
            }
        }
        return (first.length - firstIndex) - (second.length - secondIndex)
    }
}
