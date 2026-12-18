/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.PlayerOrientationOption、PlayerOrientationPolicy
[OUTPUT]: 导出 PlayerOrientationPolicyTest（三档方向选项存储键/标签、parse 忽略大小写与未知回退 AUTO、storageKey/label 辅助函数测试）
[POS]: domain 层播放器屏幕方向纯规则的单元测试。锁定 auto/landscape/portrait 存储键、中文标签与默认回退 AUTO，不依赖 Android ActivityInfo。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import com.liyifan.oneframe.testing.DomainStringsTestRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PlayerOrientationPolicyTest {
    @get:Rule
    val domainStringsRule = DomainStringsTestRule()

    @Test
    fun options_expose_storage_keys_and_labels() {
        assertEquals(
            listOf(
                PlayerOrientationOption.AUTO,
                PlayerOrientationOption.LANDSCAPE,
                PlayerOrientationOption.PORTRAIT,
            ),
            PlayerOrientationPolicy.options,
        )
        assertEquals(
            listOf("auto", "landscape", "portrait"),
            PlayerOrientationPolicy.options.map { it.storageKey },
        )
        assertEquals(
            listOf("跟随系统", "锁定横屏", "锁定竖屏"),
            PlayerOrientationPolicy.options.map { it.label },
        )
        assertEquals(PlayerOrientationOption.AUTO, PlayerOrientationPolicy.DEFAULT_OPTION)
    }

    @Test
    fun parse_accepts_known_keys_ignoring_case_and_falls_back_to_auto() {
        assertEquals(PlayerOrientationOption.AUTO, PlayerOrientationPolicy.parse("auto"))
        assertEquals(PlayerOrientationOption.LANDSCAPE, PlayerOrientationPolicy.parse("landscape"))
        assertEquals(PlayerOrientationOption.PORTRAIT, PlayerOrientationPolicy.parse("portrait"))
        assertEquals(PlayerOrientationOption.LANDSCAPE, PlayerOrientationPolicy.parse("LANDSCAPE"))
        assertEquals(PlayerOrientationOption.PORTRAIT, PlayerOrientationPolicy.parse("Portrait"))
        assertEquals(PlayerOrientationOption.AUTO, PlayerOrientationPolicy.parse("AUTO"))
        listOf(null, "", "bogus", "landscape_portrait", "1").forEach { raw ->
            assertEquals(PlayerOrientationOption.AUTO, PlayerOrientationPolicy.parse(raw))
        }
    }

    @Test
    fun storage_key_and_label_helpers_read_option_fields() {
        PlayerOrientationPolicy.options.forEach { option ->
            assertEquals(option.storageKey, PlayerOrientationPolicy.storageKey(option))
            assertEquals(option.label, PlayerOrientationPolicy.label(option))
        }
        assertEquals("跟随系统", PlayerOrientationPolicy.label(PlayerOrientationOption.AUTO))
        assertEquals("锁定横屏", PlayerOrientationPolicy.label(PlayerOrientationOption.LANDSCAPE))
        assertEquals("锁定竖屏", PlayerOrientationPolicy.label(PlayerOrientationOption.PORTRAIT))
    }
}
