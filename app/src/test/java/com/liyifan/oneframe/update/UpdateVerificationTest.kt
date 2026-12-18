/*
[INPUT]: 依赖 JUnit 4；依赖主源码 update.UpdateVerification
[OUTPUT]: 导出 UpdateVerificationTest（下载域名白名单、SHA-256 向量与更新目录路径校验测试）
[POS]: update 层安全校验纯函数测试。锁定仅允许 GitHub HTTPS 下载地址、证书摘要算法与 APK 路径边界。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class UpdateVerificationTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun allowed_https_github_and_githubusercontent_hosts() {
        assertTrue(
            UpdateVerification.isAllowedDownloadUrl(
                "https://github.com/liyifan2004/oneframe-player/releases/download/v0.4.0/app-release.apk",
            ),
        )
        assertTrue(
            UpdateVerification.isAllowedDownloadUrl(
                "https://release-assets.githubusercontent.com/github-production-release-asset/app.apk",
            ),
        )
        assertTrue(
            UpdateVerification.isAllowedDownloadUrl(
                "https://objects.githubusercontent.com/oneframe.apk",
            ),
        )
        assertTrue(UpdateVerification.isAllowedDownloadUrl("https://GITHUB.COM/owner/repo/app.apk"))
    }

    @Test
    fun rejects_non_https_and_foreign_hosts() {
        assertFalse(UpdateVerification.isAllowedDownloadUrl("http://github.com/owner/repo/app.apk"))
        assertFalse(UpdateVerification.isAllowedDownloadUrl("ftp://github.com/owner/repo/app.apk"))
        assertFalse(UpdateVerification.isAllowedDownloadUrl("https://github.com.evil.com/app.apk"))
        assertFalse(UpdateVerification.isAllowedDownloadUrl("https://evilgithub.com/app.apk"))
        assertFalse(UpdateVerification.isAllowedDownloadUrl("https://githubusercontent.com/app.apk"))
        assertFalse(UpdateVerification.isAllowedDownloadUrl("https://sub.github.com/app.apk"))
        assertFalse(UpdateVerification.isAllowedDownloadUrl("https://evil.com/releases/app.apk"))
    }

    @Test
    fun rejects_malformed_and_relative_urls() {
        assertFalse(UpdateVerification.isAllowedDownloadUrl(""))
        assertFalse(UpdateVerification.isAllowedDownloadUrl("not a url"))
        assertFalse(UpdateVerification.isAllowedDownloadUrl("/owner/repo/releases/app.apk"))
        assertFalse(UpdateVerification.isAllowedDownloadUrl("https://"))
    }

    @Test
    fun sha256_matches_known_vectors() {
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            UpdateVerification.sha256Hex("abc".toByteArray()),
        )
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            UpdateVerification.sha256Hex(ByteArray(0)),
        )
    }

    @Test
    fun path_inside_updates_dir_accepts_nested_apk() {
        val updatesDir = tempFolder.newFolder("updates")
        val apk = File(updatesDir, "update-0.4.0.apk").apply { writeText("apk") }
        assertTrue(UpdateVerification.isPathInsideUpdatesDir(updatesDir, apk))
        val nested = File(File(updatesDir, "nested"), "update.apk").apply {
            parentFile?.mkdirs()
            writeText("apk")
        }
        assertTrue(UpdateVerification.isPathInsideUpdatesDir(updatesDir, nested))
    }

    @Test
    fun path_outside_or_prefix_collision_rejected() {
        val updatesDir = tempFolder.newFolder("updates")
        val dataDir = tempFolder.newFolder("data")
        val outsideFile = File(dataDir, "update.apk").apply { writeText("apk") }
        assertFalse(UpdateVerification.isPathInsideUpdatesDir(updatesDir, outsideFile))

        val siblingDir = tempFolder.newFolder("updates-evil")
        val siblingFile = File(siblingDir, "update.apk").apply { writeText("apk") }
        assertFalse(UpdateVerification.isPathInsideUpdatesDir(updatesDir, siblingFile))
    }

    @Test
    fun dot_dot_escape_and_directory_itself_rejected() {
        val updatesDir = tempFolder.newFolder("updates")
        val escaped = File(updatesDir, "../escape.apk")
        assertFalse(UpdateVerification.isPathInsideUpdatesDir(updatesDir, escaped))
        assertFalse(UpdateVerification.isPathInsideUpdatesDir(updatesDir, updatesDir))
    }
}
