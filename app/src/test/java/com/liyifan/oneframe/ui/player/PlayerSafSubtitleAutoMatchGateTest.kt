/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取主源码 domain/SubtitleAutoMatchPolicy.kt、data/AuthorizedSubtitleTreeStore.kt、data/SubtitleCandidateScanner.kt、ui/player 的 AppInitiatedActivityLaunch.kt、AutoMatchDirectoryAuthorization.kt、PlayerExternalSubtitle.kt、PlayerLyrics.kt、TrackSelectionSheet.kt、PlayerSheetsBinding.kt 与中英 strings_player.xml
[OUTPUT]: 导出 PlayerSafSubtitleAutoMatchGateTest（SAF 目录授权自动匹配纯规则扩展、应用内主动启动守卫契约、目录树 URI 经 AppPreferences 持久化、DocumentFile 在 IO 线程扫描并复用纯规则、字幕/歌词控制器复用自动匹配附加流程、弹层入口按 API ≥ 30、无已关联文件、媒体目录可定位且未被已授权树覆盖展示、已授权文件夹列表与焦点交还、授权失败/选错文件夹/选择器缺失提示、未命中保留原关联、仅主卷目录树可匹配、中英字符串资源齐全的源码门禁，6 个用例）
[POS]: test/ui/player 的 FT-100 Android 11+ SAF 目录授权自动匹配结构门禁。锁定纯规则坐标转换与文件名筛选复用、OpenDocumentTree 经 AppInitiatedOpenDocumentTreeContract + launchAppInitiatedExternalActivity、目录树偏好经 AppPreferences、控制器 forceAutoMatch 复用既有 forceSelect=false 自动附加流程且未授权或目录不在树内时静默回退手动选择。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PlayerSafSubtitleAutoMatchGateTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun rawSource(relativePath: String): String {
        val file = File(mainJavaDir, "com/liyifan/oneframe/$relativePath")
        assertTrue("找不到源码：$relativePath", file.isFile)
        return file.readText(Charsets.UTF_8)
    }

    private fun source(relativePath: String): String = KotlinSourceScanner.maskNonCode(rawSource(relativePath))

    private fun resolveResDir(): File {
        val candidates = listOf(
            File(workingDir, "app/src/main/res"),
            File(workingDir, "src/main/res"),
            File(workingDir.parentFile, "app/src/main/res"),
        )
        return candidates.firstOrNull { dir ->
            File(dir, "values/strings_player.xml").isFile &&
                File(dir, "values-en/strings_player.xml").isFile
        } ?: throw AssertionError("找不到中英 strings_player.xml")
    }

    @Test
    fun policy_exposes_authorized_tree_coordinates_and_file_name_selection() {
        val policy = source("domain/SubtitleAutoMatchPolicy.kt")
        assertTrue(
            "纯规则必须提供 SAF 目录树坐标与文件名筛选扩展并复用 select",
            policy.contains("fun isAuthorizedTreeScanSupported(") &&
                policy.contains("fun treeRootDirectory(") &&
                policy.contains("fun relativeDirectoryWithinTree(") &&
                policy.contains("fun selectFromFileNames(") &&
                policy.contains("candidates = fileNames.map { fileName ->") &&
                policy.contains("select("),
        )
    }

    @Test
    fun open_document_tree_launch_uses_app_initiated_guard() {
        val guard = source("ui/player/AppInitiatedActivityLaunch.kt")
        assertTrue(
            "OpenDocumentTree 契约必须叠加 FLAG_ACTIVITY_NO_USER_ACTION 并复用既有守卫文件",
            guard.contains("AppInitiatedOpenDocumentTreeContract") &&
                guard.contains("ActivityResultContracts.OpenDocumentTree()") &&
                guard.contains("override fun createIntent(context: Context, input: Uri?): Intent") &&
                guard.contains("Intent.FLAG_ACTIVITY_NO_USER_ACTION"),
        )
        val picker = source("ui/player/AutoMatchDirectoryAuthorization.kt")
        assertTrue(
            "目录授权选择器必须经 AppInitiatedOpenDocumentTreeContract 与 launchAppInitiatedExternalActivity 启动",
            picker.contains("rememberLauncherForActivityResult(") &&
                picker.contains("AppInitiatedOpenDocumentTreeContract") &&
                picker.contains("launchAppInitiatedExternalActivity {") &&
                picker.contains("launcher.launch(null)") &&
                picker.contains("rememberSaveable"),
        )
    }

    @Test
    fun tree_uris_persist_via_app_preferences_and_scan_with_document_file_on_io() {
        val store = source("data/AuthorizedSubtitleTreeStore.kt")
        assertTrue(
            "授权目录树必须经 AppPreferences 持久化且提供可注入测试构造",
            store.contains("AppPreferences(context, PREFERENCES_NAME, TAG)") &&
                store.contains("internal constructor(") &&
                store.contains("preferences: AppPreferences") &&
                !store.contains("getSharedPreferences(") &&
                store.contains("fun listTrees()") &&
                store.contains("fun addTree("),
        )
        val scanner = source("data/SubtitleCandidateScanner.kt")
        assertTrue(
            "SAF 目录树扫描必须在 IO 线程用 DocumentFile 定位媒体同目录并交纯规则筛选",
            scanner.contains("withContext(Dispatchers.IO)") &&
                scanner.contains("DocumentFile.fromTreeUri(") &&
                scanner.contains("DocumentsContract.getTreeDocumentId(") &&
                scanner.contains("listFiles()") &&
                scanner.contains("SubtitleAutoMatchPolicy.isAuthorizedTreeScanSupported(Build.VERSION.SDK_INT)") &&
                scanner.contains("SubtitleAutoMatchPolicy.treeRootDirectory(treeDocumentId)") &&
                scanner.contains("SubtitleAutoMatchPolicy.relativeDirectoryWithinTree(") &&
                scanner.contains("SubtitleAutoMatchPolicy.selectFromFileNames("),
        )
        assertTrue(
            "无已授权树或媒体目录不在树内时返回空并由调用方回退手动选择",
            scanner.contains("if (treeUris.isEmpty()) return@withContext emptyList()") &&
                rawSource("data/SubtitleCandidateScanner.kt").contains(
                    ") ?: continue",
                ) &&
                scanner.contains("authorizedTrees.listTrees()"),
        )
    }

    @Test
    fun controllers_reuse_auto_match_flow_after_directory_authorization() {
        val subtitle = source("ui/player/PlayerExternalSubtitle.kt")
        assertTrue(
            "字幕控制器须保存授权目录树并经 forceAutoMatch 复用既有自动匹配附加流程",
            subtitle.contains("fun authorizeDirectoryForAutoMatch()") &&
                subtitle.contains("internal fun onDirectoryPicked(") &&
                subtitle.contains("takePersistableUriPermission(") &&
                subtitle.contains("authorizedTreeStore.addTree(") &&
                subtitle.contains("forceAutoMatch = true") &&
                subtitle.contains("SubtitleCandidateScanner.scan(") &&
                subtitle.contains("authorizedTrees = authorizedTreeStore") &&
                subtitle.contains("forceSelect = false") &&
                subtitle.contains("R.string.player_hud_subtitle_added") &&
                subtitle.contains("R.string.player_hud_subtitle_auto_match_missing"),
        )
        val subtitleRestore = subtitle
            .substringAfter("suspend fun restoreForItem(")
            .substringBefore("private suspend fun resolveAutoMatchedSubtitle(")
        assertFalse(
            "自动恢复流程不得自动弹目录授权提示",
            subtitleRestore.contains("directoryPickerLauncher") ||
                subtitleRestore.contains("authorizeDirectoryForAutoMatch"),
        )
        val lyrics = source("ui/player/PlayerLyrics.kt")
        assertTrue(
            "歌词控制器须保存授权目录树并经 forceAutoMatch 复用既有自动匹配流程",
            lyrics.contains("fun authorizeDirectoryForAutoMatch()") &&
                lyrics.contains("internal fun onDirectoryPicked(") &&
                lyrics.contains("takePersistableUriPermission(") &&
                lyrics.contains("authorizedTreeStore.addTree(") &&
                lyrics.contains("forceAutoMatch = true") &&
                lyrics.contains("SubtitleCandidateScanner.scan(") &&
                lyrics.contains("authorizedTrees = authorizedTreeStore") &&
                lyrics.contains("R.string.player_hud_lyrics_added") &&
                lyrics.contains("R.string.player_hud_lyrics_auto_match_missing"),
        )
        val lyricsRestore = lyrics
            .substringAfter("suspend fun restoreForItem(")
            .substringBefore("private suspend fun resolveAutoMatchedLyrics(")
        assertFalse(
            "歌词自动恢复流程不得自动弹目录授权提示",
            lyricsRestore.contains("directoryPickerLauncher") ||
                lyricsRestore.contains("authorizeDirectoryForAutoMatch"),
        )
    }

    @Test
    fun sheet_offers_api_30_directory_authorization_only_without_association_and_strings_exist() {
        val sheet = source("ui/player/TrackSelectionSheet.kt")
        assertTrue(
            "弹层仅在无已关联字幕/歌词、媒体目录可定位且未被已授权树覆盖时展示授权入口，并提供选择范围说明",
            sheet.contains("onAuthorizeSubtitleDirectory: (() -> Unit)? = null") &&
                sheet.contains("onAuthorizeLyricsDirectory: (() -> Unit)? = null") &&
                sheet.contains("val subtitleAuthorizeVisible = externalSubtitleLabel == null &&") &&
                sheet.contains("val lyricsAuthorizeVisible = lyricsLabel == null &&") &&
                sheet.contains("subtitleAutoMatchDirectory.eligible") &&
                sheet.contains("!subtitleAutoMatchDirectory.covered") &&
                sheet.contains("lyricsAutoMatchDirectory.eligible") &&
                sheet.contains("!lyricsAutoMatchDirectory.covered") &&
                sheet.contains("R.string.player_authorize_subtitle_directory") &&
                sheet.contains("R.string.player_authorize_lyrics_directory") &&
                sheet.contains("R.string.player_authorize_directory_hint"),
        )
        assertTrue(
            "弹层展示已授权文件夹列表与带目录名的移除入口，并在授权入口消失时按实际焦点状态重试交还稳定按钮",
            sheet.contains("private fun AuthorizedTreeList(") &&
                sheet.contains("R.string.player_authorized_folders_title") &&
                sheet.contains("R.string.player_remove_authorized_folder") &&
                sheet.contains("R.string.player_remove_authorized_folder_named") &&
                sheet.contains("authorizedTreeDisplayName(treeUri, rootFallback)") &&
                sheet.contains("requestFocusWithRetry(") &&
                sheet.contains("isFocused = { pickSubtitleButtonFocused }") &&
                sheet.contains("changeLyricsFocusRequester") &&
                sheet.contains("if (state.isFocused) pendingFocusRestore = true"),
        )
        val binding = source("ui/player/PlayerSheetsBinding.kt")
        assertTrue(
            "绑定层按 API ≥ 30 门控、向控制器发起目录授权并传入授权目录状态流与移除回调",
            binding.contains("SubtitleAutoMatchPolicy.isAuthorizedTreeScanSupported(Build.VERSION.SDK_INT)") &&
                binding.contains("subtitleState.authorizeDirectoryForAutoMatch()") &&
                binding.contains("lyricsState.authorizeDirectoryForAutoMatch()") &&
                binding.contains("subtitleAutoMatchDirectory = subtitleState.autoMatchDirectoryState") &&
                binding.contains("lyricsAutoMatchDirectory = lyricsState.autoMatchDirectoryState") &&
                binding.contains("onRemoveAuthorizedTree = subtitleState::removeAuthorizedTree") &&
                !binding.contains("autoMatchDirectoryState.collectAsStateWithLifecycle()"),
        )
        val host = source("ui/player/PlayerSheets.kt")
        assertTrue(
            "授权目录状态只在音轨弹层内容组合时订阅",
            host.contains("subtitleAutoMatchDirectory.collectAsStateWithLifecycle()") &&
                host.contains("lyricsAutoMatchDirectory.collectAsStateWithLifecycle()"),
        )
        val resDir = resolveResDir()
        val zh = File(resDir, "values/strings_player.xml").readText(Charsets.UTF_8)
        val en = File(resDir, "values-en/strings_player.xml").readText(Charsets.UTF_8)
        listOf(
            "player_authorize_subtitle_directory",
            "player_authorize_lyrics_directory",
            "player_hud_subtitle_auto_match_missing",
            "player_hud_lyrics_auto_match_missing",
            "player_authorize_directory_hint",
            "player_authorized_folders_title",
            "player_remove_authorized_folder",
            "player_hud_subtitle_auto_match_authorize_failed",
            "player_hud_lyrics_auto_match_authorize_failed",
            "player_hud_subtitle_auto_match_wrong_folder",
            "player_hud_lyrics_auto_match_wrong_folder",
            "player_hud_subtitle_auto_match_picker_unavailable",
            "player_hud_lyrics_auto_match_picker_unavailable",
            "player_remove_authorized_folder_named",
            "player_authorized_folder_root",
            "player_hud_authorized_folder_removed",
            "player_hud_authorized_folder_remove_failed",
        ).forEach { key ->
            assertTrue("中文资源缺少 $key", zh.contains("name=\"$key\""))
            assertTrue("英文资源缺少 $key", en.contains("name=\"$key\""))
        }
    }

    @Test
    fun authorization_failures_and_existing_associations_are_guarded() {
        val policy = source("domain/SubtitleAutoMatchPolicy.kt")
        assertTrue(
            "只有主存储卷的目录树可与媒体相对目录对齐",
            policy.contains("fun isPrimaryVolumeTree("),
        )
        val store = source("data/AuthorizedSubtitleTreeStore.kt")
        assertTrue(
            "目录树存储提供移除、可观察列表与进程内共享实例",
            store.contains("fun removeTree(") &&
                store.contains("val trees: StateFlow<List<String>>") &&
                store.contains("fun shared("),
        )
        val scanner = source("data/SubtitleCandidateScanner.kt")
        assertTrue(
            "扫描器提供覆盖判定并在扫描与判定中拒绝非主卷目录树",
            scanner.contains("fun isMediaDirectoryCovered(") &&
                scanner.contains("fun isTreeCoveringMediaDirectory(") &&
                scanner.contains("SubtitleAutoMatchPolicy.isPrimaryVolumeTree(treeDocumentId)"),
        )
        assertTrue(
            "歌词控制器以实时媒体 id 校验目录授权回调仍属当前媒体",
            source("ui/player/PlayerLyrics.kt").contains("currentItemId = currentMediaId()") &&
                source("ui/player/PlayerScreen.kt").contains("mediaId = item.id,"),
        )
        listOf(
            "ui/player/PlayerExternalSubtitle.kt" to "subtitle",
            "ui/player/PlayerLyrics.kt" to "lyrics",
        ).forEach { (path, kind) ->
            val controller = source(path)
            assertTrue(
                "$kind 控制器仅在持久授权成功后保存目录树，失败与选错文件夹给出专用提示且不执行自动匹配",
                controller.contains("AuthorizedSubtitleTreeStore.shared(context)") &&
                    controller.contains("if (!granted) return@withContext false") &&
                    controller.contains("R.string.player_hud_${kind}_auto_match_authorize_failed") &&
                    controller.contains("R.string.player_hud_${kind}_auto_match_wrong_folder") &&
                    controller.contains("R.string.player_hud_${kind}_auto_match_picker_unavailable") &&
                    controller.contains("fun removeAuthorizedTree(") &&
                    controller.contains("releasePersistableUriPermission("),
            )
            val picked = controller
                .substringAfter("internal fun onDirectoryPicked(")
                .substringBefore("suspend fun restoreForItem(")
            assertTrue(
                "$kind 控制器先校验所选目录覆盖媒体目录再持久化，移除仅在存储移除成功后释放权限并播报结果",
                picked.indexOf("isTreeCoveringMediaDirectory(") in 0 until picked.indexOf("takePersistableUriPermission(") &&
                    controller.contains("val stored = authorizedTreeStore.removeTree(treeUri)") &&
                    controller.contains("R.string.player_hud_authorized_folder_removed") &&
                    controller.contains("R.string.player_hud_authorized_folder_remove_failed"),
            )
            assertTrue(
                "$kind 控制器在强制自动匹配未命中时保留原关联、命中后清除旧关联与关闭标记",
                controller.contains("clearAutoMatchDismissed(mediaUri)") &&
                    (controller.contains("previousAssociation") || controller.contains("previousLyricsUri")),
            )
        }
    }
}
