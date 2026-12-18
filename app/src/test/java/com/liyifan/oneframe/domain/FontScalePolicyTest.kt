/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.FontScaleOption、FontScalePolicy
[OUTPUT]: 导出 FontScalePolicyTest（四档字体选项存储键/标签/倍率、resolve/parse 合法值与非法值回退、storageKey/label 重载与主题倍率夹取测试）
[POS]: domain 层应用内字体大小纯规则的单元测试。锁定小 0.9 / 标准 1.0 / 大 1.15 / 超大 1.3 四档与默认回退 STANDARD，以及主题叠加倍率 0.8–1.4 的安全夹取。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Rule
import com.liyifan.oneframe.testing.DomainStringsTestRule
import org.junit.Assert.assertEquals
import org.junit.Test

class FontScalePolicyTest {
    @get:Rule
    val domainStringsRule = DomainStringsTestRule()

    @Test
    fun scale_options_expose_keys_labels_and_scales() {
        assertEquals(
            listOf(
                FontScaleOption.SMALL,
                FontScaleOption.STANDARD,
                FontScaleOption.LARGE,
                FontScaleOption.XLARGE,
            ),
            FontScalePolicy.scaleOptions,
        )
        assertEquals(listOf("small", "standard", "large", "xlarge"), FontScalePolicy.scaleOptions.map { it.storageKey })
        assertEquals(listOf("小", "标准", "大", "超大"), FontScalePolicy.scaleOptions.map { it.label })
        assertEquals(listOf(0.9f, 1.0f, 1.15f, 1.3f), FontScalePolicy.scaleOptions.map { it.scale })
        assertEquals(FontScaleOption.STANDARD, FontScalePolicy.DEFAULT_OPTION)
        assertEquals(1.0f, FontScalePolicy.DEFAULT_SCALE, 0.0001f)
    }

    @Test
    fun resolve_accepts_only_supported_scales_and_falls_back_to_standard() {
        assertEquals(FontScaleOption.SMALL, FontScalePolicy.resolve(0.9f))
        assertEquals(FontScaleOption.STANDARD, FontScalePolicy.resolve(1.0f))
        assertEquals(FontScaleOption.LARGE, FontScalePolicy.resolve(1.15f))
        assertEquals(FontScaleOption.XLARGE, FontScalePolicy.resolve(1.3f))
        assertEquals(FontScaleOption.STANDARD, FontScalePolicy.resolve(0.9f + 0.0005f))
        listOf(0f, 0.5f, 0.8f, 1.1f, 1.2f, 1.4f, 2f, -1f, Float.NaN, Float.POSITIVE_INFINITY).forEach { value ->
            assertEquals(FontScaleOption.STANDARD, FontScalePolicy.resolve(value))
        }
    }

    @Test
    fun parse_maps_storage_keys_and_falls_back_to_standard() {
        assertEquals(FontScaleOption.SMALL, FontScalePolicy.parse("small"))
        assertEquals(FontScaleOption.STANDARD, FontScalePolicy.parse("standard"))
        assertEquals(FontScaleOption.LARGE, FontScalePolicy.parse("large"))
        assertEquals(FontScaleOption.XLARGE, FontScalePolicy.parse("xlarge"))
        listOf(null, "", "huge", "SMALL", "1.3").forEach { raw ->
            assertEquals(FontScaleOption.STANDARD, FontScalePolicy.parse(raw))
        }
    }

    @Test
    fun storage_key_and_label_helpers_resolve_invalid_scales() {
        assertEquals("small", FontScalePolicy.storageKey(0.9f))
        assertEquals("xlarge", FontScalePolicy.storageKey(1.3f))
        assertEquals("standard", FontScalePolicy.storageKey(1.2f))
        assertEquals("large", FontScalePolicy.storageKey(FontScaleOption.LARGE))
        assertEquals("大", FontScalePolicy.label(1.15f))
        assertEquals("标准", FontScalePolicy.label(Float.NaN))
        assertEquals("超大", FontScalePolicy.label(FontScaleOption.XLARGE))
    }

    @Test
    fun clamped_theme_scale_stays_within_safe_range() {
        assertEquals(0.8f, FontScalePolicy.clampedThemeScale(0.1f), 0.0001f)
        assertEquals(1.4f, FontScalePolicy.clampedThemeScale(5f), 0.0001f)
        assertEquals(1.3f, FontScalePolicy.clampedThemeScale(1.3f), 0.0001f)
        assertEquals(1.0f, FontScalePolicy.clampedThemeScale(Float.NaN), 0.0001f)
        assertEquals(1.0f, FontScalePolicy.clampedThemeScale(Float.POSITIVE_INFINITY), 0.0001f)
    }
}
