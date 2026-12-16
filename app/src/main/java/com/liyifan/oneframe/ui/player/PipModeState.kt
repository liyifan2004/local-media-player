/*
[INPUT]: 依赖 kotlinx.coroutines.flow（MutableStateFlow、StateFlow、asStateFlow）
[OUTPUT]: 导出 PipModeState（全局画中画模式状态：isInPip StateFlow 与 setInPip 更新方法）
[POS]: ui/player 的画中画模式唯一状态源。MainActivity.onPictureInPictureModeChanged 写入，PlayerScreen 用 collectAsStateWithLifecycle 读取并隐藏控制层与手势层。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object PipModeState {
    private val _isInPip = MutableStateFlow(false)
    val isInPip: StateFlow<Boolean> = _isInPip.asStateFlow()

    fun setInPip(inPip: Boolean) {
        _isInPip.value = inPip
    }
}
