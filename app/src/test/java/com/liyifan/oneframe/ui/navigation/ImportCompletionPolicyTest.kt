/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；依赖主源码 ui.navigation（Routes、ImportCompletionBackAction、resolveImportCompletionBackAction）；读取 ui/navigation/AppNavHost.kt
[OUTPUT]: 导出 ImportCompletionPolicyTest（导入完成返回首页策略纯规则、AppNavHost 将汇总与来源写入首页条目并统一回到首页结构门禁，2 个用例）
[POS]: test/ui/navigation 的导入完成导航回归测试。锁定从快捷方式等非首页入口进入导入后仍返回首页并展示汇总与「打开」动作，来自首页时复用既有首页条目。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.navigation

import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ImportCompletionPolicyTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }
    private val appNavHostSource: String by lazy {
        val file = File(mainJavaDir, "com/liyifan/oneframe/ui/navigation/AppNavHost.kt")
        assertTrue("找不到 AppNavHost.kt", file.isFile)
        KotlinSourceScanner.maskNonCode(file.readText(Charsets.UTF_8))
    }

    @Test
    fun resolvesPreviousHomeReuseOrReturnToHome() {
        assertEquals(
            ImportCompletionBackAction.REUSE_PREVIOUS_HOME,
            resolveImportCompletionBackAction(Routes.HOME),
        )
        assertEquals(
            ImportCompletionBackAction.RETURN_TO_HOME,
            resolveImportCompletionBackAction(Routes.SEARCH),
        )
        assertEquals(
            ImportCompletionBackAction.RETURN_TO_HOME,
            resolveImportCompletionBackAction(Routes.IMPORT),
        )
        assertEquals(
            ImportCompletionBackAction.RETURN_TO_HOME,
            resolveImportCompletionBackAction(Routes.FOLDER),
        )
        assertEquals(
            ImportCompletionBackAction.RETURN_TO_HOME,
            resolveImportCompletionBackAction(Routes.PLAYER),
        )
        assertEquals(
            ImportCompletionBackAction.RETURN_TO_HOME,
            resolveImportCompletionBackAction(null),
        )
    }

    @Test
    fun appNavHostDeliversImportSummaryToHomeForAllOrigins() {
        assertTrue(
            "AppNavHost 导入完成必须统一委托 deliverImportResultAndReturnHome",
            appNavHostSource.contains("deliverImportResultAndReturnHome(") &&
                appNavHostSource.contains("resultMessage = formatImportSummary(context, summary)"),
        )
        assertTrue(
            "返回路径必须按上一页路由决策并 pop 到 HOME 兜底",
            appNavHostSource.contains("resolveImportCompletionBackAction(previous?.destination?.route)") &&
                appNavHostSource.contains("navController.popBackStack(Routes.HOME, inclusive = false)") &&
                appNavHostSource.contains("navController.navigate(Routes.HOME)") &&
                appNavHostSource.contains("launchSingleTop = true"),
        )
        assertTrue(
            "汇总与来源必须写入首页条目 savedStateHandle 供首页展示「打开」",
            appNavHostSource.contains("handle[Routes.KEY_IMPORT_RESULT] = resultMessage") &&
                appNavHostSource.contains("handle[Routes.KEY_IMPORT_SOURCES] = ArrayList(sourcePaths)") &&
                appNavHostSource.contains("it.destination.route == Routes.HOME"),
        )
        assertTrue(
            "来自首页路径保留原 popBackStack 复用逻辑",
            appNavHostSource.contains("ImportCompletionBackAction.REUSE_PREVIOUS_HOME") &&
                appNavHostSource.contains("navController.popBackStack()"),
        )
        assertFalse(
            "不得再把导入结果写到任意 previousBackStackEntry 后直接 pop，非首页路径会丢失汇总",
            appNavHostSource.contains("navController.previousBackStackEntry?.savedStateHandle?.let"),
        )
    }
}
