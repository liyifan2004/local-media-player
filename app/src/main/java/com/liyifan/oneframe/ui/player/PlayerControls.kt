/*
[INPUT]: 依赖 Compose foundation（手势/布局/背景/可点击/圆角/交互源）、Material3 图标与文本、runtime（CompositionLocalProvider、remember、rememberUpdatedState）、ui.focus（FocusRequester、focusProperties）、androidx.compose.ui.res.stringResource、ui.platform.LocalHapticFeedback/LocalDensity/LocalConfiguration/LocalContext、ui.graphics.Brush/Color、ui.geometry（CornerRadius、Offset、Size）、ui.semantics（Role、LiveRegionMode、contentDescription、heading、liveRegion、semantics）、ui.findActivity；依赖 domain（VolumeGainPolicy、PlaybackSpeedPolicy、MediaType）、同包 canApplyPlayerOrientation、PlayerPressRepeat.seekPressRepeat、PlayerHaptics、ui.components（PlayerSeekBar、DurationBadge、AppFocusIconButton、AppTooltip、rememberTelevisionDevice/Overscan）、ui.formatPlaybackTime/formatPlaybackSpeed、data.MediaItemEntity、ui.theme（AppComponentTokens、AppIconSize、AppIcons、AppPlayerLayout、AppSpacing、MotionDuration、MotionEasing、MediaOverlayTokens、Spacing、appColors、playerAudioSeekBarColors、rememberAppFocusIndicationForShape、tabular）与 R.string.player_* 资源文案
[OUTPUT]: 导出 TopBarOverlay（全屏按钮按紧凑手机/非 TV/非多窗口判定显示，仅保留真实使用的回调与显示参数）、PlayerCenterControls、PlayerBottomControls（modifier 为首个可选参数，无兼容死参数）、internal PlayerBottomControlsLive（speed/volumeLevel 为 provider lambda，位置/缓冲/时长/定时由 lambda 延迟读取，支持 upFocusRequester、keyboardSeekStepMs、A-B 状态/徽标与 onAbClick）、overlayScrimBrush、PlayerHudPill、LongPressSpeedBanner 与 formatBrightnessPercent
[POS]: ui/player 的播放控制层组件集合。视频透明中心控制组次级按钮加 MediaOverlayTokens.BadgeScrim 圆形深色底使白图标 ≥3:1、步长文字 ≥4.5:1；中心控制组经 BoxWithConstraints 与 resolvePlayerCenterControlsLayout 在可用宽度不足 304dp 时切换紧凑按钮尺寸与 4dp 间距（五键基础总宽 256dp，大字号下仍全部可操作，横屏右栏同样生效）；步进按钮改为 widthIn(min=52dp)/紧凑 48dp 的自适应胶囊（高度与圆角保持 52/26 或紧凑 48/24，宽度随文字增长不裁剪「10秒」）；音频页进度条经 LocalAppColors 应用 AppColors.playerAudioSeekBarColors 高对比派生配色（底轨/缓冲/已播对背景与彼此 ≥3:1），视频深色遮罩进度条经 LocalAppColors 将 accent 设为固定白填充/滑块且仅由 PlayerSeekBar 单层绘制 ScrubTrack 36%/ScrubBufferedTrack 84% 轨道；HUD 胶囊与长按倍速提示使用 MediaOverlayTokens 固定遮罩底（HUD 取 OverlayPillScrim、长按提示取 LockHintScrim）与 OverlayTextPrimary 文本，深色遮罩次级文字取 OverlayTextMuted、步长文字取 OverlayTextEmphasized、锁入口与工具按钮着色取 OverlayIconSecondary，禁用图标透明度统一取 OverlayTextMuted.alpha；HUD 胶囊进度条使用 MediaOverlayTokens.HudProgressTrack（与 HudTrack 44% 白同源）与 HudProgressFill 白色填充（≥3:1）；PlayerHudPill 与 LongPressSpeedBanner Surface 以 semantics(mergeDescendants = true) 合并后代并声明 polite liveRegion 确保播报；底栏经 shouldStackBottomControls 在大字号或窄宽时把时间行与工具按钮行上下拆行，时间与工具文案单行不换行且按钮保持 48dp 最小触达；底栏定时/A-B 状态行按 stackControls 在上下两行与单行间切换，单行中定时子行 weight(1f, fill=false)+最多两行省略、A-B 徽标固定宽度不压缩；顶栏返回与操作图标统一 48dp 触达、24dp 图标，顶栏标题块收为两行（标题 titleMedium 单行省略 + 所在目录/相对路径 bodySmall 次级色单行省略，不再单列重复文件名）；顶栏全屏旋转动画以 State 传入参数并在图标 graphicsLayer lambda 内读取，避免每帧重组顶栏；中心控制组主播放键 72dp 配 32dp 图标、无描边，快进/快退步长按钮 52dp 圆形底与 26dp 焦点圆角（AppPlayerLayout.stepButtonSize/stepButtonCornerRadius），其余次级按钮 48dp 圆形底与 24dp/20dp 图标，间距取 AppSpacing.controlGap；底栏时间与时长统一 labelMedium 等宽数字并收紧间距，工具按钮图标统一 18dp；底部临时/A-B 徽标、工具按钮经 rememberAppFocusIndicationForShape(extraSmall) 对齐 6dp 形状焦点环；底栏工具按钮经 playerUtilityButtonDescription 把功能标签与当前数值（如「播放音量 100%」「播放速度 1.0x」）合并为可访问名称，保留 onClickLabel、tooltip 与可见数值文本；底栏相邻可点工具按钮（音量/倍速/锁定）间距统一取 AppSpacing.controlGap 满足 ≥8dp 规范；PlayerVolumeUtilityButton 与 PlayerSpeedUtilityButton 在各自叶子组合读取 volumeLevel/speed lambda，音量滑杆与倍速变化只重组对应叶子按钮；音量 >100% 软件增益仅以中性 textPrimary/OverlayTextPrimary 图标与正文提示，不使用 warning/琥珀色作为第二强调色；视频透明控制组次级按钮加深色圆底；工具按钮与设置入口支持传入触发焦点 Modifier 供弹层关闭后归还焦点；顶栏返回按钮与操作区抽为共享 TopBarBackButton/TopBarActionButtons，分支只决定标题摆放，全屏按钮经 canApplyPlayerOrientation 隐藏于分屏/多窗口；主播放/暂停、画中画、设置按钮统一复用 AppFocusIconButton；中心控制组支持透明背景与焦点观察；底部状态行显示定时与可点 A-B 徽标，进度条叠加 A/B 标记与区间高亮并透传键盘步长；时间文本时长未知时经资源分隔符拼接为「当前时间 · 时长未知」（中英共用同一格式，不粘连）；PlayerIconButton 委托 AppFocusIconButton；TopBarOverlay 与 PlayerBottomControls/PlayerBottomControlsLive 不保留 @Suppress UNUSED_PARAMETER 兼容参数，modifier 位于可选参数首位。
||||||| parent of 509b2ca (fix(player,playback): 第二十轮验收修复)
[OUTPUT]: 导出 TopBarOverlay（全屏按钮按紧凑手机/非 TV/非多窗口判定显示）、PlayerCenterControls、PlayerBottomControls（保留兼容值参数签名）、internal PlayerBottomControlsLive（speed/volumeLevel 为 provider lambda，位置/缓冲/时长/定时由 lambda 延迟读取，支持 upFocusRequester、keyboardSeekStepMs、A-B 状态/徽标与 onAbClick）、overlayScrimBrush、PlayerHudPill、LongPressSpeedBanner 与 formatBrightnessPercent
[POS]: ui/player 的播放控制层组件集合。视频透明中心控制组次级按钮加 MediaOverlayTokens.BadgeScrim 圆形深色底使白图标 ≥3:1、步长文字 ≥4.5:1；中心控制组经 BoxWithConstraints 与 resolvePlayerCenterControlsLayout 在可用宽度不足 304dp 时切换紧凑按钮尺寸与 4dp 间距（五键基础总宽 256dp，大字号下仍全部可操作，横屏右栏同样生效）；步进按钮改为 widthIn(min=52dp)/紧凑 48dp 的自适应胶囊（高度与圆角保持 52/26 或紧凑 48/24，宽度随文字增长不裁剪「10秒」）；音频页进度条经 LocalAppColors 应用 AppColors.playerAudioSeekBarColors 高对比派生配色（底轨/缓冲/已播对背景与彼此 ≥3:1），视频深色遮罩进度条经 LocalAppColors 将 accent 设为固定白填充/滑块且仅由 PlayerSeekBar 单层绘制 ScrubTrack 36%/ScrubBufferedTrack 84% 轨道；HUD 胶囊与长按倍速提示使用 MediaOverlayTokens 固定遮罩底（HUD 取 OverlayPillScrim、长按提示取 LockHintScrim）与 OverlayTextPrimary 文本，深色遮罩次级文字取 OverlayTextMuted、步长文字取 OverlayTextEmphasized、锁入口与工具按钮着色取 OverlayIconSecondary，禁用图标透明度统一取 OverlayTextMuted.alpha；HUD 胶囊进度条使用 MediaOverlayTokens.HudProgressTrack（与 HudTrack 44% 白同源）与 HudProgressFill 白色填充（≥3:1）；PlayerHudPill 与 LongPressSpeedBanner Surface 以 semantics(mergeDescendants = true) 合并后代并声明 polite liveRegion 确保播报；底栏经 shouldStackBottomControls 在大字号或窄宽时把时间行与工具按钮行上下拆行，时间与工具文案单行不换行且按钮保持 48dp 最小触达；底栏定时/A-B 状态行按 stackControls 在上下两行与单行间切换，单行中定时子行 weight(1f, fill=false)+最多两行省略、A-B 徽标固定宽度不压缩；顶栏返回与操作图标统一 48dp 触达、24dp 图标，顶栏标题块收为两行（标题 titleMedium 单行省略 + 所在目录/相对路径 bodySmall 次级色单行省略，不再单列重复文件名）；顶栏全屏旋转动画以 State 传入参数并在图标 graphicsLayer lambda 内读取，避免每帧重组顶栏；中心控制组主播放键 72dp 配 32dp 图标、无描边，快进/快退步长按钮 52dp 圆形底与 26dp 焦点圆角（AppPlayerLayout.stepButtonSize/stepButtonCornerRadius），其余次级按钮 48dp 圆形底与 24dp/20dp 图标，间距取 AppSpacing.controlGap；底栏时间与时长统一 labelMedium 等宽数字并收紧间距，工具按钮图标统一 18dp；底部临时/A-B 徽标、工具按钮经 rememberAppFocusIndicationForShape(extraSmall) 对齐 6dp 形状焦点环；底栏工具按钮经 playerUtilityButtonDescription 把功能标签与当前数值（如「播放音量 100%」「播放速度 1.0x」）合并为可访问名称，保留 onClickLabel、tooltip 与可见数值文本；底栏相邻可点工具按钮（音量/倍速/锁定）间距统一取 AppSpacing.controlGap 满足 ≥8dp 规范；PlayerVolumeUtilityButton 与 PlayerSpeedUtilityButton 在各自叶子组合读取 volumeLevel/speed lambda，音量滑杆与倍速变化只重组对应叶子按钮；音量 >100% 软件增益仅以中性 textPrimary/OverlayTextPrimary 图标与正文提示，不使用 warning/琥珀色作为第二强调色；视频透明控制组次级按钮加深色圆底；工具按钮与设置入口支持传入触发焦点 Modifier 供弹层关闭后归还焦点；顶栏返回按钮与操作区抽为共享 TopBarBackButton/TopBarActionButtons，分支只决定标题摆放，全屏按钮经 canApplyPlayerOrientation 隐藏于分屏/多窗口；主播放/暂停、画中画、设置按钮统一复用 AppFocusIconButton；中心控制组支持透明背景与焦点观察；底部状态行显示定时与可点 A-B 徽标，进度条叠加 A/B 标记与区间高亮并透传键盘步长；时间文本时长未知时经资源分隔符拼接为「当前时间 · 时长未知」（中英共用同一格式，不粘连）；PlayerIconButton 委托 AppFocusIconButton；TopBarOverlay 与 PlayerBottomControls 保留少量 @Suppress UNUSED_PARAMETER 兼容参数供外部截图测试使用。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.content.pm.PackageManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.AbRepeatPolicy
import com.liyifan.oneframe.domain.AbRepeatState
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.domain.PlaybackSpeedPolicy
import com.liyifan.oneframe.domain.VolumeGainPolicy
import com.liyifan.oneframe.ui.components.AppFocusIconButton
import com.liyifan.oneframe.ui.components.AppTooltip
import com.liyifan.oneframe.ui.components.appTopSafeInsets
import com.liyifan.oneframe.ui.components.PlayerSeekBar
import com.liyifan.oneframe.ui.components.rememberTelevisionDevice
import com.liyifan.oneframe.ui.components.rememberTelevisionOverscanHorizontal
import com.liyifan.oneframe.ui.components.rememberTelevisionOverscanVertical
import com.liyifan.oneframe.ui.formatPlaybackSpeed
import com.liyifan.oneframe.ui.formatPlaybackTime
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.MotionDuration
import com.liyifan.oneframe.ui.theme.MotionEasing
import com.liyifan.oneframe.ui.theme.MediaOverlayTokens
import com.liyifan.oneframe.ui.theme.LocalAppColors
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.controlBorder
import com.liyifan.oneframe.ui.theme.mediaPrimaryButtonColors
import com.liyifan.oneframe.ui.theme.overlayAccent
import com.liyifan.oneframe.ui.theme.playerAudioSeekBarColors
import com.liyifan.oneframe.ui.theme.rememberAppFocusIndicationForShape
import com.liyifan.oneframe.ui.theme.tabular
import com.liyifan.oneframe.ui.findActivity
import kotlin.math.abs
import kotlin.math.roundToInt
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppPlayerLayout

data class PlayerHud(
    val icon: ImageVector,
    val text: String,
    val levelFraction: Float? = null,
)

/** 媒体相对路径的所在目录部分；根目录文件返回空字符串。 */
fun MediaItemEntity.displayDirectory(): String =
    relativePath.substringBeforeLast('/', missingDelimiterValue = "")

