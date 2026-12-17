/*
[INPUT]: 依赖 android.content.pm.PackageManager、Compose animation（AnimatedVisibility、fadeIn、fadeOut、scaleIn、tween）、foundation.layout（Box、BoxScope、fillMaxWidth、padding、windowInsetsPadding、offset）、Material3（MaterialTheme、Surface、Text）、runtime（Composable、key、remember）、ui（Alignment、Modifier、focus.FocusRequester、graphics.Color、platform.LocalContext）、ui.res.stringResource；依赖 data.MediaItemEntity、ui.components（appTopSafeInsets、rememberTelevisionDevice、rememberTelevisionOverscanHorizontal/Vertical）、ui.theme（Spacing、appColors、MotionDuration）、R.string.player_incognito_badge、同包 TopBarOverlay、PlayerHud、PlayerHudPill、PlayerScreenActions、isExternalMediaId
[OUTPUT]: 导出 PlayerTopBarOverlay（可选 modifier、downFocusRequester）与 PlayerHudOverlay（带 revision 以重建 liveRegion 语义节点）可组合函数（BoxScope 扩展）
[POS]: ui/player 的顶栏与 HUD 浮层。PlayerScreenLayout 在根 Box 内装配它们并传入 onFocusChanged 观察顶栏焦点与中心播放键 FocusRequester（downFocusRequester）；顶栏按可见条件与 hasPlaybackError 淡入淡出，非 TV 且紧凑宽度显示横竖屏切换，非 TV 且系统声明 FEATURE_PICTURE_IN_PICTURE 显示画中画入口，锁定期间隐藏，外部媒体隐藏打开文件夹入口，无痕播放开启时显示「无痕播放中」标识；HUD 在非 PiP 可见时居中偏上淡入并以 hudRevision 作为 key 重建 PlayerHudPill，使重复文案也能触发 polite liveRegion 重新播报。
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
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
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
    isVideo: Boolean,
    downFocusRequester: FocusRequester? = null,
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
                downFocusRequester = downFocusRequester,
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
    revision: Int = 0,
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
                key(revision) {
                    PlayerHudPill(
                        hud = currentHud,
                        modifier = Modifier.offset(y = (-Spacing.s112)),
                    )
                }
            }
        }
    }
}
