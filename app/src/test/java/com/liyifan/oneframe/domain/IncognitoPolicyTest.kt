/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.IncognitoPolicy
[OUTPUT]: 导出 IncognitoPolicyTest（无痕播放进度落盘、位置记录、最近播放更新与页面标识判定测试，5 个用例）
[POS]: domain 层无痕播放纯规则的单元测试。锁定开启无痕播放后禁止一切进度写入、最近播放更新并显示标识，关闭时保持原有落盘行为。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IncognitoPolicyTest {
    @Test
    fun persist_progress_is_allowed_only_when_not_incognito() {
        assertTrue(IncognitoPolicy.shouldPersistProgress(isIncognito = false))
        assertFalse(IncognitoPolicy.shouldPersistProgress(isIncognito = true))
    }

    @Test
    fun record_position_requires_non_incognito_and_positive_duration() {
        assertTrue(IncognitoPolicy.shouldRecordPosition(isIncognito = false, durationMs = 60_000L))
        assertFalse(IncognitoPolicy.shouldRecordPosition(isIncognito = true, durationMs = 60_000L))
        assertFalse(IncognitoPolicy.shouldRecordPosition(isIncognito = false, durationMs = 0L))
        assertFalse(IncognitoPolicy.shouldRecordPosition(isIncognito = false, durationMs = -1L))
    }

    @Test
    fun recent_played_is_updated_only_when_not_incognito() {
        assertTrue(IncognitoPolicy.shouldUpdateRecentPlayed(isIncognito = false))
        assertFalse(IncognitoPolicy.shouldUpdateRecentPlayed(isIncognito = true))
    }

    @Test
    fun indicator_is_shown_only_when_incognito() {
        assertFalse(IncognitoPolicy.shouldShowIndicator(isIncognito = false))
        assertTrue(IncognitoPolicy.shouldShowIndicator(isIncognito = true))
    }

    @Test
    fun incognito_flag_is_consistent_across_all_rules() {
        val incognito = true
        assertFalse(IncognitoPolicy.shouldPersistProgress(incognito))
        assertFalse(IncognitoPolicy.shouldRecordPosition(incognito, 12_345L))
        assertFalse(IncognitoPolicy.shouldUpdateRecentPlayed(incognito))
        assertTrue(IncognitoPolicy.shouldShowIndicator(incognito))
    }
}
