/*
[INPUT]: 依赖 JUnit 4；依赖主源码 update.resolveSkippedVersionForCheck
[OUTPUT]: 导出 UpdateManualSkipPolicyTest（手动检查清除忽略版本、自动检查保留同版本忽略的纯规则测试）
[POS]: update 层手动检查与忽略版本交互策略单元测试。锁定手动检查不再被存储的忽略版本拦截，后台与前台自动检查继续尊重忽略版本。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UpdateManualSkipPolicyTest {
    @Test
    fun manual_check_ignores_skipped_version() {
        assertNull(
            resolveSkippedVersionForCheck(
                storedSkippedVersion = "1.2.0",
                latestVersion = "1.2.0",
                manual = true,
            ),
        )
    }

    @Test
    fun automatic_check_respects_skipped_version_for_same_latest() {
        assertEquals(
            "1.2.0",
            resolveSkippedVersionForCheck(
                storedSkippedVersion = "1.2.0",
                latestVersion = "1.2.0",
                manual = false,
            ),
        )
    }

    @Test
    fun automatic_check_clears_skip_when_newer_version_is_released() {
        assertNull(
            resolveSkippedVersionForCheck(
                storedSkippedVersion = "1.2.0",
                latestVersion = "1.3.0",
                manual = false,
            ),
        )
    }
}
