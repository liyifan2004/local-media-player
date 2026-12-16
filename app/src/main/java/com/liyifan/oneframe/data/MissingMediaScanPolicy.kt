/*
[INPUT]: 不依赖 Android 或 Compose，仅使用 Kotlin 标准库与协程无关的纯数据类型
[OUTPUT]: 导出 MediaAccessState（ACCESSIBLE / MISSING / UNKNOWN）、MissingMediaAbortReason（UNSUPPORTED / PERMISSION_DENIED / UNKNOWN_RATIO_TOO_HIGH）、MissingMediaScanResult 与纯函数 shouldAbortForUnknownRatio
[POS]: data 层的失效媒体扫描结果模型与安全中止判定。MediaAccessChecker 逐条产出三态结果；MediaRepository.findMissingMediaIds 汇总结果并在无法判断比例过半时清空候选、标记中止，防止权限缺失导致误删。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

/** 单条媒体的可访问性判定结果：可访问、确定失效（原始文件不存在）、无法判断（安全起见不视为失效）。 */
enum class MediaAccessState {
    ACCESSIBLE,
    MISSING,
    UNKNOWN,
}

/** 扫描安全中止原因：未注入检查器、缺少媒体权限或无法判断比例异常。 */
enum class MissingMediaAbortReason {
    UNSUPPORTED,
    PERMISSION_DENIED,
    UNKNOWN_RATIO_TOO_HIGH,
}

/**
 * 失效媒体扫描汇总。
 * abortReason 非空时调用方不得执行移除；missingIds 在中止时恒为空列表。
 * unknownCount 为无法判断的条目数，这些条目永不进入 missingIds。
 */
data class MissingMediaScanResult(
    val totalCount: Int = 0,
    val checkedCount: Int = 0,
    val missingIds: List<Long> = emptyList(),
    val unknownCount: Int = 0,
    val abortReason: MissingMediaAbortReason? = null,
) {
    val aborted: Boolean
        get() = abortReason != null
}

/** 无法判断的条目超过总数一半时判定为异常（常见于权限被撤销），必须安全中止扫描。 */
internal fun shouldAbortForUnknownRatio(totalCount: Int, unknownCount: Int): Boolean =
    totalCount > 0 && unknownCount.toLong() * 2L > totalCount.toLong()
