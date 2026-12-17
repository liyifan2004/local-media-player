/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取 ui.favorites.FavoritesComponents 源码
[OUTPUT]: 导出 FavoritesRowLayoutPolicyTest（收藏行迁移共享 MediaListRow/MediaRowStackPolicy、移除硬编码中文筛选标签的源码门禁，2 个用例）
[POS]: test/ui/favorites 的收藏行演化测试。锁定收藏列表行复用共享无描边媒体行与紧凑堆叠规则，且筛选标签全部取自字符串资源。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.favorites

import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class FavoritesRowLayoutPolicyTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun sourceText(path: String): String =
        KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
            .readText(Charsets.UTF_8)

    @Test
    fun favorites_group_list_uses_shared_media_row_and_stack_policy() {
        val code = KotlinSourceScanner.maskNonCode(sourceText("ui/favorites/FavoritesComponents.kt"))
        assertTrue(
            "收藏行必须复用共享 MediaListRow 与 MediaRowStackPolicy",
            code.contains("MediaListRow(") &&
                code.contains("MediaRowStackPolicy.shouldStackActions("),
        )
        assertFalse(
            "收藏组件不得保留私有阈值副本",
            code.contains("CompactRowWidthThreshold") || code.contains("LargeFontScaleThreshold"),
        )
    }

    @Test
    fun favorites_filter_labels_are_resource_only() {
        val stripped = KotlinSourceScanner.stripComments(sourceText("ui/favorites/FavoritesComponents.kt"))
        assertFalse("不得再保留硬编码中文「全部」标签", stripped.contains("\"全部\""))
        assertFalse("不得再保留硬编码中文「视频」标签", stripped.contains("\"视频\""))
        assertFalse("不得再保留硬编码中文「音频」标签", stripped.contains("\"音频\""))
        assertTrue("筛选标签必须取自字符串资源", stripped.contains("R.string.favorites_filter_all"))
    }
}
