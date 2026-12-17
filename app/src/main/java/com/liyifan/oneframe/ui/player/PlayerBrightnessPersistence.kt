/*
[INPUT]: 仅依赖 Kotlin 标准库（Float、Int 运算）
[OUTPUT]: 导出 PlayerBrightnessStorage 接口与 PlayerBrightnessPersistence（normalize、encode、decode、fromSystemSetting、MIN_LEVEL、MAX_LEVEL）
[POS]: ui/player 的播放器亮度持久化纯规则。PlayerScreen 与 KeepScreenOnAndBrightnessEffect 经 PlayerBrightnessStorage 记住用户手动亮度，跟随系统时清除记录；系统亮度原始值经 fromSystemSetting 在纯 JVM 中换算，便于单测。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

internal interface PlayerBrightnessStorage {
    /** 返回已保存的手动亮度（0.01..1）；null 表示跟随系统。 */
    fun load(): Float?

    fun save(value: Float)

    fun clear()
}

internal object PlayerBrightnessPersistence {
    const val MIN_LEVEL: Float = 0.01f
    const val MAX_LEVEL: Float = 1f
    const val DEFAULT_SYSTEM_BRIGHTNESS: Float = 0.5f
    private const val STORAGE_VERSION_PREFIX = "v1:"

    /** 手动亮度夹取到 [0.01, 1]；非有限值或 <=0 表示跟随系统（null）。 */
    fun normalize(value: Float?): Float? {
        if (value == null || !value.isFinite() || value <= 0f) return null
        return value.coerceIn(MIN_LEVEL, MAX_LEVEL)
    }

    /** 编码为存储字符串；null（跟随系统）返回 null。 */
    fun encode(value: Float?): String? {
        val normalized = normalize(value) ?: return null
        return STORAGE_VERSION_PREFIX + normalized
    }

    /** 解码存储字符串；损坏、版本不符或非手动亮度返回 null。 */
    fun decode(raw: String?): Float? {
        if (raw == null || !raw.startsWith(STORAGE_VERSION_PREFIX)) return null
        val value = raw.removePrefix(STORAGE_VERSION_PREFIX).toFloatOrNull() ?: return null
        return normalize(value)
    }

    /** 系统亮度设置原始值（0..255）换算到 [0.01, 1]；缺失或非法回退 0.5。 */
    fun fromSystemSetting(raw: Int?): Float {
        if (raw == null || raw < 0) return DEFAULT_SYSTEM_BRIGHTNESS
        return (raw / 255f).coerceIn(MIN_LEVEL, MAX_LEVEL)
    }
}
