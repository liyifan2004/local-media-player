/*
[INPUT]: 依赖 Compose animation（AnimatedVisibility、fadeIn、fadeOut、scaleIn、tween）、foundation.layout（Box、BoxScope、fillMaxWidth、padding、windowInsetsPadding、offset）、Material3（MaterialTheme、Surface、Text）、runtime.Composable、ui（Alignment、Modifier、graphics.Color）、ui.res.stringResource；依赖 data.MediaItemEntity、ui.theme（Spacing、appColors）、R.string.player_incognito_badge；依赖同包 TopBarOverlay、PlayerHud、PlayerHudPill、PlayerScreenActions、isExternalMediaId
[OUTPUT]: 导出 PlayerTopBarOverlay（可选 modifier 作用于内容容器供焦点观察）与 PlayerHudOverlay 可组合函数（BoxScope 扩展）
[POS]: ui/player 的顶栏与 HUD 浮层。PlayerScreenLayout 在根 Box 内装配它们并传入 onFocusChanged 观察顶栏焦点；顶栏按可见条件与 hasPlaybackError 淡入淡出并提供返回、定时、画面比例、音轨字幕、画中画与播放队列入口，防误触锁定期间整体隐藏，外部媒体条目（isExternalMediaId 为真）隐藏打开目录入口，无痕播放开启时在顶栏下方显示「无痕播放中」标识（取字符串资源）；HUD 在非 PiP 可见时居中偏上淡入并渲染 PlayerHudPill。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.ui.components.appTopSafeInsets
import com.liyifan.oneframe.ui.theme.MotionDuration
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors

@Composable
internal fun BoxScope.PlayerTopBarOverlay(
    item: MediaItemEntity,
    hasActiveTimer: Boolean,
    isVideo: Boolean,
    controlsVisible: Boolean,
    hasPlaybackError: Boolean,
    incognitoActive: Boolean,
    isInPip: Boolean,
    actions: PlayerScreenActions,
    isLocked: Boolean = false,
    isLandscape: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val topBarVisible = !isInPip &&
        !isLocked &&
        (controlsVisible || !isVideo) &&
        !hasPlaybackError
    AnimatedVisibility(
        visible = topBarVisible,
        modifier = Modifier.align(Alignment.TopCenter),
        enter = fadeIn(tween(MotionDuration.Comfortable)),
        exit = fadeOut(tween(MotionDuration.Standard)),
    ) {
        Box(modifier = Modifier.fillMaxWidth().then(modifier)) {
            val showDirectory = !isExternalMediaId(item.id)
            TopBarOverlay(
                item = item,
                hasActiveTimer = hasActiveTimer,
                withScrim = isVideo,
                showTitle = isVideo,
                onBack = actions.onBack,
                onOpenDirectory = {
                    if (showDirectory) {
                        actions.onOpenDirectory(item.folderId, item.parentPath)
                    }
                },
                showPipButton = isVideo,
                onPipClick = actions.enterPip,
                showDirectory = showDirectory,
                showFullscreenButton = isVideo,
                onFullscreenClick = { actions.toggleFullscreenOrientation(isLandscape) },
                isLandscape = isLandscape,
                showSettingsButton = true,
                onSettingsClick = actions.openSettingsSheet,
            )
            if (incognitoActive) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .windowInsetsPadding(appTopSafeInsets())
                        .padding(start = Spacing.s12, top = Spacing.s56),
                    color = if (isVideo) {
                        Color.Black.copy(alpha = 0.68f)
                    } else {
                        appColors.surfaceElevated
                    },
                    shape = MaterialTheme.shapes.extraSmall,
                ) {
                    Text(
                        text = stringResource(R.string.player_incognito_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isVideo) Color.White else appColors.textSecondary,
                        modifier = Modifier.padding(
                            horizontal = Spacing.s8,
                            vertical = Spacing.s4,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
internal fun BoxScope.PlayerHudOverlay(
    hud: PlayerHud?,
    visible: Boolean,
) {
    AnimatedVisibility(
        visible = visible,
        modifier = Modifier
            .matchParentSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        enter = fadeIn(tween(MotionDuration.Micro)) + scaleIn(tween(MotionDuration.Fast), initialScale = 0.9f),
        exit = fadeOut(tween(MotionDuration.Comfortable)),
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            hud?.let { currentHud ->
                PlayerHudPill(
                    hud = currentHud,
                    modifier = Modifier.offset(y = (-Spacing.s112)),
                )
            }
        }
    }
}
