/*
[INPUT]: 依赖 Compose foundation（background、clickable、focusable、gestures.detectTapGestures、interaction.MutableInteractionSource、layout、shape.CircleShape）、Material3（Icon、MaterialTheme、Surface、Text）、runtime（Composable、LaunchedEffect、getValue、remember、rememberUpdatedState）、ui（Alignment、Modifier、draw.clip、focus.FocusRequester/focusRequester、graphics.Color、input.key Key/KeyEventType/key/onPreviewKeyEvent/type、input.pointer.pointerInput、res.stringResource、semantics contentDescription/stateDescription/semantics、unit.dp）、Material3 图标（Lock、LockOpen）、ui.components.rememberTelevisionOrKeyboardInput、kotlinx.coroutines.delay；依赖 domain.PlayerLockPolicy、ui.theme.Spacing、ui.components.appFocusRing、R.string.player_* 资源
[OUTPUT]: 导出 PlayerLockOverlay（BoxScope 锁定态点击捕获、半透明锁徽标与 56dp 解锁浮层）与 PlayerLockEntryButton（控制层 48dp 锁定入口按钮），以及 internal 纯规则 shouldAutoHideLockOverlay(keyboardOrTelevisionInput, touchExplorationEnabled)
[POS]: ui/player 的防误触锁定视觉层。PlayerScreenLayout 在根 Box 最上层装配 PlayerLockOverlay；锁定后屏蔽常规控制层，仅由它接收单击或 D-pad 确认/方向键以显示解锁浮层：触屏手机保留 3 秒自动隐藏；TV/非触控/键盘输入不自动隐藏，焦点稳定停留在解锁按钮，解锁浮层每次唤出（lockOverlayRevision）都重新请求焦点避免焦点弹跳或误解锁死锁，TalkBack 下常显并自动聚焦解锁按钮，解锁浮层隐藏时焦点回到全屏捕获层；并在点击或确认解锁按钮后恢复控制层。PlayerBottomControls 调用 PlayerLockEntryButton 进入锁定（TV 设备不渲染锁定入口）。锁定入口、解锁按钮与锁徽标均为圆形 clickable，共享 InteractionSource 经 appFocusRing 以半径等于尺寸一半绘制圆形焦点环与按压覆盖层；全屏捕获层只负责焦点承接不绘制焦点环。全部提示与无障碍文案取自 R.string.player_* 资源。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.PlayerLockPolicy
import com.liyifan.oneframe.ui.components.AppTooltip
import com.liyifan.oneframe.ui.components.appFocusRing
import com.liyifan.oneframe.ui.components.rememberTelevisionOrKeyboardInput
import com.liyifan.oneframe.ui.theme.Spacing
import kotlinx.coroutines.delay

internal const val LOCK_OVERLAY_AUTO_HIDE_MS: Long = 3_000L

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
    onClick: () -> Unit,
) {
    val lockLabel = stringResource(R.string.player_lock_controls)
    val unlockedState = stringResource(R.string.player_lock_state_unlocked)
    val lockHint = stringResource(R.string.player_lock_hint)
    val interactionSource = remember { MutableInteractionSource() }
    AppTooltip(label = lockLabel, description = lockHint) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .appFocusRing(
                interactionSource = interactionSource,
                cornerRadius = 24.dp,
                drawPressOverlay = true,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClickLabel = lockLabel,
                onClick = onClick,
            )
            .semantics {
                contentDescription = lockLabel
                stateDescription = unlockedState
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = AppIcons.Lock,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(AppIconSize.s20),
        )
    }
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
    val overlayFocusRequester = remember { FocusRequester() }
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
    // 每次唤出解锁浮层或锁定态变化都重新确认焦点落点：可见时聚焦解锁按钮，隐藏时聚焦全屏捕获层；
    // 避免遥控器下焦点停在不可解锁的捕获层而被按键事件反复吞掉。
    LaunchedEffect(showUnlockButton, lockOverlayRevision) {
        if (showUnlockButton) {
            runCatching { unlockFocusRequester.requestFocus() }
        } else {
            runCatching { overlayFocusRequester.requestFocus() }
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
        val unlockInteractionSource = remember { MutableInteractionSource() }
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.72f))
                    .focusRequester(unlockFocusRequester)
                    .appFocusRing(
                        interactionSource = unlockInteractionSource,
                        cornerRadius = 28.dp,
                        drawPressOverlay = true,
                    )
                    .clickable(
                        interactionSource = unlockInteractionSource,
                        indication = null,
                        role = Role.Button,
                        onClickLabel = unlockLabel,
                        onClick = onUnlock,
                    )
                    .semantics {
                        contentDescription = unlockLabel
                        stateDescription = lockedTapUnlockState
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = AppIcons.LockOpen,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(AppIconSize.s28),
                )
            }
            Spacer(Modifier.height(Spacing.s8))
            Surface(
                color = Color.Black.copy(alpha = 0.68f),
                shape = MaterialTheme.shapes.medium,
            ) {
                Text(
                    text = lockedTapUnlockText,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier.padding(
                        horizontal = Spacing.s12,
                        vertical = Spacing.s4,
                    ),
                )
            }
        }
    } else if (PlayerLockPolicy.shouldShowLockBadge(locked = locked, controlsVisible = showUnlockButton)) {
        val showUnlockLabel = stringResource(R.string.player_show_unlock_button)
        val lockedShowUnlockState = stringResource(R.string.player_lock_state_locked_tap_show_unlock)
        val badgeInteractionSource = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(48.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.45f))
                .appFocusRing(
                    interactionSource = badgeInteractionSource,
                    cornerRadius = 24.dp,
                    drawPressOverlay = true,
                )
                .clickable(
                    interactionSource = badgeInteractionSource,
                    indication = null,
                    role = Role.Button,
                    onClickLabel = showUnlockLabel,
                    onClick = onTapLockedScreen,
                )
                .semantics {
                    contentDescription = showUnlockLabel
                    stateDescription = lockedShowUnlockState
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = AppIcons.Lock,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.78f),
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
