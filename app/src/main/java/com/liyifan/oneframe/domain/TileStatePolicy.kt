/*
[INPUT]: 无外部依赖（纯 Kotlin）；依赖同包 UserFacingText/DomainStringKey（及 DomainPluralKey）读取本地化用户文案资源
[OUTPUT]: 导出 TilePlaybackIcon（PLAY / PAUSE / APP 图标语义）、TilePlaybackState（PLAY / PAUSE / OPEN_APP，含 active、icon 与经 UserFacingText 读取资源的默认标签）、TileStatePolicy（resolveTileState、activeState、icon、opensApp、label、defaultLabelFor）
[POS]: domain 层的快速设置磁贴状态纯规则唯一入口。PlaybackTileService 通过它根据播放器 isPlaying 与是否有媒体项解析磁贴激活态、图标语义、展示标签与点击动作；仅 PAUSE（正在播放）为激活态，PLAY（已暂停）为非激活态以便收起态一眼区分；不依赖 Android，也不接触 R 与播放器实现。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

/** 快速设置磁贴图标语义：PLAY/PAUSE 为可切换态图标，APP 为无媒体时打开应用的图标。 */
enum class TilePlaybackIcon {
    PLAY,
    PAUSE,
    APP,
}

/** 快速设置磁贴的展示与点击语义：PLAY/PAUSE 为可切换态，OPEN_APP 为无媒体时的回退态。 */
enum class TilePlaybackState(
    val active: Boolean,
    val icon: TilePlaybackIcon,
) {
    /** 已暂停且队列有媒体：点击继续播放，磁贴保持非激活态。 */
    PLAY(active = false, icon = TilePlaybackIcon.PLAY),

    /** 正在播放：点击暂停播放，磁贴以激活态与暂停图标标识当前状态。 */
    PAUSE(active = true, icon = TilePlaybackIcon.PAUSE),

    /** 无已加载媒体：点击打开应用选择媒体。 */
    OPEN_APP(active = false, icon = TilePlaybackIcon.APP);

    /** 磁贴默认标签，按当前应用语言读取 tile_state_* 资源。 */
    val defaultLabel: String
        get() = UserFacingText.string(
            when (this) {
                PLAY -> DomainStringKey.TILE_PLAY
                PAUSE -> DomainStringKey.TILE_PAUSE
                OPEN_APP -> DomainStringKey.TILE_OPEN_APP
            },
        )
}

object TileStatePolicy {
    /** 正在播放优先判为 PAUSE；有媒体但未播放判为 PLAY；无媒体回退 OPEN_APP。 */
    fun resolveTileState(isPlaying: Boolean, hasMedia: Boolean): TilePlaybackState = when {
        isPlaying -> TilePlaybackState.PAUSE
        hasMedia -> TilePlaybackState.PLAY
        else -> TilePlaybackState.OPEN_APP
    }

    /** 磁贴激活态：仅正在播放（PAUSE 动作态）为 true，已暂停与打开应用均为 false。 */
    fun activeState(state: TilePlaybackState): Boolean = state.active

    /** 磁贴图标语义：PLAY 态显示播放三角，PAUSE 态显示暂停双竖线，OPEN_APP 显示应用图标。 */
    fun icon(state: TilePlaybackState): TilePlaybackIcon = state.icon

    /** 点击是否打开应用主界面（仅无媒体回退态）。 */
    fun opensApp(state: TilePlaybackState): Boolean = state == TilePlaybackState.OPEN_APP

    /** 展示标签：优先使用调用方传入的本地化文案，缺失或空白时回退资源化默认标签。 */
    fun label(state: TilePlaybackState, localizedLabel: String? = null): String =
        localizedLabel?.takeIf { it.isNotBlank() } ?: state.defaultLabel

    /** 资源化默认标签，供无本地化文案时兜底。 */
    fun defaultLabelFor(state: TilePlaybackState): String = state.defaultLabel
}
