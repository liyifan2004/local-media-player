/*
[INPUT]: 仅依赖 Kotlin 标准库（不依赖 Android）
[OUTPUT]: 导出 SubtitleSize（SMALL/STANDARD/LARGE/XLARGE 存储键、中文标签与 fractionalTextSize）、SubtitleBackground（NONE/OUTLINE/SEMI/SOLID 存储键、中文标签与背景色/边线种类）、SubtitleTextColor（WHITE/YELLOW/CYAN/GREEN 存储键、中文标签与前景 ARGB）、SubtitleEdgeType、SubtitleCaptionStyle、ResolvedSubtitleStyle 与 SubtitleStylePolicy（默认值、文字颜色列表 TEXT_COLORS、fractionalTextSize、captionStyle、resolve、parseSize、parseBackground、parseTextColor、displayLabel）
[POS]: domain 层的字幕样式纯规则。AppSettings 持久化 SubtitleSize/SubtitleBackground/SubtitleTextColor 并在播放器经 resolve 得到字号倍率与前景/背景/边线参数，映射为 Media3 CaptionStyleCompat；颜色以 ARGB Int 表达，窗口色透明，前景色由 SubtitleTextColor.argb 提供，描边与背景策略沿用 SubtitleBackground。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

private const val SUBTITLE_COLOR_BLACK: Int = 0xFF000000.toInt()
private const val SUBTITLE_COLOR_TRANSPARENT: Int = 0x00000000
private const val SUBTITLE_COLOR_SEMI_BLACK: Int = 0x99000000.toInt()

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

enum class SubtitleTextColor(
    val storageKey: String,
    val displayLabel: String,
    val argb: Int,
) {
    WHITE("white", "白色", 0xFFFFFFFF.toInt()),
    YELLOW("yellow", "黄色", 0xFFFFEB3B.toInt()),
    CYAN("cyan", "青色", 0xFF80DEEA.toInt()),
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
)

object SubtitleStylePolicy {
    val DEFAULT_SIZE: SubtitleSize = SubtitleSize.STANDARD
    val DEFAULT_BACKGROUND: SubtitleBackground = SubtitleBackground.SEMI
    val DEFAULT_TEXT_COLOR: SubtitleTextColor = SubtitleTextColor.WHITE
    val CAPTION_SIZES: List<SubtitleSize> = SubtitleSize.entries
    val CAPTION_BACKGROUNDS: List<SubtitleBackground> = SubtitleBackground.entries
    val TEXT_COLORS: List<SubtitleTextColor> = SubtitleTextColor.entries

    fun fractionalTextSize(size: SubtitleSize): Float = size.fractionalTextSize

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
    ): ResolvedSubtitleStyle = ResolvedSubtitleStyle(
        fractionalTextSize = fractionalTextSize(size),
        captionStyle = captionStyle(background, textColor),
    )

    fun parseSize(raw: String?): SubtitleSize =
        SubtitleSize.entries.firstOrNull { it.storageKey == raw } ?: DEFAULT_SIZE

    fun parseBackground(raw: String?): SubtitleBackground =
        SubtitleBackground.entries.firstOrNull { it.storageKey == raw } ?: DEFAULT_BACKGROUND

    fun parseTextColor(raw: String?): SubtitleTextColor =
        SubtitleTextColor.entries.firstOrNull { it.storageKey == raw } ?: DEFAULT_TEXT_COLOR

    fun displayLabel(size: SubtitleSize): String = size.displayLabel

    fun displayLabel(background: SubtitleBackground): String = background.displayLabel

    fun displayLabel(textColor: SubtitleTextColor): String = textColor.displayLabel
}
