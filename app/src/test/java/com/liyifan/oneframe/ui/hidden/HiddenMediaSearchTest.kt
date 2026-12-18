/*
[INPUT]: 依赖 JUnit 4、java.io.File、test/testing（KotlinSourceScanner、makeMediaItem）与主源码 ui.hidden.filterHiddenMediaItems、ui/hidden/HiddenMediaScreen.kt 源码
[OUTPUT]: 导出 HiddenMediaSearchTest（按标题/路径过滤与空白/大小写规则 3 个用例、搜索框/空结果空态/结果数播报/IME/焦点/内容态保持/200% 字号适配源码门禁 2 个用例）
[POS]: test/ui/hidden 的隐藏媒体搜索单测与门禁。锁定搜索过滤规则与 UI 接线，防止回归到无搜索列表或丢失清除、结果数 polite liveRegion 播报、焦点、状态保持与大字号可滚动保障。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.hidden

import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.testing.KotlinSourceScanner
import com.liyifan.oneframe.testing.makeMediaItem
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HiddenMediaSearchTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private val items = listOf(
        makeMediaItem(
            id = 1L,
            title = "Alpha Clip",
            fileName = "alpha_clip.mp4",
            mediaType = MediaType.VIDEO,
            relativePath = "Movies/2024/alpha_clip.mp4",
        ),
        makeMediaItem(
            id = 2L,
            title = "Beta Song",
            fileName = "beta_song.mp3",
            mediaType = MediaType.AUDIO,
            relativePath = "Music/beta_song.mp3",
        ),
        makeMediaItem(
            id = 3L,
            title = "假期录音",
            fileName = "holiday.m4a",
            mediaType = MediaType.AUDIO,
            relativePath = "Music/节日/holiday.m4a",
        ),
    )

    @Test
    fun blank_query_returns_original_items() {
        assertEquals(items, filterHiddenMediaItems(items, ""))
        assertEquals(items, filterHiddenMediaItems(items, "   "))
    }

    @Test
    fun query_matches_title_and_relative_path_case_insensitively_after_trim() {
        assertEquals(listOf(1L), filterHiddenMediaItems(items, "  alpha ").map { it.id })
        assertEquals(listOf(2L), filterHiddenMediaItems(items, "BETA SONG").map { it.id })
        assertEquals(listOf(1L), filterHiddenMediaItems(items, "movies/2024").map { it.id })
        assertEquals(listOf(2L, 3L), filterHiddenMediaItems(items, "music/").map { it.id })
        assertEquals(listOf(3L), filterHiddenMediaItems(items, "节日").map { it.id })
    }

    @Test
    fun unmatched_query_returns_empty_without_mutating_items() {
        assertEquals(emptyList<Long>(), filterHiddenMediaItems(items, "missing").map { it.id })
        assertEquals(3, items.size)
    }

    private fun rawScreen(): String =
        KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/hidden/HiddenMediaScreen.kt" }
            .readText(Charsets.UTF_8)

    private fun codeScreen(): String = KotlinSourceScanner.maskNonCode(rawScreen())

    private fun resourceFile(relativePath: String): File {
        val candidates = listOf(
            File(workingDir, "src/main/res/$relativePath"),
            File(workingDir, "app/src/main/res/$relativePath"),
        )
        return candidates.first { it.isFile }
    }

    @Test
    fun hidden_screen_wires_search_field_filter_empty_state_and_content_state() {
        val code = codeScreen()
        val raw = rawScreen()
        assertTrue(
            "搜索词必须经 rememberSaveable 保留且过滤结果按 items/searchQuery 记忆",
            code.contains("var searchQuery by rememberSaveable") &&
                raw.contains("mutableStateOf(\"\")") &&
                code.contains("filterHiddenMediaItems(items, searchQuery)"),
        )
        assertTrue(
            "非空列表必须挂载搜索框并复用 AppOutlinedTextField 与清除按钮",
            code.contains("HiddenMediaSearchField(") &&
                code.contains("AppOutlinedTextField(") &&
                code.contains("R.string.hidden_search_clear") &&
                code.contains("AppFocusIconButton(") &&
                code.contains("AppIcons.Close"),
        )
        assertTrue(
            "过滤空结果必须展示可滚动空态与清除搜索动作",
            code.contains("filteredItems.isEmpty()") &&
                code.contains("R.string.hidden_search_empty_title") &&
                code.contains("R.string.hidden_search_empty_description_format") &&
                code.contains("R.string.hidden_clear_search") &&
                code.contains("clearSearchFromEmptyState"),
        )
        assertTrue(
            "查询非空时必须显示复数结果数文本并以 polite liveRegion 播报",
            code.contains("if (searchQuery.isNotBlank())") &&
                code.contains("pluralStringResource(") &&
                code.contains("R.plurals.hidden_search_result_count_format") &&
                code.contains("filteredItems.size") &&
                code.contains("LiveRegionMode.Polite") &&
                code.contains("liveRegion = LiveRegionMode.Polite") &&
                code.contains("labelSmall.tabular()"),
        )
        val zhHidden = resourceFile("values/strings_hidden.xml").readText(Charsets.UTF_8)
        val enHidden = resourceFile("values-en/strings_hidden.xml").readText(Charsets.UTF_8)
        assertTrue(
            "中英资源必须同步提供 hidden_search_result_count_format 复数",
            zhHidden.contains("<plurals name=\"hidden_search_result_count_format\">") &&
                enHidden.contains("<plurals name=\"hidden_search_result_count_format\">"),
        )
        assertTrue(
            "LazyListState 必须提升并在筛选前后复用，搜索与空态同样保持 content 态",
            code.contains("val listState = rememberLazyListState()") &&
                code.contains("state = listState") &&
                code.contains("state = listState") &&
                raw.contains("contentType = { \"hidden-row\" }"),
        )
        assertTrue(
            "搜索框必须持久 label、IME Search 动作与硬件返回先释放焦点",
            code.contains("label = stringResource(R.string.hidden_search_label)") &&
                code.contains("placeholder = stringResource(R.string.hidden_search_placeholder)") &&
                code.contains("ImeAction.Search") &&
                code.contains("releaseFocusOnBack("),
        )
        assertFalse("隐藏页不得叠加 imePadding 与 safeDrawing 内边距", code.contains(".imePadding()"))
    }

    @Test
    fun hidden_search_supports_large_font_narrow_screen_and_accessible_focus_recovery() {
        val code = codeScreen()
        assertTrue(
            "搜索焦点请求必须经 requestFocusBestEffort 与 moveFocusOrClear 兜底",
            code.contains("requestFocusBestEffort()") && code.contains("moveFocusOrClear()"),
        )
        assertTrue(
            "搜索无结果空态容器必须可滚动且清除后按输入模式回焦搜索框或收起键盘",
            Regex("""filteredItems\.isEmpty\(\)[\s\S]{0,600}verticalScroll\(rememberScrollState\(\)\)""")
                .containsMatchIn(code) &&
                code.contains("if (televisionOrKeyboardInput)") &&
                code.contains("requestSearchFocus()") &&
                code.contains("keyboardController?.hide()"),
        )
        assertTrue(
            "列表保持 MediaRowStackPolicy 按字体倍率与宽度堆叠操作",
            code.contains("fontScale = LocalDensity.current.fontScale") &&
                code.contains("MediaRowStackPolicy.shouldStackActions("),
        )
        assertTrue(
            "搜索空态沿用 EmptyState 统一 polite liveRegion 播报",
            code.contains("EmptyState(") && code.contains("R.string.hidden_search_empty_title"),
        )
    }
}
