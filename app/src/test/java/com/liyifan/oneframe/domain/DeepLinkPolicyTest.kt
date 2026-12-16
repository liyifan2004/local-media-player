/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain（DeepLinkPolicy、DeepLinkTarget）
[OUTPUT]: 导出 DeepLinkPolicyTest（oneframe:// 深链解析、媒体/目录 id 校验、path 查询解码与编码、非法 URI 拒绝测试）
[POS]: domain 层应用内 Deep Link 纯规则的单元测试。锁定 scheme/host 白名单、正整数 id、trailing slash 宽容、path 长度控制字符校验与编解码往返。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeepLinkPolicyTest {
    @Test
    fun parseDeepLink_player_accepts_positive_id() {
        assertEquals(DeepLinkTarget.Player(42L), DeepLinkPolicy.parseDeepLink("oneframe://player/42"))
        assertEquals(DeepLinkTarget.Player(1L), DeepLinkPolicy.parseDeepLink("oneframe://player/1"))
        assertEquals(DeepLinkTarget.Player(42L), DeepLinkPolicy.parseDeepLink("oneframe://player/42/"))
        assertEquals(DeepLinkTarget.Player(42L), DeepLinkPolicy.parseDeepLink("oneframe://player/42?ignored=1"))
    }

    @Test
    fun parseDeepLink_accepts_case_insensitive_scheme_and_host() {
        assertEquals(DeepLinkTarget.Player(7L), DeepLinkPolicy.parseDeepLink("OneFrame://PLAYER/7"))
        assertEquals(
            DeepLinkTarget.Folder(3L, "a"),
            DeepLinkPolicy.parseDeepLink("ONEFRAME://Folder/3?path=a"),
        )
    }

    @Test
    fun parseDeepLink_folder_without_path_defaults_empty() {
        assertEquals(DeepLinkTarget.Folder(5L), DeepLinkPolicy.parseDeepLink("oneframe://folder/5"))
        assertEquals(DeepLinkTarget.Folder(5L, ""), DeepLinkPolicy.parseDeepLink("oneframe://folder/5/"))
        assertEquals(DeepLinkTarget.Folder(5L, ""), DeepLinkPolicy.parseDeepLink("oneframe://folder/5?path="))
    }

    @Test
    fun parseDeepLink_folder_decodes_nested_chinese_and_space_path() {
        val raw = "oneframe://folder/9?path=" +
            "a%2Fb%2F%E4%B8%AD%E6%96%87%20%E7%9B%AE%E5%BD%95"
        assertEquals(
            DeepLinkTarget.Folder(9L, "a/b/中文 目录"),
            DeepLinkPolicy.parseDeepLink(raw),
        )
    }

    @Test
    fun parseDeepLink_folder_preserves_plus_and_ignores_other_params() {
        assertEquals(
            DeepLinkTarget.Folder(2L, "a+b"),
            DeepLinkPolicy.parseDeepLink("oneframe://folder/2?foo=bar&path=a+b&x=ok"),
        )
        assertEquals(
            DeepLinkTarget.Folder(2L, "a+b"),
            DeepLinkPolicy.parseDeepLink("oneframe://folder/2?path=a%2Bb"),
        )
        assertEquals(
            DeepLinkTarget.Folder(2L, "first"),
            DeepLinkPolicy.parseDeepLink("oneframe://folder/2?path=first&path=second"),
        )
    }

    @Test
    fun parseDeepLink_rejects_null_empty_and_other_schemes() {
        assertNull(DeepLinkPolicy.parseDeepLink(null))
        assertNull(DeepLinkPolicy.parseDeepLink(""))
        assertNull(DeepLinkPolicy.parseDeepLink("   "))
        assertNull(DeepLinkPolicy.parseDeepLink("https://player/42"))
        assertNull(DeepLinkPolicy.parseDeepLink("http://folder/5"))
        assertNull(DeepLinkPolicy.parseDeepLink("oneframe2://player/42"))
    }

    @Test
    fun parseDeepLink_rejects_unknown_host_and_missing_id() {
        assertNull(DeepLinkPolicy.parseDeepLink("oneframe://settings"))
        assertNull(DeepLinkPolicy.parseDeepLink("oneframe://player"))
        assertNull(DeepLinkPolicy.parseDeepLink("oneframe://player/"))
        assertNull(DeepLinkPolicy.parseDeepLink("oneframe://folder"))
        assertNull(DeepLinkPolicy.parseDeepLink("oneframe:///player/5"))
    }

    @Test
    fun parseDeepLink_rejects_invalid_ids() {
        assertNull(DeepLinkPolicy.parseDeepLink("oneframe://player/0"))
        assertNull(DeepLinkPolicy.parseDeepLink("oneframe://player/-1"))
        assertNull(DeepLinkPolicy.parseDeepLink("oneframe://player/+1"))
        assertNull(DeepLinkPolicy.parseDeepLink("oneframe://player/abc"))
        assertNull(DeepLinkPolicy.parseDeepLink("oneframe://player/1/2"))
        assertNull(DeepLinkPolicy.parseDeepLink("oneframe://player/%35"))
        assertNull(DeepLinkPolicy.parseDeepLink("oneframe://player/99999999999999999999"))
        assertNull(DeepLinkPolicy.parseDeepLink("oneframe://folder/0?path=a"))
        assertNull(DeepLinkPolicy.parseDeepLink("oneframe://folder/1/2"))
    }

    @Test
    fun parseDeepLink_rejects_userinfo_port_fragment_and_malformed_uri() {
        assertNull(DeepLinkPolicy.parseDeepLink("oneframe://user@player/5"))
        assertNull(DeepLinkPolicy.parseDeepLink("oneframe://player:8080/5"))
        assertNull(DeepLinkPolicy.parseDeepLink("oneframe://player/5#frag"))
        assertNull(DeepLinkPolicy.parseDeepLink("oneframe://folder/3?path=a b"))
        assertNull(DeepLinkPolicy.parseDeepLink("oneframe://folder/3?path=%"))
        assertNull(DeepLinkPolicy.parseDeepLink("oneframe://folder/3?path=%ZZ"))
        assertNull(DeepLinkPolicy.parseDeepLink("oneframe://folder/3?path=%E4"))
    }

    @Test
    fun parseDeepLink_rejects_control_characters_and_overlong_path() {
        assertNull(DeepLinkPolicy.parseDeepLink("oneframe://folder/3?path=a%0Ab"))
        assertNull(DeepLinkPolicy.parseDeepLink("oneframe://folder/3?path=a%00b"))
        val overlong = "a".repeat(DeepLinkPolicy.MAX_PATH_LENGTH + 1)
        assertNull(DeepLinkPolicy.parseDeepLink("oneframe://folder/3?path=$overlong"))
        val exact = "a".repeat(DeepLinkPolicy.MAX_PATH_LENGTH)
        assertEquals(
            DeepLinkTarget.Folder(3L, exact),
            DeepLinkPolicy.parseDeepLink("oneframe://folder/3?path=$exact"),
        )
    }

    @Test
    fun encodeFolderPath_round_trips_through_parseDeepLink() {
        val paths = listOf(
            "",
            "Movies",
            "a/b/c",
            "中文 目录/第二层",
            "plus+sign & percent% hash# q?",
        )
        for (path in paths) {
            val encoded = DeepLinkPolicy.encodeFolderPath(path)
            val target = DeepLinkPolicy.parseDeepLink("oneframe://folder/8?path=$encoded")
            assertEquals(DeepLinkTarget.Folder(8L, path), target)
        }
    }

    @Test
    fun encodeFolderPath_encodes_slashes_and_spaces() {
        assertEquals("a%2Fb%20c", DeepLinkPolicy.encodeFolderPath("a/b c"))
        assertEquals("A-z_0.9~", DeepLinkPolicy.encodeFolderPath("A-z_0.9~"))
        assertEquals("%E4%B8%AD", DeepLinkPolicy.encodeFolderPath("中"))
    }
}
