/*
[INPUT]: 不依赖其它模块，仅 Kotlin 标准库
[OUTPUT]: 导出 AppIconStyle（DEFAULT / INVERTED / BLACK_FRAME 与 storageKey）与 AppIconStylePolicy（parse/storageKey）
[POS]: domain 层的应用桌面图标样式纯规则。供 AppSettings、设置页与 system.AppIconManager 共用。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

enum class AppIconStyle(val storageKey: String) {
    DEFAULT("default"),
    INVERTED("inverted"),
    BLACK_FRAME("black_frame"),
}

object AppIconStylePolicy {
    fun parse(raw: String?): AppIconStyle {
        val normalized = raw?.trim()?.lowercase()
        return AppIconStyle.entries.firstOrNull { it.storageKey == normalized } ?: AppIconStyle.DEFAULT
    }

    fun storageKey(style: AppIconStyle): String = style.storageKey
}
