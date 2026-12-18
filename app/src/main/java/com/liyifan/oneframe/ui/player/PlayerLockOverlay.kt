/*
[INPUT]: 依赖 Compose foundation（BorderStroke、background、border、focusable、gestures.detectTapGestures、interaction.MutableInteractionSource、layout、shape.CircleShape）、Material3（Icon、MaterialTheme、Surface、Text）、runtime（Composable、LaunchedEffect、getValue、remember、rememberUpdatedState）、ui（Alignment、Modifier、draw.clip、focus.FocusRequester/focusProperties、graphics.Color、platform.LocalFocusManager、input.key Key/KeyEventType/key/onPreviewKeyEvent/type、input.pointer.pointerInput、res.stringResource、semantics Role/contentDescription/onClick/role/semantics/stateDescription）、ui.components（AppFocusIconButton、rememberTelevisionOrKeyboardInput）、ui.theme（AppComponentTokens、AppIconSize、AppIcons、AppPlayerLayout、MediaOverlayTokens、Spacing）、R.string.player_* 资源、domain（InteractionTiming、PlayerLockPolicy）、kotlinx.coroutines.delay
[OUTPUT]: 导出 PlayerLockOverlay（BoxScope 锁定态点击捕获、半透明锁徽标与 AppPlayerLayout.unlockButtonSize 解锁浮层）与 PlayerLockEntryButton（控制层 48dp 锁定入口按钮，图标 18dp 与底栏工具行一致，支持 focusUpRequester），以及 internal 纯规则 shouldAutoHideLockOverlay(keyboardOrTelevisionInput, touchExplorationEnabled)
[POS]: ui/player 的防误触锁定视觉层。PlayerScreenLayout 在根 Box 最上层装配 PlayerLockOverlay 并对底层内容做语义与指针模态隔离；锁定后屏蔽常规控制层，仅由它接收单击或 D-pad 确认/方向键显示解锁浮层：触屏手机按 InteractionTiming.LockAutoHideMs 自动隐藏；TV/非触控/键盘输入不自动隐藏；解锁按钮、锁徽标与全屏捕获层各持 FocusRequestTarget 并经 onFocusChanged 记录实际焦点状态，焦点请求统一交 requestFocusWithRetry（等一帧、失败 80ms 重试、仍失败记录 AppLog 并经 moveFocus(Next)/clearFocus 兜底）；解锁浮层可见时聚焦解锁按钮，TV/键盘且解锁浮层隐藏时聚焦可见锁徽标（AppFocusIconButton 焦点环可见），其余情况聚焦全屏捕获层；全屏捕获层仅在解锁按钮与可聚焦锁徽标均不可聚焦时参与焦点遍历，并声明 Role.Button、「显示解锁按钮」contentDescription 与 onClick 点击动作，禁止出现无角色/无名称的空焦点节点；锁定入口、解锁按钮与锁徽标统一复用 AppFocusIconButton 圆形焦点环与 ripple；全屏捕获层使用 MediaOverlayTokens.LockOverlayScrim，解锁按钮使用 MediaOverlayTokens.LockUnlockButtonScrim、提示胶囊使用 LockHintScrim、锁徽标使用 LockBadgeScrim 底色，配 OverlayTextPrimary 全不透明图标/文字与 OverlayTextSecondary 描边确保亮/暗画面 ≥3:1 可见；全部提示与无障碍文案取自 R.string.player_* 资源。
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.InteractionTiming
import com.liyifan.oneframe.domain.PlayerLockPolicy
import com.liyifan.oneframe.ui.components.AppFocusIconButton
import com.liyifan.oneframe.ui.components.rememberTelevisionOrKeyboardInput
import com.liyifan.oneframe.ui.theme.MediaOverlayTokens
import com.liyifan.oneframe.ui.theme.Spacing
import kotlinx.coroutines.delay
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppPlayerLayout

internal const val LOCK_OVERLAY_AUTO_HIDE_MS: Long = InteractionTiming.LockAutoHideMs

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
            modifier = Modifier.size(AppIconSize.s18),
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
    val unlockFocusTarget = remember { FocusRequestTarget() }
    val lockBadgeFocusTarget = remember { FocusRequestTarget() }
    val overlayFocusTarget = remember { FocusRequestTarget() }
    val focusManager = LocalFocusManager.current
    val showLockBadge = PlayerLockPolicy.shouldShowLockBadge(
        locked = locked,
        controlsVisible = showUnlockButton,
    )
    val showUnlockLabel = stringResource(R.string.player_show_unlock_button)
    val lockedShowUnlockState = stringResource(R.string.player_lock_state_locked_tap_show_unlock)
    val overlayFocusable = !showUnlockButton && !(keyboardOrTelevisionInput && showLockBadge)
    val overlayInteractionSource = remember { MutableInteractionSource() }
    val overlayFocusModifier = if (overlayFocusable) {
        Modifier
            .focusable(interactionSource = overlayInteractionSource)
            .semantics {
                role = Role.Button
                contentDescription = showUnlockLabel
                onClick(label = showUnlockLabel) {
                    onTapLockedScreen()
                    true
                }
            }
    } else {
        Modifier
    }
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
        val target = when {
            showUnlockButton -> unlockFocusTarget
            keyboardOrTelevisionInput && showLockBadge -> lockBadgeFocusTarget
            else -> overlayFocusTarget
        }
        requestFocusWithRetry(target, "PlayerLockOverlay", focusManager)
    }
    Box(
        modifier = Modifier
            .matchParentSize()
            .background(MediaOverlayTokens.LockOverlayScrim)
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.key.isLockOverlayRevealKey()) {
                    onTapLockedScreen()
                    true
                } else {
                    false
                }
            }
            .then(overlayFocusTarget.modifier())
            .then(overlayFocusModifier)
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
                    .background(MediaOverlayTokens.LockUnlockButtonScrim)
                    .border(
                        AppComponentTokens.CardBorderWidth,
                        MediaOverlayTokens.OverlayTextSecondary,
                        CircleShape,
                    )
                    .then(unlockFocusTarget.modifier())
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
                color = MediaOverlayTokens.LockHintScrim,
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
        AppFocusIconButton(
            onClick = onTapLockedScreen,
            modifier = Modifier
                .align(Alignment.Center)
                .size(AppComponentTokens.IconButtonSize)
                .clip(CircleShape)
                .background(MediaOverlayTokens.LockBadgeScrim)
                .border(
                    AppComponentTokens.CardBorderWidth,
                    MediaOverlayTokens.OverlayTextSecondary,
                    CircleShape,
                )
                .then(lockBadgeFocusTarget.modifier())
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
