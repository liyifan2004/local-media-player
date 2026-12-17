/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；依赖 data.MediaAccessPermissionPolicy 与主源码 data/MediaAccessChecker.kt、ui/importflow/MediaPermissions.kt
[OUTPUT]: 导出 MediaAccessPermissionPolicyTest（Android 8–14 SDK 分支、Android 14 部分视频授权计入视频可读、完整授权与扫描预检判定纯规则测试及调用方委托源码门禁）
[POS]: test/data 的媒体读取权限纯规则测试。锁定 API 34 部分视频授权 READ_MEDIA_VISUAL_USER_SELECTED 不再导致失效媒体扫描权限预检恒为 false。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaAccessPermissionPolicyTest {
    private fun granted(vararg permissions: String): (String) -> Boolean {
        val grantedSet = permissions.toSet()
        return { permission -> permission in grantedSet }
    }

    @Test
    fun android14_partial_visual_selection_counts_as_video_access_for_scan_preflight() {
        val partialAndAudio = granted(
            MediaAccessPermissionPolicy.READ_MEDIA_VISUAL_USER_SELECTED,
            MediaAccessPermissionPolicy.READ_MEDIA_AUDIO,
        )
        assertTrue(
            MediaAccessPermissionPolicy.hasVisualReadAccess(34, partialAndAudio),
        )
        assertTrue(
            MediaAccessPermissionPolicy.hasRequiredMediaReadAccess(34, partialAndAudio),
        )
        assertFalse(
            "Android 14 部分授权不得被判为完整授权",
            MediaAccessPermissionPolicy.hasFullMediaReadAccess(34, partialAndAudio),
        )
        assertFalse(
            MediaAccessPermissionPolicy.hasRequiredMediaReadAccess(
                34,
                granted(MediaAccessPermissionPolicy.READ_MEDIA_VISUAL_USER_SELECTED),
            ),
        )
    }

    @Test
    fun android13_and_14_require_video_and_audio_for_full_access() {
        val full = granted(
            MediaAccessPermissionPolicy.READ_MEDIA_VIDEO,
            MediaAccessPermissionPolicy.READ_MEDIA_AUDIO,
        )
        assertTrue(MediaAccessPermissionPolicy.hasFullMediaReadAccess(33, full))
        assertTrue(MediaAccessPermissionPolicy.hasRequiredMediaReadAccess(33, full))
        assertTrue(MediaAccessPermissionPolicy.hasFullMediaReadAccess(34, full))
        assertTrue(MediaAccessPermissionPolicy.hasRequiredMediaReadAccess(34, full))

        val videoOnly = granted(MediaAccessPermissionPolicy.READ_MEDIA_VIDEO)
        assertFalse(MediaAccessPermissionPolicy.hasAudioReadAccess(33, videoOnly))
        assertFalse(MediaAccessPermissionPolicy.hasRequiredMediaReadAccess(33, videoOnly))
        assertFalse(MediaAccessPermissionPolicy.hasRequiredMediaReadAccess(34, videoOnly))
        assertFalse(MediaAccessPermissionPolicy.hasFullMediaReadAccess(34, videoOnly))

        val audioOnly = granted(MediaAccessPermissionPolicy.READ_MEDIA_AUDIO)
        assertFalse(MediaAccessPermissionPolicy.hasVisualReadAccess(34, audioOnly))
        assertFalse(MediaAccessPermissionPolicy.hasRequiredMediaReadAccess(34, audioOnly))
    }

    @Test
    fun visual_user_selected_is_ignored_before_android14() {
        val partialOnly = granted(MediaAccessPermissionPolicy.READ_MEDIA_VISUAL_USER_SELECTED)
        assertFalse(MediaAccessPermissionPolicy.hasVisualReadAccess(33, partialOnly))
        assertFalse(MediaAccessPermissionPolicy.hasVisualReadAccess(32, partialOnly))
        assertFalse(MediaAccessPermissionPolicy.hasRequiredMediaReadAccess(33, partialOnly))
    }

    @Test
    fun legacy_sdk_checks_external_storage_only() {
        val legacyGranted = granted(MediaAccessPermissionPolicy.READ_EXTERNAL_STORAGE)
        assertTrue(MediaAccessPermissionPolicy.hasVisualReadAccess(32, legacyGranted))
        assertTrue(MediaAccessPermissionPolicy.hasAudioReadAccess(32, legacyGranted))
        assertTrue(MediaAccessPermissionPolicy.hasRequiredMediaReadAccess(32, legacyGranted))
        assertTrue(MediaAccessPermissionPolicy.hasFullMediaReadAccess(32, legacyGranted))
        assertFalse(MediaAccessPermissionPolicy.hasRequiredMediaReadAccess(32, granted()))
        assertFalse(
            MediaAccessPermissionPolicy.hasRequiredMediaReadAccess(
                32,
                granted(MediaAccessPermissionPolicy.READ_MEDIA_VIDEO, MediaAccessPermissionPolicy.READ_MEDIA_AUDIO),
            ),
        )
    }

    @Test
    fun callers_delegate_to_policy_and_keep_partial_visual_branch() {
        val workingDir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        val mainJavaDir = KotlinSourceScanner.resolveMainJavaDir(workingDir)
        fun code(path: String): String = KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
            .readText(Charsets.UTF_8)

        val checker = code("data/MediaAccessChecker.kt")
        assertTrue(
            "MediaAccessChecker 必须委托 MediaAccessPermissionPolicy 预检",
            checker.contains("MediaAccessPermissionPolicy.hasRequiredMediaReadAccess(Build.VERSION.SDK_INT)"),
        )
        val permissions = code("ui/importflow/MediaPermissions.kt")
        assertTrue(
            "MediaPermissions 视频/音频/完整授权必须委托纯策略",
            permissions.contains("MediaAccessPermissionPolicy.hasVisualReadAccess(Build.VERSION.SDK_INT)") &&
                permissions.contains("MediaAccessPermissionPolicy.hasAudioReadAccess(Build.VERSION.SDK_INT)") &&
                permissions.contains("MediaAccessPermissionPolicy.hasFullMediaReadAccess(Build.VERSION.SDK_INT)"),
        )
        assertTrue(
            "部分视频授权判断必须使用 READ_MEDIA_VISUAL_USER_SELECTED",
            permissions.contains("MediaAccessPermissionPolicy.READ_MEDIA_VISUAL_USER_SELECTED"),
        )
    }
}
