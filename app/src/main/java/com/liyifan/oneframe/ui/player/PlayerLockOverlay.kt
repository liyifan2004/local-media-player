/*
[INPUT]: 依赖 Compose foundation（BorderStroke、background、border、focusable、gestures.detectTapGestures、interaction.MutableInteractionSource、layout、shape.CircleShape）、Material3（Icon、MaterialTheme、Surface、Text）、runtime（Composable、LaunchedEffect、getValue、remember、rememberUpdatedState、withFrameNanos）、ui（Alignment、Modifier、draw.clip、focus.FocusRequester/focusProperties/focusRequester、graphics.Color、input.key Key/KeyEventType/key/onPreviewKeyEvent/type、input.pointer.pointerInput、res.stringResource、semantics semantics/stateDescription）、ui.components（AppFocusIconButton、rememberTelevisionOrKeyboardInput）、ui.theme（AppComponentTokens、AppIconSize、AppIcons、AppPlayerLayout、MediaOverlayTokens、Spacing）、util.AppLog、R.string.player_* 资源、domain.PlayerLockPolicy、kotlinx.coroutines.delay
[OUTPUT]: 导出 PlayerLockOverlay（BoxScope 锁定态点击捕获、半透明锁徽标与 AppPlayerLayout.unlockButtonSize 解锁浮层）与 PlayerLockEntryButton（控制层 48dp 锁定入口按钮，支持 focusUpRequester），以及 internal 纯规则 shouldAutoHideLockOverlay(keyboardOrTelevisionInput, touchExplorationEnabled)
[POS]: ui/player 的防误触锁定视觉层。PlayerScreenLayout 在根 Box 最上层装配 PlayerLockOverlay 并对底层内容做语义与指针模态隔离；锁定后屏蔽常规控制层，仅由它接收单击或 D-pad 确认/方向键显示解锁浮层：触屏手机保留 3 秒自动隐藏；TV/非触控/键盘输入不自动隐藏；焦点请求先等一帧、失败延迟重试一次并在仍失败时记录 AppLog；解锁浮层可见时聚焦解锁按钮，TV/键盘且解锁浮层隐藏时聚焦可见锁徽标（AppFocusIconButton 焦点环可见），其余情况聚焦全屏捕获层；锁定入口、解锁按钮与锁徽标统一复用 AppFocusIconButton 圆形焦点环与 ripple；锁徽标与解锁按钮使用播放器局部 LockOverlayScrim（82% 黑）底色、OverlayTextPrimary 全不透明图标/文字与 OverlayTextSecondary 描边确保亮/暗画面 ≥3:1 可见；全部提示与无障碍文案取自 R.string.player_* 资源。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.PlayerLockPolicy
import com.liyifan.oneframe.ui.components.AppFocusIconButton
import com.liyifan.oneframe.ui.components.rememberTelevisionOrKeyboardInput
import com.liyifan.oneframe.ui.theme.MediaOverlayTokens
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.util.AppLog
import kotlinx.coroutines.delay
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppPlayerLayout

internal const val LOCK_OVERLAY_AUTO_HIDE_MS: Long = 3_000L

/** 锁定浮层固定深色底：82% 黑，高于 MediaOverlayTokens.BadgeScrim，亮画面上白图标/文字对比仍 >9:1。 */
private val LockOverlayScrim = Color.Black.copy(alpha = 0.82f)

/**
 * 解锁浮层是否启用定时自动隐藏：仅触屏（且未开启 TalkBack 触摸探索）保留 3 秒自动隐藏；
 * TV/非触控/键盘输入不自动隐藏，避免遥控器用户未读完提示或焦点被计时抢走。
 */
internal fun shouldAutoHideLockOverlay(
    keyboardOrTelevisionInput: Boolean,
    touchExplorationEnabled: Boolean,
): Boolean = !keyboardOrTelevisionInput && !touchExplorationEnabled

@Composable
internal fun PlayerLockEntryButton(
    tint: Color,
    focusUpRequester: FocusRequester? = null,
    onClick: () -> Unit,
) {
    val lockLabel = stringResource(R.string.player_lock_controls)
    val unlockedState = stringResource(R.string.player_lock_state_unlocked)
    val lockHint = stringResource(R.string.player_lock_hint)
    val upRequester = focusUpRequester
    AppFocusIconButton(
        onClick = onClick,
        modifier = Modifier
            .size(AppComponentTokens.IconButtonSize)
            .clip(CircleShape)
            .then(
                if (upRequester != null) {
                    Modifier.focusProperties { up = upRequester }
                } else {
                    Modifier
                },
            )
            .semantics { stateDescription = unlockedState },
        focusCornerRadius = AppComponentTokens.IconButtonCornerRadius,
        tooltip = lockLabel,
        tooltipDescription = lockHint,
    ) {
        Icon(
            imageVector = AppIcons.Lock,
            contentDescription = lockLabel,
            tint = tint,
            modifier = Modifier.size(AppIconSize.s20),
        )
    }
}

