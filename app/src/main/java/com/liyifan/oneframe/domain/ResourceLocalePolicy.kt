/*
[INPUT]: 依赖 java.util.Locale
[OUTPUT]: 导出 resolveResourceLocaleOverride(locale: Locale?): Locale?，对非中/英系统语言返回 Locale.ENGLISH 覆盖，中/英返回 null 保留系统资源
[POS]: domain 本地化资源的纯规则。默认 values 资源为中文、values-en 为英文；OneFrameApplication 与 MainActivity 在 attachBaseContext 经本规则把其他系统语言归一为英文，避免回退到默认中文。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import java.util.Locale

/** 应用已完整提供资源的语言前缀；其他系统语言按英文资源展示。 */
private const val SUPPORTED_LANGUAGE_CHINESE = "zh"
private const val SUPPORTED_LANGUAGE_ENGLISH = "en"

/**
 * 将系统首选语言映射为资源 Locale 覆盖：
 * - 中/英文返回 null，交给系统按默认中文或 values-en 解析；
 * - 其他语言返回 Locale.ENGLISH，让资源解析命中 values-en 而非默认中文。
 */
fun resolveResourceLocaleOverride(locale: Locale?): Locale? {
    val language = locale?.language?.lowercase(Locale.ROOT) ?: return Locale.ENGLISH
    return if (
        language == SUPPORTED_LANGUAGE_CHINESE ||
        language == SUPPORTED_LANGUAGE_ENGLISH
    ) {
        null
    } else {
        Locale.ENGLISH
    }
}
