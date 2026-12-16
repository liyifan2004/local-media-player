/*
[INPUT]: 无外部依赖（纯 Kotlin）
[OUTPUT]: 导出 WidgetPlaybackAction（OPEN_APP / PLAY_TARGET / PLAY_CURRENT / PAUSE）、WidgetPlaybackIcon（NONE / PLAY / PAUSE）与 WidgetPlaybackPolicy（resolveAction、isButtonVisible、icon、isPlayAction、isPauseAction、opensApp）
[POS]: domain 层的桌面继续观看小组件播放按钮纯规则唯一入口。ContinueWatchingWidgetProvider 通过它根据播放器播放中/已加载媒体与历史可续播目标解析按钮可见性、图标与点击语义；不依赖 Android，也不接触 R 与播放器实现。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

/** 桌面小组件播放按钮的点击语义：OPEN_APP 为无媒体无历史时的隐藏回退态。 */
enum class WidgetPlaybackAction {
    OPEN_APP,
    PLAY_TARGET,
    PLAY_CURRENT,
    PAUSE,
}

/** 桌面小组件播放按钮图标语义：NONE 表示按钮不可见。 */
enum class WidgetPlaybackIcon {
    NONE,
    PLAY,
    PAUSE,
}

object WidgetPlaybackPolicy {
    /**
     * 规则：
     * 1. 正在播放判为 PAUSE。
     * 2. 播放器已有媒体但未播放判为 PLAY_CURRENT，继续当前队列媒体。
     * 3. 播放器无媒体且存在可续播历史目标判为 PLAY_TARGET，由调用方加载目标媒体。
     * 4. 其余无媒体且无历史目标判为 OPEN_APP，按钮隐藏并只显示空态。
     */
    fun resolveAction(
        isPlaying: Boolean,
        hasLoadedMedia: Boolean,
        hasResumableTarget: Boolean,
    ): WidgetPlaybackAction = when {
        isPlaying -> WidgetPlaybackAction.PAUSE
        hasLoadedMedia -> WidgetPlaybackAction.PLAY_CURRENT
        hasResumableTarget -> WidgetPlaybackAction.PLAY_TARGET
        else -> WidgetPlaybackAction.OPEN_APP
    }

    /** 只有无媒体且无历史目标的回退态隐藏按钮。 */
    fun isButtonVisible(action: WidgetPlaybackAction): Boolean =
        action != WidgetPlaybackAction.OPEN_APP

    fun icon(action: WidgetPlaybackAction): WidgetPlaybackIcon = when (action) {
        WidgetPlaybackAction.PAUSE -> WidgetPlaybackIcon.PAUSE
        WidgetPlaybackAction.PLAY_CURRENT,
        WidgetPlaybackAction.PLAY_TARGET -> WidgetPlaybackIcon.PLAY

        WidgetPlaybackAction.OPEN_APP -> WidgetPlaybackIcon.NONE
    }

    fun isPlayAction(action: WidgetPlaybackAction): Boolean =
        action == WidgetPlaybackAction.PLAY_CURRENT ||
            action == WidgetPlaybackAction.PLAY_TARGET

    fun isPauseAction(action: WidgetPlaybackAction): Boolean =
        action == WidgetPlaybackAction.PAUSE

    fun opensApp(action: WidgetPlaybackAction): Boolean =
        action == WidgetPlaybackAction.OPEN_APP
}
