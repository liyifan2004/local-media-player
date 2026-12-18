/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；依赖 domain.MediaSortField、domain.SortDirection 与 ui.folder（FolderPreferences、FolderPreferencesCodec）；读取 ui/folder/FolderPreferences.kt
[OUTPUT]: 导出 FolderPreferencesTest（偏好默认值、枚举编解码往返、大小写与空白容忍、非法/未知/空值回退、网格模式解析、经 AppPreferences 惰性读写与构造期不读盘源码门禁）
[POS]: ui/folder 的单元测试。锁定 FolderPreferencesCodec 的存储格式与回退规则，保证未知或损坏的偏好值总是回退到名称升序与网格视图，并锁定 SharedPreferencesFolderPreferencesStore 经 AppPreferences 构造期不触发 getSharedPreferences 同步解析。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import com.liyifan.oneframe.domain.MediaSortField
import com.liyifan.oneframe.domain.SortDirection
import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class FolderPreferencesTest {
    @Test
    fun default_preferences_are_name_ascending_and_grid_mode() {
        val defaults = FolderPreferences()
        assertEquals(MediaSortField.NAME, defaults.sortField)
        assertEquals(SortDirection.ASC, defaults.sortDirection)
        assertTrue(defaults.gridMode)
    }

    @Test
    fun every_sort_field_round_trips_through_codec() {
        MediaSortField.entries.forEach { field ->
            val encoded = FolderPreferencesCodec.encodeSortField(field)
            assertEquals(field.name.lowercase(), encoded)
            assertEquals(field, FolderPreferencesCodec.parseSortField(encoded))
        }
    }

    @Test
    fun every_sort_direction_round_trips_through_codec() {
        SortDirection.entries.forEach { direction ->
            val encoded = FolderPreferencesCodec.encodeSortDirection(direction)
            assertEquals(direction.name.lowercase(), encoded)
            assertEquals(direction, FolderPreferencesCodec.parseSortDirection(encoded))
        }
    }

    @Test
    fun decode_round_trips_all_preference_combinations() {
        MediaSortField.entries.forEach { field ->
            SortDirection.entries.forEach { direction ->
                listOf(true, false).forEach { gridMode ->
                    val prefs = FolderPreferences(
                        sortField = field,
                        sortDirection = direction,
                        gridMode = gridMode,
                    )
                    val decoded = FolderPreferencesCodec.decode(
                        sortFieldRaw = FolderPreferencesCodec.encodeSortField(prefs.sortField),
                        sortDirectionRaw = FolderPreferencesCodec.encodeSortDirection(prefs.sortDirection),
                        gridModeRaw = prefs.gridMode,
                    )
                    assertEquals(prefs, decoded)
                }
            }
        }
    }

    @Test
    fun enum_parsing_ignores_case_and_surrounding_whitespace() {
        assertEquals(MediaSortField.ADDED_AT, FolderPreferencesCodec.parseSortField("ADDED_AT"))
        assertEquals(MediaSortField.ADDED_AT, FolderPreferencesCodec.parseSortField("  added_at \n"))
        assertEquals(MediaSortField.PROGRESS, FolderPreferencesCodec.parseSortField("PrOgReSs"))
        assertEquals(SortDirection.DESC, FolderPreferencesCodec.parseSortDirection("DESC"))
        assertEquals(SortDirection.DESC, FolderPreferencesCodec.parseSortDirection(" desc "))
    }

    @Test
    fun unknown_empty_null_and_malformed_values_fall_back_to_defaults() {
        val malformed = listOf("", "   ", "unknown", "name_extra", "名称排序", "NAME|DESC", "%%%", "\u0000")
        malformed.forEach { raw ->
            assertEquals(
                "sort field fallback for [$raw]",
                MediaSortField.NAME,
                FolderPreferencesCodec.parseSortField(raw),
            )
            assertEquals(
                "sort direction fallback for [$raw]",
                SortDirection.ASC,
                FolderPreferencesCodec.parseSortDirection(raw),
            )
        }
        assertEquals(MediaSortField.NAME, FolderPreferencesCodec.parseSortField(null))
        assertEquals(SortDirection.ASC, FolderPreferencesCodec.parseSortDirection(null))
    }

    @Test
    fun custom_default_is_used_when_value_is_invalid() {
        assertEquals(
            MediaSortField.DURATION,
            FolderPreferencesCodec.parseSortField("bogus", default = MediaSortField.DURATION),
        )
        assertEquals(
            SortDirection.DESC,
            FolderPreferencesCodec.parseSortDirection("bogus", default = SortDirection.DESC),
        )
    }

    @Test
    fun grid_mode_parsing_keeps_value_and_falls_back_when_missing() {
        assertTrue(FolderPreferencesCodec.parseGridMode(true))
        assertFalse(FolderPreferencesCodec.parseGridMode(false))
        assertTrue(FolderPreferencesCodec.parseGridMode(null))
        assertFalse(FolderPreferencesCodec.parseGridMode(null, default = false))
    }

    @Test
    fun decode_with_missing_keys_returns_defaults() {
        val decoded = FolderPreferencesCodec.decode(
            sortFieldRaw = null,
            sortDirectionRaw = null,
            gridModeRaw = null,
        )
        assertEquals(FolderPreferences(), decoded)
    }

    @Test
    fun shared_preferences_store_defers_handle_until_first_access() {
        val workingDir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        val mainJavaDir = KotlinSourceScanner.resolveMainJavaDir(workingDir)
        val sources = KotlinSourceScanner.kotlinSources(mainJavaDir).associateBy {
            KotlinSourceScanner.relativePath(it, mainJavaDir)
        }
        val source = KotlinSourceScanner.maskNonCode(
            sources.getValue("ui/folder/FolderPreferences.kt").readText(Charsets.UTF_8),
        )
        assertTrue(
            "SharedPreferencesFolderPreferencesStore 必须经 AppPreferences 惰性封装读写并保留测试注入构造",
            source.contains("AppPreferences(context, PREFERENCES_NAME, TAG)") &&
                source.contains("internal constructor(") &&
                source.contains("preferences: AppPreferences"),
        )
        assertFalse(
            "不得直接调用 getSharedPreferences 解析磁盘 XML",
            source.contains("getSharedPreferences("),
        )
        val appPreferences = KotlinSourceScanner.maskNonCode(
            sources.getValue("data/AppPreferences.kt").readText(Charsets.UTF_8),
        )
        assertTrue(
            "AppPreferences 必须经 lazy(SYNCHRONIZED) 在首次读写时才获取偏好文件",
            appPreferences.contains("private val file: PreferenceFile by lazy(LazyThreadSafetyMode.SYNCHRONIZED)") &&
                appPreferences.indexOf("private val file: PreferenceFile by lazy") in
                0 until appPreferences.indexOf("getSharedPreferences("),
        )
    }

    @Test
    fun decode_partially_corrupted_values_keeps_valid_keys() {
        val decoded = FolderPreferencesCodec.decode(
            sortFieldRaw = "size",
            sortDirectionRaw = "sideways",
            gridModeRaw = false,
        )
        assertEquals(FolderPreferences(sortField = MediaSortField.SIZE, sortDirection = SortDirection.ASC, gridMode = false), decoded)
    }
}
