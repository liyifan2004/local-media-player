/*
[INPUT]: 依赖 JUnit 4、java.io.File、test/testing.KotlinSourceScanner 与 test/testing.makeMediaItem；读取 ui/home/HomeComponents.kt、ui/home/HomeRails.kt、ui/home/HomeDialogs.kt 与 ui/home/HomeScreen.kt
[OUTPUT]: 导出 HomeVisualModernizationTest（首页文件夹卡无描边并使用 large 圆角与 titleMedium 标题、封面 16:9 比例与单一内容类型单格规则、加载骨架与 FolderTile 同构的 16:9 封面与标题/路径/页脚行高预留及列数接线、空态限宽、多按钮空态动作全宽等宽与 Hero 按钮层级统一、轨道头复用 SectionHeader、共享 AppMediaCard（标题封面 8dp 间距）与 medium 圆角卡片、最近播放清空常规色与确认弹窗危险色、分组头紧凑合并文字按钮、FolderTile 重扫进度与占用原因接线，9 个用例）
[POS]: test/ui/home 的首页视觉现代化源码门禁。锁定首页卡片去描边改底色分层、标题元信息层级、封面比例与拼图规则、加载骨架与真实卡片同构不跳动、空态说明宽度上限、Hero 次级按钮底色统一、轨道头统一 SectionHeader 并复用共享 AppMediaCard、清空操作克制配色与合并操作内联到分组头。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.home

import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.testing.KotlinSourceScanner
import com.liyifan.oneframe.testing.makeMediaItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class HomeVisualModernizationTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun codeOf(path: String): String =
        KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
            .let { KotlinSourceScanner.maskNonCode(it.readText(Charsets.UTF_8)) }

    private fun functionBlock(code: String, startMarker: String, endMarker: String): String {
        val start = code.indexOf(startMarker)
        val end = code.indexOf(endMarker, start + startMarker.length)
        assertTrue("找不到 $startMarker 区块", start >= 0 && end > start)
        return code.substring(start, end)
    }

    @Test
    fun folder_tile_uses_borderless_surface_large_radius_and_title_hierarchy() {
        val code = codeOf("ui/home/HomeComponents.kt")
        val tile = functionBlock(code, "internal fun FolderTile(", "@Composable\ninternal fun FolderGroupHeader(")
        assertFalse("FolderTile 不得再使用外框描边", tile.contains("BorderStroke") || tile.contains("border ="))
        assertTrue(
            "FolderTile 必须使用 surface 底色与 shapes.large 16dp 圆角",
            tile.contains("color = appColors.surface") && tile.contains("shape = MaterialTheme.shapes.large"),
        )
        assertTrue(
            "FolderTile 标题必须使用 titleMedium",
            tile.contains("style = MaterialTheme.typography.titleMedium"),
        )
        assertTrue(
            "FolderTile 封面必须使用 16:9 比例",
            tile.contains("aspectRatio(if (wide) 2.8f else 16f / 9f)"),
        )
        assertTrue(
            "FolderTile 更多按钮应使用克制的 28dp 遮罩圆与 16dp 图标",
            tile.contains("size(AppIconSize.s28)") && tile.contains("size(AppIconSize.s16)"),
        )
    }

    @Test
    fun folder_tile_shows_rescan_progress_and_busy_reason() {
        val code = codeOf("ui/home/HomeComponents.kt")
        val tile = functionBlock(code, "internal fun FolderTile(", "@Composable\ninternal fun FolderGroupHeader(")
        assertTrue(
            "FolderTile 接收可选 scanProgress 并在页脚以复数资源显示已扫描数量",
            tile.contains("scanProgress: MediaScanProgress? = null") &&
                tile.contains("R.plurals.home_rescan_progress_format") &&
                tile.contains("text = scanningProgressLabel"),
        )
        assertTrue(
            "其他文件夹扫描中菜单项禁用并展示明确占用原因文案",
            tile.contains("!rescanEnabled -> rescanBusyLabel") &&
                tile.contains("enabled = isScanning || rescanEnabled"),
        )
        val home = codeOf("ui/home/HomeScreen.kt")
        assertTrue(
            "HomeRoute 将 rescanState.scanProgress 透传并仅传给正在扫描的文件夹卡",
            home.contains("scanProgress = rescanState.scanProgress") &&
                home.contains("scanProgress = if (scanningFolderId == summary.folder.id)"),
        )
    }

    @Test
    fun empty_home_caps_description_width_and_keeps_compact_actions() {
        val code = codeOf("ui/home/HomeComponents.kt")
        val empty = functionBlock(code, "internal fun EmptyHome(", "\n}\n")
        assertTrue(
            "EmptyHome 必须把空态内容限制到 AppLayout.dialogMaxWidth 宽度",
            empty.contains("widthIn(max = AppLayout.dialogMaxWidth)"),
        )
        assertTrue(
            "EmptyHome 主按钮保留强调层级、次按钮使用 secondary 样式",
            empty.contains("AppPrimaryButton(") && empty.contains("AppSecondaryButton("),
        )
        assertTrue(
            "多按钮空态动作容器与主次按钮全宽等宽，单按钮仍保持紧凑居中",
            empty.contains("val hasSecondaryAction = onNetworkMediaClick != null") &&
                empty.contains("modifier = Modifier.fillMaxWidth()") &&
                empty.contains("actionModifier.fillMaxWidth()") &&
                empty.contains("modifier = Modifier.fillMaxWidth(),") &&
                empty.contains("horizontalAlignment = Alignment.CenterHorizontally"),
        )
    }

    @Test
    fun hero_buttons_share_padding_and_restrained_secondary_surface() {
        val code = codeOf("ui/home/HomeComponents.kt")
        val hero = functionBlock(code, "internal fun ContinueHeroCard(", "@Composable\ninternal fun FolderTile(")
        assertTrue(
            "Hero 次级按钮必须使用 OverlayPillScrim 底色与统一 20dp 水平内边距",
            hero.contains("MediaOverlayTokens.OverlayPillScrim") &&
                hero.contains("horizontal = Spacing.s20, vertical = Spacing.s8"),
        )
        assertTrue(
            "Hero 主按钮与次级按钮图标文案间距统一为 8dp",
            Regex("""Spacer\(Modifier\.width\(Spacing\.s8\)\)""").findAll(hero).count() >= 2,
        )
    }

    @Test
    fun rails_use_shared_section_header_and_medium_card_radius() {
        val rails = codeOf("ui/home/HomeRails.kt")
        assertTrue(
            "最近播放标题必须复用 SectionHeader 并在大字号下保留独立操作行",
            rails.contains("SectionHeader(") &&
                rails.contains("trailing = {") &&
                rails.contains("R.string.home_recently_played"),
        )
        assertFalse("HomeRails 不得保留旧 RecentRailTitle 私有标题", rails.contains("RecentRailTitle"))
        assertTrue(
            "轨道卡片与封面统一 shapes.medium 圆角",
            Regex("""MaterialTheme\.shapes\.medium""").findAll(rails).count() >= 4 &&
                !rails.contains("MaterialTheme.shapes.small"),
        )
        val mediaCard = codeOf("ui/components/AppMediaCard.kt")
        assertTrue(
            "轨道卡片复用共享 AppMediaCard 且标题与封面间距收敛为 8dp",
            rails.contains("AppMediaCard(") &&
                mediaCard.contains("Spacer(Modifier.height(Spacing.s8))") &&
                !rails.contains("Spacer(Modifier.height(AppSpacing.sectionHeaderGap))"),
        )
    }

    @Test
    fun folder_cover_layout_uses_single_surface_for_single_type_and_mosaic_for_mixed() {
        val audioOnly = listOf(
            makeMediaItem(id = 1L, mediaType = MediaType.AUDIO, fileName = "a.mp3"),
            makeMediaItem(id = 2L, mediaType = MediaType.AUDIO, fileName = "b.mp3"),
        )
        val videoOnly = listOf(
            makeMediaItem(id = 3L, mediaType = MediaType.VIDEO, fileName = "a.mp4"),
            makeMediaItem(id = 4L, mediaType = MediaType.VIDEO, fileName = "b.mp4"),
        )
        val mixed = listOf(
            makeMediaItem(id = 5L, mediaType = MediaType.AUDIO, fileName = "a.mp3"),
            makeMediaItem(id = 6L, mediaType = MediaType.VIDEO, fileName = "b.mp4"),
        )
        assertEquals(FolderCoverLayout.SINGLE_AUDIO, folderCoverLayoutFor(audioOnly))
        assertEquals(FolderCoverLayout.SINGLE_VIDEO, folderCoverLayoutFor(videoOnly))
        assertEquals(FolderCoverLayout.MOSAIC, folderCoverLayoutFor(mixed))
        assertEquals(FolderCoverLayout.SINGLE_AUDIO, folderCoverLayoutFor(emptyList()))

        val code = codeOf("ui/home/HomeComponents.kt")
        val mosaic = functionBlock(code, "internal fun FolderCoverMosaic(", "internal fun EmptyHome(")
        val singleAudio = functionBlock(
            mosaic,
            "FolderCoverLayout.SINGLE_AUDIO ->",
            "FolderCoverLayout.SINGLE_VIDEO ->",
        )
        assertTrue(
            "全音频文件夹显示单一居中大音符图标与柔和底色，不再重复 4 个音符",
            singleAudio.contains("AppIcons.MusicNote") &&
                singleAudio.contains("appColors.thumbnailPlaceholderIcon") &&
                singleAudio.contains("AppIconSize.s48") &&
                !singleAudio.contains("repeat("),
        )
        assertTrue(
            "混合类型保留 2x2 拼图",
            mosaic.contains("FolderCoverLayout.MOSAIC") &&
                mosaic.contains("items.take(4).chunked(2)"),
        )
    }

    @Test
    fun recent_clear_uses_regular_color_while_confirm_dialog_keeps_error() {
        val rails = codeOf("ui/home/HomeRails.kt")
        val actions = functionBlock(rails, "private fun RecentRailActions(", "internal fun FavoritesRail(")
        assertTrue(
            "最近播放「清空」入口使用常规次级色",
            actions.contains("color = appColors.textSecondary"),
        )
        assertFalse(
            "最近播放「清空」入口不得使用危险错误色",
            actions.contains("color = appColors.error"),
        )
        val dialogs = codeOf("ui/home/HomeDialogs.kt")
        val clearDialog = functionBlock(dialogs, "internal fun ClearRecentDialog(", "internal fun DeleteFolderDialog(")
        assertTrue(
            "清空最近确认弹窗的确认按钮保留危险错误色",
            clearDialog.contains("color = appColors.error"),
        )
    }

    @Test
    fun home_skeleton_mirrors_folder_card_structure_and_row_heights() {
        val skeleton = codeOf("ui/components/SkeletonPlaceholder.kt")
        val components = codeOf("ui/home/HomeComponents.kt")
        val home = codeOf("ui/home/HomeScreen.kt")
        assertTrue(
            "文件夹卡占位必须使用与真实卡片一致的 surface 底色、shapes.large 圆角与 16:9 封面块",
            skeleton.contains("private const val FolderCoverAspectRatio = 16f / 9f") &&
                skeleton.contains("aspectRatio(FolderCoverAspectRatio)") &&
                skeleton.contains("MaterialTheme.shapes.large") &&
                skeleton.contains("background(appColors.surface)") &&
                !skeleton.contains("1.9f") &&
                !skeleton.contains("FolderPlaceholderAspectRatio"),
        )
        assertTrue(
            "占位必须保留标题/路径/页脚三段结构与真实行高预留",
            skeleton.contains("MaterialTheme.typography.titleMedium.lineHeight.toDp()") &&
                skeleton.contains("val titleMinHeight = titleLineHeight + titleLineHeight") &&
                skeleton.contains("MaterialTheme.typography.bodySmall.lineHeight.toDp()") &&
                skeleton.contains("ScreenLayoutPolicy.GRID_LARGE_FONT_SCALE") &&
                skeleton.contains("val footerMinHeight = maxOf(AppSpinnerDefaults.SmallSize, bodySmallLineHeight * footerMaxLines)") &&
                skeleton.contains("SkeletonLine("),
        )
        assertTrue(
            "HomeComponents 的 FolderTile 与骨架占位共用同一组行高与页脚预留公式",
            components.contains("val titleLineHeight = with(density) {\n        MaterialTheme.typography.titleMedium.lineHeight.toDp()\n    }") &&
                components.contains("val titleMinHeight = titleLineHeight + titleLineHeight") &&
                components.contains("val footerMinHeight = maxOf(AppSpinnerDefaults.SmallSize, footerLineHeight * footerMaxLines)"),
        )
        assertTrue(
            "HomeSkeletonPlaceholder 支持列数参数并由 HomeScreen 按网格列数计算传入",
            skeleton.contains("fun HomeSkeletonPlaceholder(\n    modifier: Modifier = Modifier,\n    columns: Int = DefaultFolderPlaceholderColumns,\n)") &&
                skeleton.contains("repeat(skeletonColumns)") &&
                home.contains(
                    "HomeSkeletonPlaceholder(\n" +
                        "                        modifier = Modifier.fillMaxSize(),\n" +
                        "                        columns = ScreenLayoutPolicy.gridColumns(\n" +
                        "                            contentWidthDp,\n" +
                        "                            if (televisionDevice) 280f else 180f,\n" +
                        "                            fontScale = LocalDensity.current.fontScale,\n" +
                        "                        ),\n" +
                        "                    )",
                ),
        )
    }

    @Test
    fun folder_group_header_uses_compact_inline_merge_action() {
        val code = codeOf("ui/home/HomeComponents.kt")
        val header = functionBlock(code, "internal fun FolderGroupHeader(", "internal fun FolderCoverMosaic(")
        assertTrue(
            "合并动作位于分组标题行尾并使用紧凑短文案",
            header.contains("AppTextButton(") &&
                header.contains("R.string.home_merge_short") &&
                header.contains("R.string.home_merge_to_parent_format"),
        )
        assertTrue(
            "紧凑合并按钮通过语义保留完整目标与仅调整分组说明",
            header.contains("contentDescription = mergeDescription"),
        )
        assertFalse(
            "分组头不得再渲染占满整行的合并卡片 Surface",
            header.contains("Surface("),
        )
    }

    @Test
    fun home_text_buttons_inherit_shared_label_style_without_local_overrides() {
        val files = listOf(
            "ui/home/HomeComponents.kt",
            "ui/home/HomeRails.kt",
            "ui/home/HomeDialogs.kt",
            "ui/home/NetworkMediaDialog.kt",
        )
        for (path in files) {
            val blocks = KotlinSourceScanner.callBlocks(codeOf(path), "AppTextButton")
            assertTrue("$path 应包含 AppTextButton 调用", blocks.isNotEmpty())
            for (block in blocks) {
                assertFalse(
                    "$path AppTextButton 文案不得显式覆盖 typography.label 或 fontWeight",
                    block.text.contains("typography.label") || block.text.contains("fontWeight"),
                )
            }
        }
    }
}
