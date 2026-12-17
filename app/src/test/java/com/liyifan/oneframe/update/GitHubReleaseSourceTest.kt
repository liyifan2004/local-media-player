/*
[INPUT]: 依赖 JUnit 4；依赖主源码 update.GitHubReleaseSource.parseLatestReleaseLocation 与 ReleaseInfo
[OUTPUT]: 导出 GitHubReleaseSourceTest（绝对/相对 Location 解析、URL 编码标签、查询与片段裁剪、无 tag 或空 tag 返回 null、资产与发布页地址构造、tag 规范化）
[POS]: update 包更新信息源纯解析逻辑的 JVM 单元测试，覆盖自动更新检查首步的 302 Location 解析规则。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GitHubReleaseSourceTest {
    @Test
    fun parses_absolute_location_with_version_tag() {
        val release = GitHubReleaseSource.parseLatestReleaseLocation(
            "https://github.com/liyifan2004/oneframe-player/releases/tag/v0.9.2",
        )
        assertEquals("0.9.2", release?.versionName)
        assertEquals("v0.9.2", release?.tagName)
        assertEquals(
            "https://github.com/liyifan2004/oneframe-player/releases/download/v0.9.2/app-release.apk",
            release?.apkUrl,
        )
        assertEquals(
            "https://github.com/liyifan2004/oneframe-player/releases/tag/v0.9.2",
            release?.releaseUrl,
        )
    }

    @Test
    fun parses_relative_location_and_custom_repository() {
        val release = GitHubReleaseSource.parseLatestReleaseLocation(
            location = "/owner/repo/releases/tag/v1.2.3",
            repository = "owner/repo",
        )
        assertEquals("1.2.3", release?.versionName)
        assertEquals("https://github.com/owner/repo/releases/download/v1.2.3/app-release.apk", release?.apkUrl)
    }

    @Test
    fun decodes_url_encoded_tag_and_strips_query_and_fragment() {
        val release = GitHubReleaseSource.parseLatestReleaseLocation(
            "https://github.com/o/r/releases/tag/v0.9.0%2Bbeta?source=redirect#notes",
        )
        assertEquals("v0.9.0+beta", release?.tagName)
        assertEquals("0.9.0+beta", release?.versionName)
    }

    @Test
    fun returns_null_when_location_has_no_tag_or_empty_tag() {
        assertNull(GitHubReleaseSource.parseLatestReleaseLocation("https://github.com/o/r/releases"))
        assertNull(GitHubReleaseSource.parseLatestReleaseLocation("https://github.com/o/r/releases/tag/"))
        assertNull(GitHubReleaseSource.parseLatestReleaseLocation("https://github.com/o/r/releases/tag/?x=1#top"))
        assertNull(GitHubReleaseSource.parseLatestReleaseLocation(""))
    }

    @Test
    fun normalizes_release_tag_without_v_prefix() {
        val release = GitHubReleaseSource.parseLatestReleaseLocation(
            "https://github.com/o/r/releases/tag/2.0.0",
        )
        assertEquals("2.0.0", release?.versionName)
        assertEquals("2.0.0", release?.tagName)
        assertEquals("app-release.apk", GitHubReleaseSource.APK_ASSET_NAME)
    }
}
