/*
[INPUT]: 不依赖 Android 或 Compose，仅使用 Kotlin 标准库与 java.util.Locale
[OUTPUT]: 导出 formatCacheSize（将字节数格式化为 B/KB/MB/GB 文案）
[POS]: ui/settings 的纯 Kotlin 展示格式化工具，供缩略图缓存卡片与清理结果文案使用，可在 JVM 单元测试中直接验证。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import java.util.Locale

internal fun formatCacheSize(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    if (bytes < 1024L) return "$bytes B"
    val kilobytes = bytes / 1024.0
    if (kilobytes < 1024.0) return String.format(Locale.US, "%.1f KB", kilobytes)
    val megabytes = kilobytes / 1024.0
    if (megabytes < 1024.0) return String.format(Locale.US, "%.1f MB", megabytes)
    val gigabytes = megabytes / 1024.0
    return String.format(Locale.US, "%.2f GB", gigabytes)
}