/** 将 MediaOverlayTokens 的 alpha 色标转换为黑色遮罩 Brush。 */
internal fun overlayScrimBrush(stops: List<Pair<Float, Float>>): Brush =
    Brush.verticalGradient(
        *stops.map { (position, alpha) ->
            position to Color.Black.copy(alpha = alpha)
        }.toTypedArray(),
    )

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TopBarOverlay(
    item: MediaItemEntity,
    onBack: () -> Unit,
    withScrim: Boolean = false,
    showTitle: Boolean = true,
    showPipButton: Boolean = false,
    onPipClick: () -> Unit = {},
    showFullscreenButton: Boolean = false,
    onFullscreenClick: () -> Unit = {},
    isLandscape: Boolean = false,
    showSettingsButton: Boolean = false,
    onSettingsClick: () -> Unit = {},
    settingsTriggerModifier: Modifier = Modifier,
    downFocusRequester: FocusRequester? = null,
) {
    val titleText = item.title.ifBlank { item.fileName }
    val relativePath = item.relativePath.ifBlank { item.displayDirectory() }
    val foreground = if (withScrim) MediaOverlayTokens.OverlayTextPrimary else appColors.textPrimary
    val secondaryForeground = if (withScrim) MediaOverlayTokens.OverlayTextSecondary else appColors.textTertiary
    val actionTint = if (withScrim) MediaOverlayTokens.OverlayIconSecondary else appColors.textSecondary
    val scrimModifier = if (withScrim) {
        Modifier.background(overlayScrimBrush(MediaOverlayTokens.TopBarScrimStops))
    } else {
        Modifier
    }
    val configuration = LocalConfiguration.current
    val context = LocalContext.current
    val televisionUi = rememberTelevisionDevice()
    val activity = remember(context) { context.findActivity() }
    val supportsPictureInPicture = remember(context) {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
    }
    val tvOverscanHorizontal = rememberTelevisionOverscanHorizontal()
    val tvOverscanVertical = rememberTelevisionOverscanVertical()
    val isPortrait = configuration.screenHeightDp >= configuration.screenWidthDp
    val stackTitleBelow = showTitle && isPortrait
    val isInMultiWindow = activity?.isInMultiWindowMode == true
    val fullscreenAllowed = showFullscreenButton && canApplyPlayerOrientation(
        widthDp = configuration.screenWidthDp.toFloat(),
        heightDp = configuration.screenHeightDp.toFloat(),
        isTv = televisionUi,
        isInMultiWindow = isInMultiWindow,
    )
    val downRequester = downFocusRequester
    val downFocusModifier = if (downRequester != null) {
        Modifier.focusProperties { down = downRequester }
    } else {
        Modifier
    }
    val fullscreenRotation = animateFloatAsState(
        targetValue = if (isLandscape) 90f else 0f,
        animationSpec = tween(MotionDuration.Comfortable, easing = MotionEasing.Emphasized),
        label = "fullscreen-icon-rotation",
    )

    val actionParams = TopBarActionParams(
        item = item,
        showFullscreenButton = fullscreenAllowed,
        televisionUi = televisionUi,
        isLandscape = isLandscape,
        fullscreenRotation = fullscreenRotation,
        actionTint = actionTint,
        onFullscreenClick = onFullscreenClick,
        showPipButton = showPipButton,
        supportsPictureInPicture = supportsPictureInPicture,
        onPipClick = onPipClick,
        showSettingsButton = showSettingsButton,
        onSettingsClick = onSettingsClick,
        settingsTriggerModifier = settingsTriggerModifier,
        downFocusModifier = downFocusModifier,
    )
    val containerModifier = Modifier
        .fillMaxWidth()
        .then(scrimModifier)
        .windowInsetsPadding(appTopSafeInsets())
        .padding(
            horizontal = Spacing.s4 + tvOverscanHorizontal,
            vertical = Spacing.s4 + tvOverscanVertical,
        )

    if (stackTitleBelow) {
        Column(modifier = containerModifier) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TopBarBackButton(
                    televisionUi = televisionUi,
                    foreground = foreground,
                    downFocusModifier = downFocusModifier,
                    onBack = onBack,
                )
                Spacer(Modifier.weight(1f))
                TopBarActionButtons(actionParams)
            }
            TopBarTitleBlock(
                titleText = titleText,
                relativePath = relativePath,
                foreground = foreground,
                secondaryForeground = secondaryForeground,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    } else {
        Row(
            modifier = containerModifier,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TopBarBackButton(
                televisionUi = televisionUi,
                foreground = foreground,
                downFocusModifier = downFocusModifier,
                onBack = onBack,
            )
            if (showTitle) {
                TopBarTitleBlock(
                    titleText = titleText,
                    relativePath = relativePath,
                    foreground = foreground,
                    secondaryForeground = secondaryForeground,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Spacer(Modifier.weight(1f))
            }
            TopBarActionButtons(actionParams)
        }
    }
}

private data class TopBarActionParams(
    val item: MediaItemEntity,
    val showFullscreenButton: Boolean,
    val televisionUi: Boolean,
    val isLandscape: Boolean,
    val fullscreenRotation: State<Float>,
    val actionTint: Color,
    val onFullscreenClick: () -> Unit,
    val showPipButton: Boolean,
    val supportsPictureInPicture: Boolean,
    val onPipClick: () -> Unit,
    val showSettingsButton: Boolean,
    val onSettingsClick: () -> Unit,
    val settingsTriggerModifier: Modifier,
    val downFocusModifier: Modifier,
)

@Composable
private fun TopBarActionButtons(params: TopBarActionParams) {
    if (params.item.mediaType == MediaType.VIDEO) {
        if (params.showFullscreenButton && !params.televisionUi) {
            val fullscreenLabel = stringResource(
                if (params.isLandscape) {
                    R.string.player_exit_fullscreen
                } else {
                    R.string.player_force_landscape
                },
            )
            val fullscreenHint = stringResource(R.string.player_force_landscape_hint)
            AppFocusIconButton(
                onClick = params.onFullscreenClick,
                modifier = Modifier.size(AppComponentTokens.IconButtonSize).then(params.downFocusModifier),
                tooltip = fullscreenLabel,
                tooltipDescription = fullscreenHint,
            ) {
                Icon(
                    imageVector = if (params.isLandscape) {
                        AppIcons.ExitFullscreen
                    } else {
                        AppIcons.Fullscreen
                    },
                    contentDescription = fullscreenLabel,
                    tint = params.actionTint,
                    modifier = Modifier
                        .size(AppIconSize.s24)
                        .graphicsLayer { rotationZ = params.fullscreenRotation.value },
                )
            }
        }
        if (params.showPipButton && !params.televisionUi && params.supportsPictureInPicture) {
            val pipLabel = stringResource(R.string.player_picture_in_picture)
            val pipHint = stringResource(R.string.player_pip_hint)
            AppFocusIconButton(
                onClick = params.onPipClick,
                modifier = Modifier.size(AppComponentTokens.IconButtonSize).then(params.downFocusModifier),
                tooltip = pipLabel,
                tooltipDescription = pipHint,
            ) {
                Icon(
                    imageVector = AppIcons.PictureInPictureAlt,
                    contentDescription = pipLabel,
                    tint = params.actionTint,
                    modifier = Modifier.size(AppIconSize.s24),
                )
            }
        }
    }
    if (params.showSettingsButton) {
        val settingsLabel = stringResource(R.string.player_player_settings)
        AppFocusIconButton(
            onClick = params.onSettingsClick,
            modifier = Modifier
                .size(AppComponentTokens.IconButtonSize)
                .then(params.downFocusModifier)
                .then(params.settingsTriggerModifier),
            tooltip = settingsLabel,
        ) {
            Icon(
                imageVector = AppIcons.Settings,
                contentDescription = settingsLabel,
                tint = params.actionTint,
                modifier = Modifier.size(AppIconSize.s24),
            )
        }
    }
}

@Composable
private fun TopBarBackButton(
    televisionUi: Boolean,
    foreground: Color,
    downFocusModifier: Modifier,
    onBack: () -> Unit,
) {
    if (televisionUi) return
    val backLabel = stringResource(R.string.player_back)
    AppFocusIconButton(
        onClick = onBack,
        modifier = Modifier.size(AppComponentTokens.IconButtonSize).then(downFocusModifier),
        tooltip = backLabel,
    ) {
        Icon(
            imageVector = AppIcons.ArrowBack,
            contentDescription = backLabel,
            tint = foreground,
            modifier = Modifier.size(AppIconSize.s24),
        )
    }
}

@Composable
private fun TopBarTitleBlock(
    titleText: String,
    relativePath: String,
    foreground: Color,
    secondaryForeground: Color,
    modifier: Modifier,
) {
    Column(
        modifier = modifier
            .heightIn(min = Spacing.s48)
            .padding(horizontal = Spacing.s8, vertical = Spacing.s4),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = titleText,
            style = MaterialTheme.typography.titleMedium,
            color = foreground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { heading() },
        )
        if (relativePath.isNotEmpty()) {
            Spacer(Modifier.height(AppPlayerLayout.titleLineGap))
            Text(
                text = relativePath,
                style = MaterialTheme.typography.bodySmall,
                color = secondaryForeground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PlayerIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = AppComponentTokens.TouchTarget,
    iconSize: Dp = AppIconSize.s24,
    tint: Color = MediaOverlayTokens.OverlayTextPrimary,
    background: Color,
    tooltipDescription: String? = null,
) {
    AppFocusIconButton(
        onClick = onClick,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(background),
        enabled = enabled,
        focusCornerRadius = size / 2,
        tooltip = contentDescription,
        tooltipDescription = tooltipDescription,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint.copy(alpha = if (enabled) tint.alpha else MediaOverlayTokens.OverlayTextMuted.alpha),
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
private fun SeekStepButton(
    icon: ImageVector,
    seconds: Long,
    contentDescription: String,
    background: Color,
    foreground: Color,
    onClick: () -> Unit,
    tooltipDescription: String? = null,
    size: Dp = AppPlayerLayout.stepButtonSize,
    minWidth: Dp = AppPlayerLayout.stepButtonSize,
    focusCornerRadius: Dp = AppPlayerLayout.stepButtonCornerRadius,
) {
    AppTooltip(label = contentDescription, description = tooltipDescription) {
        Box(
            modifier = Modifier
                .widthIn(min = minWidth)
                .heightIn(min = size)
                .clip(CircleShape)
                .background(background)
                .semantics { this.contentDescription = contentDescription }
                .seekPressRepeat(
                    enabled = true,
                    onClickLabel = contentDescription,
                    focusCornerRadius = focusCornerRadius,
                    onClick = onClick,
                )
                .padding(horizontal = Spacing.s4),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = foreground,
                    modifier = Modifier.size(AppIconSize.s20),
                )
                Text(
                    text = stringResource(R.string.player_seek_step_seconds, seconds.toInt()),
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = foreground.copy(alpha = MediaOverlayTokens.OverlayTextEmphasized.alpha),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
fun PlayerCenterControls(
    isPlaying: Boolean,
    hasPrevious: Boolean,
    hasNext: Boolean,
    stepMs: Long,
    onPrevious: () -> Unit,
    onRewind: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onForward: () -> Unit,
    onNext: () -> Unit,
    controlBackground: Color,
    foreground: Color = MediaOverlayTokens.OverlayTextPrimary,
    transparentBackground: Boolean = false,
    modifier: Modifier = Modifier,
    primaryButtonModifier: Modifier = Modifier,
) {
    val stepSeconds = stepMs / 1000L
    // 视频透明控制组为次级控制按钮加圆形深色底，亮画面上白图标与步长文字保持 WCAG AA 对比。
    val buttonBackground = if (transparentBackground) {
        MediaOverlayTokens.BadgeScrim
    } else {
        controlBackground
    }
    val primaryColors = appColors.mediaPrimaryButtonColors(onMediaOverlay = transparentBackground)
    val primaryBackground = primaryColors.background
    BoxWithConstraints(modifier = modifier) {
        val layout = resolvePlayerCenterControlsLayout(
            availableWidthDp = maxWidth.value,
            normalSecondaryButtonDp = AppComponentTokens.IconButtonSize.value,
            normalStepButtonDp = AppPlayerLayout.stepButtonSize.value,
            normalPrimaryButtonDp = AppPlayerLayout.primaryButtonSize.value,
            normalGapDp = AppSpacing.controlGap.value,
            compactSecondaryButtonDp = AppPlayerLayout.compactCenterSecondaryButtonSize.value,
            compactStepButtonDp = AppPlayerLayout.compactCenterStepButtonSize.value,
            compactPrimaryButtonDp = AppPlayerLayout.compactCenterPrimaryButtonSize.value,
            compactGapDp = AppSpacing.compactControlGap.value,
        )
        val secondaryButtonSize = if (layout.compact) {
            AppPlayerLayout.compactCenterSecondaryButtonSize
        } else {
            AppComponentTokens.IconButtonSize
        }
        val stepButtonSize = if (layout.compact) {
            AppPlayerLayout.compactCenterStepButtonSize
        } else {
            AppPlayerLayout.stepButtonSize
        }
        val stepButtonMinWidth = layout.stepButtonMinWidthDp.dp
        val stepFocusCornerRadius = if (layout.compact) {
            stepButtonSize / 2
        } else {
            AppPlayerLayout.stepButtonCornerRadius
        }
        val primaryButtonSize = if (layout.compact) {
            AppPlayerLayout.compactCenterPrimaryButtonSize
        } else {
            AppPlayerLayout.primaryButtonSize
        }
        val primaryFocusCornerRadius = if (layout.compact) {
            AppPlayerLayout.compactCenterPrimaryButtonCornerRadius
        } else {
            AppPlayerLayout.primaryButtonCornerRadius
        }
        val controlGap = layout.gapDp.dp
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(controlGap),
        ) {
            PlayerIconButton(
                icon = AppIcons.SkipPrevious,
                contentDescription = stringResource(R.string.player_previous),
                onClick = onPrevious,
                enabled = hasPrevious,
                size = secondaryButtonSize,
                background = buttonBackground,
                tint = foreground,
                tooltipDescription = stringResource(R.string.player_previous_hint),
            )
            SeekStepButton(
                icon = AppIcons.FastRewind,
                seconds = stepSeconds,
                contentDescription = stringResource(R.string.player_rewind_seconds, stepSeconds.toInt()),
                background = buttonBackground,
                foreground = foreground,
                onClick = onRewind,
                tooltipDescription = stringResource(R.string.player_rewind_hint),
                size = stepButtonSize,
                minWidth = stepButtonMinWidth,
                focusCornerRadius = stepFocusCornerRadius,
            )
            AppFocusIconButton(
                onClick = onTogglePlayPause,
                modifier = Modifier
                    .size(primaryButtonSize)
                    .clip(CircleShape)
                    .background(primaryBackground)
                    .then(primaryButtonModifier),
                focusCornerRadius = primaryFocusCornerRadius,
                tooltip = if (isPlaying) stringResource(R.string.player_pause) else stringResource(R.string.player_play),
                tooltipDescription = stringResource(R.string.player_play_pause_hint),
            ) {
                Icon(
                    imageVector = if (isPlaying) AppIcons.Pause else AppIcons.PlayArrow,
                    contentDescription = if (isPlaying) {
                        stringResource(R.string.player_pause)
                    } else {
                        stringResource(R.string.player_play)
                    },
                    tint = primaryColors.foreground,
                    modifier = Modifier.size(AppIconSize.s32),
                )
            }
            SeekStepButton(
                icon = AppIcons.FastForward,
                seconds = stepSeconds,
                contentDescription = stringResource(R.string.player_forward_seconds, stepSeconds.toInt()),
                background = buttonBackground,
                foreground = foreground,
                onClick = onForward,
                tooltipDescription = stringResource(R.string.player_forward_hint),
                size = stepButtonSize,
                minWidth = stepButtonMinWidth,
                focusCornerRadius = stepFocusCornerRadius,
            )
            PlayerIconButton(
                icon = AppIcons.SkipNext,
                contentDescription = stringResource(R.string.player_next),
                onClick = onNext,
                enabled = hasNext,
                size = secondaryButtonSize,
                background = buttonBackground,
                tint = foreground,
                tooltipDescription = stringResource(R.string.player_next_hint),
            )
        }
    }
}

@Composable
fun PlayerBottomControls(
    displayedPositionMs: Long,
    bufferedPositionMs: Long,
    durationMs: Long,
    speed: Float,
    volumeLevel: Float,
    timerLabel: String?,
    isScrubbing: Boolean,
    onScrubStart: (Float) -> Unit,
    onScrub: (Float) -> Unit,
    onScrubEnd: () -> Unit,
    onSpeedClick: () -> Unit,
    onVolumeClick: () -> Unit,
    onTimerClick: () -> Unit,
    modifier: Modifier = Modifier,
    onScrubCancel: () -> Unit = {},
    onLockClick: () -> Unit = {},
    darkOverlay: Boolean = true,
    onAccessibilitySeek: ((fraction: Float) -> Unit)? = null,
    hapticsEnabled: Boolean = true,
    scrubPreview: ImageBitmap? = null,
    upFocusRequester: FocusRequester? = null,
) {
    PlayerBottomControlsLive(
        positionMs = { displayedPositionMs },
        bufferedPositionMs = { bufferedPositionMs },
        durationMs = { durationMs },
        timerLabel = { timerLabel },
        speed = { speed },
        volumeLevel = { volumeLevel },
        isScrubbing = isScrubbing,
        onScrubStart = onScrubStart,
        onScrub = onScrub,
        onScrubEnd = onScrubEnd,
        onScrubCancel = onScrubCancel,
        onSpeedClick = onSpeedClick,
        onVolumeClick = onVolumeClick,
        onTimerClick = onTimerClick,
        onLockClick = onLockClick,
        modifier = modifier,
        darkOverlay = darkOverlay,
        onAccessibilitySeek = onAccessibilitySeek,
        hapticsEnabled = hapticsEnabled,
        scrubPreview = scrubPreview,
        upFocusRequester = upFocusRequester,
    )
}

/**
 * 播放器底部控制栏的延迟读取版本：位置/缓冲/时长/定时文案在各自叶子组件重组域内读取，
 * 播放进度 200ms 更新只驱动进度条与时间文本，不重组整页与静态工具行。
 */
@Composable
internal fun PlayerBottomControlsLive(
    positionMs: () -> Long,
    bufferedPositionMs: () -> Long,
    durationMs: () -> Long,
    timerLabel: () -> String?,
    speed: () -> Float,
    volumeLevel: () -> Float,
    isScrubbing: Boolean,
    onScrubStart: (Float) -> Unit,
    onScrub: (Float) -> Unit,
    onScrubEnd: () -> Unit,
    onSpeedClick: () -> Unit,
    onVolumeClick: () -> Unit,
    onTimerClick: () -> Unit,
    modifier: Modifier = Modifier,
    onScrubCancel: () -> Unit = {},
    onLockClick: () -> Unit = {},
    darkOverlay: Boolean = true,
    onAccessibilitySeek: ((fraction: Float) -> Unit)? = null,
    hapticsEnabled: Boolean = true,
    scrubPreview: ImageBitmap? = null,
    upFocusRequester: FocusRequester? = null,
    keyboardSeekStepMs: Long = 10_000L,
    abRepeatState: AbRepeatState = AbRepeatPolicy.start(),
    abRepeatEnabled: Boolean = false,
    onAbClick: (() -> Unit)? = null,
    speedTriggerModifier: Modifier = Modifier,
    volumeTriggerModifier: Modifier = Modifier,
    timerTriggerModifier: Modifier = Modifier,
    abTriggerModifier: Modifier = Modifier,
) {
    val primaryText = if (darkOverlay) MediaOverlayTokens.OverlayTextPrimary else appColors.textPrimary
    val secondaryText = if (darkOverlay) MediaOverlayTokens.OverlayTextMuted else appColors.textTertiary
    val overlayAccent = appColors.overlayAccent(darkOverlay)
    val baseColors = appColors
    val seekBarColors = if (darkOverlay) {
        // 视频深色遮罩进度条：填充与滑块固定白，对最坏白帧+底栏遮罩上的 ScrubTrack 与缓冲轨 ≥3:1。
        baseColors.copy(accent = MediaOverlayTokens.OverlayTextPrimary)
    } else {
        // 音频页非暗遮罩进度条：底轨/缓冲/已播由 playerAudioSeekBarColors 推导并满足 ≥3:1 层级对比。
        baseColors.playerAudioSeekBarColors
    }
    val tvOverscanHorizontal = rememberTelevisionOverscanHorizontal()
    val tvOverscanVertical = rememberTelevisionOverscanVertical()
    val televisionUi = rememberTelevisionDevice()
    val platformHaptic = LocalHapticFeedback.current
    val currentHapticsEnabled = rememberUpdatedState(hapticsEnabled)
    val seekBarHaptic = remember(platformHaptic) {
        gatedPlayerHapticFeedback(platformHaptic) { currentHapticsEnabled.value }
    }
    val abLoopActive = abRepeatEnabled && AbRepeatPolicy.isActive(abRepeatState)
    val fontScale = LocalDensity.current.fontScale
    val availableWidthDp = LocalConfiguration.current.screenWidthDp.toFloat()
    val stackControls = shouldStackBottomControls(
        fontScale = fontScale,
        availableWidthDp = availableWidthDp,
    )
    val utilityButtons: @Composable RowScope.() -> Unit = {
        PlayerVolumeUtilityButton(
            volumeLevel = volumeLevel,
            darkOverlay = darkOverlay,
            primaryText = primaryText,
            upFocusRequester = upFocusRequester,
            triggerModifier = volumeTriggerModifier,
            onClick = onVolumeClick,
        )
        Spacer(Modifier.width(AppSpacing.controlGap))
        PlayerSpeedUtilityButton(
            speed = speed,
            darkOverlay = darkOverlay,
            primaryText = primaryText,
            upFocusRequester = upFocusRequester,
            triggerModifier = speedTriggerModifier,
            onClick = onSpeedClick,
        )
        if (!televisionUi) {
            Spacer(Modifier.width(AppSpacing.controlGap))
            PlayerLockEntryButton(
                tint = if (darkOverlay) MediaOverlayTokens.OverlayIconSecondary else appColors.textSecondary,
                focusUpRequester = upFocusRequester,
                onClick = onLockClick,
            )
        }
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.screenHorizontal + tvOverscanHorizontal)
            .padding(top = Spacing.s4, bottom = Spacing.s8 + tvOverscanVertical),
    ) {
        BottomTimerLabelRow(
            timerLabel = timerLabel,
            onTimerClick = onTimerClick,
            overlayAccent = overlayAccent,
            primaryText = primaryText,
            abLoopActive = abLoopActive,
            onAbClick = onAbClick,
            timerTriggerModifier = timerTriggerModifier,
            abTriggerModifier = abTriggerModifier,
            stackControls = stackControls,
        )
        CompositionLocalProvider(
            LocalHapticFeedback provides seekBarHaptic,
            LocalAppColors provides seekBarColors,
        ) {
            LivePlayerSeekBar(
                positionMs = positionMs,
                bufferedPositionMs = bufferedPositionMs,
                durationMs = durationMs,
                isScrubbing = isScrubbing,
                onScrubStart = onScrubStart,
                onScrub = onScrub,
                onScrubEnd = onScrubEnd,
                darkOverlay = darkOverlay,
                onScrubCancel = onScrubCancel,
                onAccessibilitySeek = onAccessibilitySeek,
                scrubPreview = scrubPreview,
                keyboardSeekStepMs = keyboardSeekStepMs,
                abRepeatState = abRepeatState,
                abRepeatEnabled = abRepeatEnabled,
                markerColor = overlayAccent,
            )
        }
        if (stackControls) {
            LivePlaybackTimeTexts(
                positionMs = positionMs,
                durationMs = durationMs,
                primaryText = primaryText,
                secondaryText = secondaryText,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(Spacing.s4))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
                content = utilityButtons,
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LivePlaybackTimeTexts(
                    positionMs = positionMs,
                    durationMs = durationMs,
                    primaryText = primaryText,
                    secondaryText = secondaryText,
                    modifier = Modifier.weight(1f),
                )
                utilityButtons()
            }
        }
    }
}

@Composable
private fun PlayerVolumeUtilityButton(
    volumeLevel: () -> Float,
    darkOverlay: Boolean,
    primaryText: Color,
    upFocusRequester: FocusRequester?,
    triggerModifier: Modifier,
    onClick: () -> Unit,
) {
    val level = volumeLevel()
    PlayerUtilityButton(
        icon = AppIcons.VolumeUp,
        label = VolumeGainPolicy.percentLabel(level),
        contentDescription = stringResource(R.string.player_playback_volume),
        active = level > 1f,
        activeTint = primaryText,
        normalTint = if (darkOverlay) MediaOverlayTokens.OverlayIconSecondary else appColors.textSecondary,
        normalText = primaryText,
        tooltipDescription = stringResource(R.string.player_volume_hint),
        upFocusRequester = upFocusRequester,
        triggerModifier = triggerModifier,
        onClick = onClick,
    )
}

@Composable
private fun PlayerSpeedUtilityButton(
    speed: () -> Float,
    darkOverlay: Boolean,
    primaryText: Color,
    upFocusRequester: FocusRequester?,
    triggerModifier: Modifier,
    onClick: () -> Unit,
) {
    val currentSpeed = speed()
    PlayerUtilityButton(
        icon = AppIcons.Speed,
        label = formatPlaybackSpeed(currentSpeed),
        contentDescription = stringResource(R.string.player_playback_speed),
        active = abs(currentSpeed - 1f) > 0.005f,
        activeTint = appColors.overlayAccent(darkOverlay),
        normalTint = if (darkOverlay) MediaOverlayTokens.OverlayIconSecondary else appColors.textSecondary,
        normalText = primaryText,
        tooltipDescription = stringResource(R.string.player_speed_hint),
        upFocusRequester = upFocusRequester,
        triggerModifier = triggerModifier,
        onClick = onClick,
    )
}

@Composable
private fun BottomTimerLabelRow(
    timerLabel: () -> String?,
    onTimerClick: () -> Unit,
    overlayAccent: Color,
    primaryText: Color,
    abLoopActive: Boolean,
    onAbClick: (() -> Unit)?,
    timerTriggerModifier: Modifier = Modifier,
    abTriggerModifier: Modifier = Modifier,
    stackControls: Boolean = false,
) {
    val label = timerLabel()
    if (label == null && !abLoopActive) return
    val shape = MaterialTheme.shapes.extraSmall
    val timerInteractionSource = remember { MutableInteractionSource() }
    val timerFocusIndication = rememberAppFocusIndicationForShape(shape)
    val abInteractionSource = remember { MutableInteractionSource() }
    val abFocusIndication = rememberAppFocusIndicationForShape(shape)
    val timerLabelText = stringResource(R.string.player_timer_label_format, label.orEmpty())
    val timerBadge: @Composable (Modifier) -> Unit = { modifier ->
        if (label != null) {
            Row(
                modifier = modifier
                    .then(timerTriggerModifier)
                    .clip(shape)
                    .clickable(
                        interactionSource = timerInteractionSource,
                        indication = timerFocusIndication,
                        role = Role.Button,
                        onClickLabel = stringResource(R.string.player_adjust_timer),
                        onClick = onTimerClick,
                    )
                    .heightIn(min = AppComponentTokens.TouchTarget),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = AppIcons.Timer,
                    contentDescription = null,
                    tint = overlayAccent,
                    modifier = Modifier.size(AppIconSize.s16),
                )
                Spacer(Modifier.width(Spacing.s8))
                Text(
                    text = timerLabelText,
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = primaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
    val abBadge: @Composable (Modifier) -> Unit = { modifier ->
        if (abLoopActive && onAbClick != null) {
            Row(
                modifier = modifier
                    .then(abTriggerModifier)
                    .clip(shape)
                    .clickable(
                        interactionSource = abInteractionSource,
                        indication = abFocusIndication,
                        role = Role.Button,
                        onClickLabel = stringResource(R.string.player_ab_repeat_title),
                        onClick = onAbClick,
                    )
                    .heightIn(min = AppComponentTokens.TouchTarget)
                    .padding(horizontal = Spacing.s4),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = AppIcons.Repeat,
                    contentDescription = null,
                    tint = overlayAccent,
                    modifier = Modifier.size(AppIconSize.s16),
                )
                Spacer(Modifier.width(Spacing.s4))
                Text(
                    text = stringResource(R.string.player_ab_badge),
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = primaryText,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
    if (stackControls) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = AppComponentTokens.TouchTarget),
            verticalArrangement = Arrangement.Center,
        ) {
            timerBadge(Modifier.fillMaxWidth())
            if (label != null && abLoopActive && onAbClick != null) {
                Spacer(Modifier.height(Spacing.s4))
            }
            abBadge(Modifier)
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = AppComponentTokens.TouchTarget),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            timerBadge(Modifier.weight(1f, fill = false))
            if (label != null && abLoopActive && onAbClick != null) {
                Spacer(Modifier.width(Spacing.s8))
            }
            abBadge(Modifier)
        }
    }
}

@Composable
private fun LivePlayerSeekBar(
    positionMs: () -> Long,
    bufferedPositionMs: () -> Long,
    durationMs: () -> Long,
    isScrubbing: Boolean,
    onScrubStart: (Float) -> Unit,
    onScrub: (Float) -> Unit,
    onScrubEnd: () -> Unit,
    onScrubCancel: () -> Unit,
    darkOverlay: Boolean,
    onAccessibilitySeek: ((fraction: Float) -> Unit)?,
    scrubPreview: ImageBitmap?,
    keyboardSeekStepMs: Long,
    abRepeatState: AbRepeatState,
    abRepeatEnabled: Boolean,
    markerColor: Color,
) {
    val totalDurationMs = durationMs()
    Box(modifier = Modifier.fillMaxWidth()) {
        PlayerSeekBar(
            positionMs = positionMs(),
            bufferedPositionMs = bufferedPositionMs(),
            durationMs = totalDurationMs,
            isScrubbing = isScrubbing,
            onScrubStart = onScrubStart,
            onScrub = onScrub,
            onScrubEnd = onScrubEnd,
            darkBackground = darkOverlay,
            onScrubCancel = onScrubCancel,
            onAccessibilitySeek = onAccessibilitySeek,
            scrubPreview = scrubPreview,
            keyboardSeekStepMs = keyboardSeekStepMs,
        )
        if (abRepeatEnabled && totalDurationMs > 0L && AbRepeatPolicy.isActive(abRepeatState)) {
            AbRepeatMarkerOverlay(
                state = abRepeatState,
                durationMs = totalDurationMs,
                markerColor = markerColor,
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

@Composable
private fun AbRepeatMarkerOverlay(
    state: AbRepeatState,
    durationMs: Long,
    markerColor: Color,
    modifier: Modifier = Modifier,
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val density = LocalDensity.current
    Canvas(modifier = modifier) {
        val width = size.width
        if (width <= 0f || durationMs <= 0L) return@Canvas
        val aMs = state.aMs ?: return@Canvas
        val bMs = state.bMs ?: return@Canvas
        val aFraction = (aMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        val bFraction = (bMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        fun xFor(fraction: Float): Float = if (isRtl) width * (1f - fraction) else width * fraction
        val xA = xFor(aFraction)
        val xB = xFor(bFraction)
        val left = minOf(xA, xB)
        val right = maxOf(xA, xB)
        val centerY = with(density) { AppPlayerLayout.seekBarCenterY.toPx() }
        val trackHalf = with(density) { AppPlayerLayout.abTrackHalfHeight.toPx() }
        val markerHalf = with(density) { AppPlayerLayout.abMarkerHalfSize.toPx() }
        val markerHalfWidth = with(density) { AppPlayerLayout.abMarkerHalfWidth.toPx() }
        drawRect(
            color = markerColor.copy(alpha = MediaOverlayTokens.AbLoopHighlight.alpha),
            topLeft = Offset(left, centerY - trackHalf),
            size = Size((right - left).coerceAtLeast(0f), trackHalf * 2f),
        )
        drawRect(
            color = markerColor,
            topLeft = Offset(xA - markerHalfWidth, centerY - markerHalf),
            size = Size(markerHalfWidth * 2f, markerHalf * 2f),
        )
        drawRect(
            color = markerColor,
            topLeft = Offset(xB - markerHalfWidth, centerY - markerHalf),
            size = Size(markerHalfWidth * 2f, markerHalf * 2f),
        )
    }
}


@Composable
private fun LivePlaybackTimeTexts(
    positionMs: () -> Long,
    durationMs: () -> Long,
    primaryText: Color,
    secondaryText: Color,
    modifier: Modifier = Modifier,
) {
    val currentPositionMs = positionMs()
    val totalDurationMs = durationMs()
    val unknownDurationLabel = stringResource(R.string.player_time_unknown)
    val unknownDurationSeparator = stringResource(R.string.player_time_unknown_separator)
    val durationLabel = formatPlaybackDurationLabel(
        durationMs = totalDurationMs,
        unknownDurationLabel = unknownDurationLabel,
        unknownSeparator = unknownDurationSeparator,
    )
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = formatPlaybackTime(currentPositionMs),
            style = MaterialTheme.typography.labelMedium.tabular(),
            color = primaryText,
            maxLines = 1,
            softWrap = false,
        )
        Spacer(Modifier.width(Spacing.s4))
        Text(
            text = durationLabel,
            style = MaterialTheme.typography.labelMedium.tabular(),
            color = secondaryText,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun PlayerUtilityButton(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    active: Boolean,
    activeTint: Color,
    normalTint: Color,
    normalText: Color,
    tooltipDescription: String? = null,
    upFocusRequester: FocusRequester? = null,
    triggerModifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val tint = if (active) activeTint else normalTint
    val upRequester = upFocusRequester
    val upFocusModifier = if (upRequester != null) {
        Modifier.focusProperties { up = upRequester }
    } else {
        Modifier
    }
    val shape = MaterialTheme.shapes.extraSmall
    val interactionSource = remember { MutableInteractionSource() }
    val focusIndication = rememberAppFocusIndicationForShape(shape)
    val accessibleName = playerUtilityButtonDescription(contentDescription, label)
    AppTooltip(label = contentDescription, description = tooltipDescription) {
    Row(
        modifier = Modifier
            .then(triggerModifier)
            .clip(shape)
            .then(upFocusModifier)
            .semantics { this.contentDescription = accessibleName }
            .clickable(
                interactionSource = interactionSource,
                indication = focusIndication,
                role = Role.Button,
                onClickLabel = contentDescription,
                onClick = onClick,
            )
            .defaultMinSize(minWidth = AppComponentTokens.TouchTarget, minHeight = AppComponentTokens.TouchTarget)
            .heightIn(min = AppComponentTokens.TouchTarget)
            .padding(horizontal = Spacing.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(AppIconSize.s18),
        )
        Spacer(Modifier.width(Spacing.s4))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.tabular(),
            color = if (active) activeTint else normalText,
            maxLines = 1,
            softWrap = false,
        )
    }
    }
}

internal fun formatBrightnessPercent(value: Float): String =
    "${(value.coerceIn(0f, 1f) * 100f).roundToInt()}%"

@Composable
fun PlayerHudPill(
    hud: PlayerHud,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MediaOverlayTokens.OverlayPillScrim,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.s16, vertical = Spacing.s12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = hud.icon,
                contentDescription = null,
                tint = if (appColors.isLight) MediaOverlayTokens.OverlayTextPrimary else appColors.accent,
                modifier = Modifier.size(AppIconSize.s20),
            )
            Spacer(Modifier.width(Spacing.s12))
            hud.levelFraction?.let { fraction ->
                Box(
                    modifier = Modifier
                        .width(AppPlayerLayout.hudProgressWidth)
                        .height(AppComponentTokens.ProgressHeight)
                        .clip(CircleShape)
                        .background(MediaOverlayTokens.HudProgressTrack),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction.coerceIn(0f, 1f))
                            .height(AppComponentTokens.ProgressHeight)
                            .clip(CircleShape)
                            .background(MediaOverlayTokens.HudProgressFill),
                    )
                }
                Spacer(Modifier.width(Spacing.s12))
            }
            Text(
                text = hud.text,
                style = MaterialTheme.typography.labelLarge.tabular(),
                color = MediaOverlayTokens.OverlayTextPrimary,
            )
        }
    }
}

@Composable
fun LongPressSpeedBanner(
    modifier: Modifier = Modifier,
    longPressSpeed: Float = PlaybackSpeedPolicy.LONG_PRESS_SPEED,
) {
    Surface(
        modifier = modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        color = MediaOverlayTokens.LockHintScrim,
        shape = MaterialTheme.shapes.medium,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.s16, vertical = Spacing.s8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = AppIcons.FastForward,
                contentDescription = null,
                tint = if (appColors.isLight) MediaOverlayTokens.OverlayTextPrimary else appColors.accent,
                modifier = Modifier.size(AppIconSize.s18),
            )
            Spacer(Modifier.width(Spacing.s8))
            Text(
                text = stringResource(
                    R.string.player_long_press_speed_banner,
                    PlaybackSpeedPolicy.format(longPressSpeed),
                ),
                style = MaterialTheme.typography.labelMedium.tabular(),
                color = MediaOverlayTokens.OverlayTextPrimary,
            )
        }
    }
}
