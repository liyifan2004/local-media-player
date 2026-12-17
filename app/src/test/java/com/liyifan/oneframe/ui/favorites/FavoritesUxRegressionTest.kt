/*
[INPUT]: 依赖 JUnit 4 与 test/testing.KotlinSourceScanner；读取 ui/favorites/FavoritesScreen.kt、FavoritesFilterControls.kt
[OUTPUT]: 导出 FavoritesUxRegressionTest（清除全部弹窗标题 heading 与顶栏菜单触发按钮焦点归还、清除全部含隐藏收藏与不可撤销文案门禁、未就绪重置 lastRequestedKey 以重试后重新补焦源码门禁，3 个用例）
[POS]: test/ui/favorites 的交互与无障碍回归门禁。锁定收藏页对话框焦点归还与重试后首焦点补焦不丢失。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.favorites

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class FavoritesUxRegressionTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun source(path: String): String =
        KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
            .readText(Charsets.UTF_8)

    private fun resource(relativePath: String): String {
        val candidates = listOf(
            File(workingDir, "src/main/res/$relativePath"),
            File(workingDir, "app/src/main/res/$relativePath"),
        )
        return candidates.first { it.isFile }.readText(Charsets.UTF_8)
    }

    @Test
    fun clear_all_dialog_returns_focus_to_queue_menu_and_has_heading() {
        val screen = source("ui/favorites/FavoritesScreen.kt")
        assertTrue(
            "清除全部弹窗必须经顶栏队列菜单触发按钮归还焦点",
            screen.contains("val queueMenuTriggerRequester = remember { FocusRequester() }") &&
                screen.contains("returnFocusRequester = queueMenuTriggerRequester") &&
                screen.contains("triggerFocusRequester = queueMenuTriggerRequester"),
        )
        assertTrue(
            "清除全部弹窗标题必须具备 heading 语义",
            screen.contains("favorites_clear_all_dialog_title") &&
                Regex("""modifier = Modifier\.semantics \{ heading\(\) \}""").containsMatchIn(screen),
        )
        val controls = source("ui/favorites/FavoritesFilterControls.kt")
        assertTrue(
            "FavoritesPlayQueueMenu 支持外部传入触发按钮 FocusRequester",
            controls.contains("triggerFocusRequester: FocusRequester? = null") &&
                controls.contains("resolvedTriggerFocusRequester"),
        )
    }

    @Test
    fun clear_all_dialog_copy_explains_hidden_favorites_and_irreversible_effect() {
        val screen = source("ui/favorites/FavoritesScreen.kt")
        assertTrue(
            "清除全部计数必须包含隐藏收藏",
            screen.contains("readyState?.totalFavoritesCount") &&
                screen.contains("?.totalFavoritesCount ?: 0"),
        )
        val zh = resource("values/strings_favorites.xml")
        val en = resource("values-en/strings_favorites.xml")
        assertTrue("中文弹窗需说明包含隐藏中的收藏", zh.contains("包括隐藏中的收藏"))
        assertTrue("中文弹窗需说明不可撤销", zh.contains("此操作不可撤销"))
        assertTrue("英文弹窗需说明 hidden favorites", en.contains("including hidden favorites"))
        assertTrue("英文弹窗需说明不可撤销", en.contains("This cannot be undone."))
    }

    @Test
    fun focus_request_resets_when_state_not_ready_so_retry_refocuses() {
        val screen = source("ui/favorites/FavoritesScreen.kt")
        assertTrue(
            "未就绪时重置 lastRequestedKey，重试回到同一状态后仍能补焦",
            screen.contains("if (!isReady) {") &&
                screen.contains("lastRequestedKey = null") &&
                screen.contains("moveFocus(FocusDirection.Next)"),
        )
    }
}
