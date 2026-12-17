/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取 ui/update/UpdatePrompt.kt 与 strings_update 中英资源
[OUTPUT]: 导出 UpdateRound12AccessibilityTest（更新就绪弹窗正文限高可滚动并避让 IME、横幅与设置卡进度条补充上下文 contentDescription 与进度 stateDescription、资源键中英完整，2 个用例）
[POS]: test/ui/update 的第十二轮无障碍与大字布局回归门禁。锁定 200% 字号与软键盘下按钮可达，TalkBack 朗读下载进度上下文而非仅百分比。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.update

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateRound12AccessibilityTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun rawSource(path: String): String =
        KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
            .readText(Charsets.UTF_8)

    private fun codeOf(path: String): String =
        KotlinSourceScanner.maskNonCode(rawSource(path))

    private fun resource(relativePath: String): String {
        val candidates = listOf(
            File(workingDir, "src/main/res/$relativePath"),
            File(workingDir, "app/src/main/res/$relativePath"),
        )
        return candidates.first { it.isFile }.readText(Charsets.UTF_8)
    }

    @Test
    fun ready_prompt_body_is_bounded_and_scrollable_with_ime_padding() {
        val code = codeOf("ui/update/UpdatePrompt.kt")
        assertTrue(
            "更新就绪弹窗正文必须限高并可滚动",
            code.contains("heightIn(max = AppLayout.dialogMaxHeight)") &&
                code.contains("verticalScroll(rememberScrollState())"),
        )
        assertTrue(
            "更新弹窗正文须预留 IME 内边距避免软键盘遮挡按钮",
            Regex("""imePadding\(\)""").findAll(code).count() >= 2,
        )
    }

    @Test
    fun progress_bars_expose_context_description_and_progress_state() {
        val code = codeOf("ui/update/UpdatePrompt.kt")
        assertTrue(
            "更新横幅与设置卡两处进度条都必须提供带更新下载上下文的 contentDescription",
            Regex("""contentDescription\s*=\s*progressDescription""").findAll(code).count() >= 2,
        )
        assertTrue(
            "两处进度条都必须提供已下载百分比 stateDescription",
            code.contains("stateDescription = progressState") &&
                code.contains("stateDescription = progressPercentText"),
        )
        val raw = rawSource("ui/update/UpdatePrompt.kt")
        assertTrue(
            "进度条上下文文案取自 update_download_progress_description 资源",
            Regex("""R\.string\.update_download_progress_description""").findAll(raw).count() >= 2,
        )
        val zh = resource("values/strings_update.xml")
        val en = resource("values-en/strings_update.xml")
        assertTrue("中文缺少更新下载进度描述", zh.contains("\"update_download_progress_description\""))
        assertTrue("英文缺少更新下载进度描述", en.contains("\"update_download_progress_description\""))
    }
}
