/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取 ui/folder/FolderMediaItems.kt 与 FolderMediaGridTile.kt
[OUTPUT]: 导出 FolderMetaAndActionGateTest（目录列表行与网格卡短信息块合并、收藏星标固定槽位与操作顺序、相邻操作按钮间距 >= AppSpacing.controlGap、行尾图标色与列表行/缩略图 shapes.small 圆角统一源码门禁，4 个用例）
[POS]: test/ui/folder 的目录条目设计原则回归门禁。锁定类型/状态/排序依据合入同一 FlowRow 短信息块，以及网格卡与列表行操作区固定显示收藏星标与更多按钮且位置不随收藏状态变化。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderMetaAndActionGateTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun codeOf(path: String): String =
        KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
            .let { KotlinSourceScanner.maskNonCode(it.readText(Charsets.UTF_8)) }

    @Test
    fun short_meta_fields_share_one_flow_row_block_in_list_row_and_grid_tile() {
        val items = codeOf("ui/folder/FolderMediaItems.kt")
        val bodyStart = items.indexOf("private fun RowScope.MediaListRowBody(")
        val bodyEnd = items.indexOf("internal fun shouldStackFolderMediaRowActions(", bodyStart)
        assertTrue("应找到 MediaListRowBody", bodyStart >= 0 && bodyEnd > bodyStart)
        val body = items.substring(bodyStart, bodyEnd)
        val flowStart = body.indexOf("FlowRow(")
        assertTrue("列表行必须用 FlowRow 组织短信息块", flowStart >= 0)
        val flowBlock = body.substring(flowStart, matchingBraceEnd(body, body.indexOf('{', flowStart)))
        assertTrue(
            "类型与排序依据必须合并为单个单行元信息文本，与观看状态及标签芯片同处一个短信息块",
            flowBlock.contains("MediaMetaText(item = item, sortMetaText = sortMetaText)") &&
                flowBlock.contains("WatchStatusBadge(") &&
                flowBlock.contains("MediaTagChips("),
        )
        assertFalse(
            "排序依据不得作为 FlowRow 独立子项拆行，禁止残留 MetaSeparator 或单独排序 Text",
            flowBlock.contains("MetaSeparator") ||
                items.contains("private fun MetaSeparator") ||
                flowBlock.contains("text = sortMetaText"),
        )
        val metaStart = items.indexOf("internal fun MediaMetaText(")
        assertTrue("应找到 MediaMetaText", metaStart >= 0)
        val metaCode = items.substring(metaStart)
        assertTrue(
            "类型与排序依据必须经 folder_list_meta_combined_format 合并为单个 Text 且不可拆分",
            metaCode.contains("R.string.folder_list_meta_combined_format") &&
                metaCode.contains("sortMetaText != baseMetaText") &&
                metaCode.contains("maxLines = 1") &&
                Regex("""bodySmall\.tabular\(\)""").containsMatchIn(metaCode),
        )
        assertFalse(
            "MediaMetaText 不得拆成多个 Text 或允许换行",
            Regex("""\bText\(""").findAll(metaCode).count() != 1 ||
                metaCode.contains("maxLines = 2"),
        )
        assertTrue(
            "长标题必须先于短信息块独立成行",
            body.indexOf("HighlightedText(") in 0 until flowStart,
        )
        assertFalse(
            "排序依据不得再单独占据第三行 Text 块",
            body.substring(flowBlock.length + flowStart).contains("sortMetaText"),
        )

        val grid = codeOf("ui/folder/FolderMediaGridTile.kt")
        val gridFlowStart = grid.indexOf("FlowRow(")
        assertTrue("网格卡必须用 FlowRow 组织短信息块", gridFlowStart >= 0)
        val gridFlowBlock = grid.substring(
            gridFlowStart,
            matchingBraceEnd(grid, grid.indexOf('{', gridFlowStart)),
        )
        assertTrue(
            "网格卡类型元信息与标签芯片合入同一 FlowRow 短信息块",
            gridFlowBlock.contains("MediaMetaText(item = item)") &&
                gridFlowBlock.contains("MediaTagChips("),
        )
        val resZh = File(workingDir, "src/main/res/values/strings_folder.xml").let {
            if (it.isFile) it else File(workingDir, "app/src/main/res/values/strings_folder.xml")
        }.readText(Charsets.UTF_8)
        val resEn = File(workingDir, "src/main/res/values-en/strings_folder.xml").let {
            if (it.isFile) it else File(workingDir, "app/src/main/res/values-en/strings_folder.xml")
        }.readText(Charsets.UTF_8)
        assertTrue(
            "中英均提供「类型 · 排序依据」合并格式资源",
            resZh.contains("<string name=\"folder_list_meta_combined_format\">%1${'$'}s · %2${'$'}s</string>") &&
                resEn.contains("<string name=\"folder_list_meta_combined_format\">%1${'$'}s · %2${'$'}s</string>"),
        )
    }

    @Test
    fun favorite_star_keeps_fixed_slot_in_grid_tile_and_list_rows() {
        val grid = codeOf("ui/folder/FolderMediaGridTile.kt")
        assertFalse(
            "网格卡收藏星标不得只在已收藏时出现",
            grid.contains("if (item.isFavorite)"),
        )
        val gridActionsStart = grid.indexOf("FavoriteToggleButton(")
        val gridMoreStart = grid.indexOf("MediaMoreActionsButton(", gridActionsStart)
        assertTrue(
            "网格卡底部操作行固定按星标在左、更多在右排列",
            gridActionsStart >= 0 && gridMoreStart > gridActionsStart,
        )

        val items = codeOf("ui/folder/FolderMediaItems.kt")
        assertFalse(
            "列表行收藏星标不得只在已收藏时出现",
            items.contains("if (item.isFavorite)"),
        )
        assertTrue(
            "列表行堆叠与非堆叠两种布局都固定显示收藏星标按钮",
            Regex("""FavoriteToggleButton\(""").findAll(items).count() == 2,
        )
        assertTrue(
            "列表行正文尾部固定预留两个 48dp 操作位",
            items.contains("AppComponentTokens.TouchTarget + AppComponentTokens.TouchTarget"),
        )
    }

    @Test
    fun adjacent_action_buttons_keep_control_gap_spacing() {
        val items = codeOf("ui/folder/FolderMediaItems.kt")
        assertTrue(
            "列表行收藏与更多按钮间距必须为 AppSpacing.controlGap (8dp)",
            Regex("""horizontalArrangement = Arrangement\.spacedBy\(\s*AppSpacing\.controlGap,\s*Alignment\.End,?\s*\)""")
                .containsMatchIn(items),
        )
        assertFalse(
            "列表行操作按钮不得再用 4dp 间距",
            Regex("""horizontalArrangement = Arrangement\.spacedBy\(\s*Spacing\.s4,\s*Alignment\.End,?\s*\)""")
                .containsMatchIn(items),
        )
        val grid = codeOf("ui/folder/FolderMediaGridTile.kt")
        assertTrue(
            "网格卡收藏与更多按钮间距必须为 AppSpacing.controlGap (8dp)",
            grid.contains("horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap)"),
        )
        assertTrue(
            "网格卡仍保留 48dp 触达组件调用",
            grid.contains("FavoriteToggleButton(") && grid.contains("MediaMoreActionsButton("),
        )
    }

    @Test
    fun row_trailing_icon_tints_and_media_row_shape_match_shared_rows() {
        val menu = codeOf("ui/folder/FolderMediaItemMenu.kt")
        val moreStart = menu.indexOf("internal fun MediaMoreActionsButton(")
        val favoriteStart = menu.indexOf("internal fun FavoriteToggleButton(", moreStart)
        assertTrue("应找到 MediaMoreActionsButton", moreStart >= 0 && favoriteStart > moreStart)
        val moreBlock = menu.substring(moreStart, favoriteStart)
        val favoriteBlock = menu.substring(favoriteStart)
        assertTrue(
            "目录行尾更多按钮常态必须使用 textTertiary，与收藏星标未选态及搜索/收藏/历史行尾一致",
            moreBlock.contains("tint = appColors.textTertiary") &&
                !moreBlock.contains("tint = appColors.textSecondary"),
        )
        assertTrue(
            "收藏星标未选态保持 textTertiary、已收藏使用 accent",
            favoriteBlock.contains("tint = if (isFavorite) appColors.accent else appColors.textTertiary"),
        )
        val items = codeOf("ui/folder/FolderMediaItems.kt")
        val mediaRowStart = items.indexOf("internal fun MediaListRow(")
        val mediaRowEnd = items.indexOf("private fun RowScope.MediaListRowBody(", mediaRowStart)
        assertTrue("应找到 MediaListRow", mediaRowStart >= 0 && mediaRowEnd > mediaRowStart)
        val mediaRow = items.substring(mediaRowStart, mediaRowEnd)
        val bodyBlock = items.substring(mediaRowEnd)
        assertTrue(
            "目录媒体列表行与共享 MediaListRow 一致使用 shapes.small 圆角",
            mediaRow.contains("val shape = MaterialTheme.shapes.small") &&
                !mediaRow.contains("MaterialTheme.shapes.medium") &&
                bodyBlock.contains(".clip(MaterialTheme.shapes.small)") &&
                bodyBlock.contains("shape = MaterialTheme.shapes.small") &&
                !bodyBlock.contains("MaterialTheme.shapes.medium"),
        )
        val grid = codeOf("ui/folder/FolderMediaGridTile.kt")
        assertTrue(
            "网格卡继续保持 shapes.large 16dp 圆角",
            grid.contains("val shape = MaterialTheme.shapes.large"),
        )
    }

    private fun matchingBraceEnd(code: String, openIndex: Int): Int {
        var depth = 0
        for (index in openIndex until code.length) {
            when (code[index]) {
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) return index + 1
                }
            }
        }
        return code.length
    }
}