@Composable
internal fun BoxScope.PlayerLockOverlay(
    locked: Boolean,
    unlockOverlayVisible: Boolean,
    touchExplorationEnabled: Boolean,
    lockOverlayRevision: Int,
    onTapLockedScreen: () -> Unit,
    onHideUnlockOverlay: () -> Unit,
    onUnlock: () -> Unit,
) {
    if (!locked) return
    val showUnlockButton = unlockOverlayVisible || touchExplorationEnabled
    val keyboardOrTelevisionInput = rememberTelevisionOrKeyboardInput()
    val currentOnHideUnlockOverlay by rememberUpdatedState(onHideUnlockOverlay)
    val unlockFocusRequester = remember { FocusRequester() }
    val lockBadgeFocusRequester = remember { FocusRequester() }
    val overlayFocusRequester = remember { FocusRequester() }
    val showLockBadge = PlayerLockPolicy.shouldShowLockBadge(
        locked = locked,
        controlsVisible = showUnlockButton,
    )
    LaunchedEffect(
        unlockOverlayVisible,
        lockOverlayRevision,
        touchExplorationEnabled,
        keyboardOrTelevisionInput,
    ) {
        if (unlockOverlayVisible &&
            shouldAutoHideLockOverlay(keyboardOrTelevisionInput, touchExplorationEnabled)
        ) {
            delay(LOCK_OVERLAY_AUTO_HIDE_MS)
            currentOnHideUnlockOverlay()
        }
    }
    // 每次唤出解锁浮层或锁定态变化都重新确认焦点落点：解锁浮层可见聚焦解锁按钮；
    // TV/键盘且浮层隐藏时聚焦可见锁徽标获得焦点环；其余聚焦全屏捕获层。
    LaunchedEffect(showUnlockButton, showLockBadge, lockOverlayRevision, keyboardOrTelevisionInput) {
        withFrameNanos { }
        val target = when {
            showUnlockButton -> unlockFocusRequester
            keyboardOrTelevisionInput && showLockBadge -> lockBadgeFocusRequester
            else -> overlayFocusRequester
        }
        var focused = runCatching { target.requestFocus() }.isSuccess
        if (!focused) {
            delay(60L)
            focused = runCatching { target.requestFocus() }.isSuccess
        }
        if (!focused) {
            AppLog.w(
                "PlayerLockOverlay",
                "锁定浮层焦点请求失败 showUnlockButton=$showUnlockButton showLockBadge=$showLockBadge",
            )
        }
    }
    Box(
        modifier = Modifier
            .matchParentSize()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.key.isLockOverlayRevealKey()) {
                    onTapLockedScreen()
                    true
                } else {
                    false
                }
            }
            .focusRequester(overlayFocusRequester)
            .focusable(interactionSource = remember { MutableInteractionSource() })
            .pointerInput(locked) {
                detectTapGestures(onTap = { onTapLockedScreen() })
            },
    )
    if (showUnlockButton) {
        val unlockLabel = stringResource(R.string.player_unlock_controls)
        val lockedTapUnlockState = stringResource(R.string.player_lock_state_locked_tap_unlock)
        val lockedTapUnlockText = stringResource(R.string.player_locked_tap_to_unlock)
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AppFocusIconButton(
                onClick = onUnlock,
                modifier = Modifier
                    .size(AppPlayerLayout.unlockButtonSize)
                    .clip(CircleShape)
                    .background(LockOverlayScrim)
                    .border(
                        AppComponentTokens.CardBorderWidth,
                        MediaOverlayTokens.OverlayTextSecondary,
                        CircleShape,
                    )
                    .focusRequester(unlockFocusRequester)
                    .semantics { stateDescription = lockedTapUnlockState },
                focusCornerRadius = AppPlayerLayout.unlockButtonCornerRadius,
            ) {
                Icon(
                    imageVector = AppIcons.LockOpen,
                    contentDescription = unlockLabel,
                    tint = MediaOverlayTokens.OverlayTextPrimary,
                    modifier = Modifier.size(AppIconSize.s28),
                )
            }
            Spacer(Modifier.height(Spacing.s8))
            Surface(
                color = LockOverlayScrim,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(
                    AppComponentTokens.CardBorderWidth,
                    MediaOverlayTokens.OverlayTextSecondary,
                ),
            ) {
                Text(
                    text = lockedTapUnlockText,
                    style = MaterialTheme.typography.labelLarge,
                    color = MediaOverlayTokens.OverlayTextPrimary,
                    modifier = Modifier.padding(
                        horizontal = Spacing.s12,
                        vertical = Spacing.s4,
                    ),
                )
            }
        }
    } else if (showLockBadge) {
        val showUnlockLabel = stringResource(R.string.player_show_unlock_button)
        val lockedShowUnlockState = stringResource(R.string.player_lock_state_locked_tap_show_unlock)
        AppFocusIconButton(
            onClick = onTapLockedScreen,
            modifier = Modifier
                .align(Alignment.Center)
                .size(AppComponentTokens.IconButtonSize)
                .clip(CircleShape)
                .background(LockOverlayScrim)
                .border(
                    AppComponentTokens.CardBorderWidth,
                    MediaOverlayTokens.OverlayTextSecondary,
                    CircleShape,
                )
                .focusRequester(lockBadgeFocusRequester)
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown &&
                        event.key != Key.DirectionCenter &&
                        event.key.isLockOverlayRevealKey()
                    ) {
                        onTapLockedScreen()
                        true
                    } else {
                        false
                    }
                }
                .semantics { stateDescription = lockedShowUnlockState },
            focusCornerRadius = AppComponentTokens.IconButtonCornerRadius,
        ) {
            Icon(
                imageVector = AppIcons.Lock,
                contentDescription = showUnlockLabel,
                tint = MediaOverlayTokens.OverlayTextPrimary,
                modifier = Modifier.size(AppIconSize.s20),
            )
        }
    }
}

private fun Key.isLockOverlayRevealKey(): Boolean = when (this) {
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
