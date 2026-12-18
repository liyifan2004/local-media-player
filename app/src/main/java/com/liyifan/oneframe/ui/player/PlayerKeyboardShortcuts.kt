/*
[INPUT]: 依赖 Compose ui.input.key.Key 与 domain.VolumeGainPolicy
[OUTPUT]: 导出 PlayerKeyboardShortcut 枚举、KEYBOARD_VOLUME_STEP / KEYBOARD_BRIGHTNESS_STEP 常量、resolvePlayerKeyboardShortcut、shouldHandlePlayerKeyboardShortcut、shouldPreemptControlReveal、isControlRevealKey、adjustKeyboardVolume、adjustKeyboardBrightness 与 resolveMuteToggleVolume 纯规则
[POS]: ui/player 的桌面硬件键盘快捷键纯规则唯一来源。空格/Enter 播放暂停、←/→ 快退快进、↑/↓ 音量、Shift+↑/↓ 亮度、F 全屏、M 静音；带 Ctrl/Alt/Meta 的系统快捷键一律透传，方向键仅在根节点持焦或控制层隐藏时消费以避免与 D-pad 焦点导航冲突，F/M 不涉及方向导航；shouldPreemptControlReveal 判定隐藏控制层时非电视硬件键盘的播放暂停/音量/亮度快捷键先于唤出分支消费，电视方向键与 DirectionCenter 保留唤出，F/M 等非抢占键回落到常规快捷键分支；isControlRevealKey 判定控制层唤出按键集合；PlayerScreenLayout 在 onPreviewKeyEvent 中仅于 TV/键盘输入且非模态时调用。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.ui.input.key.Key
import com.liyifan.oneframe.domain.VolumeGainPolicy

internal enum class PlayerKeyboardShortcut {
    TOGGLE_PLAY_PAUSE,
    SEEK_BACKWARD,
    SEEK_FORWARD,
    VOLUME_UP,
    VOLUME_DOWN,
    BRIGHTNESS_UP,
    BRIGHTNESS_DOWN,
    TOGGLE_FULLSCREEN,
    TOGGLE_MUTE,
}

internal const val KEYBOARD_VOLUME_STEP: Float = 0.05f
internal const val KEYBOARD_BRIGHTNESS_STEP: Float = 0.05f

internal fun resolvePlayerKeyboardShortcut(
    key: Key,
    isShiftPressed: Boolean = false,
    isCtrlPressed: Boolean = false,
    isAltPressed: Boolean = false,
    isMetaPressed: Boolean = false,
    isKeyDown: Boolean = true,
): PlayerKeyboardShortcut? {
    if (!isKeyDown) return null
    if (isCtrlPressed || isAltPressed || isMetaPressed) return null
    return when (key) {
        Key.Spacebar,
        Key.Enter,
        Key.NumPadEnter,
        Key.DirectionCenter -> if (isShiftPressed) null else PlayerKeyboardShortcut.TOGGLE_PLAY_PAUSE

        Key.DirectionLeft -> PlayerKeyboardShortcut.SEEK_BACKWARD
        Key.DirectionRight -> PlayerKeyboardShortcut.SEEK_FORWARD
        Key.DirectionUp -> if (isShiftPressed) {
            PlayerKeyboardShortcut.BRIGHTNESS_UP
        } else {
            PlayerKeyboardShortcut.VOLUME_UP
        }

        Key.DirectionDown -> if (isShiftPressed) {
            PlayerKeyboardShortcut.BRIGHTNESS_DOWN
        } else {
            PlayerKeyboardShortcut.VOLUME_DOWN
        }

        Key.F -> if (isShiftPressed) null else PlayerKeyboardShortcut.TOGGLE_FULLSCREEN
        Key.M -> if (isShiftPressed) null else PlayerKeyboardShortcut.TOGGLE_MUTE
        else -> null
    }
}

/**
 * 消费准入：方向与确认类快捷键只在根节点持焦或控制层隐藏时生效，
 * 控制层可见且焦点位于控制按钮时保留原有 D-pad/Enter 激活与焦点导航语义；F/M 字母键不与导航冲突。
 */
internal fun shouldHandlePlayerKeyboardShortcut(
    shortcut: PlayerKeyboardShortcut,
    rootHasFocus: Boolean,
    controlsVisible: Boolean,
    isVideo: Boolean,
): Boolean = when (shortcut) {
    PlayerKeyboardShortcut.TOGGLE_PLAY_PAUSE -> rootHasFocus || !controlsVisible
    PlayerKeyboardShortcut.SEEK_BACKWARD,
    PlayerKeyboardShortcut.SEEK_FORWARD -> rootHasFocus || !controlsVisible

    PlayerKeyboardShortcut.VOLUME_UP,
    PlayerKeyboardShortcut.VOLUME_DOWN,
    PlayerKeyboardShortcut.BRIGHTNESS_UP,
    PlayerKeyboardShortcut.BRIGHTNESS_DOWN -> rootHasFocus || !controlsVisible

    PlayerKeyboardShortcut.TOGGLE_FULLSCREEN -> isVideo
    PlayerKeyboardShortcut.TOGGLE_MUTE -> true
}

/**
 * 控制层隐藏时快捷键是否先于唤出分支消费：仅非电视硬件键盘下的播放暂停、音量与亮度快捷键成立，
 * 电视遥控器方向键/确认键与 DirectionCenter 仍走唤出分支，保留 D-pad 唤出与焦点导航。
 */
internal fun shouldPreemptControlReveal(
    shortcut: PlayerKeyboardShortcut?,
    key: Key,
    controlsVisible: Boolean,
    isTelevision: Boolean,
): Boolean {
    if (isTelevision || controlsVisible || shortcut == null) return false
    if (key == Key.DirectionCenter) return false
    return when (shortcut) {
        PlayerKeyboardShortcut.TOGGLE_PLAY_PAUSE,
        PlayerKeyboardShortcut.VOLUME_UP,
        PlayerKeyboardShortcut.VOLUME_DOWN,
        PlayerKeyboardShortcut.BRIGHTNESS_UP,
        PlayerKeyboardShortcut.BRIGHTNESS_DOWN -> true

        else -> false
    }
}

/** 控制层隐藏时可按下的唤出按键：方向键、确认键与空格/Enter；F/M 等字母键不在唤出按键内。 */
internal fun isControlRevealKey(key: Key): Boolean = when (key) {
    Key.DirectionUp,
    Key.DirectionDown,
    Key.DirectionLeft,
    Key.DirectionRight,
    Key.DirectionCenter,
    Key.Enter,
    Key.NumPadEnter,
    Key.Spacebar -> true

    else -> false
}

internal fun adjustKeyboardVolume(currentLevel: Float, increase: Boolean): Float =
    VolumeGainPolicy.clampLevel(
        currentLevel + if (increase) KEYBOARD_VOLUME_STEP else -KEYBOARD_VOLUME_STEP,
    )

internal fun adjustKeyboardBrightness(currentBrightness: Float, increase: Boolean): Float =
    (currentBrightness + if (increase) KEYBOARD_BRIGHTNESS_STEP else -KEYBOARD_BRIGHTNESS_STEP)
        .coerceIn(0.01f, 1f)

internal fun resolveMuteToggleVolume(currentLevel: Float, lastNonZeroLevel: Float): Float =
    if (currentLevel > 0f) {
        0f
    } else {
        VolumeGainPolicy.clampLevel(lastNonZeroLevel.takeIf { it > 0f } ?: VolumeGainPolicy.DEFAULT_LEVEL)
    }
