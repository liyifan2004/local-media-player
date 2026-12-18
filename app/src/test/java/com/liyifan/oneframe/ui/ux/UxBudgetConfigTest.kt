/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.BackupJson（内部 JSON 解析器，不依赖 Android org.json）；读取 docs/backlog/audits/ux-static-budget.json 与 docs/flow-audit.md
[OUTPUT]: 导出 UxBudgetConfigTest（校验 UX 静态预算配置 schema/source/棘轮规则格式、六条核心旅程预算字段与 docs/flow-audit.md 表一致且实际值不超过预算）
[POS]: test/ui/ux 的 UX 预算配置纯 JVM 门禁。读取 scripts/ux-static-audit.py 使用的同一份预算配置，防止预算文件字段漂移或与 docs/flow-audit.md 基线脱节。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.ux

import com.liyifan.oneframe.domain.BackupJson
import com.liyifan.oneframe.domain.BackupJsonArray
import com.liyifan.oneframe.domain.BackupJsonNumber
import com.liyifan.oneframe.domain.BackupJsonObject
import com.liyifan.oneframe.domain.BackupJsonString
import com.liyifan.oneframe.domain.BackupJsonValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class UxBudgetConfigTest {
    private fun resolveRepoFile(relativePath: String): File {
        var cursor: File? = File(System.getProperty("user.dir") ?: ".").absoluteFile
        while (cursor != null) {
            val candidate = File(cursor, relativePath)
            if (candidate.isFile) return candidate
            cursor = cursor.parentFile
        }
        error("找不到仓库文件：$relativePath")
    }

    private fun asObject(value: BackupJsonValue?, context: String): Map<String, BackupJsonValue> =
        (value as? BackupJsonObject)?.entries ?: error("$context 必须是 JSON 对象")

    private fun asArray(value: BackupJsonValue?, context: String): List<BackupJsonValue> =
        (value as? BackupJsonArray)?.items ?: error("$context 必须是 JSON 数组")

    private fun asString(value: BackupJsonValue?, context: String): String =
        (value as? BackupJsonString)?.value ?: error("$context 必须是字符串")

    private fun asInt(value: BackupJsonValue?, context: String): Int {
        val number = (value as? BackupJsonNumber)?.value ?: error("$context 必须是数字")
        assertTrue("$context 必须是整数：$number", number % 1.0 == 0.0)
        return number.toInt()
    }

    private fun loadBudget(): Map<String, BackupJsonValue> =
        BackupJson.parseObject(
            resolveRepoFile("docs/backlog/audits/ux-static-budget.json").readText(Charsets.UTF_8),
        )

    @Test
    fun budget_config_has_valid_schema_and_ratchet_rules() {
        val budget = loadBudget()
        assertEquals(1, asInt(budget["schema"], "schema"))
        assertEquals("scripts/ux-static-audit.py", asString(budget["source"], "source"))
        val ratchet = asObject(budget["ratchet"], "ratchet")
        val metrics = asObject(ratchet["metrics"], "ratchet.metrics")
        val requiredMetrics = setOf(
            "empty_state_calls",
            "empty_state_actions_without_primary_button",
            "raw_snackbar_host_calls",
            "raw_snackbar_component_calls",
            "hardcoded_separator_literals",
            "hardcoded_visible_copy_literals",
            "long_string_resources_over_120_chars",
            "sub_48dp_literal_sizes",
            "bare_icon_button_calls",
            "clickable_calls_without_role",
            "disallowed_horizontal_scroll",
            "lazy_row_usages",
            "live_region_declarations",
            "heading_declarations",
            "bare_dp_literals_outside_theme",
        )
        requiredMetrics.forEach { metric ->
            val rule = asObject(metrics[metric], "ratchet.metrics.$metric")
            val hasBound = rule.containsKey("min") || rule.containsKey("max")
            assertTrue("ratchet.metrics.$metric 至少需要 min 或 max", hasBound)
            val min = rule["min"]?.let { asInt(it, "ratchet.metrics.$metric.min") }
            val max = rule["max"]?.let { asInt(it, "ratchet.metrics.$metric.max") }
            if (min != null) assertTrue("ratchet.metrics.$metric.min 不能为负", min >= 0)
            if (max != null) assertTrue("ratchet.metrics.$metric.max 不能为负", max >= 0)
            if (min != null && max != null) {
                assertTrue("ratchet.metrics.$metric min 不能大于 max", min <= max)
            }
        }
        val zeroMaxMetrics = setOf(
            "empty_state_actions_without_primary_button",
            "raw_snackbar_host_calls",
            "raw_snackbar_component_calls",
            "hardcoded_separator_literals",
            "hardcoded_visible_copy_literals",
            "sub_48dp_literal_sizes",
            "bare_icon_button_calls",
            "clickable_calls_without_role",
            "disallowed_horizontal_scroll",
            "bare_dp_literals_outside_theme",
        )
        zeroMaxMetrics.forEach { metric ->
            val rule = asObject(metrics[metric], "ratchet.metrics.$metric")
            assertEquals(
                "ratchet.metrics.$metric 的违例上限必须为 0",
                0,
                asInt(rule["max"], "ratchet.metrics.$metric.max"),
            )
        }
    }

    @Test
    fun flow_budgets_exist_and_match_flow_audit_document() {
        val budget = loadBudget()
        val flowBudgets = asObject(budget["flow_budgets"], "flow_budgets")
        assertEquals("docs/flow-audit.md", asString(flowBudgets["source"], "flow_budgets.source"))
        val journeys = asArray(flowBudgets["journeys"], "flow_budgets.journeys")
        val expectedIds = setOf(
            "import_folder",
            "search_play",
            "continue_watching",
            "rename_title",
            "tag_media",
            "change_theme_or_font",
        )
        assertNotNull(journeys)
        assertEquals("核心旅程预算条数应为 6", 6, journeys.size)
        val configuredByLabel = journeys.associate { value ->
            val journey = asObject(value, "flow_budgets.journeys[]")
            val id = asString(journey["id"], "journey.id")
            assertTrue("未预期旅程 id：$id", id in expectedIds)
            val label = asString(journey["label"], "journey.label")
            assertTrue("旅程 label 不能为空", label.isNotBlank())
            listOf("clicks", "fields", "characters", "screens").forEach { key ->
                assertTrue("journey.$id.$key 不能为负", asInt(journey[key], "journey.$id.$key") >= 0)
            }
            label to journey
        }
        assertEquals("旅程 id 不得重复", 6, journeys.map { asString(asObject(it, "journey")["id"], "id") }.toSet().size)

        val rows = parseFlowAuditRows(resolveRepoFile("docs/flow-audit.md"))
        assertEquals("docs/flow-audit.md 应包含 6 条核心旅程", 6, rows.size)
        rows.forEach { row ->
            val journey = configuredByLabel[row.label]
            assertNotNull("预算配置缺少 docs/flow-audit.md 旅程：${row.label}", journey)
            val configured = journey!!
            assertEquals("${row.label} clicks", row.budgetClicks, asInt(configured["clicks"], "${row.label}.clicks"))
            assertEquals("${row.label} fields", row.budgetFields, asInt(configured["fields"], "${row.label}.fields"))
            assertEquals(
                "${row.label} characters",
                row.budgetCharacters,
                asInt(configured["characters"], "${row.label}.characters"),
            )
            assertEquals("${row.label} screens", row.budgetScreens, asInt(configured["screens"], "${row.label}.screens"))
            assertTrue("${row.label} 实际点击超出预算", row.clicks <= row.budgetClicks)
            assertTrue("${row.label} 实际字段超出预算", row.fields <= row.budgetFields)
            assertTrue("${row.label} 实际字符超出预算", row.characters <= row.budgetCharacters)
            assertTrue("${row.label} 实际页面超出预算", row.screens <= row.budgetScreens)
        }
        assertEquals("预算配置与文档旅程标签集合必须一致", rows.map { it.label }.toSet(), configuredByLabel.keys)
    }

    private data class FlowAuditRow(
        val label: String,
        val clicks: Int,
        val fields: Int,
        val characters: Int,
        val screens: Int,
        val budgetClicks: Int,
        val budgetFields: Int,
        val budgetCharacters: Int,
        val budgetScreens: Int,
    )

    private fun parseFlowAuditRows(file: File): List<FlowAuditRow> {
        val rowRegex = Regex(
            """^\|\s*\d+\s+(.+?)\s*\|[^|]*\|\s*(\d+)\s*\|\s*(\d+)\s*\|\s*(\d+)\s*\|\s*(\d+)\s*\|[^|]*\|[^|]*\|[^|]*\|\s*≤?(\d+)\s*/\s*≤?(\d+)\s*/\s*≤?(\d+)\s*/\s*≤?(\d+)\s*\|$""",
        )
        return file.readLines(Charsets.UTF_8).mapNotNull { line ->
            val match = rowRegex.matchEntire(line.trim()) ?: return@mapNotNull null
            val values = match.groupValues
            FlowAuditRow(
                label = values[1],
                clicks = values[2].toInt(),
                fields = values[3].toInt(),
                characters = values[4].toInt(),
                screens = values[5].toInt(),
                budgetClicks = values[6].toInt(),
                budgetFields = values[7].toInt(),
                budgetCharacters = values[8].toInt(),
                budgetScreens = values[9].toInt(),
            )
        }
    }
}
