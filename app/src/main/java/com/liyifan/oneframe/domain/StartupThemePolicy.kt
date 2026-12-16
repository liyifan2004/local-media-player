/*
[INPUT]: 依赖同包 AppThemeId 与 SettingsCodec（parseThemeId、KEY_THEME、KEY_FOLLOW_SYSTEM_THEME）
[OUTPUT]: 导出 StartupThemePolicy.resolve(storedThemeKey, followSystemTheme, systemDark)
[POS]: domain 层的启动主题纯规则。MainActivity 在 super.onCreate 前直接读取 app_settings 原始值，经它解析上次主题并设置对应启动窗口样式，避免冷启动先闪默认浅色。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

object StartupThemePolicy {
    /** 解析启动时立即生效的主题：跟随系统时按配对主题切换，非法或缺失存储键回退锌白石墨。 */
    fun resolve(
        storedThemeKey: String?,
        followSystemTheme: Boolean,
        systemDark: Boolean,
    ): AppThemeId {
        val stored = SettingsCodec.parseThemeId(storedThemeKey)
        return if (followSystemTheme) stored.resolveThemeId(systemDark) else stored
    }
}
