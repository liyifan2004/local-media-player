/*
[INPUT]: 依赖 JUnit 4、java.io.File 读取主源码 ui/update/UpdatePrompt.kt 文本
[OUTPUT]: 导出 UpdateCancelDownloadPolicyTest（取消自动下载两处入口必须调用 UpdateManager.cancelWaitingDownload 且不得 skipCurrentVersion / 裸取消调度器）
[POS]: ui/update 的取消自动下载行为契约测试，锁定横幅与设置卡统一经 UpdateManager.cancelWaitingDownload 取消等待或下载并保持状态一致。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.update

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCancelDownloadPolicyTest {
    private fun resolvePromptFile(): File {
        val workingDir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        val candidates = listOf(
            File(workingDir, "src/main/java/com/liyifan/oneframe/ui/update/UpdatePrompt.kt"),
            File(workingDir, "app/src/main/java/com/liyifan/oneframe/ui/update/UpdatePrompt.kt"),
        )
        return candidates.firstOrNull { it.isFile }
            ?: error("找不到 UpdatePrompt.kt，当前目录：${workingDir.absolutePath}")
    }

    @Test
    fun cancel_auto_download_calls_cancelWaitingDownload_and_never_skips_version() {
        val source = resolvePromptFile().readText(Charsets.UTF_8)
        val cancelCalls = Regex("""updateManager::cancelWaitingDownload""").findAll(source).count()
        assertTrue("取消自动下载应在横幅与设置卡两处调用 cancelWaitingDownload", cancelCalls >= 2)
        assertFalse("取消自动下载不得再裸调 UpdateScheduler.cancelDownload", "UpdateScheduler.cancelDownload" in source)
        val skipCalls = Regex("""updateManager\.skipCurrentVersion\(\)""").findAll(source).count()
        assertTrue("skipCurrentVersion 只保留忽略版本确认弹窗中的唯一调用", skipCalls == 1)
    }
}
