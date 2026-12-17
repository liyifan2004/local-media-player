/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取 ui/home/HomeComponents.kt
[OUTPUT]: 导出 FolderTileOverlayStructureTest（首页文件夹卡更多按钮为整卡同级叠加节点、关闭归还焦点、根文件夹隐藏重命名与标题两行最小高度 4 个用例）
[POS]: test/ui/home 的首页文件夹卡无障碍与布局门禁。防止更多操作按钮再次嵌套进整卡 AppClickableSurface 导致读屏无法独立聚焦，并锁定根文件夹不可重命名与同行卡片标题等高预留。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.home

import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class FolderTileOverlayStructureTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }
    private val folderTileSource: String by lazy {
        val source = KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/home/HomeComponents.kt" }
            .readText(Charsets.UTF_8)
        val start = source.indexOf("internal fun FolderTile(")
        val end = source.indexOf("@Composable\ninternal fun FolderGroupHeader(", start)
        assertTrue("找不到 FolderTile 函数块", start >= 0 && end > start)
        source.substring(start, end)
    }

    @Test
    fun folder_tile_more_button_is_sibling_of_clickable_surface() {
        val surfaceBlocks = KotlinSourceScanner.callBlocks(folderTileSource, "AppClickableSurface")
        assertTrue("FolderTile 必须包含整卡 AppClickableSurface", surfaceBlocks.isNotEmpty())
        assertTrue(
            "更多操作按钮不得嵌套在 AppClickableSurface 内",
            surfaceBlocks.none { block -> block.text.contains("AppFocusIconButton") },
        )
        assertTrue(
            "整卡点击区必须保留标题与描述",
            surfaceBlocks.any { block ->
                block.text.contains("text = displayName") && block.text.contains("text = footerText")
            },
        )
        val moreButtons = KotlinSourceScanner.callBlocks(folderTileSource, "AppFocusIconButton")
        assertTrue(
            "FolderTile 必须存在带 48dp 热区的独立更多操作按钮",
            moreButtons.any { block ->
                block.text.contains("IconButtonSize") && block.text.contains("MoreVert")
            },
        )
        assertTrue(
            "更多操作按钮必须声明文件夹操作可访问名称",
            moreButtons.any { block -> block.text.contains("contentDescription = folderActionsLabel") },
        )
    }

    @Test
    fun folder_tile_menu_returns_focus_to_trigger() {
        val menus = KotlinSourceScanner.callBlocks(folderTileSource, "AppDropdownMenu")
        assertTrue(
            "FolderTile 更多菜单必须在关闭后归还触发按钮焦点",
            menus.any { block -> block.text.contains("returnFocusRequester = menuTriggerRequester") },
        )
    }

    @Test
    fun folder_tile_hides_rename_action_for_root_folder() {
        assertTrue(
            "FolderTile 必须经 FolderAliasPolicy.isRootFolder 判定根文件夹",
            folderTileSource.contains("val canRename = !FolderAliasPolicy.isRootFolder(summary.folder.sourcePath)"),
        )
        assertTrue(
            "FolderTile 重命名菜单项必须受 canRename 保护，避免根文件夹重命名成功但界面仍固定显示根名",
            folderTileSource.contains("if (canRename) {") &&
                folderTileSource.contains("onRenameRequest()"),
        )
    }

    @Test
    fun folder_tile_reserves_two_line_title_height_for_equal_row_heights() {
        assertTrue(
            "FolderTile 标题必须按 titleSmall 两行行高预留最小高度",
            folderTileSource.contains("MaterialTheme.typography.titleSmall.lineHeight.toDp()") &&
                folderTileSource.contains("modifier = Modifier.heightIn(min = titleMinHeight)"),
        )
    }
}
