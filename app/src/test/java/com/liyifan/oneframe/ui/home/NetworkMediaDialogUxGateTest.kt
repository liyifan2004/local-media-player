/*
[INPUT]: 依赖 JUnit 4、java.io.File、test/testing.KotlinSourceScanner；依赖主源码 ui.home.shouldAutoFocusNetworkMediaInput 与 ui/home/NetworkMediaDialog.kt、ui/home/HomeScreen.kt 源码
[OUTPUT]: 导出 NetworkMediaDialogUxGateTest（首次打开聚焦判定纯规则与保存标题/媒体类型交接、删除撤销合并当前列表、聚焦不随删除重复触发的源码门禁，3 个用例）
[POS]: test/ui/home 的网络媒体弹层体验门禁。锁定保存标题/类型传递到播放交接、撤销删除不覆盖后续修改，以及删除最后一条历史不会重新抢焦点。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.home

import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class NetworkMediaDialogUxGateTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun codeOf(path: String): String =
        KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
            .let { KotlinSourceScanner.maskNonCode(it.readText(Charsets.UTF_8)) }

    @Test
    fun auto_focus_only_when_input_is_tv_keyboard_or_initially_empty() {
        assertTrue(shouldAutoFocusNetworkMediaInput(televisionOrKeyboardInput = true, entriesEmptyAtOpen = false))
        assertTrue(shouldAutoFocusNetworkMediaInput(televisionOrKeyboardInput = true, entriesEmptyAtOpen = true))
        assertTrue(shouldAutoFocusNetworkMediaInput(televisionOrKeyboardInput = false, entriesEmptyAtOpen = true))
        assertFalse(shouldAutoFocusNetworkMediaInput(televisionOrKeyboardInput = false, entriesEmptyAtOpen = false))
    }

    @Test
    fun dialog_passes_saved_entry_merges_undo_and_does_not_refocus_on_entry_changes() {
        val dialog = codeOf("ui/home/NetworkMediaDialog.kt")
        assertTrue(
            "onPlay 必须回传完整 NetworkMediaEntry 以保留保存的标题与媒体类型",
            dialog.contains("onPlay: (NetworkMediaEntry) -> Unit") && dialog.contains("onPlay(entry)"),
        )
        assertTrue(
            "删除撤销必须基于当前列表按原索引插回而不覆盖后续修改",
            dialog.contains("NetworkMediaHistoryPolicy.restoreRemoval(snapshot, entries)"),
        )
        assertTrue(
            "初始聚焦仅由弹窗是否渲染驱动并冻结首次打开时的历史空态",
            dialog.contains("LaunchedEffect(rendered)") &&
                dialog.contains("entriesEmptyAtOpen") &&
                dialog.contains("shouldAutoFocusNetworkMediaInput(televisionOrKeyboardInput, initialEmpty)"),
        )
        assertFalse(
            "LaunchedEffect 不得以 entries.isEmpty() 为 key 导致删除最后一条后重复抢焦点",
            dialog.contains("LaunchedEffect(televisionOrKeyboardInput, entries.isEmpty(), rendered)"),
        )
    }

    @Test
    fun home_screen_builds_external_media_request_from_saved_metadata() {
        val home = codeOf("ui/home/HomeScreen.kt")
        assertTrue(
            "HomeRoute 必须经 playbackFor 解析保存的标题与媒体类型并仅在缺失时回退推导",
            home.contains("NetworkMediaHistoryPolicy.playbackFor(") &&
                home.contains("uri = playback.url") &&
                home.contains("title = playback.title") &&
                home.contains("mediaType = playback.mediaType"),
        )
        assertFalse(
            "HomeRoute 不得直接丢弃保存标题重新按 URL 推导标题",
            home.contains("title = NetworkMediaPolicy.titleFromUrl("),
        )
    }
}
