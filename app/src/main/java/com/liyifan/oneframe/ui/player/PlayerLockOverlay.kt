/*
[INPUT]: 依赖 Compose foundation（background、clickable、gestures.detectTapGestures、layout、shape.CircleShape）、Material3（Icon、MaterialTheme、Surface、Text）、runtime（Composable、LaunchedEffect、remember）、ui（Alignment、Modifier、draw.clip、focus.FocusRequester/focusRequester、graphics.Color、input.pointer.pointerInput、semantics contentDescription/stateDescription/semantics、unit.dp）、Material3 图标（Lock、LockOpen）、kotlinx.coroutines.delay；依赖 domain.PlayerLockPolicy、ui.theme.Spacing
[OUTPUT]: 导出 PlayerLockOverlay（BoxScope 锁定态点击捕获、半透明锁徽标与 56dp 解锁浮层）与 PlayerLockEntryButton（控制层 48dp 锁定入口按钮）
[POS]: ui/player 的防误触锁定视觉层。PlayerScreenLayout 在根 Box 最上层装配 PlayerLockOverlay；锁定后屏蔽常规控制层，仅由它接收单击以显示解锁浮层（3 秒自动隐藏，TalkBack 下常显并自动聚焦解锁按钮）并在点击解锁按钮后恢复控制层；PlayerBottomControls 调用 PlayerLockEntryButton 进入锁定。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.domain.PlayerLockPolicy
import com.liyifan.oneframe.ui.theme.Spacing
import kotlinx.coroutines.delay

internal const val LOCK_OVERLAY_AUTO_HIDE_MS: Long = 3_000L

@Composable
internal fun PlayerLockEntryButton(
    tint: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(
                role = Role.Button,
                onClickLabel = "锁定触控",
                onClick = onClick,
            )
            .semantics {
                contentDescription = "锁定触控"
                stateDescription = "未锁定"
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp),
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
    val unlockFocusRequester = remember { FocusRequester() }
    LaunchedEffect(unlockOverlayVisible, lockOverlayRevision, touchExplorationEnabled) {
        if (unlockOverlayVisible && !touchExplorationEnabled) {
            delay(LOCK_OVERLAY_AUTO_HIDE_MS)
            onHideUnlockOverlay()
        }
    }
    LaunchedEffect(showUnlockButton) {
        if (showUnlockButton) {
            runCatching { unlockFocusRequester.requestFocus() }
        }
    }
    Box(
        modifier = Modifier
            .matchParentSize()
            .pointerInput(locked) {
                detectTapGestures(onTap = { onTapLockedScreen() })
            },
    )
    if (showUnlockButton) {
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
                    .clickable(
                        role = Role.Button,
                        onClickLabel = "解锁触控",
                        onClick = onUnlock,
                    )
                    .semantics {
                        contentDescription = "解锁触控"
                        stateDescription = "已锁定，点击解锁"
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.LockOpen,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(Modifier.height(Spacing.s8))
            Surface(
                color = Color.Black.copy(alpha = 0.68f),
                shape = MaterialTheme.shapes.medium,
            ) {
                Text(
                    text = "已锁定 · 点击解锁",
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
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(48.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable(
                    role = Role.Button,
                    onClickLabel = "显示解锁按钮",
                    onClick = onTapLockedScreen,
                )
                .semantics {
                    contentDescription = "显示解锁按钮"
                    stateDescription = "已锁定，点击显示解锁按钮"
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.78f),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
