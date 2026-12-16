/*
[INPUT]: 依赖 JUnit 4 与主源码 update.GitHubReleaseSource.parseLatestReleaseLocation
[OUTPUT]: 导出 GitHubReleaseSourceTest（绝对 Location 解析、相对 Location 解析、无 tag 跳转返回 null 3 个仪器测试）
[POS]: androidTest 的更新源解析测试。验证 releases/latest 302 跳转地址到 ReleaseInfo 与固定 APK 下载地址的映射。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GitHubReleaseSourceTest {
    @Test
    fun parses_absolute_latest_redirect_location() {
        val release = GitHubReleaseSource.parseLatestReleaseLocation(
            "https://github.com/liyifan2004/local-media-player/releases/tag/v0.3.0",
        )
        assertEquals("0.3.0", release?.versionName)
        assertEquals("v0.3.0", release?.tagName)
        assertEquals(
            "https://github.com/liyifan2004/local-media-player/releases/download/v0.3.0/app-release.apk",
            release?.apkUrl,
        )
    }

    @Test
    fun parses_relative_redirect_location_with_query() {
        val release = GitHubReleaseSource.parseLatestReleaseLocation(
            "/liyifan2004/local-media-player/releases/tag/v0.3.1?source=web",
        )
        assertEquals("0.3.1", release?.versionName)
        assertEquals("v0.3.1", release?.tagName)
    }

    @Test
    fun returns_null_when_location_has_no_release_tag() {
        assertNull(
            GitHubReleaseSource.parseLatestReleaseLocation(
                "https://github.com/liyifan2004/local-media-player/releases",
            ),
        )
        assertNull(GitHubReleaseSource.parseLatestReleaseLocation(""))
    }
}
