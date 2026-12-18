/*
[INPUT]: 依赖 JUnit 4、java.io.File、test.testing.KotlinSourceScanner 与主源码同包 PlayerMediaSharePolicy/PlayerMediaShareActions/MediaShareUriKind/MediaStoreFileLookup/resolveMediaStoreFileLookup
[OUTPUT]: 导出 PlayerMediaSharePolicyTest（http/https 网络直链与 content/file/自定义 scheme 本地媒体的动作分流断言、分享 URI 类型分类、本地路径到 DISPLAY_NAME/RELATIVE_PATH 纯解析、file:// 经 MediaStore 转换不外露门禁与挂起函数/无 runBlocking/IO 查询门禁）
[POS]: test/ui/player 的媒体外部动作纯规则单元测试；锁定 R1B-01 网络直链不得走文件分享与媒体 MIME 外部打开，以及 file:// 转换不得阻塞主线程。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PlayerMediaSharePolicyTest {
    @Test
    fun https_and_http_links_share_link_and_open_in_browser() {
        listOf(
            "https://example.com/video.mp4",
            "HTTP://example.com/live/stream.m3u8",
            "  https://example.com/a.mp3?sig=abc#frag  ",
        ).forEach { uri ->
            assertTrue("应识别为网络媒体: $uri", PlayerMediaSharePolicy.isNetworkMediaUri(uri))
            val actions = PlayerMediaSharePolicy.actionsForUri(uri)
            assertTrue(actions.isNetwork)
            assertFalse(actions.shareFile)
            assertFalse(actions.openExternally)
            assertTrue(actions.shareLink)
            assertTrue(actions.openInBrowser)
        }
    }

    @Test
    fun local_content_and_file_uris_keep_file_actions() {
        listOf(
            "content://com.android.providers.media.documents/document/video%3A42",
            "file:///storage/emulated/0/Movies/demo.mp4",
            "content://media/external/audio/media/7",
            "unsupported:opaque",
        ).forEach { uri ->
            assertFalse("应视为本地媒体: $uri", PlayerMediaSharePolicy.isNetworkMediaUri(uri))
            val actions = PlayerMediaSharePolicy.actionsForUri(uri)
            assertFalse(actions.isNetwork)
            assertTrue(actions.shareFile)
            assertTrue(actions.openExternally)
            assertFalse(actions.shareLink)
            assertFalse(actions.openInBrowser)
        }
    }

    @Test
    fun classifyMediaShareUri_marks_content_direct_file_for_conversion_and_other_unsupported() {
        assertEquals(
            MediaShareUriKind.CONTENT,
            PlayerMediaSharePolicy.classifyMediaShareUri("content://media/external/video/media/7"),
        )
        assertEquals(
            MediaShareUriKind.CONTENT,
            PlayerMediaSharePolicy.classifyMediaShareUri("  CONTENT://com.example.provider/a.mp4  "),
        )
        assertEquals(
            MediaShareUriKind.FILE,
            PlayerMediaSharePolicy.classifyMediaShareUri("file:///sdcard/Movies/a.mp4"),
        )
        assertEquals(
            MediaShareUriKind.UNSUPPORTED,
            PlayerMediaSharePolicy.classifyMediaShareUri("unsupported:opaque"),
        )
        assertEquals(
            MediaShareUriKind.UNSUPPORTED,
            PlayerMediaSharePolicy.classifyMediaShareUri("https://example.com/a.mp4"),
        )
    }

    @Test
    fun media_file_actions_convert_file_uris_and_never_expose_raw_file_scheme() {
        val workingDir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        val mainJavaDir = KotlinSourceScanner.resolveMainJavaDir(workingDir)
        val actions = KotlinSourceScanner.maskNonCode(
            File(mainJavaDir, "com/liyifan/oneframe/ui/player/PlayerMediaFileActions.kt")
                .readText(Charsets.UTF_8),
        )
        assertTrue(
            "分享与外部打开必须先经 resolveShareableMediaUri 净化 URI",
            actions.contains("resolveShareableMediaUri(context, uri) ?: return MediaFileActionOutcome.FAILED") &&
                actions.contains("MediaShareUriKind.FILE -> resolveFileUriAsContentUri(context, uri)"),
        )
        assertTrue(
            "file:// 必须经 ContentResolver 查询 MediaStore 转为 content://",
            actions.contains("context.contentResolver.query(") &&
                actions.contains("MediaStore.Files.getContentUri(") &&
                actions.contains("ContentUris.withAppendedId("),
        )
        assertTrue(
            "ACTION_SEND 与 ACTION_VIEW 必须使用净化后的 shareableUri 与 ClipData",
            actions.contains("putExtra(Intent.EXTRA_STREAM, shareableUri)") &&
                actions.contains("setDataAndType(shareableUri, mimeType)") &&
                Regex("ClipData\\.newRawUri\\(MEDIA_CLIP_LABEL, shareableUri\\)").findAll(actions).count() >= 2,
        )
        assertFalse("不得使用 Uri.fromFile 暴露 file://", actions.contains("Uri.fromFile("))
        assertTrue(
            "无法转换时返回 FAILED 而非继续启动",
            actions.contains("MediaShareUriKind.UNSUPPORTED -> null"),
        )
        assertTrue(
            "分享与外部打开入口必须为 suspend 挂起函数，不得在主线程阻塞等待转换",
            actions.contains("internal suspend fun launchShareMediaFile(") &&
                actions.contains("internal suspend fun launchOpenMediaExternally(") &&
                !actions.contains("runBlocking"),
        )
    }

    @Test
    fun resolveMediaStoreFileLookup_derives_display_name_and_relative_path_from_storage_paths() {
        assertEquals(
            MediaStoreFileLookup(displayName = "demo.mp4", relativePath = "Movies/"),
            resolveMediaStoreFileLookup("/storage/emulated/0/Movies/demo.mp4"),
        )
        assertEquals(
            MediaStoreFileLookup(displayName = "a b.mp3", relativePath = "Music/"),
            resolveMediaStoreFileLookup("/sdcard/Music/a b.mp3"),
        )
        assertEquals(
            MediaStoreFileLookup(displayName = "shots.png", relativePath = "Pictures/OneFrame/"),
            resolveMediaStoreFileLookup("/storage/1A2B-3C4D/Pictures/OneFrame/shots.png"),
        )
        assertEquals(
            MediaStoreFileLookup(displayName = "root.mp4", relativePath = ""),
            resolveMediaStoreFileLookup("/storage/emulated/0/root.mp4"),
        )
        assertEquals(
            MediaStoreFileLookup(displayName = "clip.mkv", relativePath = "Download/"),
            resolveMediaStoreFileLookup("/storage/emulated/123/Download/clip.mkv"),
        )
        assertEquals(
            MediaStoreFileLookup(displayName = "song.ogg", relativePath = "Music/"),
            resolveMediaStoreFileLookup("/storage/self/primary/Music/song.ogg"),
        )
        assertNull(resolveMediaStoreFileLookup(""))
        assertNull(resolveMediaStoreFileLookup("/storage/emulated/0/Movies/"))
        assertNull(resolveMediaStoreFileLookup("/data/local/tmp/a.mp4"))
        assertNull(resolveMediaStoreFileLookup("/storage/emulated/0/Movies/../secret.mp4"))
    }

    @Test
    fun actionsForUri_is_consistent_with_isNetworkMediaUri() {
        val expected = PlayerMediaShareActions(
            isNetwork = true,
            shareFile = false,
            openExternally = false,
            shareLink = true,
            openInBrowser = true,
        )
        assertEquals(expected, PlayerMediaSharePolicy.actionsForUri("https://example.com/a"))
    }

    @Test
    fun media_store_query_for_file_uri_runs_on_io_dispatcher() {
        val workingDir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        val mainJavaDir = KotlinSourceScanner.resolveMainJavaDir(workingDir)
        val rawActions = File(mainJavaDir, "com/liyifan/oneframe/ui/player/PlayerMediaFileActions.kt")
            .readText(Charsets.UTF_8)
        val actions = KotlinSourceScanner.maskNonCode(rawActions)
        assertFalse("不得使用 runBlocking 阻塞主线程", actions.contains("runBlocking"))
        assertTrue(
            "file:// 转换必须经挂起函数在 withContext(Dispatchers.IO) 内查询 MediaStore",
            actions.contains("withContext(Dispatchers.IO) { resolveFileUriAsContentUriOnIo(context, uri) }") &&
                actions.contains("private suspend fun resolveFileUriAsContentUri(") &&
                actions.contains("launchShareMediaFileWithUri(") &&
                actions.contains("launchOpenMediaExternallyWithUri("),
        )
        val resolveStart = actions.indexOf("private suspend fun resolveFileUriAsContentUri")
        val resolveEnd = actions.indexOf("internal fun launchShareMediaLink", resolveStart)
        assertTrue("必须能定位 resolveFileUriAsContentUri 块", resolveStart >= 0 && resolveEnd > resolveStart)
        val resolveBlock = actions.substring(resolveStart, resolveEnd)
        val queryIndex = resolveBlock.indexOf("context.contentResolver.query(")
        assertTrue("file:// 净化必须保留 MediaStore 查询", queryIndex >= 0)
        val rawResolveBlock = rawActions.substring(
            rawActions.indexOf("private suspend fun resolveFileUriAsContentUri"),
            rawActions.indexOf("internal fun launchShareMediaLink"),
        )
        assertTrue(
            "Android 10+ 必须使用 DISPLAY_NAME 与 RELATIVE_PATH 定位媒体条目",
            rawResolveBlock.contains("MediaStore.MediaColumns.DISPLAY_NAME") &&
                rawResolveBlock.contains("MediaStore.MediaColumns.RELATIVE_PATH") &&
                rawResolveBlock.contains("MediaStore.MediaColumns.DATA") &&
                resolveBlock.contains("Build.VERSION_CODES.Q") &&
                resolveBlock.contains("resolveMediaStoreFileLookup("),
        )
        assertTrue(
            "resolveFileUriAsContentUri 仅查询一次且保留错误日志与 ContentUris 映射",
            Regex("context\\.contentResolver\\.query\\(").findAll(resolveBlock).count() == 1 &&
                resolveBlock.contains("AppLog.w(TAG, ") &&
                resolveBlock.contains("ContentUris.withAppendedId("),
        )
    }
}
