/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.AppVersion
[OUTPUT]: 导出 AppVersionTest（标签规范化、语义版本比较与非法输入回退 7 个用例）
[POS]: domain 层版本比较规则的单元测试。锁定 v 前缀、缺失补零、多位数字段、预发布后缀与非法输入的行为。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppVersionTest {
    @Test
    fun normalize_tag_strips_v_prefix_and_whitespace() {
        assertEquals("0.2.0", AppVersion.normalizeTag(" v0.2.0 "))
        assertEquals("0.2.0", AppVersion.normalizeTag("V0.2.0"))
        assertEquals("1.0.0", AppVersion.normalizeTag("1.0.0"))
    }

    @Test
    fun same_version_is_not_newer() {
        assertFalse(AppVersion.isNewer("0.2.0", "0.2.0"))
        assertFalse(AppVersion.isNewer("v0.2.0", "0.2.0"))
    }

    @Test
    fun patch_and_minor_increases_are_newer() {
        assertTrue(AppVersion.isNewer("0.2.1", "0.2.0"))
        assertTrue(AppVersion.isNewer("v0.3.0", "0.2.9"))
        assertTrue(AppVersion.isNewer("1.0.0", "0.9.9"))
    }

    @Test
    fun numeric_segments_compare_numerically_not_lexically() {
        assertTrue(AppVersion.isNewer("0.10.0", "0.9.0"))
        assertFalse(AppVersion.isNewer("0.9.0", "0.10.0"))
    }

    @Test
    fun missing_segments_default_to_zero() {
        assertTrue(AppVersion.isNewer("0.3", "0.2.9"))
        assertFalse(AppVersion.isNewer("0.2", "0.2.0"))
    }

    @Test
    fun prerelease_suffix_is_ignored_for_numeric_comparison() {
        assertTrue(AppVersion.isNewer("0.3.0-beta.1", "0.2.0"))
        assertFalse(AppVersion.isNewer("0.2.0-beta.1", "0.2.0"))
    }

    @Test
    fun unparseable_versions_are_never_newer() {
        assertFalse(AppVersion.isNewer("latest", "0.2.0"))
        assertFalse(AppVersion.isNewer("0.2.0", "unknown"))
        assertFalse(AppVersion.isNewer("", "0.2.0"))
        assertFalse(AppVersion.isNewer("1.2.3.4", "0.2.0"))
    }
}
