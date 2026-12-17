/*
[INPUT]: 不依赖 Android 或 Compose，仅使用 Kotlin 标准库与纯数据模型 MissingMediaScanResult、MissingMediaAbortReason
[OUTPUT]: 导出失效媒体扫描/移除结果文案常量与纯函数 formatMissingMediaScanMessage、formatMissingMediaDialogTitle、formatMissingMediaDialogMessage、formatMissingMediaRemovalMessage 与 missingMediaRequiresSettingsAction
[POS]: ui/settings 的失效媒体清理纯文案层，供 SettingsMissingMediaSection 与 JVM 单元测试直接调用；扫描中止统一引导检查媒体权限，missingMediaRequiresSettingsAction 判定权限类中止需展示系统设置入口，移除结果汇总清理数、未找到数与无法判断数。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import com.liyifan.oneframe.data.MissingMediaAbortReason
import com.liyifan.oneframe.data.MissingMediaScanResult

internal const val MISSING_MEDIA_PERMISSION_MESSAGE = "无法检查，请确认已授予媒体权限"
internal const val MISSING_MEDIA_UNSUPPORTED_MESSAGE = "当前版本不支持检查失效媒体"
internal const val MISSING_MEDIA_SCAN_FAILURE_MESSAGE = "检查失败，请重试"
internal const val MISSING_MEDIA_REMOVE_FAILURE_MESSAGE = "清理失败，请重试"
internal const val MISSING_MEDIA_ALL_ACCESSIBLE_MESSAGE = "媒体文件均可访问"

/** 权限不足或无法判断比例过高时，需要引导用户前往系统设置授权。 */
internal fun missingMediaRequiresSettingsAction(abortReason: MissingMediaAbortReason?): Boolean = when (abortReason) {
    MissingMediaAbortReason.PERMISSION_DENIED,
    MissingMediaAbortReason.UNKNOWN_RATIO_TOO_HIGH -> true
    MissingMediaAbortReason.UNSUPPORTED, null -> false
}

/** 把扫描结果映射为 Snackbar 与状态文案；存在失效候选时提示数量（实际清理走确认弹窗）。 */
internal fun formatMissingMediaScanMessage(result: MissingMediaScanResult): String =
    when (result.abortReason) {
        MissingMediaAbortReason.UNSUPPORTED -> MISSING_MEDIA_UNSUPPORTED_MESSAGE
        MissingMediaAbortReason.PERMISSION_DENIED -> MISSING_MEDIA_PERMISSION_MESSAGE
        MissingMediaAbortReason.UNKNOWN_RATIO_TOO_HIGH ->
            "无法检查：大量条目无法判断，请确认已授予媒体权限"
        null -> when {
            result.missingIds.isNotEmpty() -> "发现 ${result.missingIds.size} 个失效媒体"
            result.unknownCount > 0 -> "未发现失效媒体，另有 ${result.unknownCount} 项无法判断"
            else -> MISSING_MEDIA_ALL_ACCESSIBLE_MESSAGE
        }
    }

internal fun formatMissingMediaDialogTitle(missingCount: Int): String =
    "发现 $missingCount 个失效媒体"

internal fun formatMissingMediaDialogMessage(unknownCount: Int = 0): String {
    val base = "这些条目的原始文件已无法访问。仅从应用媒体库移除记录，不会删除设备上的任何文件。"
    return if (unknownCount > 0) {
        "$base 另有 $unknownCount 项无法判断，将保留在媒体库中。"
    } else {
        base
    }
}

/** 把批量移除结果映射为提示文案：已清理数、另有未找到数（请求后被并发移除）与无法判断未移除数。 */
internal fun formatMissingMediaRemovalMessage(
    removedCount: Int,
    missingCount: Int,
    unknownCount: Int,
): String = buildString {
    if (removedCount > 0) {
        append("已清理 $removedCount 个失效条目")
    } else {
        append("未清理任何条目")
    }
    if (missingCount > 0) {
        append("，另有 $missingCount 条未找到")
    }
    if (unknownCount > 0) {
        append("，$unknownCount 条无法判断未移除")
    }
}
