/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取主源码 data/SubtitleCandidateScanner.kt、data 字幕/歌词关联存储、ui/player 的 PlayerScreen.kt、PlayerExternalSubtitle.kt 与 PlayerLyrics.kt
[OUTPUT]: 导出 PlayerSubtitleAutoMatchWiringTest（扫描 IO 与 MediaStore 列、字幕/歌词自动匹配接线、用户关闭/手动移除不被覆盖、手动移除记录关闭标记、无新字符串资源）
[POS]: test/ui/player 的同目录同名外挂字幕/歌词自动匹配结构门禁。锁定扫描与自动匹配在 IO 线程走 MediaStore RELATIVE_PATH/DISPLAY_NAME 前缀、播放页按媒体类型传入文件名与相对目录、自动附加遵循 forceSelect=false 与用户偏好/关闭标记且不新增用户可见文案。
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
