/*
[INPUT]: 依赖 java.util.Locale 与同包 AppLanguage
[OUTPUT]: 导出 resolveResourceLocaleOverride(locale: Locale?, appLanguage: AppLanguage = AppLanguage.SYSTEM): Locale?：CHINESE 返回 Locale.SIMPLIFIED_CHINESE，ENGLISH 返回 Locale.ENGLISH，SYSTEM 下对非中/英系统语言返回 Locale.ENGLISH、中/英返回 null 保留系统资源
[POS]: domain 本地化资源的纯规则。默认 values 资源为中文、values-en 为英文；OneFrameApplication 与 MainActivity 在 attachBaseContext 读取持久化应用语言后经本规则决定覆盖 Locale，用户显式选择优先于系统每应用语言，SYSTEM 时其他系统语言归一英文避免回退默认中文。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import java.util.Locale

/** 应用已完整提供资源的语言前缀；其他系统语言按英文资源展示。 */
private const val SUPPORTED_LANGUAGE_CHINESE = "zh"
private const val SUPPORTED_LANGUAGE_ENGLISH = "en"

/**
 * 将应用语言偏好与系统首选语言映射为资源 Locale 覆盖：
 * - CHINESE 返回 Locale.SIMPLIFIED_CHINESE（命中默认中文资源与简体格式）；
 * - ENGLISH 返回 Locale.ENGLISH（命中 values-en）；
 * - SYSTEM 保留现有回退：中/英文返回 null 交给系统解析，其他语言返回 Locale.ENGLISH，让资源命中 values-en 而非默认中文。
 */
fun resolveResourceLocaleOverride(
    locale: Locale?,
    appLanguage: AppLanguage = AppLanguage.SYSTEM,
): Locale? = when (appLanguage) {
    AppLanguage.CHINESE -> Locale.SIMPLIFIED_CHINESE
    AppLanguage.ENGLISH -> Locale.ENGLISH
    AppLanguage.SYSTEM -> resolveSystemLocaleOverride(locale)
}

private fun resolveSystemLocaleOverride(locale: Locale?): Locale? {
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
