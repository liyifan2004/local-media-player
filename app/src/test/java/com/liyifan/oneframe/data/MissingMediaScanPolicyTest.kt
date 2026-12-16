/*
[INPUT]: 依赖 JUnit 4 断言与同包 shouldAbortForUnknownRatio、MissingMediaScanResult
[OUTPUT]: 导出 MissingMediaScanPolicyTest（无法判断比例安全中止阈值与结果模型默认值测试）
[POS]: data 层的失效媒体扫描纯规则 JVM 单元测试，验证无法判断超过半数才中止、半数及以下不中止。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MissingMediaScanPolicyTest {
    @Test
    fun empty_library_never_aborts() {
        assertFalse(shouldAbortForUnknownRatio(totalCount = 0, unknownCount = 0))
        assertFalse(shouldAbortForUnknownRatio(totalCount = 0, unknownCount = 1))
    }

    @Test
    fun aborts_when_unknown_is_more_than_half() {
        assertTrue(shouldAbortForUnknownRatio(totalCount = 1, unknownCount = 1))
        assertTrue(shouldAbortForUnknownRatio(totalCount = 3, unknownCount = 2))
        assertTrue(shouldAbortForUnknownRatio(totalCount = 10, unknownCount = 6))
    }

    @Test
    fun does_not_abort_when_unknown_is_half_or_less() {
        assertFalse(shouldAbortForUnknownRatio(totalCount = 2, unknownCount = 1))
        assertFalse(shouldAbortForUnknownRatio(totalCount = 4, unknownCount = 2))
        assertFalse(shouldAbortForUnknownRatio(totalCount = 10, unknownCount = 5))
        assertFalse(shouldAbortForUnknownRatio(totalCount = 10, unknownCount = 0))
    }

    @Test
    fun scan_result_aborted_flag_follows_abort_reason() {
        assertFalse(MissingMediaScanResult().aborted)
        assertTrue(
            MissingMediaScanResult(abortReason = MissingMediaAbortReason.PERMISSION_DENIED).aborted,
        )
        assertTrue(
            MissingMediaScanResult(abortReason = MissingMediaAbortReason.UNSUPPORTED).aborted,
        )
        assertNull(MissingMediaScanResult(missingIds = listOf(1L)).abortReason)
    }
}
