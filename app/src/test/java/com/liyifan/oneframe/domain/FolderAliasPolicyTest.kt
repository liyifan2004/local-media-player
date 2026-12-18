/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain（FolderAliasError、FolderAliasPolicy）
[OUTPUT]: 导出 FolderAliasPolicyTest（文件夹显示名称规范化、校验、文案、isRootFolder 与 displayName 回退测试）
[POS]: domain 层文件夹别名规则的单元测试。锁定空白折叠、中文与 Emoji、40 码点按码点计数、控制字符与斜杠拒绝、错误与成功文案及显示名回退。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import com.liyifan.oneframe.testing.DomainStringsTestRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class FolderAliasPolicyTest {
    @get:Rule
    val domainStringsRule = DomainStringsTestRule()

    @Test
    fun normalizeAlias_trims_and_collapses_whitespace() {
        assertEquals("我的 电影 收藏", FolderAliasPolicy.normalizeAlias("  我的\t电影\n\n收藏  "))
        assertEquals("A B C", FolderAliasPolicy.normalizeAlias("A\r\n B\t\tC"))
        assertEquals("", FolderAliasPolicy.normalizeAlias(""))
        assertEquals("", FolderAliasPolicy.normalizeAlias(" \t\n\r "))
    }

    @Test
    fun normalizeAlias_preserves_chinese_and_emoji_surrogate_pairs() {
        val emoji = "🎬"
        assertEquals("电影 $emoji 合集", FolderAliasPolicy.normalizeAlias("  电影   $emoji\t合集 "))
        assertEquals(emoji, FolderAliasPolicy.normalizeAlias(emoji))
        assertEquals(2, FolderAliasPolicy.normalizeAlias(emoji).length)
    }

    @Test
    fun validateAlias_rejects_blank_input_as_empty() {
        assertEquals(FolderAliasError.EMPTY, FolderAliasPolicy.validateAlias(""))
        assertEquals(FolderAliasError.EMPTY, FolderAliasPolicy.validateAlias(" \t\n "))
        assertEquals("显示名称不能为空", FolderAliasPolicy.aliasErrorMessage(FolderAliasError.EMPTY))
    }

    @Test
    fun validateAlias_counts_length_by_code_points_not_utf16_units() {
        val fortyEmoji = "🎬".repeat(40)
        val fortyOneEmoji = "🎬".repeat(41)
        assertEquals(80, FolderAliasPolicy.normalizeAlias(fortyEmoji).length)
        assertNull(FolderAliasPolicy.validateAlias(fortyEmoji))
        assertEquals(FolderAliasError.TOO_LONG, FolderAliasPolicy.validateAlias(fortyOneEmoji))
        assertEquals(
            "显示名称不能超过 40 个字",
            FolderAliasPolicy.aliasErrorMessage(FolderAliasError.TOO_LONG),
        )
    }

    @Test
    fun validateAlias_folds_newline_and_tabs_but_rejects_controls_and_slashes() {
        assertNull(FolderAliasPolicy.validateAlias("第一季\n第二部\t合集"))
        assertEquals(FolderAliasError.INVALID_CHARACTER, FolderAliasPolicy.validateAlias("bad\u0000name"))
        assertEquals(FolderAliasError.INVALID_CHARACTER, FolderAliasPolicy.validateAlias("Movies/Anime"))
        assertEquals(FolderAliasError.INVALID_CHARACTER, FolderAliasPolicy.validateAlias("Movies\\Anime"))
        assertEquals(
            "显示名称不能包含控制字符或斜杠",
            FolderAliasPolicy.aliasErrorMessage(FolderAliasError.INVALID_CHARACTER),
        )
    }

    @Test
    fun validateAlias_treats_only_whitespace_as_empty_before_length_check() {
        assertEquals(
            FolderAliasError.EMPTY,
            FolderAliasPolicy.validateAlias("   " + " ".repeat(60)),
        )
    }

    @Test
    fun displayName_prefers_normalized_stored_name() {
        assertEquals(
            "我的 电影",
            FolderAliasPolicy.displayName("  我的\t电影  ", "Movies/Anime"),
        )
    }

    @Test
    fun displayName_falls_back_to_source_path_leaf() {
        assertEquals("Anime", FolderAliasPolicy.displayName("   ", "Movies/Anime"))
        assertEquals("Anime", FolderAliasPolicy.displayName("", "Movies/Anime/"))
        assertEquals("Anime", FolderAliasPolicy.displayName("", "/Movies/Anime/"))
        assertEquals("Movies", FolderAliasPolicy.displayName("", "Movies"))
    }

    @Test
    fun displayName_falls_back_to_unnamed_folder_when_path_is_blank() {
        assertEquals(FolderAliasPolicy.FALLBACK_NAME, FolderAliasPolicy.displayName("", ""))
        assertEquals(FolderAliasPolicy.FALLBACK_NAME, FolderAliasPolicy.displayName("  ", " / "))
        assertEquals("未命名文件夹", FolderAliasPolicy.displayName("", "   "))
    }

    @Test
    fun renameSuccessMessage_uses_normalized_alias() {
        assertEquals(
            "已重命名为「我的 电影」",
            FolderAliasPolicy.renameSuccessMessage("  我的   电影  "),
        )
    }

    @Test
    fun isRootFolder_detects_blank_or_slash_only_paths() {
        org.junit.Assert.assertTrue(FolderAliasPolicy.isRootFolder(""))
        org.junit.Assert.assertTrue(FolderAliasPolicy.isRootFolder("   "))
        org.junit.Assert.assertTrue(FolderAliasPolicy.isRootFolder("/"))
        org.junit.Assert.assertFalse(FolderAliasPolicy.isRootFolder("Movies"))
        org.junit.Assert.assertFalse(FolderAliasPolicy.isRootFolder("/Movies"))
    }

    @Test
    fun displayName_uses_localized_fallback_name_when_path_is_blank() {
        assertEquals(
            "Untitled folder",
            FolderAliasPolicy.displayName("", "", fallbackName = "Untitled folder"),
        )
        assertEquals(
            FolderAliasPolicy.FALLBACK_NAME,
            FolderAliasPolicy.displayName("", ""),
        )
    }
}
