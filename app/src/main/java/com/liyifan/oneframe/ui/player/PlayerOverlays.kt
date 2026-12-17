/*
[INPUT]: 依赖 android.content.pm.PackageManager、Compose animation（AnimatedVisibility、fadeIn、fadeOut、scaleIn、tween）、foundation.layout（Box、BoxScope、fillMaxWidth、padding、windowInsetsPadding、offset）、Material3（MaterialTheme、Surface、Text）、runtime（Composable、remember）、ui（Alignment、Modifier、graphics.Color、platform.LocalContext）、ui.res.stringResource；依赖 data.MediaItemEntity、ui.components（appTopSafeInsets、rememberTelevisionDevice、rememberTelevisionOverscanHorizontal/Vertical）、ui.theme（Spacing、appColors）、R.string.player_incognito_badge；依赖同包 TopBarOverlay、PlayerHud、PlayerHudPill、PlayerScreenActions、isExternalMediaId
[OUTPUT]: 导出 PlayerTopBarOverlay（可选 modifier 作用于内容容器供焦点观察）与 PlayerHudOverlay 可组合函数（BoxScope 扩展）
[POS]: ui/player 的顶栏与 HUD 浮层。PlayerScreenLayout 在根 Box 内装配它们并传入 onFocusChanged 观察顶栏焦点；顶栏按可见条件与 hasPlaybackError 淡入淡出，仅在非 TV 设备显示横竖屏切换、仅在非 TV 且系统声明 FEATURE_PICTURE_IN_PICTURE 时显示画中画入口，防误触锁定期间整体隐藏，外部媒体条目（isExternalMediaId 为真）隐藏打开目录入口，无痕播放开启时在顶栏下方显示「无痕播放中」标识并叠加 TV 过扫描边距（取字符串资源）；HUD 在非 PiP 可见时居中偏上淡入并渲染 PlayerHudPill。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.content.pm.PackageManager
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.ui.components.appTopSafeInsets
import com.liyifan.oneframe.ui.components.rememberTelevisionDevice
import com.liyifan.oneframe.ui.components.rememberTelevisionOverscanHorizontal
import com.liyifan.oneframe.ui.components.rememberTelevisionOverscanVertical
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
    val context = LocalContext.current
    val televisionUi = rememberTelevisionDevice()
    val supportsPictureInPicture = remember(context) {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
    }
    val tvOverscanHorizontal = rememberTelevisionOverscanHorizontal()
    val tvOverscanVertical = rememberTelevisionOverscanVertical()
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
                showPipButton = isVideo && !televisionUi && supportsPictureInPicture,
                onPipClick = actions.enterPip,
                showDirectory = showDirectory,
                showFullscreenButton = isVideo && !televisionUi,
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
                        .padding(
                            start = Spacing.s12 + tvOverscanHorizontal,
                            top = Spacing.s56 + tvOverscanVertical,
                        ),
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
