/*
[INPUT]: 依赖 JUnit 4 与主源码 update.GitHubReleaseSource.parseLatestReleaseJson
[OUTPUT]: 导出 GitHubReleaseSourceTest（解析 APK 资产、缺少 APK 资产返回 null、缺少标签返回 null 3 个仪器测试）
[POS]: androidTest 的更新源解析测试。在 Android 运行时用 org.json 验证 GitHub Releases API 响应到 ReleaseInfo 的映射。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GitHubReleaseSourceTest {
    @Test
    fun parses_latest_release_with_apk_asset() {
        val json = """
            {
              "tag_name": "v0.3.0",
              "html_url": "https://github.com/example/repo/releases/tag/v0.3.0",
              "body": "修复若干问题",
              "assets": [
                {"name": "checksums.txt", "browser_download_url": "https://example.com/checksums.txt"},
                {"name": "app-release.apk", "browser_download_url": "https://example.com/app-release.apk"}
              ]
            }
        """.trimIndent()
        val release = GitHubReleaseSource.parseLatestReleaseJson(json)
        assertEquals("0.3.0", release?.versionName)
        assertEquals("v0.3.0", release?.tagName)
        assertEquals("https://example.com/app-release.apk", release?.apkUrl)
        assertEquals("修复若干问题", release?.releaseNotes)
    }

    @Test
    fun returns_null_when_release_has_no_apk_asset() {
        val json = """
            {
              "tag_name": "v0.3.0",
              "assets": [
                {"name": "notes.txt", "browser_download_url": "https://example.com/notes.txt"}
              ]
            }
        """.trimIndent()
        assertNull(GitHubReleaseSource.parseLatestReleaseJson(json))
    }

    @Test
    fun returns_null_when_tag_is_missing() {
        assertNull(GitHubReleaseSource.parseLatestReleaseJson("""{"assets": []}"""))
    }
}
