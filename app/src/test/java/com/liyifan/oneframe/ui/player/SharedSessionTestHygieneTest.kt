/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner
[OUTPUT]: 导出 SharedSessionTestHygieneTest（构造 PlayerViewModel 或直接 acquireSleepTimer 的测试必须在 @After 中释放 PlaybackSessionHolder 共享会话，1 个用例）
[POS]: test/ui/player 的测试卫生门禁。共享睡眠定时会话的恢复协程运行在真实 IO 调度器上，若测试结束时不释放会话，其结果可能在 MainDispatcherRule 重置主调度器之后才回到主调度器，触发协程机制致命异常并污染后续测试（表现为随机测试报 UncaughtExceptionsBeforeTest）。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SharedSessionTestHygieneTest {
    @Test
    fun tests_touching_shared_session_release_it_in_after() {
        val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
        val testJavaDir = listOf(
            File(workingDir, "app/src/test/java"),
            File(workingDir, "src/test/java"),
        ).first { it.isDirectory }.canonicalFile
        assertTrue("找不到单元测试源码目录：$testJavaDir", testJavaDir.isDirectory)
        val afterReset = Regex("""@After\s+fun\s+\w+\([^)]*\)\s*\{[^}]*PlaybackSessionHolder\.resetForTest\(\)""")
        val offenders = KotlinSourceScanner.kotlinSources(testJavaDir)
            .filter { file ->
                val code = KotlinSourceScanner.maskNonCode(file.readText(Charsets.UTF_8))
                (code.contains("PlayerViewModel(") || code.contains("PlaybackSessionHolder.acquireSleepTimer(")) &&
                    !afterReset.containsMatchIn(code)
            }
            .map { it.name }
            .sorted()
        assertTrue(
            "以下测试会触碰共享播放会话但未在 @After 中调用 PlaybackSessionHolder.resetForTest()：$offenders",
            offenders.isEmpty(),
        )
    }
}
