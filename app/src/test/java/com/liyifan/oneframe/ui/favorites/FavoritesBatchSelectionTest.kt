/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取 ui/favorites 的 FavoritesComponents.kt、FavoritesScreen.kt 与 values/values-en strings_favorites.xml
[OUTPUT]: 导出 FavoritesBatchSelectionTest（收藏多选集合切换、所选播放顺序按可见顺序过滤、RemovedBatch 映射为可撤销 Snackbar、收藏多选 UI 与中英资源源码门禁，4 个用例）
[POS]: test/ui/favorites 的收藏批量操作纯规则与源码门禁。锁定长按/菜单进入多选、共享撤销 Snackbar、FlowRow 不横向滚动、48dp 触达、选中态视觉与目录一致及读屏语义。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.favorites

import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.testing.KotlinSourceScanner
import com.liyifan.oneframe.ui.components.AppUndoSnackbarMessage
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FavoritesBatchSelectionTest {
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

    private fun group(label: String, vararg ids: Long): FavoriteGroup =
        FavoriteGroup(
            key = label,
            locationLabel = label,
            entries = ids.map { id ->
                FavoriteEntry(
                    item = MediaItemEntity(
                        id = id,
                        folderId = 1L,
                        uri = "content://media/$id",
                        title = "媒体 $id",
                        fileName = "media-$id.mp4",
                        mediaType = MediaType.VIDEO,
                        durationMs = 1_000L,
                        sizeBytes = 1_000L,
                        relativePath = "media-$id.mp4",
                        parentPath = "",
                        addedAt = id,
                        isFavorite = true,
                    ),
                    locationLabel = label,
                )
            },
        )

    @Test
    fun toggle_selection_adds_and_removes_ids_preserving_order() {
        assertEquals(listOf(3L), toggleFavoriteSelection(emptyList(), 3L))
        assertEquals(listOf(3L, 5L), toggleFavoriteSelection(listOf(3L), 5L))
        assertEquals(listOf(5L), toggleFavoriteSelection(listOf(3L, 5L), 3L))
        assertEquals(emptyList<Long>(), toggleFavoriteSelection(listOf(5L), 5L))
    }

    @Test
    fun selected_play_order_follows_visible_order_and_ignores_hidden_selection() {
        val groups = listOf(
            group("位置 A", 30L, 10L),
            group("位置 B", 20L, 40L),
        )
        assertEquals(listOf(10L, 20L), buildSelectedFavoritePlayOrder(groups, listOf(20L, 99L, 10L)))
        assertEquals(listOf(30L, 10L, 20L, 40L), buildSelectedFavoritePlayOrder(groups, setOf(30L, 10L, 20L, 40L)))
        assertTrue(buildSelectedFavoritePlayOrder(groups, emptyList()).isEmpty())
        assertTrue(buildSelectedFavoritePlayOrder(emptyList(), listOf(1L)).isEmpty())
    }

    @Test
    fun removed_batch_message_maps_to_undoable_snackbar_with_targets() {
        var undone: FavoritesMessage? = null
        val message = FavoritesMessage.RemovedBatch(listOf(1L, 2L)).toAppUndoSnackbarMessage(
            text = "已取消收藏 2 项",
            undoLabel = "撤销",
            onUndo = { target -> undone = target },
        )
        assertTrue("RemovedBatch 必须映射为带撤销动作的 Undoable", message is AppUndoSnackbarMessage.Undoable)
        val undoable = message as AppUndoSnackbarMessage.Undoable
        assertEquals("撤销", undoable.undoLabel)
        undoable.onUndo?.invoke()
        assertEquals(FavoritesMessage.RemovedBatch(listOf(1L, 2L)), undone)
        val zh = resource("values/strings_favorites.xml")
        val en = resource("values-en/strings_favorites.xml")
        assertTrue("中文缺少批量取消收藏消息", zh.contains("name=\"favorites_message_removed_selected_format\""))
        assertTrue("英文缺少批量取消收藏消息", en.contains("name=\"favorites_message_removed_selected_format\""))
    }

    @Test
    fun favorites_multiselect_ui_and_strings_gate() {
        val screen = source("ui/favorites/FavoritesScreen.kt")
        val components = source("ui/favorites/FavoritesComponents.kt")
        val code = KotlinSourceScanner.maskNonCode(components)
        val screenCode = KotlinSourceScanner.maskNonCode(screen)
        assertTrue(
            "收藏页必须支持多选状态与退出多选返回处理",
            screen.contains("var selectionMode by rememberSaveable { mutableStateOf(false) }") &&
                screen.contains("PredictiveBackHandler(enabled = selectionMode) { backFlow ->") &&
                screen.contains("backFlow.collect { }") &&
                screen.contains("FavoritesSelectionActionBar(") &&
                screen.contains("favorites_exit_selection"),
        )
        assertTrue(
            "收藏页必须把批量取消收藏与播放所选接入 ViewModel 与队列交接",
            screen.contains("onRemoveFavorites") &&
                screen.contains("onPlaySelected") &&
                screen.contains("buildSelectedFavoritePlayOrder(") &&
                screen.contains("viewModel.undoRemoveFavorites(message.mediaIds)"),
        )
        assertTrue(
            "多选操作栏提供全选/取消全选、取消收藏所选与播放所选且不横向滚动",
            code.contains("FavoritesSelectionActionBar(") &&
                code.contains("favorites_remove_selected_action") &&
                code.contains("favorites_play_selected_action") &&
                code.contains("favorites_select_all") &&
                code.contains("favorites_deselect_all") &&
                code.contains("FlowRow(") &&
                !code.contains("horizontalScroll"),
        )
        assertTrue(
            "多选操作栏保持 48dp 触达与读屏播报语义",
            code.contains("AppComponentTokens.TouchTarget") &&
                code.contains("contentDescription = selectionCountDescription") &&
                code.contains("liveRegion = LiveRegionMode.Polite") &&
                code.contains("stateDescription = removeStateDescription") &&
                code.contains("stateDescription = playStateDescription"),
        )
        assertTrue(
            "收藏行支持长按与菜单进入多选并保持选中态视觉与语义",
            code.contains("combinedClickable(") &&
                code.contains("onLongClick = onLongClick") &&
                code.contains("favorites_action_enter_selection") &&
                code.contains("selected = isSelected") &&
                code.contains("AppComponentTokens.SelectionBorderWidthCompact") &&
                code.contains("appColors.accentContainer") &&
                code.contains("SelectionMarker("),
        )
        assertTrue(
            "收藏页选中态使用行内选择标记与目录页一致",
            screenCode.contains("onToggleSelection =") && screenCode.contains("onEnterSelection ="),
        )
        val zh = resource("values/strings_favorites.xml")
        val en = resource("values-en/strings_favorites.xml")
        listOf(
            "favorites_action_enter_selection",
            "favorites_exit_selection",
            "favorites_select_all",
            "favorites_deselect_all",
            "favorites_remove_selected_action",
            "favorites_play_selected_action",
            "favorites_selected_count_title",
            "favorites_message_removed_selected_format",
            "favorites_message_restored_selected_format",
        ).forEach { key ->
            assertTrue("中文缺少 $key", zh.contains("\"$key\""))
            assertTrue("英文缺少 $key", en.contains("\"$key\""))
        }
        assertFalse("收藏多选不得硬编码中文按钮标签", components.contains("\"取消收藏所选\""))
    }
}
