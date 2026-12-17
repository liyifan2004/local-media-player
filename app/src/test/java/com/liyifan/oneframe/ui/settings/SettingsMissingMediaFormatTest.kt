/*
[INPUT]: 依赖 JUnit 4 断言、data（MissingMediaScanResult、MissingMediaAbortReason）与同包失效媒体文案纯函数
[OUTPUT]: 导出 SettingsMissingMediaFormatTest（扫描结果、权限中止、弹窗与清理结果文案测试）
[POS]: ui/settings 的失效媒体清理纯 JVM 单元测试，验证权限错误提示、无法判断计数与清理汇总文案。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import com.liyifan.oneframe.data.MissingMediaAbortReason
import com.liyifan.oneframe.data.MissingMediaScanResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsMissingMediaFormatTest {
    @Test
    fun all_accessible_scan_reports_success() {
        val result = MissingMediaScanResult(totalCount = 3, checkedCount = 3)
        assertEquals("媒体文件均可访问", formatMissingMediaScanMessage(result))
    }

    @Test
    fun scan_with_unknown_only_mentions_unknown_count() {
        val result = MissingMediaScanResult(
            totalCount = 5,
            checkedCount = 5,
            unknownCount = 2,
        )
        assertEquals("未发现失效媒体，另有 2 项无法判断", formatMissingMediaScanMessage(result))
    }

    @Test
    fun scan_with_missing_reports_missing_count() {
        val result = MissingMediaScanResult(
            totalCount = 5,
            checkedCount = 5,
            missingIds = listOf(1L, 2L),
        )
        assertEquals("发现 2 个失效媒体", formatMissingMediaScanMessage(result))
    }

    @Test
    fun permission_abort_uses_permission_message() {
        val result = MissingMediaScanResult(
            totalCount = 8,
            abortReason = MissingMediaAbortReason.PERMISSION_DENIED,
        )
        assertEquals("无法检查，请确认已授予媒体权限", formatMissingMediaScanMessage(result))
    }

    @Test
    fun unsupported_checker_uses_unsupported_message() {
        val result = MissingMediaScanResult(abortReason = MissingMediaAbortReason.UNSUPPORTED)
        assertEquals("当前版本不支持检查失效媒体", formatMissingMediaScanMessage(result))
    }

    @Test
    fun unknown_ratio_abort_prompts_permission_check() {
        val result = MissingMediaScanResult(
            totalCount = 8,
            checkedCount = 8,
            unknownCount = 8,
            abortReason = MissingMediaAbortReason.UNKNOWN_RATIO_TOO_HIGH,
        )
        val message = formatMissingMediaScanMessage(result)
        assertTrue(message.contains("无法检查"))
        assertTrue(message.contains("请确认已授予媒体权限"))
    }

    @Test
    fun dialog_title_and_message_explain_no_file_deletion() {
        assertEquals("发现 3 个失效媒体", formatMissingMediaDialogTitle(3))
        val plainMessage = formatMissingMediaDialogMessage(unknownCount = 0)
        assertTrue(plainMessage.contains("不会删除设备上的任何文件"))
        assertTrue(plainMessage.contains("仅从应用媒体库移除记录"))

        val withUnknown = formatMissingMediaDialogMessage(unknownCount = 2)
        assertTrue(withUnknown.contains("另有 2 项无法判断，将保留在媒体库中"))
    }

    @Test
    fun settings_action_only_required_for_permission_aborts() {
        assertTrue(missingMediaRequiresSettingsAction(MissingMediaAbortReason.PERMISSION_DENIED))
        assertTrue(missingMediaRequiresSettingsAction(MissingMediaAbortReason.UNKNOWN_RATIO_TOO_HIGH))
        assertTrue(missingMediaRequiresSettingsAction(null).not())
        assertTrue(missingMediaRequiresSettingsAction(MissingMediaAbortReason.UNSUPPORTED).not())
    }

    @Test
    fun removal_message_summarizes_removed_missing_and_unknown() {
        assertEquals(
            "已清理 3 个失效条目，另有 1 条未找到，2 条无法判断未移除",
            formatMissingMediaRemovalMessage(removedCount = 3, missingCount = 1, unknownCount = 2),
        )
        assertEquals(
            "已清理 4 个失效条目",
            formatMissingMediaRemovalMessage(removedCount = 4, missingCount = 0, unknownCount = 0),
        )
        assertEquals(
            "未清理任何条目，另有 2 条未找到",
            formatMissingMediaRemovalMessage(removedCount = 0, missingCount = 2, unknownCount = 0),
        )
    }
}
