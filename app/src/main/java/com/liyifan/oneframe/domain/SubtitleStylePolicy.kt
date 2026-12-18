/*
[INPUT]: 仅依赖 Kotlin 标准库（不依赖 Android）
[OUTPUT]: 导出 SubtitleSize（SMALL/STANDARD/LARGE/XLARGE 存储键、中文标签与 fractionalTextSize）、SubtitlePosition（LOW/STANDARD/HIGH 存储键、中文标签与 bottomPaddingFraction 0.02/0.08/0.18）、SubtitleBackground（NONE/OUTLINE/SEMI/SOLID 存储键、中文标签与背景色/边线种类；NONE 与 OUTLINE 底色真透明，OUTLINE 使用黑色描边，SEMI 使用 85% 黑底、SOLID 使用不透明黑底，SEMI/SOLID 与暖调文字在白色/中灰/黑色画面上合成对比度均 ≥4.5:1）、SubtitleTextColor（WHITE/YELLOW/AMBER/GREEN 存储键、中文标签与前景 ARGB，旧 cyan 存储值映射为 AMBER）、SubtitleEdgeType、SubtitleCaptionStyle、ResolvedSubtitleStyle（含 position 默认 STANDARD）与 SubtitleStylePolicy（默认值、文字颜色列表 TEXT_COLORS、位置列表 POSITIONS、fractionalTextSize、captionStyle、resolve、parseSize、parseBackground、parseTextColor、parsePosition、displayLabel）
[POS]: domain 层的字幕样式纯规则。AppSettings 持久化 SubtitleSize/SubtitlePosition/SubtitleBackground/SubtitleTextColor 并在播放器经 resolve 得到字号倍率、底部安全距离、前景/背景/边线参数，映射为 Media3 CaptionStyleCompat 与 SubtitleView.setBottomPaddingFraction；STANDARD 的 0.08 与 Media3 默认一致；颜色以 ARGB Int 表达，窗口色透明，前景色由 SubtitleTextColor.argb 提供（只用白/黄/琥珀/绿暖调或中性色，不含青蓝），NONE 与 OUTLINE 的 backgroundColor 均为透明，OUTLINE 仅经 edgeType=OUTLINE 与黑色 edgeColor 绘制描边；SEMI/SOLID 携带足够深色底以保证亮画面可读性。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

private const val SUBTITLE_COLOR_BLACK: Int = 0xFF000000.toInt()
private const val SUBTITLE_COLOR_TRANSPARENT: Int = 0x00000000
private const val LEGACY_SUBTITLE_COLOR_CYAN_STORAGE_KEY: String = "cyan"

/** 半透明黑底：85% 黑，浅色字幕叠加纯白/中灰/纯黑画面时均保持 ≥4.5:1 对比度。 */
private const val SUBTITLE_COLOR_SEMI_BLACK: Int = 0xD9000000.toInt()

enum class SubtitleSize(
    val storageKey: String,
    val displayLabel: String,
    val fractionalTextSize: Float,
) {
    SMALL("small", "小", 0.75f),
    STANDARD("standard", "标准", 1.0f),
    LARGE("large", "大", 1.25f),
    XLARGE("xlarge", "超大", 1.5f),
}

enum class SubtitlePosition(
    val storageKey: String,
    val displayLabel: String,
    val bottomPaddingFraction: Float,
) {
    LOW("low", "较低", 0.02f),
    STANDARD("standard", "标准", 0.08f),
    HIGH("high", "较高", 0.18f),
}

enum class SubtitleTextColor(
    val storageKey: String,
    val displayLabel: String,
    val argb: Int,
) {
    WHITE("white", "白色", 0xFFFFFFFF.toInt()),
    YELLOW("yellow", "黄色", 0xFFFFEB3B.toInt()),
    AMBER("amber", "琥珀", 0xFFFFD54F.toInt()),
    GREEN("green", "绿色", 0xFFA5D6A7.toInt()),
}

enum class SubtitleEdgeType { NONE, OUTLINE }

