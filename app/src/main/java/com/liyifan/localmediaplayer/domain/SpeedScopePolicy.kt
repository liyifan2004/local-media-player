/*
[INPUT]: 依赖同包的 PlaybackSpeedPolicy
[OUTPUT]: 导出 SpeedApplyScope 与 SpeedScopePolicy（倍速仅当前媒体或全局记忆的切换规则）
[POS]: domain 层的倍速作用域规则。PlayerScreen 切换剧集或重新进入播放器时按它决定初始倍速，并决定是否把选中的倍速写回设置。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.domain

enum class SpeedApplyScope {
    CURRENT_MEDIA,
    REMEMBER_GLOBALLY,
}

object SpeedScopePolicy {
    fun speedForNewMedia(scope: SpeedApplyScope, rememberedSpeed: Float): Float = when (scope) {
        SpeedApplyScope.CURRENT_MEDIA -> 1f
        SpeedApplyScope.REMEMBER_GLOBALLY -> PlaybackSpeedPolicy.clamp(rememberedSpeed)
    }

    fun shouldPersistSelectedSpeed(scope: SpeedApplyScope): Boolean =
        scope == SpeedApplyScope.REMEMBER_GLOBALLY
}
