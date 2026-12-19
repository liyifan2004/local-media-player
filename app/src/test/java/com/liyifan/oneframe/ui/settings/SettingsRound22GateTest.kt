/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取 domain/SubtitleStylePolicy.kt、ui/settings 下 SettingsLibraryStatsSection.kt、SettingsComponents.kt、SettingsResetSection.kt、SettingsCacheSection.kt、SettingsResetViewModel.kt、SettingsCacheViewModel.kt、SettingsLabelMappings.kt、SubtitlePreviewSection.kt、ui/player/PlayerScreenLayout.kt、ui/theme/Color.kt、ui/components/AppOutlinedTextField.kt、drawable/ic_notification_oneframe.xml、values/values-en 的 strings_settings.xml 与 docs/design-system.md
[OUTPUT]: 导出 SettingsRound22GateTest（统计已导入文件夹专用复数、应用图标选中卡勾选徽标、设计规范 v2.30 与实现同构、设置备份确认列出应用语言、字幕无背景/描边透明与琥珀色资源源码、字幕预览中灰暖调纯色底四色文字 ≥4.5:1 对比度与设计规范 v2.34 §2.1 token 登记门禁、设计规范 v2.34 隐藏标签槽 token 与通知图标资源引用同步、恢复默认与缓存清理 ViewModel 作用域门禁，共 8 个用例）
[POS]: test/ui/settings 的第二十二轮验收回归门禁。锁定图表/文案/字幕样式与异步操作作用域的验收修复，防止统计单位、选中态单一颜色线索、设计文档失同步、备份确认遗漏语言、字幕假透明/禁用青色、字幕预览渐变亮底或绿色低对比不可读与组合作用域任务丢失复发。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SettingsRound22GateTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun rawSource(path: String): String = if (path == "ui/player/PlayerScreenLayout.kt") {
        KotlinSourceScanner.playerScreenLayoutSource(mainJavaDir, mask = false)
    } else {
        KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
            .readText(Charsets.UTF_8)
    }

    private fun codeOf(path: String): String = KotlinSourceScanner.maskNonCode(rawSource(path))

    private fun resource(relativePath: String): String {
        val candidates = listOf(
            File(workingDir, "src/main/res/$relativePath"),
            File(workingDir, "app/src/main/res/$relativePath"),
        )
        return candidates.first { it.isFile }.readText(Charsets.UTF_8)
    }

    private fun stringValue(xml: String, name: String): String = Regex("""<string name="$name">([^<]*)</string>""").find(xml)?.groupValues?.get(1).orEmpty()

    private fun pluralItems(xml: String, name: String): Map<String, String> {
        val block = Regex("""<plurals name="$name">([\s\S]*?)</plurals>""")
            .find(xml)?.groupValues?.get(1).orEmpty()
        return Regex("""<item quantity="([^"]+)">([^<]*)</item>""").findAll(block)
            .associate { match -> match.groupValues[1] to match.groupValues[2] }
    }

    private fun designSystemDoc(): String {
        val candidates = buildList {
            add(File(workingDir, "docs/design-system.md"))
            var cursor: File? = workingDir
            while (cursor != null) {
                add(File(cursor, "docs/design-system.md"))
                cursor = cursor.parentFile
            }
        }
        return candidates.first { it.isFile }.readText(Charsets.UTF_8)
    }

    @Test
    fun imported_folders_stat_uses_dedicated_folder_plural() {
        val stats = rawSource("ui/settings/SettingsLibraryStatsSection.kt")
        val labelIndex = stats.indexOf("R.string.settings_stats_imported_folders_label")
        assertTrue("找不到已导入文件夹统计项", labelIndex >= 0)
        val folderBlock = stats.substring(labelIndex, (labelIndex + 420).coerceAtMost(stats.length))
        assertTrue(
            "已导入文件夹必须使用文件夹专用复数资源而非通用条目复数",
            folderBlock.contains("R.plurals.settings_stats_folders_count_format") &&
                !folderBlock.contains("R.plurals.settings_stats_count_format"),
        )
        val totalBlock = stats.substring(
            stats.indexOf("R.string.settings_stats_total_label"),
            stats.indexOf("R.string.settings_stats_used_label"),
        )
        assertTrue(
            "媒体总数继续使用通用条目复数资源",
            totalBlock.contains("R.plurals.settings_stats_count_format"),
        )
        val zh = pluralItems(resource("values/strings_settings.xml"), "settings_stats_folders_count_format")
        val en = pluralItems(resource("values-en/strings_settings.xml"), "settings_stats_folders_count_format")
        assertEquals("中文单数值单位与媒体总数一致，不重复标签文件夹", "%1\$d 个", zh["one"])
        assertEquals("中文复数值单位与媒体总数一致，不重复标签文件夹", "%1\$d 个", zh["other"])
        assertEquals("英文单数值只保留数字避免 Imported folders / 1 folder 重复", "%1\$d", en["one"])
        assertEquals("英文复数值只保留数字避免 Imported folders / 4 folders 重复", "%1\$d", en["other"])
    }

    @Test
    fun selected_app_icon_card_shows_decorative_check_badge_without_layout_shift() {
        val components = rawSource("ui/settings/SettingsComponents.kt")
        val cardStart = components.indexOf("private fun AppIconStyleCard(")
        val cardEnd = components.indexOf("private fun AppIconStylePreview(", cardStart)
        assertTrue("找不到 AppIconStyleCard 实现", cardStart >= 0 && cardEnd > cardStart)
        val card = components.substring(cardStart, cardEnd)
        assertTrue(
            "选中图标卡必须叠加右上角 Check 徽标作为非颜色状态线索",
            card.contains("if (selected) {") &&
                card.contains(".align(Alignment.TopEnd)") &&
                card.contains("AppIcons.Check") &&
                card.contains("contentDescription = null") &&
                card.contains("appColors.onAccent"),
        )
        assertTrue(
            "徽标为装饰节点且叠加在填充宽度的 Box 内，不改变三列布局与卡片高度",
            card.contains("clearAndSetSemantics { }") &&
                card.contains("Box(modifier = Modifier.fillMaxWidth())") &&
                card.contains(".size(AppSize.SelectionBadgeSize)") &&
                card.contains("AppIconSize.s12"),
        )
        assertTrue(
            "选中语义继续由 RadioButton selectable 与 accent 描边表达",
            card.contains("selectable(") &&
                card.contains("role = Role.RadioButton") &&
                card.contains("selectableCardBorder(selected = selected, shape = shape)"),
        )
    }

    private fun designSystemVersionAtLeast(doc: String, major: Int, minor: Int): Boolean {
        val match = Regex("""(?m)^\s*version:\s*(\d+)\.(\d+)""").find(doc) ?: return false
        val currentMajor = match.groupValues[1].toInt()
        val currentMinor = match.groupValues[2].toInt()
        return currentMajor > major || (currentMajor == major && currentMinor >= minor)
    }

    @Test
    fun design_system_doc_v230_syncs_settings_home_folder_import_and_long_press_truth() {
        val doc = designSystemDoc()
        assertTrue(
            "设计规范版本升至 2.30 且变更记录首行同步",
            designSystemVersionAtLeast(doc, 2, 30) &&
                doc.contains("| 2.30 | verified |") &&
                doc.contains("| 2.29 | verified |"),
        )
        assertTrue(
            "首页顶栏同步搜索/导入/溢出网络媒体与底部导航设置入口",
            doc.contains("溢出更多菜单（`MoreVert`，收纳网络媒体直链入口）") &&
                doc.contains("设置、历史与收藏入口位于底部导航栏") &&
                !doc.contains("右侧设置（`textSecondary`）与导入 `+`"),
        )
        assertTrue(
            "目录页网格/列表切换归入第二行胶囊工具栏而非顶栏",
            doc.contains("排序与网格/列表切换位于顶栏下方第二行的 `surfaceElevated` 胶囊工具栏") &&
                !doc.contains("顶栏为文件夹名、媒体总数与网格/列表切换"),
        )
        assertTrue(
            "导入权限页主按钮打开系统设置/允许访问并配次按钮跳过，当前文件夹卡未选 surfaceElevated",
            doc.contains("永久拒绝时先展示中性说明并将主按钮改为「打开系统设置」") &&
                doc.contains("次按钮恒为「暂不授权，返回媒体库」") &&
                doc.contains("当前文件夹整夹选择卡：未选 `surfaceElevated` 无描边") &&
                !doc.contains("当前文件夹整夹选择卡：`surface`/选中 `accentContainer` + 描边"),
        )
        assertTrue(
            "长按倍速无嵌套底色与描边且高级设置含应用语言入口",
            doc.contains("长按倍速直接铺陈于高级设置播放卡表面（无嵌套底色、无描边）") &&
                doc.contains("`AppLanguageSection` 提供「跟随系统 / 简体中文 / English」") &&
                !doc.contains("长按倍速为 `surfaceElevated` + `borderSubtle` 信息行"),
        )
    }

    @Test
    fun settings_backup_confirm_copy_lists_app_language_in_both_locales() {
        val zh = stringValue(resource("values/strings_settings.xml"), "settings_backup_confirm_message")
        val en = stringValue(resource("values-en/strings_settings.xml"), "settings_backup_confirm_message")
        assertTrue(zh.contains("应用语言（导入后界面语言会切换）"))
        assertTrue(en.contains("app language (the interface language switches after import)"))
        assertTrue(zh.contains("主题") && zh.contains("字幕") && zh.contains("应用图标样式"))
        assertTrue(en.contains("theme") && en.contains("subtitles") && en.contains("app icon style"))
    }

    @Test
    fun subtitle_style_uses_transparent_none_outline_and_amber_instead_of_cyan() {
        val zh = resource("values/strings_settings.xml")
        val en = resource("values-en/strings_settings.xml")
        assertTrue(zh.contains("name=\"settings_subtitle_color_amber\">琥珀</string>"))
        assertTrue(en.contains("name=\"settings_subtitle_color_amber\">Amber</string>"))
        assertFalse(zh.contains("settings_subtitle_color_cyan"))
        assertFalse(en.contains("settings_subtitle_color_cyan"))
        assertFalse(zh.contains("青色"))
        assertFalse(en.contains(">Cyan<"))
        val mappings = rawSource("ui/settings/SettingsLabelMappings.kt")
        assertTrue(mappings.contains("SubtitleTextColor.AMBER -> R.string.settings_subtitle_color_amber"))
        assertFalse(mappings.contains("CYAN"))
        val policy = rawSource("domain/SubtitleStylePolicy.kt")
        assertTrue(
            "NONE 与 OUTLINE 背景必须真透明且 OUTLINE 使用描边边线类型",
            policy.contains("NONE(\"none\", SUBTITLE_COLOR_TRANSPARENT, SubtitleEdgeType.NONE)") &&
                policy.contains("OUTLINE(\"outline\", SUBTITLE_COLOR_TRANSPARENT, SubtitleEdgeType.OUTLINE)"),
        )
        assertTrue(
            "旧 cyan 存储值映射为 AMBER，枚举只保留暖调/中性色且标签经资源键注入",
            policy.contains("AMBER(\"amber\", 0xFFFFD54F.toInt())") &&
                policy.contains("if (raw == LEGACY_SUBTITLE_COLOR_CYAN_STORAGE_KEY) return SubtitleTextColor.AMBER") &&
                policy.contains("DomainStringKey.SUBTITLE_COLOR_AMBER") &&
                !policy.contains("SubtitleTextColor.CYAN") &&
                !policy.contains("CYAN(\""),
        )
        val preview = rawSource("ui/settings/SubtitlePreviewSection.kt")
        assertTrue(
            "字幕预览继续从 SubtitleStylePolicy 解析前景/背景/描边而不写死底色",
            preview.contains("val captionStyle = resolved.captionStyle") &&
                preview.contains("Color(captionStyle.backgroundColor)") &&
                preview.contains("captionStyle.edgeType == SubtitleEdgeType.OUTLINE"),
        )
        val colors = rawSource("ui/theme/Color.kt")
        assertTrue(
            "字幕预览样张必须使用中灰暖调纯色底，不使用渐变且删除亮画面暗部 token",
            preview.contains("background(MediaOverlayTokens.SubtitlePreviewBackground)") &&
                !preview.contains("Brush") &&
                !preview.contains("linearGradient") &&
                !preview.contains("SubtitlePreviewBackdropDim") &&
                !preview.contains("background(Color.Black)") &&
                colors.contains("val SubtitlePreviewBackground = Color(0xFF5E5953)") &&
                !colors.contains("SubtitlePreviewBackdropDim"),
        )
        val player = rawSource("ui/player/PlayerScreenLayout.kt")
        assertTrue(
            "播放器外挂字幕继续直接应用策略的背景与描边参数",
            player.contains("captionStyle.backgroundColor") &&
                player.contains("SubtitleEdgeType.OUTLINE -> CaptionStyleCompat.EDGE_TYPE_OUTLINE"),
        )
    }

    private fun relativeLuminance(hex: String): Double {
        val clean = hex.removePrefix("#")
        fun channel(offset: Int): Double {
            val value = clean.substring(offset, offset + 2).toInt(16) / 255.0
            return if (value <= 0.03928) value / 12.92 else Math.pow((value + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * channel(0) + 0.7152 * channel(2) + 0.0722 * channel(4)
    }

    private fun contrastRatio(first: String, second: String): Double {
        val firstLuminance = relativeLuminance(first)
        val secondLuminance = relativeLuminance(second)
        return (maxOf(firstLuminance, secondLuminance) + 0.05) /
            (minOf(firstLuminance, secondLuminance) + 0.05)
    }

    @Test
    fun subtitle_preview_solid_backdrop_meets_contrast_and_design_doc_registers_token() {
        val colors = rawSource("ui/theme/Color.kt")
        val match = Regex("""val SubtitlePreviewBackground = Color\(0xFF([0-9A-Fa-f]{6})\)""")
            .find(colors)
        assertTrue("Color.kt 必须定义中灰暖调 SubtitlePreviewBackground 纯色 token", match != null)
        val backdrop = match!!.groupValues[1].uppercase()
        assertEquals("字幕预览底色为中灰暖调 #5E5953", "5E5953", backdrop)
        val policy = rawSource("domain/SubtitleStylePolicy.kt")
        val expectedTextColors = listOf(
            "WHITE(\"white\", 0xFFFFFFFF.toInt())" to "FFFFFF",
            "YELLOW(\"yellow\", 0xFFFFEB3B.toInt())" to "FFEB3B",
            "AMBER(\"amber\", 0xFFFFD54F.toInt())" to "FFD54F",
            "GREEN(\"green\", 0xFFC8E6C9.toInt())" to "C8E6C9",
        )
        expectedTextColors.forEach { (declaration, textColor) ->
            assertTrue("SubtitleStylePolicy 必须声明 $declaration", policy.contains(declaration))
            assertTrue(
                "字幕前景色 #$textColor 对预览底色对比度必须 ≥4.5:1",
                contrastRatio(textColor, backdrop) >= 4.5,
            )
        }
        assertTrue(
            "黑色描边阴影在暖灰底上保持可辨（非文本图形 ≥3:1）",
            contrastRatio("000000", backdrop) >= 3.0,
        )
        val doc = designSystemDoc()
        val tokenSection = doc.substring(
            doc.indexOf("### 2.1 语义 Token"),
            doc.indexOf("### 2.2"),
        )
        assertTrue(
            "设计规范升至 2.34 并在 §2.1 登记字幕预览 token 与四色 ≥4.5:1 对比度",
            designSystemVersionAtLeast(doc, 2, 34) &&
                doc.contains("| 2.34 | verified |") &&
                doc.contains("| 2.32 | verified |") &&
                tokenSection.contains("MediaOverlayTokens.SubtitlePreviewBackground") &&
                tokenSection.contains("绿约 5.16:1"),
        )
    }

    @Test
    fun design_system_doc_v234_syncs_hidden_label_slot_token_and_notification_icon_resource() {
        val doc = designSystemDoc()
        assertTrue(
            "设计规范版本升至 2.34 且变更记录含字幕绿色提亮与预览保真",
            designSystemVersionAtLeast(doc, 2, 34) &&
                doc.contains("| 2.34 | verified |") &&
                doc.contains("字幕绿色提亮") &&
                doc.contains("预览保真"),
        )
        assertTrue(
            "隐藏标签槽按真实实现写为 appColors.hiddenLabelSlotColor token 而非 Color.Transparent",
            doc.contains("隐藏标签槽改用 `appColors.hiddenLabelSlotColor`") &&
                !doc.contains("隐藏标签槽改用 `Color.Transparent`"),
        )
        val textField = rawSource("ui/components/AppOutlinedTextField.kt")
        assertTrue(textField.contains("appColors.hiddenLabelSlotColor"))
        assertTrue(
            "通知图标着色按资源写为 @android:color/white 而非 #FFFFFFFF",
            doc.contains("通知小图标描边取 `@android:color/white`") &&
                !doc.contains("通知小图标为纯白 `#FFFFFFFF`"),
        )
        val notification = resource("drawable/ic_notification_oneframe.xml")
        assertTrue(notification.contains("@android:color/white"))
    }

    @Test
    fun reset_and_cache_operations_run_in_viewmodel_scope_with_retained_events() {
        listOf(
            "ui/settings/SettingsResetSection.kt",
            "ui/settings/SettingsCacheSection.kt",
        ).forEach { path ->
            val code = codeOf(path)
            assertFalse("$path 不得再用 rememberCoroutineScope 承载异步任务", code.contains("rememberCoroutineScope"))
            assertTrue("$path 必须收集 ViewModel 状态", code.contains("collectAsStateWithLifecycle()"))
            assertTrue(
                "$path 必须经一次性事件队列展示 Snackbar 并按 id 消费",
                code.contains("consumeEvent") &&
                    code.contains("clearEvents") &&
                    code.contains("shouldClearSettingsEventsOnDispose"),
            )
        }
        val resetViewModel = codeOf("ui/settings/SettingsResetViewModel.kt")
        assertTrue(
            "恢复默认 ViewModel 必须在 viewModelScope + IO 执行并保留确认/进行中与事件状态",
            resetViewModel.contains("viewModelScope.launch") &&
                resetViewModel.contains("withContext(ioDispatcher)") &&
                resetViewModel.contains("MutableStateFlow") &&
                resetViewModel.contains("throw cancelled") &&
                resetViewModel.contains("val confirming") &&
                resetViewModel.contains("val resetting") &&
                resetViewModel.contains("val events: List<SettingsOperationEvent>"),
        )
        val cacheViewModel = codeOf("ui/settings/SettingsCacheViewModel.kt")
        assertTrue(
            "缓存 ViewModel 必须在 viewModelScope + IO 执行读取/清除并保留 usage/clearing 与事件状态",
            cacheViewModel.contains("viewModelScope.launch") &&
                cacheViewModel.contains("withContext(ioDispatcher)") &&
                cacheViewModel.contains("MutableStateFlow") &&
                cacheViewModel.contains("throw cancelled") &&
                cacheViewModel.contains("val clearing") &&
                cacheViewModel.contains("val events: List<SettingsOperationEvent>"),
        )
        val cacheSection = rawSource("ui/settings/SettingsCacheSection.kt")
        assertTrue(
            "缓存清理入口继续在屏幕恢复时刷新并由页面消费 Snackbar 事件",
            cacheSection.contains("LifecycleResumeEffect(cacheViewModel)") &&
                cacheSection.contains("cacheViewModel.refresh()") &&
                cacheSection.contains("snackbarHostState.showSnackbar(event.message)"),
        )
        val resetSection = rawSource("ui/settings/SettingsResetSection.kt")
        assertTrue(
            "恢复默认结果 Snackbar 经由页面消费且重建后保留未消费事件",
            resetSection.contains("snackbarHostState.showSnackbar(event.message)") &&
                resetSection.contains("resetViewModel.consumeEvent(event.id)"),
        )
    }
}
