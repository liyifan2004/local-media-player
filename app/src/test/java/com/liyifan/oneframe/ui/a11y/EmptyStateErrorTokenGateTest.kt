/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取首页、隐藏媒体、目录、标签、搜索、导入六个页面的错误态 EmptyState 源码
[OUTPUT]: 导出 EmptyStateErrorTokenGateTest（六个页面错误态 iconContainer 统一引用 appColors.errorContainerColor，图标保留 appColors.error，不复用 MaterialTheme.colorScheme.errorContainer）
[POS]: test/ui/a11y 的语义颜色 token 源码门禁。锁定错误空态图标容器走 AppColors 语义 token，防止页面绕过主题语义色。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.a11y

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EmptyStateErrorTokenGateTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun codeOf(relativePath: String): String =
        KotlinSourceScanner.kotlinSources(mainJavaDir).first {
            KotlinSourceScanner.relativePath(it, mainJavaDir) == relativePath
        }.let { KotlinSourceScanner.maskNonCode(it.readText(Charsets.UTF_8)) }

    @Test
    fun error_empty_states_use_app_colors_error_container_token() {
        listOf(
            "ui/home/HomeScreen.kt",
            "ui/hidden/HiddenMediaScreen.kt",
            "ui/folder/FolderScreen.kt",
            "ui/tags/TagsScreen.kt",
            "ui/search/SearchScreen.kt",
            "ui/importflow/ImportScreen.kt",
        ).forEach { path ->
            val code = codeOf(path)
            assertTrue(
                "$path 错误态 EmptyState 必须使用 appColors.errorContainerColor",
                code.contains("iconContainer = appColors.errorContainerColor"),
            )
            assertTrue(
                "$path 错误态图标必须在 errorContainer 上使用 onErrorContainer 前景色",
                code.contains("iconTint = MaterialTheme.colorScheme.onErrorContainer"),
            )
            assertFalse(
                "$path 不得绕过语义 token 读取 MaterialTheme.colorScheme.errorContainer",
                code.contains("MaterialTheme.colorScheme.errorContainer"),
            )
        }
    }
}
