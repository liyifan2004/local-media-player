/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取主源码 data/SubtitleCandidateScanner.kt、data 字幕/歌词关联存储、ui/player 的 PlayerScreen.kt、PlayerExternalSubtitle.kt 与 PlayerLyrics.kt
[OUTPUT]: 导出 PlayerSubtitleAutoMatchWiringTest（扫描 IO 与 MediaStore 列及平台能力门禁、播放页存储根相对目录接线、字幕/歌词自动匹配与 HUD 去重门禁、用户关闭/手动移除不被覆盖、手动移除记录关闭标记、无新字符串资源）
[POS]: test/ui/player 的同目录同名外挂字幕/歌词自动匹配结构门禁。锁定扫描与自动匹配在 IO 线程经共享目录坐标构造 MediaStore RELATIVE_PATH/DISPLAY_NAME 查询并受 API ≤ 29 平台能力门禁保护、播放页经文件夹 sourcePath+item.parentPath 合成存储根相对目录、自动附加遵循 forceSelect=false 与用户偏好/关闭标记、引擎已附加同字幕或已展示同歌词时旋转重建不重复弹 HUD 且不新增用户可见文案。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerSubtitleAutoMatchWiringTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun rawSource(relativePath: String): String {
        val file = File(mainJavaDir, "com/liyifan/oneframe/$relativePath")
        assertTrue("找不到源码：$relativePath", file.isFile)
        return file.readText(Charsets.UTF_8)
    }

    private fun source(relativePath: String): String =
        KotlinSourceScanner.maskNonCode(rawSource(relativePath))

    @Test
    fun scanner_queries_media_store_on_io_and_logs_failures() {
        val scanner = source("data/SubtitleCandidateScanner.kt")
        assertTrue(
            "候选扫描必须在 IO 线程查询并记录失败日志",
            scanner.contains("withContext(Dispatchers.IO)") &&
                scanner.contains("AppLog.w(") &&
                scanner.contains("MediaStore.Files.getContentUri(MEDIA_STORE_EXTERNAL_VOLUME)"),
        )
        assertTrue(
            "候选扫描必须按同目录 RELATIVE_PATH 与 DISPLAY_NAME 前缀过滤",
            scanner.contains("MediaStore.MediaColumns.RELATIVE_PATH") &&
                scanner.contains("MediaStore.MediaColumns.DISPLAY_NAME") &&
                rawSource("data/SubtitleCandidateScanner.kt").contains("LIKE ? ESCAPE") &&
                scanner.contains("SubtitleAutoMatchPolicy.mediaStem("),
        )
        assertTrue(
            "扫描异常需在协程取消时重抛",
            scanner.contains("catch (cancellation: CancellationException)") &&
                scanner.contains("throw cancellation"),
        )
        assertTrue(
            "扫描器必须复用策略的目录规范化与平台扫描能力判定",
            scanner.contains("SubtitleAutoMatchPolicy.normalizeDirectory(") &&
                scanner.contains("SubtitleAutoMatchPolicy.isSubtitleDirectoryScanSupported(") &&
                scanner.contains("buildSubtitleCandidateQuery(") &&
                scanner.contains("Build.VERSION.SDK_INT"),
        )
    }

    @Test
    fun player_wires_auto_match_for_video_subtitles_and_audio_lyrics() {
        val screen = source("ui/player/PlayerScreen.kt")
        assertTrue(
            "字幕自动匹配只在视频传入媒体文件名与相对目录",
            screen.contains("subtitleState.restoreForItem(") &&
                screen.contains("mediaFileName = if (isVideo) item.fileName else"),
        )
        assertTrue(
            "歌词自动匹配只在音频传入媒体文件名与相对目录",
            screen.contains("lyricsState.restoreForItem(") &&
                Regex("""if \(isVideo\)\s+else item\.fileName""").containsMatchIn(screen),
        )
        assertTrue(
            "播放页向字幕控制器注入轨道偏好存储以判断用户是否关闭或改选字幕",
            screen.contains("trackPreferenceStore = trackPreferenceStore,"),
        )
        assertTrue(
            "播放页按导入文件夹 sourcePath 与 item.parentPath 合成存储根相对目录而非传含文件名的 relativePath",
            screen.contains("getFolderById(item.folderId)") &&
                screen.contains("SubtitleAutoMatchPolicy.storageRelativeDirectory(") &&
                screen.contains("item.parentPath") &&
                !screen.contains("mediaRelativePath = if (isVideo) item.relativePath"),
        )
    }

    @Test
    fun subtitle_auto_match_respects_user_choices_and_reuses_attach_path() {
        val subtitle = source("ui/player/PlayerExternalSubtitle.kt")
        assertTrue(
            "字幕自动匹配必须调用扫描器与纯策略",
            subtitle.contains("SubtitleCandidateScanner.scan(") &&
                subtitle.contains("SubtitleAutoMatchPolicy.select("),
        )
        assertTrue(
            "字幕自动匹配不得覆盖用户手动关闭/改选字幕或已手动移除状态",
            subtitle.contains("subtitleStore.isAutoMatchDismissed(") &&
                subtitle.contains("trackPreference.subtitlesOff") &&
                subtitle.contains("trackPreference.subtitle != null"),
        )
        assertTrue(
            "字幕自动匹配必须复用既有 attachExternalSubtitle 路径与 forceSelect=false",
            subtitle.contains("engine.attachExternalSubtitle(") &&
                subtitle.contains("forceSelect = false") &&
                subtitle.contains("isRequestCurrent(itemId, mediaUri, requestGeneration)"),
        )
        assertTrue(
            "手动移除外挂字幕必须记录自动匹配关闭标记",
            subtitle.contains("subtitleStore.removeByUser("),
        )
        val autoMatchedBranch = subtitle
            .substringAfter("is SubtitleRestoreOutcome.AutoMatched ->")
            .substringBefore("is SubtitleRestoreOutcome.Available ->")
        assertTrue(
            "字幕自动匹配在引擎已附加同一字幕时必须只恢复状态且不弹 HUD",
            autoMatchedBranch.contains(
                "engine.isExternalSubtitleAttached(matched.candidate.uri, matched.mimeType)",
            ) &&
                autoMatchedBranch.indexOf("engine.isExternalSubtitleAttached(") <
                autoMatchedBranch.indexOf("prepareSubtitleUri("),
        )
        val store = source("data/SubtitleAssociationStore.kt")
        assertTrue(
            "字幕关联存储必须提供关闭标记读写与清理",
            store.contains("fun isAutoMatchDismissed(") &&
                store.contains("fun removeByUser(") &&
                store.contains("DISMISSAL_KEY_PREFIX"),
        )
    }

    @Test
    fun lyrics_auto_match_uses_scanner_policy_and_dismissal_marker() {
        val lyrics = source("ui/player/PlayerLyrics.kt")
        assertTrue(
            "歌词自动匹配必须调用扫描器与纯策略",
            lyrics.contains("SubtitleCandidateScanner.scan(") &&
                lyrics.contains("SubtitleAutoMatchPolicy.select("),
        )
        assertTrue(
            "歌词自动匹配必须尊重手动移除关闭标记且手动移除写入标记",
            lyrics.contains("store.isAutoMatchDismissed(") &&
                lyrics.contains("store.removeByUser("),
        )
        assertTrue(
            "歌词自动匹配须在 IO 块内解析并复用既有已添加歌词提示资源",
            lyrics.contains("withContext(Dispatchers.IO)") &&
                lyrics.contains("R.string.player_hud_lyrics_added"),
        )
        val autoMatchedLyricsBranch = lyrics
            .substringAfter("is LyricsRestoreOutcome.AutoMatched ->")
            .substringBefore("is LyricsRestoreOutcome.Available ->")
        assertTrue(
            "歌词自动匹配 HUD 必须经去重键与 rememberSaveable 展示记录门禁，旋转或重建后不重复播报",
            lyrics.contains("presentedAutoMatchHudKey = rememberSaveable { mutableStateOf(") &&
                lyrics.contains("autoMatchedLyricsHudKey(") &&
                autoMatchedLyricsBranch.contains("if (claimAutoMatchHud(") &&
                autoMatchedLyricsBranch.contains("showHud(") &&
                autoMatchedLyricsBranch.indexOf("claimAutoMatchHud(") <
                autoMatchedLyricsBranch.indexOf("showHud("),
        )
        val store = source("data/LyricsAssociationStore.kt")
        assertTrue(
            "歌词关联存储必须提供关闭标记读写与清理",
            store.contains("fun isAutoMatchDismissed(") &&
                store.contains("fun removeByUser(") &&
                store.contains("DISMISSAL_KEY_PREFIX"),
        )
    }

    @Test
    fun auto_match_reuses_existing_subtitle_hud_without_new_prompt_paths() {
        val subtitle = source("ui/player/PlayerExternalSubtitle.kt")
        assertTrue(
            "字幕自动匹配成功复用既有已添加字幕 HUD 资源",
            subtitle.contains("R.string.player_hud_subtitle_added"),
        )
        assertFalse(
            "自动匹配不得在域规则中引用 Android 资源",
            source("domain/SubtitleAutoMatchPolicy.kt").contains("R.string"),
        )
    }
}
