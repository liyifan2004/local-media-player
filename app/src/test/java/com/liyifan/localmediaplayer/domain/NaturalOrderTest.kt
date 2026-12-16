/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.NaturalOrder
[OUTPUT]: 导出 NaturalOrderTest（自然排序规则测试）
[POS]: domain 层排序规则的单元测试。锁定数字段按数值排序、大小写不敏感与前导零处理。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class NaturalOrderTest {
    @Test
    fun sorts_numeric_segments_numerically() {
        val sorted = listOf("ep10.mp4", "ep2.mp4", "ep1.mp4").sortedWith(NaturalOrder)
        assertEquals(listOf("ep1.mp4", "ep2.mp4", "ep10.mp4"), sorted)
    }

    @Test
    fun ignores_letter_case() {
        val sorted = listOf("beta.mp4", "Alpha.mp4").sortedWith(NaturalOrder)
        assertEquals(listOf("Alpha.mp4", "beta.mp4"), sorted)
    }

    @Test
    fun handles_leading_zeros_and_large_numbers() {
        assertEquals(0, NaturalOrder.compare("ep02.mp4", "ep2.mp4"))
        assertEquals(-1, NaturalOrder.compare("ep2.mp4", "ep10.mp4"))
        assertEquals(-1, NaturalOrder.compare("ep99999999999999999999.mp4", "ep100000000000000000000.mp4"))
    }
}
