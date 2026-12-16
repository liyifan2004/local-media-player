/*
[INPUT]: 无外部依赖（纯 Kotlin）
[OUTPUT]: 导出 TilePlaybackState（PLAY / PAUSE / OPEN_APP，含 active 与中文默认标签）与 TileStatePolicy（resolveTileState、activeState、opensApp、label）
[POS]: domain 层的快速设置磁贴状态纯规则唯一入口。PlaybackTileService 通过它根据播放器 isPlaying 与是否有媒体项解析磁贴激活态、展示标签与点击动作；不依赖 Android，也不接触 R 与播放器实现。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

/** 快速设置磁贴的展示与点击语义：PLAY/PAUSE 为可切换态，OPEN_APP 为无媒体时的回退态。 */
enum class TilePlaybackState(
    val active: Boolean,
    val defaultLabel: String,
) {
    PLAY(active = true, defaultLabel = "继续播放"),
    PAUSE(active = true, defaultLabel = "暂停播放"),
    OPEN_APP(active = false, defaultLabel = "打开一格"),
}

object TileStatePolicy {
    /** 正在播放优先判为 PAUSE；有媒体但未播放判为 PLAY；无媒体回退 OPEN_APP。 */
    fun resolveTileState(isPlaying: Boolean, hasMedia: Boolean): TilePlaybackState = when {
        isPlaying -> TilePlaybackState.PAUSE
        hasMedia -> TilePlaybackState.PLAY
        else -> TilePlaybackState.OPEN_APP
    }

    /** 磁贴激活态：PLAY 与 PAUSE 均为 true，OPEN_APP 为 false。 */
    fun activeState(state: TilePlaybackState): Boolean = state.active

    /** 点击是否打开应用主界面（仅无媒体回退态）。 */
    fun opensApp(state: TilePlaybackState): Boolean = state == TilePlaybackState.OPEN_APP

    /** 展示标签：优先使用本地化文案，缺失或空白时回退中文默认标签。 */
    fun label(state: TilePlaybackState, localizedLabel: String? = null): String =
        localizedLabel?.takeIf { it.isNotBlank() } ?: state.defaultLabel

    /** 中文默认标签，供无本地化文案时兜底。 */
    fun defaultLabelFor(state: TilePlaybackState): String = state.defaultLabel
}
