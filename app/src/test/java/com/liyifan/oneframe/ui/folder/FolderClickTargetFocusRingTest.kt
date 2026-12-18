/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取 ui/folder 下 FolderMediaItems.kt、FolderMediaGridTile.kt、FolderTagDialog.kt 源码
[OUTPUT]: 导出 FolderClickTargetFocusRingTest（列表子文件夹行、媒体列表行、网格媒体卡与标签行接入共享焦点环并保留 Role/onClickLabel 语义的源码门禁，1 个用例）
[POS]: test/ui/folder 的点击目标焦点环门禁。锁定子文件夹列表行、网格媒体卡与标签行自有 clickable/combinedClickable/triStateToggleable 统一经 MutableInteractionSource 与 rememberAppFocusIndicationForShape 绘制焦点环，并锁定目录媒体列表行复用共享 MediaListRow 的 combinedClickable 焦点环与长按/点击标签。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderClickTargetFocusRingTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun codeOf(path: String): String =
        KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
            .let { KotlinSourceScanner.maskNonCode(it.readText(Charsets.UTF_8)) }

    @Test
    fun folder_click_targets_use_shared_focus_ring_and_keep_semantics() {
        val items = codeOf("ui/folder/FolderMediaItems.kt")
        val subfolderStart = items.indexOf("internal fun SubfolderListRow(")
        val subfolderEnd = items.indexOf("internal fun MediaListRow(", subfolderStart)
        assertTrue("应找到 SubfolderListRow", subfolderStart >= 0 && subfolderEnd > subfolderStart)
        val subfolderRow = items.substring(subfolderStart, subfolderEnd)
        assertTrue(
            "子文件夹列表行可点击目标必须接入共享焦点环并保留 Role.Button 与打开文件夹标签",
            subfolderRow.contains("MutableInteractionSource()") &&
                subfolderRow.contains("rememberAppFocusIndicationForShape(") &&
                subfolderRow.contains("interactionSource = interactionSource") &&
                subfolderRow.contains("indication = focusIndication") &&
                subfolderRow.contains("role = Role.Button") &&
                subfolderRow.contains("R.string.folder_action_open_folder"),
        )
        val mediaStart = items.indexOf("internal fun MediaListRow(")
        val mediaEnd = items.indexOf("@Composable\nprivate fun FolderRowActions(", mediaStart)
        assertTrue("应找到 MediaListRow", mediaStart >= 0 && mediaEnd > mediaStart)
        val mediaRow = items.substring(mediaStart, mediaEnd)
        val sharedRow = codeOf("ui/components/MediaListRow.kt")
        assertTrue(
            "目录媒体列表行必须复用共享 MediaListRow 并传递长按与点击标签",
            mediaRow.contains("SharedMediaListRow(") &&
                mediaRow.contains("onClickLabel = clickLabel") &&
                mediaRow.contains("onLongClickLabel = longClickLabel") &&
                mediaRow.contains("onLongClick ="),
        )
        assertTrue(
            "共享 MediaListRow 的 combinedClickable 必须接入共享焦点环并保留 Role.Button 与点击/长按标签",
            sharedRow.contains("MutableInteractionSource()") &&
                sharedRow.contains("rememberAppFocusIndicationForShape(") &&
                sharedRow.contains("combinedClickable(") &&
                sharedRow.contains("interactionSource = interactionSource") &&
                sharedRow.contains("indication = focusIndication") &&
                sharedRow.contains("role = Role.Button") &&
                sharedRow.contains("onClickLabel = onClickLabel") &&
                sharedRow.contains("onLongClickLabel = onLongClickLabel"),
        )

        val grid = codeOf("ui/folder/FolderMediaGridTile.kt")
        val gridStart = grid.indexOf("internal fun MediaGridTile(")
        assertTrue("应找到 MediaGridTile", gridStart >= 0)
        val gridTile = grid.substring(gridStart)
        assertTrue(
            "媒体网格卡 combinedClickable 必须接入共享焦点环并保留 Role.Button 与标签",
            gridTile.contains("MutableInteractionSource()") &&
                gridTile.contains("rememberAppFocusIndicationForShape(") &&
                gridTile.contains("combinedClickable(") &&
                gridTile.contains("interactionSource = interactionSource") &&
                gridTile.contains("indication = focusIndication") &&
                gridTile.contains("role = Role.Button") &&
                gridTile.contains("onClickLabel = clickLabel") &&
                gridTile.contains("onLongClickLabel = longClickLabel"),
        )

        val dialog = codeOf("ui/folder/FolderTagDialog.kt")
        val rowStart = dialog.indexOf("private fun FolderTagRow(")
        assertTrue("应找到 FolderTagRow", rowStart >= 0)
        val tagRow = dialog.substring(rowStart)
        assertTrue(
            "标签行 triStateToggleable 必须接入共享焦点环并保留 Role.Checkbox",
            tagRow.contains("MutableInteractionSource()") &&
                tagRow.contains("rememberAppFocusIndicationForShape(") &&
                tagRow.contains("triStateToggleable(") &&
                tagRow.contains("interactionSource = interactionSource") &&
                tagRow.contains("indication = focusIndication") &&
                tagRow.contains("role = Role.Checkbox"),
        )
    }
}
