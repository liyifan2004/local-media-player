/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；依赖主源码 ui.importflow.folderSelectionStateDescription 与 ImportScreen.kt、ImportComponents.kt、ImportViewModel.kt 源码
[OUTPUT]: 导出 ImportScreenSemanticsTest（导入行无障碍状态描述映射 3 个用例、系统返回经 PredictiveBackHandler 优先关闭搜索的 importBackAction 纯规则 1 个用例、权限快照编解码与 rememberSaveable 恢复 2 个用例，以及权限脚手架 safeDrawing、空态唯一救援动作统一 AppPrimaryButton 且多动作并存才用 AppSecondaryButton、受限空态补授权入口、全屏空态可滚动且不重复叠加 IME padding、扫描失败错误条对称 16dp 栅格、首次扫描取消按钮承接 TV/键盘初始焦点并交接内容首项、扫描进度阶段与已读取数量展示及回调接线、受限横幅 FlowRow 布局、当前文件夹卡动效与形状焦点环、底部栏计数等宽数字、文件夹行选中背景缓动、导入跳过单复数文案、瞬时异常中性状态提示与选择变更静默清除导入失败、AppTextButton 内联文字按钮继承共享 labelLarge 样式、文件夹主点击行共享焦点环源码门禁 21 个用例）
[POS]: ui/importflow 的单元测试。锁定未选中、已选中、已包含在上级文件夹中三种状态描述互不混淆，系统返回在搜索态先关闭搜索而非跳上级目录，并锁定权限快照编码可经 rememberSaveable 跨旋转/进程重建还原、PermissionContent 消费 safeDrawing 与可滚动、空态唯一救援动作统一 AppPrimaryButton 且存在主次多动作才用 AppSecondaryButton 并保持全宽等宽或单按钮紧凑、受限访问空态提供选择更多视频/去设置入口、扫描失败错误条左右对称 16dp 栅格、全屏空态/错误态不再叠加重复 imePadding，扫描中 TV/键盘焦点落在取消扫描按钮并在扫描结束交接内容首项、扫描态展示视频/音频阶段与已读取数量且 ViewModel 在 IO 扫描回调中按代际写入进度并在完成/失败/取消清空，以及受限横幅按钮下移换行、当前文件夹卡与文件夹行 Emphasized 动画、焦点环对齐形状、计数等宽数字、导入跳过文案单复数区分、扫描/导入失败与权限永久拒绝中性状态提示（无 error 红色）且选择变化静默清除旧导入失败错误、AppTextButton 内联文字按钮不显式覆盖标签字号字重并继承共享 labelLarge、文件夹行主进入区经共享 MutableInteractionSource 与 appFocusRing 绘制焦点环。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.importflow

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ImportScreenSemanticsTest {
    @Test
    fun state_description_is_unselected_when_not_selected_nor_covered() {
        assertEquals("未选中", folderSelectionStateDescription(selected = false, coveredByAncestor = false))
    }

    @Test
    fun state_description_is_selected_when_directly_selected() {
        assertEquals("已选中", folderSelectionStateDescription(selected = true, coveredByAncestor = false))
    }

    @Test
    fun state_description_prefers_covered_by_ancestor() {
        assertEquals(
            "已包含在上级文件夹中",
            folderSelectionStateDescription(selected = true, coveredByAncestor = true),
        )
    }

    @Test
    fun system_back_closes_search_before_navigating_up() {
        assertEquals(
            ImportBackAction.CLOSE_SEARCH,
            importBackAction(searchExpanded = true, searchQuery = "movie", currentPath = "Movies"),
        )
        assertEquals(
            ImportBackAction.CLOSE_SEARCH,
            importBackAction(searchExpanded = true, searchQuery = "", currentPath = "Movies"),
        )
        assertEquals(
            ImportBackAction.CLOSE_SEARCH,
            importBackAction(searchExpanded = false, searchQuery = "movie", currentPath = "Movies"),
        )
        assertEquals(
            ImportBackAction.NAVIGATE_UP,
            importBackAction(searchExpanded = false, searchQuery = "", currentPath = "Movies"),
        )
        assertEquals(
            ImportBackAction.NAVIGATE_UP,
            importBackAction(searchExpanded = false, searchQuery = "  ", currentPath = "Movies"),
        )
        assertEquals(
            ImportBackAction.LEAVE,
            importBackAction(searchExpanded = false, searchQuery = "", currentPath = ""),
        )
        assertEquals(
            ImportBackAction.LEAVE,
            importBackAction(searchExpanded = false, searchQuery = "  ", currentPath = ""),
        )
        val code = importScreenCode()
        val raw = importScreenSource()
        assertTrue(
            "系统返回必须迁至 PredictiveBackHandler 并经 importBackAction 分派搜索关闭与目录返回",
            code.contains("PredictiveBackHandler(") &&
                code.contains("backFlow.collect { }") &&
                code.contains("when (importBackAction(searchExpanded, uiState.searchQuery, uiState.currentPath))"),
        )
        assertFalse(
            "不得保留旧 BackHandler 导入",
            raw.contains("import androidx.activity.compose.BackHandler\n"),
        )
        assertTrue(
            "导入页首焦必须经共享 rememberInitialScreenFocusRequester",
            code.contains("rememberInitialScreenFocusRequester(") &&
                !code.contains("rememberFirstEntryFocusRequester("),
        )
        assertTrue(
            "LifecycleResume 以状态 key 注册并经 rememberUpdatedState 读取输入模式",
            code.contains("LifecycleResumeEffect(initialFocusKey)") &&
                code.contains("currentTelevisionOrKeyboardInput by rememberUpdatedState(televisionOrKeyboardInput)"),
        )
        assertFalse(
            "LifecycleResumeEffect 不得以输入模式为 key",
            code.contains("LifecycleResumeEffect(televisionOrKeyboardInput"),
        )
        val searchBar = KotlinSourceScanner.kotlinSources(mainJavaDir).first {
            KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/importflow/ImportSearchBar.kt"
        }.let { KotlinSourceScanner.maskNonCode(it.readText(Charsets.UTF_8)) }
        assertTrue(
            "导入搜索框焦点成败必须经 requestFocusBestEffort 与 moveFocusOrClear 判定",
            searchBar.contains("requestFocusBestEffort()") &&
                searchBar.contains("focusManager.moveFocusOrClear()") &&
                !searchBar.contains(".isFailure"),
        )
    }

    @Test
    fun permission_snapshot_encodes_and_decodes_without_losing_states() {
        val granted = PermissionSnapshot(
            granted = true,
            limited = false,
            permissionStates = listOf(true, false, true),
        )
        assertEquals("10|1,0,1", encodePermissionSnapshot(granted))
        assertEquals(granted, decodePermissionSnapshot(encodePermissionSnapshot(granted)))

        val limited = PermissionSnapshot(
            granted = true,
            limited = true,
            permissionStates = listOf(true),
        )
        assertEquals("11|1", encodePermissionSnapshot(limited))
        assertEquals(limited, decodePermissionSnapshot(encodePermissionSnapshot(limited)))

        val denied = PermissionSnapshot(
            granted = false,
            limited = false,
            permissionStates = emptyList(),
        )
        assertEquals("00", encodePermissionSnapshot(denied))
        assertEquals(denied, decodePermissionSnapshot(encodePermissionSnapshot(denied)))

        assertNull(decodePermissionSnapshot(null))
        assertNull(decodePermissionSnapshot(""))
        assertNull(decodePermissionSnapshot("2"))
        assertNull(decodePermissionSnapshot("20"))
        assertNull(decodePermissionSnapshot("10|1x"))
        assertNull(decodePermissionSnapshot("10|1,2"))
    }

    @Test
    fun permission_snapshot_is_saved_with_rememberSaveable_for_recreation() {
        val code = importScreenCode()
        assertTrue(
            "权限申请前快照必须编码为 String? 并经 rememberSaveable 保存",
            code.contains("var lastPermissionRequestSnapshotRaw by rememberSaveable") &&
                code.contains("encodePermissionSnapshot(readPermissionSnapshot(context))") &&
                code.contains("decodePermissionSnapshot(lastPermissionRequestSnapshotRaw)"),
        )
        assertFalse(
            "不得继续用非 saveable 的 remember 保存权限快照",
            code.contains("var lastPermissionRequestSnapshot by remember "),
        )
    }

    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile

    private val mainJavaDir: File by lazy {
        KotlinSourceScanner.resolveMainJavaDir(workingDir)
    }

    private fun componentsCode(): String =
        KotlinSourceScanner.kotlinSources(mainJavaDir).first {
            KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/importflow/ImportComponents.kt"
        }.let { KotlinSourceScanner.maskNonCode(it.readText(Charsets.UTF_8)) }

    private fun componentsSource(): String =
        KotlinSourceScanner.kotlinSources(mainJavaDir).first {
            KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/importflow/ImportComponents.kt"
        }.readText(Charsets.UTF_8)

    @Test
    fun scanning_progress_shows_stage_and_read_count_from_viewmodel_callbacks() {
        val screenCode = importScreenCode()
        assertTrue(
            "扫描加载态必须读取 uiState.scanProgress 并展示阶段与已读取数量",
            screenCode.contains("val scanProgress = uiState.scanProgress") &&
                screenCode.contains("scanProgress != null -> scanProgressText(scanProgress)") &&
                screenCode.contains("MediaScanStage.VIDEO") &&
                screenCode.contains("MediaScanStage.AUDIO") &&
                screenCode.contains("R.plurals.import_scanning_video_progress") &&
                screenCode.contains("R.plurals.import_scanning_audio_progress"),
        )
        assertTrue(
            "扫描进度文案为空时必须回退通用扫描文案",
            screenCode.contains("else -> stringResource(R.string.import_scanning)"),
        )
        val viewModelCode = KotlinSourceScanner.kotlinSources(mainJavaDir).first {
            KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/importflow/ImportViewModel.kt"
        }.let { KotlinSourceScanner.maskNonCode(it.readText(Charsets.UTF_8)) }
        assertTrue(
            "ImportViewModel 必须把 MediaStoreScanner.scan 的 onProgress 回调写入当前代际 scanProgress",
            viewModelCode.contains("MediaStoreScanner.scan(application.contentResolver) { progress ->") &&
                viewModelCode.contains("if (generation == scanGeneration)") &&
                viewModelCode.contains("_uiState.update { it.copy(scanProgress = progress) }"),
        )
        assertTrue(
            "扫描开始设初始进度，完成、失败与取消均清空 scanProgress",
            viewModelCode.contains("scanProgress = MediaScanProgressPolicy.initial()") &&
                viewModelCode.contains("scanProgress = null"),
        )
        val resDir = listOf(
            File(workingDir, "src/main/res"),
            File(workingDir, "app/src/main/res"),
        ).first { File(it, "values").isDirectory && File(it, "values-en").isDirectory }
        val zh = File(resDir, "values/strings_import.xml").readText(Charsets.UTF_8)
        val en = File(resDir, "values-en/strings_import.xml").readText(Charsets.UTF_8)
        assertTrue(
            "中文扫描进度资源需包含视频/音频阶段与已读取数量",
            zh.contains("import_scanning_video_progress") &&
                zh.contains("import_scanning_audio_progress") &&
                zh.contains("已读取 %1${'$'}d 项"),
        )
        assertTrue(
            "英文扫描进度资源需包含视频/音频阶段与已读取数量",
            en.contains("import_scanning_video_progress") &&
                en.contains("import_scanning_audio_progress") &&
                en.contains("%1${'$'}d item read") &&
                en.contains("%1${'$'}d items read"),
        )
    }

    @Test
    fun limited_access_banner_moves_actions_below_message_in_flow_row() {
        val code = componentsCode()
        val start = code.indexOf("internal fun LimitedAccessBanner(")
        val end = code.indexOf("private val GroupedCornerRadius", start)
        assertTrue("应找到 LimitedAccessBanner", start >= 0 && end > start)
        val body = code.substring(start, end)
        assertTrue(
            "受限横幅必须把动作按钮移到文案下方并以 FlowRow 换行",
            body.contains("Column(") &&
                body.contains("FlowRow(") &&
                body.contains("Arrangement.spacedBy(Spacing.s8, Alignment.End)") &&
                body.contains("R.string.import_limited_access_message") &&
                body.contains("R.string.import_select_more_videos") &&
                body.contains("R.string.import_go_to_settings"),
        )
        assertFalse(
            "受限横幅不得再把按钮与文案并排压挤",
            body.contains("Column(horizontalAlignment = Alignment.End)"),
        )
    }

    @Test
    fun current_folder_card_uses_emphasized_easing_and_shape_focus_ring() {
        val code = componentsCode()
        val start = code.indexOf("internal fun CurrentFolderCard(")
        val end = code.indexOf("internal fun FolderNodeRow(", start)
        assertTrue("应找到 CurrentFolderCard", start >= 0 && end > start)
        val body = code.substring(start, end)
        assertTrue(
            "当前文件夹卡背景动画必须使用 MotionEasing.Emphasized",
            body.contains("tween(MotionDuration.Fast, easing = MotionEasing.Emphasized)"),
        )
        assertTrue(
            "当前文件夹卡焦点环必须经 rememberAppFocusIndicationForShape 对齐 shapes.medium",
            body.contains("val cardShape = MaterialTheme.shapes.medium") &&
                body.contains("rememberAppFocusIndicationForShape(") &&
                body.contains("CompositionLocalProvider(LocalIndication provides focusIndication)"),
        )
    }

    @Test
    fun folder_row_background_animation_uses_emphasized_easing() {
        val code = componentsCode()
        val start = code.indexOf("internal fun FolderNodeRow(")
        val end = code.indexOf("internal fun DirectMediaRow(", start)
        assertTrue("应找到 FolderNodeRow", start >= 0 && end > start)
        val body = code.substring(start, end)
        assertTrue(
            "文件夹行选中背景动画必须使用 MotionEasing.Emphasized",
            body.contains("tween(MotionDuration.Fast, easing = MotionEasing.Emphasized)"),
        )
        assertFalse(
            "文件夹行背景动画不得省略 easing",
            body.contains("tween(MotionDuration.Fast)"),
        )
    }

    @Test
    fun import_result_skipped_copy_distinguishes_single_and_multiple_files() {
        val resDir = listOf(
            File(workingDir, "src/main/res"),
            File(workingDir, "app/src/main/res"),
        ).first { File(it, "values").isDirectory && File(it, "values-en").isDirectory }
        val zh = File(resDir, "values/strings_import.xml").readText(Charsets.UTF_8)
        val en = File(resDir, "values-en/strings_import.xml").readText(Charsets.UTF_8)
        assertTrue(
            "中文单数 skipped 文案不得带「都」",
            zh.contains("""<item quantity="one">%1${'$'}d 个媒体文件已在媒体库中</item>"""),
        )
        assertTrue(
            "中文复数 skipped 文案保留「都」",
            zh.contains("""<item quantity="other">%1${'$'}d 个媒体文件都已在媒体库中</item>"""),
        )
        assertTrue(
            "英文单数 skipped 文案使用单数谓语",
            en.contains("""<item quantity="one">%1${'$'}d media file is already in your media library</item>"""),
        )
        assertTrue(
            "英文复数 skipped 文案使用复数谓语",
            en.contains("""<item quantity="other">%1${'$'}d media files are already in your media library</item>"""),
        )
    }

    @Test
    fun selected_folder_count_uses_tabular_numbers() {
        val code = componentsCode()
        val raw = componentsSource()
        assertTrue(
            "底部栏已选文件夹计数必须使用等宽数字",
            code.contains("MaterialTheme.typography.titleSmall.tabular()") &&
                Regex(
                    """R\.plurals\.import_selected_folders_format[\s\S]{0,220}titleSmall\.tabular\(\)""",
                ).containsMatchIn(code),
        )
        assertTrue(raw.contains("import_selected_folders_format"))
    }

    private fun importScreenSource(): String =
        KotlinSourceScanner.kotlinSources(mainJavaDir).first {
            KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/importflow/ImportScreen.kt"
        }.readText(Charsets.UTF_8)

    private fun importScreenCode(): String =
        KotlinSourceScanner.maskNonCode(importScreenSource())

    @Test
    fun permission_content_scaffold_consumes_safe_drawing_insets() {
        val code = importScreenCode()
        val start = code.indexOf("private fun PermissionContent(")
        val end = code.indexOf("private fun ImportContent(", start)
        assertTrue("应找到 PermissionContent 函数", start >= 0 && end > start)
        val permissionCode = code.substring(start, end)
        assertTrue(
            "PermissionContent Scaffold 必须设置 contentWindowInsets = WindowInsets.safeDrawing",
            permissionCode.contains("contentWindowInsets = WindowInsets.safeDrawing"),
        )
        assertTrue(
            "PermissionContent 内容必须消费 Scaffold 内边距",
            permissionCode.contains("consumeWindowInsets(padding)"),
        )
    }

    @Test
    fun full_screen_permission_and_empty_states_are_scrollable_without_duplicate_ime_padding() {
        val code = importScreenCode()
        val permissionStart = code.indexOf("private fun PermissionContent(")
        val permissionEnd = code.indexOf("private fun ImportContent(", permissionStart)
        assertTrue("应找到 PermissionContent 函数", permissionStart >= 0 && permissionEnd > permissionStart)
        val permissionCode = code.substring(permissionStart, permissionEnd)
        assertTrue(
            "PermissionContent 必须可垂直滚动",
            permissionCode.contains("verticalScroll(rememberScrollState())"),
        )
        assertTrue(
            "PermissionContent 必须保留安全 drawing 内边距消费与底部留白",
            permissionCode.contains("consumeWindowInsets(padding)") &&
                permissionCode.contains("padding(bottom = AppLayout.screenBottom)"),
        )
        assertTrue(
            "PermissionContent 已由 safeDrawing padding 含 IME，不得再叠加 imePadding",
            !permissionCode.contains("imePadding()"),
        )
        val noMediaStart = code.indexOf("root == null || !hasMedia -> {")
        assertTrue("应找到无媒体空态分支", noMediaStart >= 0)
        val noMediaBranch = code.substring(noMediaStart, (noMediaStart + 700).coerceAtMost(code.length))
        assertTrue(
            "导入无媒体空态必须可垂直滚动并保留底部安全留白",
            noMediaBranch.contains("verticalScroll(rememberScrollState())") &&
                noMediaBranch.contains("padding(bottom = AppLayout.screenBottom)"),
        )
        assertTrue(
            "导入无媒体空态不得重复叠加 imePadding",
            !noMediaBranch.contains("imePadding()"),
        )
        val errorStart = code.indexOf("root == null && uiState.errorMessage != null -> {")
        assertTrue("应找到扫描错误空态分支", errorStart >= 0)
        val errorBranch = code.substring(errorStart, (errorStart + 700).coerceAtMost(code.length))
        assertTrue("扫描错误空态不得重复叠加 imePadding", !errorBranch.contains("imePadding()"))
        val cancelStart = code.indexOf("root == null && uiState.scanCancelled -> {")
        assertTrue("应找到扫描取消空态分支", cancelStart >= 0)
        val cancelBranch = code.substring(cancelStart, (cancelStart + 700).coerceAtMost(code.length))
        assertTrue("扫描取消空态不得重复叠加 imePadding", !cancelBranch.contains("imePadding()"))
    }

    @Test
    fun scan_error_bar_uses_symmetric_sixteen_dp_grid() {
        val code = importScreenCode()
        val anchor = code.indexOf("if (errorMessage is ImportError.ScanFailed)")
        assertTrue("应找到扫描失败错误条分支", anchor >= 0)
        val block = code.substring(anchor, (anchor + 1400).coerceAtMost(code.length))
        assertTrue(
            "扫描失败错误条起始边距必须为 safeStart + groupedInset + rowContentInset",
            block.contains("start = safeStart + AppLayout.groupedInset + AppLayout.rowContentInset"),
        )
        assertTrue(
            "扫描失败错误条结束边距必须为 safeEnd + groupedInset + rowContentInset",
            block.contains("end = safeEnd + AppLayout.groupedInset + AppLayout.rowContentInset"),
        )
    }

    @Test
    fun scanning_state_focuses_cancel_button_and_hands_off_to_content() {
        val source = KotlinSourceScanner.kotlinSources(mainJavaDir).first {
            KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/importflow/ImportScreen.kt"
        }.readText(Charsets.UTF_8)
        val stripped = KotlinSourceScanner.stripComments(source)
        val code = KotlinSourceScanner.maskNonCode(source)
        assertTrue(
            "首次扫描期间必须生成 loading-cancel 初始焦点 key",
            stripped.contains("uiState.isLoading -> \"loading-cancel\""),
        )
        assertTrue(
            "纯导入无目录树态不得抢占初始焦点",
            code.contains("importingWithoutTree -> null"),
        )
        val loadingStart = code.indexOf("uiState.isLoading || importingWithoutTree -> {")
        assertTrue("应找到扫描/导入加载分支", loadingStart >= 0)
        val errorStart = code.indexOf("root == null && uiState.errorMessage != null -> {", loadingStart)
        assertTrue("应找到扫描错误空态分支", errorStart > loadingStart)
        val loadingBranch = code.substring(loadingStart, errorStart)
        assertTrue(
            "取消扫描按钮必须挂 focusRequester 承接 TV/键盘初始焦点",
            loadingBranch.contains("R.string.import_cancel_scan") &&
                loadingBranch.contains("Modifier.focusRequester(initialFocusRequester)"),
        )
        assertTrue(
            "扫描结束内容首项经 initialFocusGroup 承接焦点",
            code.contains("Modifier.initialFocusGroup(initialFocusRequester)"),
        )
    }

    @Test
    fun empty_state_single_rescue_action_uses_primary_button() {
        val screen = importScreenCode()
        val errorStart = screen.indexOf("root == null && uiState.errorMessage != null -> {")
        val cancelledStart = screen.indexOf("root == null && uiState.scanCancelled -> {", errorStart)
        val noMediaStart = screen.indexOf("root == null || !hasMedia -> {", cancelledStart)
        val contentStart = screen.indexOf("else -> {", noMediaStart)
        assertTrue(
            "应找到扫描错误、扫描取消与无媒体空态分支",
            errorStart >= 0 && cancelledStart > errorStart && noMediaStart > cancelledStart && contentStart > noMediaStart,
        )
        val errorBranch = screen.substring(errorStart, cancelledStart)
        assertTrue(
            "扫描错误空态唯一重试救援动作使用 AppPrimaryButton 且保持单按钮紧凑",
            errorBranch.contains("AppPrimaryButton(") &&
                errorBranch.contains("R.string.import_retry") &&
                !errorBranch.contains("AppSecondaryButton(") &&
                !errorBranch.contains("fillMaxWidth()"),
        )
        val cancelledBranch = screen.substring(cancelledStart, noMediaStart)
        assertTrue(
            "扫描取消空态唯一重新扫描救援动作使用 AppPrimaryButton 且保持单按钮紧凑",
            cancelledBranch.contains("AppPrimaryButton(") &&
                cancelledBranch.contains("R.string.import_rescan") &&
                !cancelledBranch.contains("AppSecondaryButton(") &&
                !cancelledBranch.contains("fillMaxWidth()"),
        )
        val noMediaBranch = screen.substring(noMediaStart, contentStart)
        val actionStart = noMediaBranch.indexOf("action = {")
        val limitedStart = noMediaBranch.indexOf("if (limitedAccess) {", actionStart)
        val limitedEnd = noMediaBranch.indexOf("} else {", limitedStart)
        assertTrue("无媒体空态应区分受限访问与非受限分支", actionStart >= 0 && limitedStart >= actionStart && limitedEnd > limitedStart)
        val limitedBranch = noMediaBranch.substring(limitedStart, limitedEnd)
        val singleBranch = noMediaBranch.substring(limitedEnd)
        assertTrue(
            "受限访问空态存在主次多动作用 AppPrimaryButton 主救援 + 全宽等宽 AppSecondaryButton 次动作",
            limitedBranch.contains("AppPrimaryButton(") &&
                Regex("""AppSecondaryButton\(""").findAll(limitedBranch).count() == 2 &&
                Regex("""\.fillMaxWidth\(\)""").findAll(limitedBranch).count() >= 3,
        )
        assertTrue(
            "非受限无媒体空态唯一重新扫描救援动作使用 AppPrimaryButton 且保持单按钮紧凑",
            singleBranch.contains("AppPrimaryButton(") &&
                singleBranch.contains("R.string.import_rescan") &&
                !singleBranch.contains("AppSecondaryButton(") &&
                !singleBranch.contains("fillMaxWidth()"),
        )
        val searchResults = KotlinSourceScanner.kotlinSources(mainJavaDir).first {
            KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/importflow/ImportSearchResults.kt"
        }.let { KotlinSourceScanner.maskNonCode(it.readText(Charsets.UTF_8)) }
        val emptyStateStart = searchResults.indexOf("EmptyState(")
        assertTrue("应找到搜索结果无结果空态", emptyStateStart >= 0)
        val emptyStateBlock = searchResults.substring(emptyStateStart)
        assertTrue(
            "搜索结果无结果空态唯一清除搜索救援动作使用 AppPrimaryButton 且不混用次按钮",
            emptyStateBlock.contains("AppPrimaryButton(") &&
                emptyStateBlock.contains("R.string.import_clear_search") &&
                !emptyStateBlock.contains("AppSecondaryButton("),
        )
        val components = componentsCode()
        assertFalse(
            "ImportComponents 不得为空/错态救助动作引入 AppSecondaryButton",
            components.contains("AppSecondaryButton("),
        )
    }

    @Test
    fun limited_access_empty_state_offers_request_more_and_settings_actions() {
        val code = importScreenCode()
        val branchStart = code.indexOf("root == null || !hasMedia -> {")
        assertTrue("应找到无媒体空态分支", branchStart >= 0)
        val branch = code.substring(branchStart, (branchStart + 6000).coerceAtMost(code.length))
        assertTrue("受限访问空态需判断 limitedAccess", branch.contains("if (limitedAccess)"))
        assertTrue(
            "受限访问空态需提供选择更多视频入口",
            branch.contains("R.string.import_select_more_videos"),
        )
        assertTrue(
            "受限访问空态需提供去系统设置入口",
            branch.contains("R.string.import_go_to_settings") && branch.contains("onOpenSettings"),
        )
        assertTrue("受限空态文案使用专门说明", branch.contains("R.string.import_no_media_limited_description"))
    }

    @Test
    fun transient_import_failures_use_neutral_status_without_error_red() {
        val screen = importScreenCode()
        val components = componentsCode()
        assertFalse(
            "导入页扫描失败与权限永久拒绝不得使用 error 红色状态提示",
            screen.contains("AppMessageSeverity.ERROR"),
        )
        assertFalse(
            "导入底栏失败提示不得使用 error 红色状态提示",
            components.contains("AppMessageSeverity.ERROR"),
        )
        assertTrue(
            "权限永久拒绝使用中性状态提示",
            screen.contains("ImportNeutralStatusMessage(") &&
                screen.contains("R.string.import_permission_denied_message"),
        )
        val scanFailedAnchor = screen.indexOf("if (errorMessage is ImportError.ScanFailed)")
        assertTrue("应找到扫描失败状态条分支", scanFailedAnchor >= 0)
        val scanFailedBlock = screen.substring(scanFailedAnchor, (scanFailedAnchor + 1200).coerceAtMost(screen.length))
        assertTrue("扫描失败状态条使用中性状态提示", scanFailedBlock.contains("ImportNeutralStatusMessage("))
        val bottomStart = components.indexOf("internal fun ImportBottomBar(")
        val bottomEnd = components.indexOf("internal fun LimitedAccessBanner(", bottomStart)
        assertTrue("应找到 ImportBottomBar", bottomStart >= 0 && bottomEnd > bottomStart)
        val bottom = components.substring(bottomStart, bottomEnd)
        assertTrue("导入底栏失败提示使用中性状态提示", bottom.contains("ImportNeutralStatusMessage("))
        val helperStart = components.indexOf("internal fun ImportNeutralStatusMessage(")
        assertTrue("应找到中性状态提示组件", helperStart >= 0)
        val helperEnd = components.indexOf("@Composable", helperStart + 9)
        val helper = components.substring(helperStart, if (helperEnd > helperStart) helperEnd else components.length)
        assertTrue(
            "中性状态提示使用 Info 图标与 textSecondary 图标/文字并合并 polite liveRegion",
            helper.contains("AppIcons.Info") &&
                helper.contains("tint = appColors.textSecondary") &&
                helper.contains("color = appColors.textSecondary") &&
                helper.contains("mergeDescendants = true") &&
                helper.contains("liveRegion = LiveRegionMode.Polite") &&
                !helper.contains("appColors.error"),
        )
        val viewModel = KotlinSourceScanner.kotlinSources(mainJavaDir).first {
            KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/importflow/ImportViewModel.kt"
        }.let { KotlinSourceScanner.maskNonCode(it.readText(Charsets.UTF_8)) }
        assertTrue(
            "选择变化时静默清除旧导入失败瞬时错误",
            viewModel.contains("state.errorMessage is ImportError.ImportFailed") &&
                viewModel.contains("errorMessage = null"),
        )
    }

    @Test
    fun folder_row_main_click_area_has_shared_focus_ring() {
        val components = componentsCode()
        val start = components.indexOf("internal fun FolderNodeRow(")
        val end = components.indexOf("internal fun DirectMediaRow(", start)
        assertTrue("应找到 FolderNodeRow", start >= 0 && end > start)
        val body = components.substring(start, end)
        assertTrue(
            "文件夹主点击行使用共享 MutableInteractionSource 与 appFocusRing 绘制焦点环",
            body.contains("val enterInteractionSource = remember { MutableInteractionSource() }") &&
                body.contains(".appFocusRing(") &&
                body.contains("interactionSource = enterInteractionSource") &&
                body.contains("drawPressOverlay = true") &&
                body.contains("clickable(") &&
                body.contains("indication = null") &&
                body.contains("enabled = enabled") &&
                body.contains("onClickLabel = stringResource(R.string.import_enter_folder_action)") &&
                body.contains("role = Role.Button"),
        )
    }

    @Test
    fun import_text_buttons_inherit_shared_label_large_style() {
        val source = componentsSource()
        val blocks = KotlinSourceScanner.callBlocks(source, "AppTextButton")
        assertTrue("ImportComponents 应包含 AppTextButton 调用", blocks.isNotEmpty())
        val inlineLabels = listOf(
            "import_selected_folders_manage",
            "import_select_more_videos",
            "import_go_to_settings",
        )
        inlineLabels.forEach { label ->
            assertTrue("应找到内联文字按钮 $label", blocks.any { it.text.contains(label) })
        }
        blocks.forEach { block ->
            assertFalse(
                "ImportComponents AppTextButton 文案不得显式覆盖 typography.label 或字重，应继承共享 labelLarge",
                Regex("""MaterialTheme\.typography\.label|\bfontWeight\b""").containsMatchIn(block.text),
            )
        }
    }
}