enum class SubtitleBackground(
    val storageKey: String,
    val displayLabel: String,
    val backgroundColor: Int,
    val edgeType: SubtitleEdgeType,
) {
    NONE("none", "无", SUBTITLE_COLOR_TRANSPARENT, SubtitleEdgeType.NONE),
    OUTLINE("outline", "描边", SUBTITLE_COLOR_TRANSPARENT, SubtitleEdgeType.OUTLINE),
    SEMI("semi", "半透明", SUBTITLE_COLOR_SEMI_BLACK, SubtitleEdgeType.NONE),
    SOLID("solid", "实底", SUBTITLE_COLOR_BLACK, SubtitleEdgeType.NONE),
}

data class SubtitleCaptionStyle(
    val foregroundColor: Int,
    val backgroundColor: Int,
    val windowColor: Int,
    val edgeType: SubtitleEdgeType,
    val edgeColor: Int,
)

data class ResolvedSubtitleStyle(
    val fractionalTextSize: Float,
    val captionStyle: SubtitleCaptionStyle,
    val position: SubtitlePosition = SubtitlePosition.STANDARD,
)

object SubtitleStylePolicy {
    val DEFAULT_SIZE: SubtitleSize = SubtitleSize.STANDARD
    val DEFAULT_POSITION: SubtitlePosition = SubtitlePosition.STANDARD
    val DEFAULT_BACKGROUND: SubtitleBackground = SubtitleBackground.SEMI
    val DEFAULT_TEXT_COLOR: SubtitleTextColor = SubtitleTextColor.WHITE
    val CAPTION_SIZES: List<SubtitleSize> = SubtitleSize.entries
    val CAPTION_BACKGROUNDS: List<SubtitleBackground> = SubtitleBackground.entries
    val TEXT_COLORS: List<SubtitleTextColor> = SubtitleTextColor.entries
    val POSITIONS: List<SubtitlePosition> = SubtitlePosition.entries

    fun fractionalTextSize(size: SubtitleSize): Float = size.fractionalTextSize

    fun bottomPaddingFraction(position: SubtitlePosition): Float = position.bottomPaddingFraction

    fun captionStyle(
        background: SubtitleBackground,
        textColor: SubtitleTextColor = DEFAULT_TEXT_COLOR,
    ): SubtitleCaptionStyle =
        SubtitleCaptionStyle(
            foregroundColor = textColor.argb,
            backgroundColor = background.backgroundColor,
            windowColor = SUBTITLE_COLOR_TRANSPARENT,
            edgeType = background.edgeType,
            edgeColor = SUBTITLE_COLOR_BLACK,
        )

    fun resolve(
        size: SubtitleSize,
        background: SubtitleBackground,
        textColor: SubtitleTextColor = DEFAULT_TEXT_COLOR,
        position: SubtitlePosition = DEFAULT_POSITION,
    ): ResolvedSubtitleStyle = ResolvedSubtitleStyle(
        fractionalTextSize = fractionalTextSize(size),
        captionStyle = captionStyle(background, textColor),
        position = position,
    )

    fun parseSize(raw: String?): SubtitleSize =
        SubtitleSize.entries.firstOrNull { it.storageKey == raw } ?: DEFAULT_SIZE

    fun parsePosition(raw: String?): SubtitlePosition =
        SubtitlePosition.entries.firstOrNull { it.storageKey == raw } ?: DEFAULT_POSITION

    fun parseBackground(raw: String?): SubtitleBackground =
        SubtitleBackground.entries.firstOrNull { it.storageKey == raw } ?: DEFAULT_BACKGROUND

    fun parseTextColor(raw: String?): SubtitleTextColor {
        if (raw == LEGACY_SUBTITLE_COLOR_CYAN_STORAGE_KEY) return SubtitleTextColor.AMBER
        return SubtitleTextColor.entries.firstOrNull { it.storageKey == raw } ?: DEFAULT_TEXT_COLOR
    }

    fun displayLabel(size: SubtitleSize): String = size.displayLabel

    fun displayLabel(position: SubtitlePosition): String = position.displayLabel

    fun displayLabel(background: SubtitleBackground): String = background.displayLabel

    fun displayLabel(textColor: SubtitleTextColor): String = textColor.displayLabel
}
