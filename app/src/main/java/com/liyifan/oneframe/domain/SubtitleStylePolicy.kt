/*
[INPUT]: 仅依赖 Kotlin 标准库（不依赖 Android）；依赖同包 UserFacingText/DomainStringKey（及 DomainPluralKey）读取本地化用户文案资源
[OUTPUT]: 导出 SubtitleSize（SMALL/STANDARD/LARGE/XLARGE 存储键、经 UserFacingText 读取资源的 displayLabel 与 fractionalTextSize）、SubtitlePosition（LOW/STANDARD/HIGH 存储键、本地化 displayLabel 与 bottomPaddingFraction 0.02/0.08/0.18）、SubtitleBackground（NONE/OUTLINE/SEMI/SOLID 存储键、本地化 displayLabel 与背景色/边线种类；NONE 与 OUTLINE 底色真透明，OUTLINE 使用黑色描边，SEMI 使用 85% 黑底、SOLID 使用不透明黑底，SEMI/SOLID 与暖调文字在白色/中灰/黑色画面上合成对比度均 ≥4.5:1）、SubtitleTextColor（WHITE #FFFFFFFF / YELLOW #FFFFEB3B / AMBER #FFFFD54F / GREEN #FFC8E6C9 存储键、本地化 displayLabel 与前景 ARGB，四种文字色对中灰暖调预览底 #5E5953 均 ≥4.5:1，旧 cyan 存储值映射为 AMBER）、SubtitleEdgeType、SubtitleCaptionStyle、ResolvedSubtitleStyle（含 position 默认 STANDARD）与 SubtitleStylePolicy（默认值、文字颜色列表 TEXT_COLORS、位置列表 POSITIONS、fractionalTextSize、captionStyle、resolve、parseSize、parseBackground、parseTextColor、parsePosition、displayLabel）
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
    val fractionalTextSize: Float,
) {
    SMALL("small", 0.75f),
    STANDARD("standard", 1.0f),
    LARGE("large", 1.25f),
    XLARGE("xlarge", 1.5f);

    val displayLabel: String
        get() = UserFacingText.string(
            when (this) {
                SMALL -> DomainStringKey.SUBTITLE_SIZE_SMALL
                STANDARD -> DomainStringKey.SUBTITLE_SIZE_STANDARD
                LARGE -> DomainStringKey.SUBTITLE_SIZE_LARGE
                XLARGE -> DomainStringKey.SUBTITLE_SIZE_XLARGE
            },
        )
}

enum class SubtitlePosition(
    val storageKey: String,
    val bottomPaddingFraction: Float,
) {
    LOW("low", 0.02f),
    STANDARD("standard", 0.08f),
    HIGH("high", 0.18f);

    val displayLabel: String
        get() = UserFacingText.string(
            when (this) {
                LOW -> DomainStringKey.SUBTITLE_POSITION_LOW
                STANDARD -> DomainStringKey.SUBTITLE_POSITION_STANDARD
                HIGH -> DomainStringKey.SUBTITLE_POSITION_HIGH
            },
        )
}

enum class SubtitleTextColor(
    val storageKey: String,
    val argb: Int,
) {
    WHITE("white", 0xFFFFFFFF.toInt()),
    YELLOW("yellow", 0xFFFFEB3B.toInt()),
    AMBER("amber", 0xFFFFD54F.toInt()),
    GREEN("green", 0xFFC8E6C9.toInt());

    val displayLabel: String
        get() = UserFacingText.string(
            when (this) {
                WHITE -> DomainStringKey.SUBTITLE_COLOR_WHITE
                YELLOW -> DomainStringKey.SUBTITLE_COLOR_YELLOW
                AMBER -> DomainStringKey.SUBTITLE_COLOR_AMBER
                GREEN -> DomainStringKey.SUBTITLE_COLOR_GREEN
            },
        )
}

enum class SubtitleEdgeType { NONE, OUTLINE }

enum class SubtitleBackground(
    val storageKey: String,
    val backgroundColor: Int,
    val edgeType: SubtitleEdgeType,
) {
    NONE("none", SUBTITLE_COLOR_TRANSPARENT, SubtitleEdgeType.NONE),
    OUTLINE("outline", SUBTITLE_COLOR_TRANSPARENT, SubtitleEdgeType.OUTLINE),
    SEMI("semi", SUBTITLE_COLOR_SEMI_BLACK, SubtitleEdgeType.NONE),
    SOLID("solid", SUBTITLE_COLOR_BLACK, SubtitleEdgeType.NONE);

    val displayLabel: String
        get() = UserFacingText.string(
            when (this) {
                NONE -> DomainStringKey.SUBTITLE_BACKGROUND_NONE
                OUTLINE -> DomainStringKey.SUBTITLE_BACKGROUND_OUTLINE
                SEMI -> DomainStringKey.SUBTITLE_BACKGROUND_SEMI
                SOLID -> DomainStringKey.SUBTITLE_BACKGROUND_SOLID
            },
        )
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
