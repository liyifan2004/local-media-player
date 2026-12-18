/*
[INPUT]: 依赖 android.content.Context、android.view.Gravity、android.view.WindowManager、android.view.accessibility.AccessibilityManager、Compose animation、foundation（focusable、layout、offset、BoxWithConstraints、FlowRow）、Material3、runtime（Composable、DisposableEffect、LaunchedEffect、SideEffect、State、getValue、mutableStateOf、remember、rememberSaveable、rememberUpdatedState、setValue）、ui.res.stringResource、ui（Alignment、Modifier、Color、LocalContext/LocalResources、LocalDensity、LocalLayoutDirection、LocalView、HapticFeedback、Dp、IntOffset）、ui.focus（FocusRequester、focusRequester、onFocusChanged）、ui.platform.LocalFocusManager、lifecycle（Lifecycle、LifecycleEventObserver、LocalLifecycleOwner）、ui.input.key（Key、isAltPressed/isCtrlPressed/isMetaPressed/isShiftPressed）、ui.input.pointer（PointerEventPass、pointerInput）、ui.semantics（LiveRegionMode、Role、clearAndSetSemantics、contentDescription、invisibleToUser、liveRegion、onClick、paneTitle、role、semantics、stateDescription）、AndroidView、ui.window（Dialog、DialogProperties、DialogWindowProvider）；依赖 Media3（Player、CueGroup、UnstableApi、AspectRatioFrameLayout、CaptionStyleCompat、PlayerView、SubtitleView）、data、domain、ui.components（含 rememberAppWindowSize、rememberTelevisionDevice 与 rememberTelevisionOrKeyboardInput）、ui.theme（AppComponentTokens、AppIconSize、AppIcons、AppPlayerLayout、AppSpacing、MediaOverlayTokens、MotionDuration、MotionEasing、Spacing、appColors）、R.string.player_*、kotlinx.coroutines（Dispatchers、delay、withContext）与同包播放器组件（PlayerPlaybackPolicies 的模态焦点/手势提示/Snackbar、竖屏中心控制组底部偏移与折叠屏下区中心控制组夹取纯规则、PlayerKeyboardShortcuts 桌面快捷键纯规则、PlayerFoldLayout 折叠屏姿态读取）
[OUTPUT]: 导出 internal PlayerScreenLayout 可组合函数（含视频比例、A-B 启用、liveAnnouncement、截图 Snackbar 回调、手势开关、onReenterExternalUrl、onRemoveCurrentMedia、mediaRemovalState、onClearMediaRemovalFailure、tagDialogVisible、tagDialogReturnFocusRequester、recordingDialogReturnFocusRequester、persistentChrome、backHideControlsProgress 返回手势进度提供者与外部传入的 SnackbarHostState 参数）与 internal GestureHintItem/gestureHintItems 纯规则与私有 PlayerVideoSurface/VideoSurfaceLayer/VideoControlsScrim/SubtitleCueSemanticsHost/SubtitleSemanticsNode/LiveAnnouncementNode/PersistentChromeHost/BufferingOverlay/BufferingOverlayHost/SubtitleSafeAreaController/SheetFeedbackOverlay/SheetHudDialog
[POS]: ui/player 的播放页视觉主体。横竖屏与音频封面尺寸统一经 rememberAppWindowSize 读取当前窗口尺寸（AppWindowSize.kt）。在 TV/键盘输入且非模态时经根 onPreviewKeyEvent 消费硬件快捷键（空格/Enter 播放暂停、←/→ 步进快退快进、↑/↓ 音量、Shift+↑/↓ 亮度、F 全屏、M 静音；非电视硬件键盘下隐藏控制层时仅 shouldPreemptControlReveal 为真的空格/Enter、↑/↓ 与 Shift+↑/↓ 经抢占分支先于唤出消费，F/M/DirectionCenter 落回唤出或常规快捷键分支不被吞，电视方向键与 DirectionCenter 保留唤出；方向与确认键仅在根节点持焦或控制层隐藏时生效以不冲突 D-pad 焦点导航；键盘播放暂停复用 player_hud_playing/player_hud_paused 与 PlayArrow/Pause 经 PlayerHud 反馈，音量与静音经 PlayerHud 展示百分比或静音文案（静音与音量归零使用 AppIcons.VolumeX）并刷新控制层计时）；读取 WindowLayoutInfo 折叠姿态，HALF_OPENED 水平铰链（tabletop）时视频画面独占铰链上方区域、中心控制组与底部控制栏落入铰链下方并避开铰链带，缓冲指示居中于顶区，中心控制组经 resolveTabletopCenterControlsPlacement 按实测底栏高度与净距夹取、空间不足时切换 primaryOnly 紧凑主播放键且紧凑按钮仍放不下时隐藏中心控制组，音频页 tabletop 复用同一 placement/compact 判定并传入 primaryOnly，tabletop 分区字幕安全区不计入下方分区底栏高度，非 tabletop 行为不变；根布局使用 BoxWithConstraints 获取约束替代 onSizeChanged 回写宽高状态并以当前媒体标题（「正在播放：标题」，标题空回退文件名与未命名文案）声明 paneTitle；视频常驻标题叠层收为两行（标题单行省略 + 相对路径单行省略，不重复文件名行）；PiP 小窗下不渲染 EndedOverlay、ErrorOverlay 遮罩与 Snackbar，保留正常全屏行为；视频由 controlsShown（controlsVisible + 可交互条件）驱动控制层显隐，音频控件常显（!isVideo || controlsVisible）且隐藏态唤出层仅视频挂载并带 contentDescription；底栏 speed/volumeLevel 经 provider lambda 下沉到 PlayerBottomControlsLive 叶子工具按钮读取，布局顶层不读取高频音量与倍速数值；视频底部控制层与常驻进度条保留 navigationBarsPadding 并叠加 displayCutout 横向上安全区避让刘海/开孔；底栏实测高度写入非快照 BottomControlsHeightHolder 并在竖屏中心控制组的 offset lambda 布局期读取，经 portraitCenterControlsBottomPaddingDp 驱动底部偏移（含定时/A-B 行与大字号拆行），底栏未测量时回退固定预留，避免快照回写触发额外布局；控制层显隐与遮罩 tween 统一声明 MotionEasing.EmphasizedDecelerate 进入 / EmphasizedAccelerate 退出；输入设备判定统一复用 ui.components.rememberTelevisionOrKeyboardInput；SubtitleSafeAreaController 以非快照字段承接底部控制层布局高度并在布局回调直接刷新 SubtitleView 底部安全区比例，避免首帧状态回写跳动，比例经 SubtitleSafeAreaPolicy 按可见视频矩形（适应屏幕留边/铺满裁剪）、实测控制层高度与弹层可见性计算；SubtitleCueSemanticsHost 独立监听 Player.onCues 并镜像字幕到 polite liveRegion，避免字幕高频状态驱动整页重组；HUD 经 PlayerHudOverlay 在子组合读取 ui.hud 状态，缓冲遮罩经 BufferingOverlayHost 局部读取；底部弹层打开时 SheetFeedbackOverlay 仅以非聚焦浮层 Dialog 在弹层之上展示 HUD，Snackbar 由弹层宿主在同一弹层窗口渲染（主窗口 AppSnackbarHost 在弹层可见时隐藏，避免双层窗口焦点与重复宿主）；ErrorOverlay 经 AnimatedVisibility 以 MotionDuration.Entrance 淡入并与 EndedOverlay 一致；视频控制层遮罩使用 MediaOverlayTokens.ControlOverlayDim，常驻标题使用 OverlayTextPrimary/OverlayTextSecondary；手势提示项经 gestureHintItems 按开启的横滑/双击/长按开关与媒体类型动态映射资源片段，再以分隔符拼接为可访问描述，并以顶栏 gestureHint 插槽排在标题下方，不覆盖中央控制区；错误弹层对内部媒体传入打开所在目录与经确认弹窗的从媒体库移除回调（外部媒体不提供移除），RemoveCurrentMediaDialog 经 rememberSaveable 按 itemId+uri 重置并经 returnFocusRequester 归还移除按钮焦点，进行中与失败提示由 ViewModel mediaRemovalState 派生（removingMediaId/failedMediaId 匹配当前 mediaId），进行中禁用确认与取消并显示「正在移除…」，旋转重建后仍显示进行中；主播放键 FocusRequestTarget 复用调用方传入的 recordingDialogReturnFocusRequester 使录屏弹窗关闭归还可见焦点；网络错误遮罩的修改链接按钮经 LocalReenterExternalUrlTriggerFocusRequester 挂载触发焦点请求器；顶栏设置、底部速度/音量/定时/A-B 触发节点与主播放键均使用 FocusRequestTarget（onFocusChanged 记录实际 FocusState.hasFocus），弹层打开记录对应类型与触发目标并按 activeSheet 更新 lastOpenSheet，仅同类型弹层从可见关闭时按对应类型消费并归还触发焦点（触屏关闭同样消费），标签弹层（tagDialogVisible）打开期间同时阻塞主播放键自动聚焦与退焦归还，关闭后才恢复设置触发或主播放键归还，设置触发节点同时绑定标签弹层 returnFocusRequester；失败回退主播放键，切集 closeAllSheets/条目变化清空 trigger，普通控制层显隐不抢焦点；TV/键盘主播放键焦点由 PlayerPrimaryFocusTracker 决策：首次进入（rememberSaveable 标记）聚焦一次，终态/错误遮罩关闭、控制层重新显隐、切集及页面恢复（ON_RESUME 代际或组合重建且曾请求过）时经 requestFocusWithRetry 以实际焦点状态判定并请求主播放键（失败由 FocusManager.moveFocus(Next)/clearFocus 兜底并记录 AppLog），请求成功标记 controlsHaveFocus，弹层可见时不请求以保留触发焦点归还；根节点在控制层可见且自身持焦时确认键切换播放暂停；触摸探索开启时自动显示控制层；终态/错误/锁定遮罩激活时底层内容经 clearAndSetSemantics(invisibleToUser) 模态隔离，终态/错误遮罩同时关闭根节点 focusable、音频目录行回调与录制指示条（底层无隐藏焦点目标），锁定时额外拦截底层指针事件；顶栏按 controlsShown 隐藏；无痕徽标经 incognitoBadgePlacement 归入顶栏流、视频常驻标题流（控制在隐藏时位于标题与路径之后）或顶部独立兜底位；视频控制层隐藏时挂载带 contentDescription 的「显示播放控制」语义点击层；REC 指示条与手势提示条使用 MediaOverlayTokens 固定遮罩底与 OverlayTextPrimary 文本且提供 48dp 最小触达，手势提示条以 FlowRow 逐项排布短句、行首 OverlayTextSecondary 圆点并附 OverlayTextSecondary 关闭图标，REC 指示条语义仅补充停止动作；隐藏控制层方向键经 hiddenControlsSeekDeltaMs 快进快退；拖动帧预览经 rememberSeekFramePreview 仅在视频（enabled = isVideo）时创建加载器与预加载；手势提示仅在真触屏、非 TV/键盘且非触摸探索并至少开启一项手势时首次展示并写已读偏好（偏好读写经 Dispatchers.IO 异步），提示条经 clearAndSetSemantics 提供「关闭手势提示」点击动作与 liveRegion；截图结果与队列撤销 Snackbar 分流处理（截图优先并抢占队列提示，队列撤销每个事件只展示一次）；弹层焦点归还等待与手势提示停留分别引用 InteractionTiming.SheetFocusReturnDelayMs 与 GestureHintDurationMs；liveAnnouncement 节点、锁定浮层与表面重建逻辑保持一致。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.content.Context
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.invisibleToUser
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.Player
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import androidx.media3.ui.SubtitleView
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.AppSettingsRepository
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.InteractionTiming
import com.liyifan.oneframe.domain.LrcLine
import com.liyifan.oneframe.domain.ResolvedSubtitleStyle
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.domain.SleepTimerPolicy
import com.liyifan.oneframe.domain.SleepTimerState
import com.liyifan.oneframe.domain.SubtitleEdgeType
import com.liyifan.oneframe.domain.VolumeGainPolicy
import com.liyifan.oneframe.ui.components.AppClickableSurface
import com.liyifan.oneframe.ui.components.AppSnackbarHost
import com.liyifan.oneframe.ui.components.AppSpinner
import com.liyifan.oneframe.ui.components.appTopSafeInsets
import com.liyifan.oneframe.ui.components.rememberAppWindowSize
import com.liyifan.oneframe.ui.components.rememberTelevisionDevice
import com.liyifan.oneframe.ui.components.rememberTelevisionOrKeyboardInput
import com.liyifan.oneframe.ui.components.rememberTelevisionOverscanHorizontal
import com.liyifan.oneframe.ui.components.rememberTelevisionOverscanVertical
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppPlayerLayout
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.MediaOverlayTokens
import com.liyifan.oneframe.ui.theme.MotionDuration
import com.liyifan.oneframe.ui.theme.MotionEasing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

internal enum class GestureHintItem {
    DOUBLE_TAP,
    HORIZONTAL_SEEK,
    VERTICAL_VIDEO,
    VERTICAL_AUDIO,
    LONG_PRESS_SPEED,
}

/** 按已开启的播放手势开关与媒体类型拼接首次手势提示项顺序；纵向亮度/音量始终可用。 */
internal fun gestureHintItems(
    isVideo: Boolean,
    gestureHorizontalSeekEnabled: Boolean,
    gestureDoubleTapSeekEnabled: Boolean,
    gestureLongPressSpeedEnabled: Boolean,
): List<GestureHintItem> = buildList {
    if (gestureDoubleTapSeekEnabled) add(GestureHintItem.DOUBLE_TAP)
    if (gestureHorizontalSeekEnabled) add(GestureHintItem.HORIZONTAL_SEEK)
    add(if (isVideo) GestureHintItem.VERTICAL_VIDEO else GestureHintItem.VERTICAL_AUDIO)
    if (gestureLongPressSpeedEnabled) add(GestureHintItem.LONG_PRESS_SPEED)
}

@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun PlayerScreenLayout(
    item: MediaItemEntity,
    state: PlayerUiState,
    ui: PlayerScreenState,
    itemUi: PlayerItemState,
    sleepTimerState: SleepTimerState,
    sleepTimerRemainingTextState: State<String?>,
    snackbarHostState: SnackbarHostState,
    actions: PlayerScreenActions,
    player: Player,
    subtitleStyle: ResolvedSubtitleStyle,
    isVideo: Boolean,
    backHideControlsProgress: () -> Float = { 0f },
    isInPip: Boolean,
    shouldKeepScreenOn: Boolean,
    incognitoActive: Boolean,
    haptic: HapticFeedback,
    seekStepMs: Long,
    settingsRepository: AppSettingsRepository,
    gestureHorizontalSeekEnabled: Boolean = true,
    gestureDoubleTapSeekEnabled: Boolean = true,
    gestureLongPressSpeedEnabled: Boolean = true,
    hapticsEnabled: Boolean = true,
    longPressSpeed: Float = com.liyifan.oneframe.domain.PlaybackSpeedPolicy.LONG_PRESS_SPEED,
    onPlayerViewAvailable: (PlayerView?) -> Unit = {},
    onShowControlsByKey: () -> Unit = {},
    lyricsLines: List<LrcLine> = emptyList(),
    persistentChrome: Boolean = false,
    queueUndo: QueueUndo? = null,
    onUndoQueueRemove: (() -> Unit)? = null,
    isRecording: Boolean = false,
    onStopRecording: (() -> Unit)? = null,
    videoAspectRatio: Float? = null,
    abRepeatEnabled: Boolean = false,
    liveAnnouncement: String = "",
    liveAnnouncementRevision: Int = 0,
    captureResult: CaptureResult.Success? = null,
    onShareCapture: (() -> Unit)? = null,
    onDismissCaptureResult: () -> Unit = {},
    onReenterExternalUrl: (() -> Unit)? = null,
    onRemoveCurrentMedia: (() -> Unit)? = null,
    mediaRemovalState: PlayerMediaRemovalState = PlayerMediaRemovalState(),
    onClearMediaRemovalFailure: () -> Unit = {},
    tagDialogVisible: Boolean = false,
    tagDialogReturnFocusRequester: FocusRequester? = null,
    recordingDialogReturnFocusRequester: FocusRequester? = null,
) {
    val subtitleSafeArea = remember { SubtitleSafeAreaController() }
    val focusManager = LocalFocusManager.current
    val rootFocusRequester = remember { FocusRequester() }
    var rootHasFocus by remember { mutableStateOf(false) }
    val bottomControlsHeight = remember { BottomControlsHeightHolder() }
    var tabletopCenterControlsFit by remember { mutableStateOf(true) }
    var tabletopCenterControlsCompact by remember { mutableStateOf(false) }
    val screenDensity = LocalDensity.current
    var initialPlayFocusRequested by rememberSaveable { mutableStateOf(false) }
    val videoPlayPauseFocusTarget = remember(recordingDialogReturnFocusRequester) {
        FocusRequestTarget(recordingDialogReturnFocusRequester ?: FocusRequester())
    }
    val audioPlayPauseFocusTarget = remember(recordingDialogReturnFocusRequester) {
        FocusRequestTarget(recordingDialogReturnFocusRequester ?: FocusRequester())
    }
    val settingsTriggerFocusTarget = remember { FocusRequestTarget() }
    val speedTriggerFocusTarget = remember { FocusRequestTarget() }
    val volumeTriggerFocusTarget = remember { FocusRequestTarget() }
    val timerTriggerFocusTarget = remember { FocusRequestTarget() }
    val abTriggerFocusTarget = remember { FocusRequestTarget() }
    val removeMediaDialogReturnFocus = remember { FocusRequester() }
    val reenterExternalUrlFocusRequester = LocalReenterExternalUrlTriggerFocusRequester.current
    val keyboardOrTelevisionInput = rememberTelevisionOrKeyboardInput()
    val televisionUi = rememberTelevisionDevice()
    val tvOverscanHorizontal = rememberTelevisionOverscanHorizontal()
    val tvOverscanVertical = rememberTelevisionOverscanVertical()
    val layoutDirection = LocalLayoutDirection.current
    val appContext = LocalContext.current
    val touchExplorationActive = remember(ui.touchExplorationEnabled, appContext) {
        val manager = appContext.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
        ui.touchExplorationEnabled || manager?.isTouchExplorationEnabled == true
    }
    val gestureHintAllowed = isPlayerGestureHintAllowed(
        keyboardOrTelevisionInput = keyboardOrTelevisionInput,
        touchExplorationEnabled = touchExplorationActive,
        gestureHorizontalSeekEnabled = gestureHorizontalSeekEnabled,
        gestureDoubleTapSeekEnabled = gestureDoubleTapSeekEnabled,
        gestureLongPressSpeedEnabled = gestureLongPressSpeedEnabled,
    )
    var gestureHintVisible by remember { mutableStateOf(false) }
    var showRemoveCurrentMediaDialog by rememberSaveable(item.id, item.uri) {
        mutableStateOf(false)
    }
    // 在途移除与失败结果由 ViewModel 持有：旋转重建后继续显示进行中且不会重复发起请求。
    val removingCurrentMedia = mediaRemovalState.removingMediaId == item.id
    val removeCurrentMediaFailed = mediaRemovalState.failedMediaId == item.id && !removingCurrentMedia
    val isInternalMedia = item.id > 0L && !isExternalMediaId(item.id)
    LaunchedEffect(ui.playbackErrorCategory) {
        if (ui.playbackErrorCategory == null) {
            showRemoveCurrentMediaDialog = false
        }
    }
    val canRevealControlsByKey = !ui.isControlsLocked &&
        !ui.isEnded &&
        ui.playbackErrorCategory == null &&
        !isInPip
    val canHandlePlayerKeyboardShortcuts = keyboardOrTelevisionInput && canRevealControlsByKey
    val lastNonZeroVolume = remember { mutableFloatStateOf(VolumeGainPolicy.DEFAULT_LEVEL) }
    val canHandleRemoteMediaKeys = !ui.isControlsLocked &&
        ui.playbackErrorCategory == null &&
        !isInPip
    val anySheetVisible = ui.speedSheetVisible ||
        ui.volumeSheetVisible ||
        ui.timerSheetVisible ||
        ui.tracksSheetVisible ||
        ui.brightnessSheetVisible ||
        ui.queueSheetVisible ||
        ui.settingsSheetVisible
    // 底部弹层与标签弹层共享同一模态可见状态：统一驱动自动隐藏、系统栏、Snackbar、字幕安全区、HUD 与表面重建。
    val modalVisible = anySheetVisible || tagDialogVisible
    val surfaceHost = remember { PlayerSurfaceHost() }
    val centerPlayFocusTarget = if (isVideo) videoPlayPauseFocusTarget else audioPlayPauseFocusTarget
    val currentOnShowControlsByKey by rememberUpdatedState(onShowControlsByKey)
    val revealControlsWithFocus: () -> Unit = {
        currentOnShowControlsByKey()
    }
    LaunchedEffect(canRevealControlsByKey, ui.controlsVisible) {
        if (canRevealControlsByKey && !ui.controlsVisible) {
            requestFocusWithRetry(
                focusRequester = rootFocusRequester,
                isFocused = { rootHasFocus },
                tag = "PlayerScreenLayoutRoot",
                focusManager = focusManager,
            )
        }
    }
    val windowSize = rememberAppWindowSize()
    val isLandscape = windowSize.isLandscape
    val foldPosture = rememberPlayerFoldPosture()
    val tabletopControlsPlacement: (Float) -> TabletopCenterControlsPlacement = { measuredBottomBarHeightDp ->
        resolveTabletopCenterControlsPlacement(
            bottomPaneHeightDp = foldPosture.bottomPaneHeight.value,
            measuredBottomBarHeightDp = measuredBottomBarHeightDp,
            fallbackBottomBarHeightDp = AppPlayerLayout.bottomReserved.value,
            controlsHeightDp = AppPlayerLayout.primaryButtonSize.value,
            minGapDp = Spacing.s8.value,
            compactControlsHeightDp = AppPlayerLayout.compactCenterPrimaryButtonSize.value,
        )
    }
    SideEffect {
        val placement = if (!foldPosture.isTabletop || bottomControlsHeight.heightPx <= 0) {
            null
        } else {
            val density = screenDensity.density
            val measuredHeightDp = if (density > 0f) bottomControlsHeight.heightPx / density else 0f
            tabletopControlsPlacement(measuredHeightDp)
        }
        val fit = placement?.visible ?: true
        val compact = placement?.compact ?: false
        if (tabletopCenterControlsFit != fit) {
            tabletopCenterControlsFit = fit
        }
        if (tabletopCenterControlsCompact != compact) {
            tabletopCenterControlsCompact = compact
        }
    }
    val artworkSizeDp = ScreenLayoutPolicy.audioArtworkSizeDp(
        windowSize.widthDp,
        windowSize.heightDp,
    )
    val chromeAvailable = !ui.isControlsLocked &&
        !ui.isEnded &&
        ui.playbackErrorCategory == null &&
        !isInPip
    val controlsShown = chromeAvailable && (!isVideo || ui.controlsVisible)
    val videoControlsVisible = controlsShown
    // 返回手势进度只在绘制阶段读取，不触发整页重组。
    val controlsGestureModifier = Modifier.graphicsLayer {
        alpha = 1f - backHideControlsProgress().coerceIn(0f, 1f)
    }
    val terminalOverlayActive = !ui.isControlsLocked &&
        (ui.playbackErrorCategory != null || ui.isEnded)
    val controlsFocusModifier = Modifier.onFocusChanged { focusState ->
        ui.applyControlsHaveFocus(focusState.hasFocus)
    }
    LaunchedEffect(controlsShown) {
        if (!controlsShown) {
            ui.applyControlsHaveFocus(false)
        }
    }
    // 页面恢复（从设置等页面返回、重新组合）时递增代际，触发主播放键焦点重新落到可见控制。
    val lifecycleOwner = LocalLifecycleOwner.current
    var resumeFocusGeneration by remember { mutableStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        var initialResumeConsumed = initialPlayFocusRequested
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (initialResumeConsumed) {
                    resumeFocusGeneration++
                } else {
                    initialResumeConsumed = true
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val primaryFocusTracker = remember { PlayerPrimaryFocusTracker() }
    val requestPrimaryPlayFocus: suspend (String) -> Boolean = { tag ->
        val focused = requestFocusWithRetry(centerPlayFocusTarget, tag, focusManager)
        if (focused) ui.applyControlsHaveFocus(true)
        focused
    }
    // TV/键盘主播放键焦点：首次进入一次；遮罩关闭、控制层唤出、切集与页面恢复时重新聚焦可见控制。
    LaunchedEffect(
        keyboardOrTelevisionInput,
        controlsShown,
        modalVisible,
        terminalOverlayActive,
        item.id,
        resumeFocusGeneration,
        isVideo,
    ) {
        val reason = primaryFocusTracker.decide(
            keyboardOrTelevisionInput = keyboardOrTelevisionInput,
            controlsShown = controlsShown,
            anySheetVisible = modalVisible,
            overlayActive = terminalOverlayActive,
            itemId = item.id,
            resumeGeneration = resumeFocusGeneration,
            initialPreviouslyRequested = initialPlayFocusRequested,
        ) ?: return@LaunchedEffect
        if (!initialPlayFocusRequested) initialPlayFocusRequested = true
        requestPrimaryPlayFocus(
            if (isVideo) {
                "PlayerScreenLayoutVideoPrimary-${reason.name}"
            } else {
                "PlayerScreenLayoutAudioPrimary-${reason.name}"
            },
        )
    }
    // 触摸探索（TalkBack）开启时自动显示控制层，保证隐藏态也有可见操作入口。
    LaunchedEffect(ui.touchExplorationEnabled, canRevealControlsByKey, ui.controlsVisible) {
        if (ui.touchExplorationEnabled && canRevealControlsByKey && !ui.controlsVisible) {
            currentOnShowControlsByKey()
        }
    }
    // 仅当弹层实际从可见关闭时归还对应弹层触发焦点；触屏关闭同样消费，避免残留。
    var hadOpenSheet by remember { mutableStateOf(false) }
    var lastOpenSheet by remember { mutableStateOf<PlayerSheet?>(null) }
    var lastFocusItemId by remember { mutableStateOf(item.id) }
    val currentIsVideo by rememberUpdatedState(isVideo)
    LaunchedEffect(item.id, modalVisible, ui.activeSheet, keyboardOrTelevisionInput) {
        if (item.id != lastFocusItemId) {
            lastFocusItemId = item.id
            hadOpenSheet = false
            lastOpenSheet = null
            ui.clearSheetTriggerFocus()
            return@LaunchedEffect
        }
        // 标签弹层与设置弹层共享同一次焦点归还流程：标签弹层打开期间不得提前把焦点抢回主窗口。
        if (modalVisible) {
            hadOpenSheet = true
            ui.activeSheet?.let { lastOpenSheet = it }
            return@LaunchedEffect
        }
        if (!hadOpenSheet) {
            lastOpenSheet = null
            return@LaunchedEffect
        }
        hadOpenSheet = false
        val closedSheet = lastOpenSheet
        lastOpenSheet = null
        val triggerTarget = ui.consumeSheetTriggerFocus(closedSheet)
        if (!keyboardOrTelevisionInput) return@LaunchedEffect
        delay(InteractionTiming.SheetFocusReturnDelayMs)
        val focusedTrigger = triggerTarget != null &&
            requestFocusWithRetry(triggerTarget, "PlayerScreenLayoutTriggerFocus", focusManager)
        if (!focusedTrigger) {
            val videoMode = currentIsVideo
            requestFocusWithRetry(
                if (videoMode) videoPlayPauseFocusTarget else audioPlayPauseFocusTarget,
                if (videoMode) "PlayerScreenLayoutVideoPlay" else "PlayerScreenLayoutAudioPlay",
                focusManager,
            )
        }
    }
    // 所有弹层关闭后重建视频表面：ModalBottomSheet 独立 Dialog 销毁后 SurfaceView 偶发不上屏，
    // 表现为黑屏但音频继续；解绑并立即重绑同一 Player 不改变播放位置与播放状态。
    LaunchedEffect(isVideo, modalVisible, player) {
        if (surfaceHost.hadVisibleSheet && !modalVisible) {
            val playerView = surfaceHost.playerView
            if (playerView != null && playerView.player === player) {
                playerView.player = null
                playerView.player = player
            }
        }
        surfaceHost.hadVisibleSheet = modalVisible
    }
    val centerControlsVisible = videoControlsVisible &&
        !ui.isDraggingSeek &&
        !modalVisible &&
        ui.verticalMode == VerticalMode.NONE &&
        !ui.longPressHolding
    val context = LocalContext.current
    val resources = LocalResources.current
    val seekPreview = rememberSeekFramePreview(
        context = context,
        uri = item.uri,
        positionMs = { ui.displayedPositionMs() },
        active = ui.isDraggingSeek && isVideo,
        durationMs = ui.durationMs.takeIf { it > 0L } ?: item.durationMs,
        enabled = isVideo,
    )
    val timerEndOfCurrentLabel = stringResource(R.string.player_timer_end_of_current_short)
    val mutedHudLabel = stringResource(R.string.player_hud_muted)
    val showControlsLabel = stringResource(R.string.player_show_controls)
    val gestureHintSeparator = stringResource(R.string.player_gesture_hint_separator)
    val gestureHintDoubleTap = stringResource(R.string.player_gesture_hint_double_tap)
    val gestureHintHorizontalSeek = stringResource(R.string.player_gesture_hint_horizontal_seek)
    val gestureHintVerticalVideo = stringResource(R.string.player_gesture_hint_vertical_video)
    val gestureHintVerticalAudio = stringResource(R.string.player_gesture_hint_vertical_audio)
    val gestureHintLongPress = stringResource(R.string.player_gesture_hint_long_press)
    val gestureHintItemTexts = gestureHintItems(
        isVideo = isVideo,
        gestureHorizontalSeekEnabled = gestureHorizontalSeekEnabled,
        gestureDoubleTapSeekEnabled = gestureDoubleTapSeekEnabled,
        gestureLongPressSpeedEnabled = gestureLongPressSpeedEnabled,
    ).map { item ->
        when (item) {
            GestureHintItem.DOUBLE_TAP -> gestureHintDoubleTap
            GestureHintItem.HORIZONTAL_SEEK -> gestureHintHorizontalSeek
            GestureHintItem.VERTICAL_VIDEO -> gestureHintVerticalVideo
            GestureHintItem.VERTICAL_AUDIO -> gestureHintVerticalAudio
            GestureHintItem.LONG_PRESS_SPEED -> gestureHintLongPress
        }
    }
    val gestureHintText = gestureHintItemTexts.joinToString(gestureHintSeparator)
    val showGestureHint = gestureHintVisible &&
        gestureHintAllowed &&
        !isInPip &&
        !ui.isControlsLocked &&
        !ui.isEnded &&
        ui.playbackErrorCategory == null
    val gestureHintSlot: (@Composable () -> Unit)? = if (showGestureHint) {
        {
            GestureHintBanner(
                text = gestureHintText,
                items = gestureHintItemTexts,
                onDismiss = { gestureHintVisible = false },
            )
        }
    } else {
        null
    }
    val untitledMediaLabel = stringResource(R.string.player_untitled_media)
    val paneTitleText = stringResource(
        R.string.player_now_playing_format,
        resolvePlayerMediaTitle(item.title, item.fileName, untitledMediaLabel),
    )
    val videoControlBackground = Color.Transparent
    val baseContentIsolated = terminalOverlayActive || ui.isControlsLocked
    val incognitoBadgeVisible = incognitoActive &&
        !isInPip &&
        !ui.isControlsLocked &&
        !ui.isEnded &&
        ui.playbackErrorCategory == null
    val persistentTitleVisible = isVideo &&
        persistentChrome &&
        !isInPip &&
        !ui.isControlsLocked &&
        !ui.isEnded &&
        ui.playbackErrorCategory == null &&
        !ui.controlsVisible
    val badgePlacement = incognitoBadgePlacement(
        controlsShown = controlsShown,
        persistentTitleVisible = persistentTitleVisible,
    )
    LaunchedEffect(
        isVideo,
        item.id,
        gestureHintAllowed,
        ui.playbackErrorCategory,
    ) {
        if (ui.playbackErrorCategory == null) {
            val alreadyShown = withContext(Dispatchers.IO) {
                runCatching {
                    appContext.getSharedPreferences(GESTURE_HINT_PREFERENCES_NAME, 0)
                        .getBoolean(GESTURE_HINT_PREF_KEY, false)
                }.getOrDefault(false)
            }
            if (shouldShowGestureHint(
                    alreadyShown = alreadyShown,
                    keyboardOrTelevisionInput = keyboardOrTelevisionInput,
                    touchExplorationEnabled = touchExplorationActive,
                    gestureHorizontalSeekEnabled = gestureHorizontalSeekEnabled,
                    gestureDoubleTapSeekEnabled = gestureDoubleTapSeekEnabled,
                    gestureLongPressSpeedEnabled = gestureLongPressSpeedEnabled,
                )
            ) {
                gestureHintVisible = true
                withContext(Dispatchers.IO) {
                    runCatching {
                        appContext.getSharedPreferences(GESTURE_HINT_PREFERENCES_NAME, 0)
                            .edit()
                            .putBoolean(GESTURE_HINT_PREF_KEY, true)
                            .apply()
                    }
                }
            }
        }
    }
    LaunchedEffect(gestureHintVisible) {
        if (gestureHintVisible) {
            delay(InteractionTiming.GestureHintDurationMs)
            gestureHintVisible = false
        }
    }
    val queueRemovedMessage = if (queueUndo != null) {
        stringResource(R.string.player_queue_removed_format, queueUndo.item.title)
    } else {
        null
    }
    val undoActionLabel = stringResource(R.string.player_queue_undo_action)
    val captureShareActionLabel = stringResource(R.string.player_capture_share_action)
    val currentOnUndoQueueRemove by rememberUpdatedState(onUndoQueueRemove)
    val currentOnShareCapture by rememberUpdatedState(onShareCapture)
    val currentOnDismissCaptureResult by rememberUpdatedState(onDismissCaptureResult)
    var handledQueueUndo by remember { mutableStateOf<QueueUndo?>(null) }
    LaunchedEffect(captureResult) {
        val capture = captureResult ?: return@LaunchedEffect
        // 截图结果优先：抢占正在展示的队列撤销 Snackbar 并保证分享动作可被消费。
        snackbarHostState.currentSnackbarData?.dismiss()
        val shareable = capture.shareUri != null && currentOnShareCapture != null
        val result = snackbarHostState.showSnackbar(
            message = capture.message,
            actionLabel = if (shareable) captureShareActionLabel else null,
            duration = if (shareable) SnackbarDuration.Long else SnackbarDuration.Short,
        )
        if (shareable && result == SnackbarResult.ActionPerformed) {
            currentOnShareCapture?.invoke()
        }
        currentOnDismissCaptureResult()
    }
    LaunchedEffect(queueUndo, captureResult) {
        val undo = queueUndo ?: return@LaunchedEffect
        val decision = decidePlayerSnackbar(
            hasPendingCapture = captureResult != null,
            pendingQueueUndoKey = undo,
            handledQueueUndoKey = handledQueueUndo,
        )
        if (decision != PlayerSnackbarDecision.SHOW_QUEUE_UNDO) return@LaunchedEffect
        val message = queueRemovedMessage ?: return@LaunchedEffect
        handledQueueUndo = undo
        val result = snackbarHostState.showSnackbar(
            message = message,
            actionLabel = undoActionLabel,
            duration = SnackbarDuration.Long,
        )
        if (result == SnackbarResult.ActionPerformed) {
            currentOnUndoQueueRemove?.invoke()
        }
    }

    val centerControlsContent: @Composable (Color, Color, Boolean) -> Unit = { controlBackground, foreground, primaryOnly ->
        PlayerCenterControls(
            isPlaying = ui.playWhenReady,
            hasPrevious = state.hasPrevious,
            hasNext = state.hasNext,
            stepMs = seekStepMs,
            onPrevious = actions.goPrevious,
            onRewind = { actions.seekTo(player.currentPosition - seekStepMs, -seekStepMs) },
            onTogglePlayPause = actions.togglePlayPause,
            onForward = { actions.seekTo(player.currentPosition + seekStepMs, seekStepMs) },
            onNext = actions.goNext,
            controlBackground = controlBackground,
            foreground = foreground,
            modifier = controlsFocusModifier,
            primaryButtonModifier = audioPlayPauseFocusTarget.modifier(),
            primaryOnly = primaryOnly,
        )
    }
    val bottomControlsContent: @Composable (Modifier, Boolean) -> Unit = { controlModifier, darkOverlay ->
        PlayerBottomControlsLive(
            positionMs = { ui.displayedPositionMs() },
            bufferedPositionMs = { ui.bufferedPositionMs },
            durationMs = { ui.durationMs },
            timerLabel = {
                sleepTimerRemainingTextState.value ?: if (SleepTimerPolicy.isEndOfCurrent(sleepTimerState)) {
                    timerEndOfCurrentLabel
                } else {
                    null
                }
            },
            speed = { itemUi.speed },
            volumeLevel = { ui.volumeLevel },
            isScrubbing = ui.isDraggingSeek,
            onScrubStart = { fraction ->
                ui.beginScrubSeek((fraction * ui.durationMs.coerceAtLeast(0L)).toLong())
                actions.touchControls()
            },
            onScrub = { fraction ->
                ui.updateDragSeekPosition((fraction * ui.durationMs.coerceAtLeast(0L)).toLong())
            },
            onScrubEnd = {
                if (ui.durationMs > 0L) {
                    val target = ui.dragSeekPositionMs.coerceIn(0L, ui.durationMs)
                    player.seekTo(target)
                    ui.setCurrentPosition(target)
                }
                ui.stopSeekDrag()
                actions.touchControls()
            },
            onScrubCancel = {
                ui.cancelSeekDrag()
                actions.touchControls()
            },
            onSpeedClick = {
                ui.recordSheetTriggerFocus(PlayerSheet.SPEED, speedTriggerFocusTarget)
                actions.openSpeedSheet()
            },
            onVolumeClick = {
                ui.recordSheetTriggerFocus(PlayerSheet.VOLUME, volumeTriggerFocusTarget)
                actions.openVolumeSheet()
            },
            onTimerClick = {
                ui.recordSheetTriggerFocus(PlayerSheet.TIMER, timerTriggerFocusTarget)
                actions.openTimerSheet()
            },
            onLockClick = actions.toggleControlsLock,
            modifier = controlModifier,
            darkOverlay = darkOverlay,
            hapticsEnabled = hapticsEnabled,
            onAccessibilitySeek = { fraction ->
                if (ui.durationMs > 0L) {
                    val target = (fraction * ui.durationMs).toLong().coerceIn(0L, ui.durationMs)
                    player.seekTo(target)
                    ui.setCurrentPosition(target)
                    actions.touchControls()
                }
            },
            scrubPreview = seekPreview,
            upFocusRequester = centerPlayFocusTarget.requester,
            keyboardSeekStepMs = seekStepMs,
            abRepeatState = itemUi.abRepeatState,
            abRepeatEnabled = abRepeatEnabled,
            onAbClick = {
                ui.recordSheetTriggerFocus(PlayerSheet.SETTINGS, abTriggerFocusTarget)
                actions.openSettingsSheet()
            },
            speedTriggerModifier = speedTriggerFocusTarget.modifier(),
            volumeTriggerModifier = volumeTriggerFocusTarget.modifier(),
            timerTriggerModifier = timerTriggerFocusTarget.modifier(),
            abTriggerModifier = abTriggerFocusTarget.modifier(),
        )
    }

    val handlePlayerKeyboardShortcut: (PlayerKeyboardShortcut) -> Unit = { shortcut ->
        when (shortcut) {
            PlayerKeyboardShortcut.TOGGLE_PLAY_PAUSE -> {
                actions.togglePlayPause()
                val isPlayingNow = ui.playWhenReady
                actions.showHud(
                    PlayerHud(
                        icon = if (isPlayingNow) AppIcons.PlayArrow else AppIcons.Pause,
                        text = resources.getString(
                            if (isPlayingNow) {
                                R.string.player_hud_playing
                            } else {
                                R.string.player_hud_paused
                            },
                        ),
                    ),
                )
                actions.touchControls()
            }
            PlayerKeyboardShortcut.SEEK_BACKWARD -> {
                actions.seekTo(player.currentPosition - seekStepMs, -seekStepMs)
                actions.touchControls()
            }
            PlayerKeyboardShortcut.SEEK_FORWARD -> {
                actions.seekTo(player.currentPosition + seekStepMs, seekStepMs)
                actions.touchControls()
            }
            PlayerKeyboardShortcut.VOLUME_UP,
            PlayerKeyboardShortcut.VOLUME_DOWN,
            -> {
                val current = ui.volumeLevel
                if (current > 0f) lastNonZeroVolume.floatValue = current
                val target = adjustKeyboardVolume(
                    currentLevel = current,
                    increase = shortcut == PlayerKeyboardShortcut.VOLUME_UP,
                )
                actions.onVolumeLevelChange(target)
                actions.onVolumeCommit(target)
                val muted = target <= 0f
                actions.showHud(
                    PlayerHud(
                        icon = if (muted) AppIcons.VolumeX else AppIcons.VolumeUp,
                        text = if (muted) {
                            mutedHudLabel
                        } else {
                            resources.getString(
                                R.string.player_hud_volume,
                                VolumeGainPolicy.percentLabel(target),
                            )
                        },
                        levelFraction = target / VolumeGainPolicy.MAX_LEVEL,
                    ),
                )
                actions.touchControls()
            }
            PlayerKeyboardShortcut.BRIGHTNESS_UP,
            PlayerKeyboardShortcut.BRIGHTNESS_DOWN,
            -> {
                val target = adjustKeyboardBrightness(
                    currentBrightness = ui.brightnessValue,
                    increase = shortcut == PlayerKeyboardShortcut.BRIGHTNESS_UP,
                )
                actions.onBrightnessChange(target)
                actions.showHud(
                    PlayerHud(
                        icon = AppIcons.WbSunny,
                        text = formatBrightnessPercent(target),
                        levelFraction = target,
                    ),
                )
                actions.touchControls()
            }
            PlayerKeyboardShortcut.TOGGLE_FULLSCREEN -> {
                actions.toggleFullscreenOrientation(isLandscape)
            }
            PlayerKeyboardShortcut.TOGGLE_MUTE -> {
                val current = ui.volumeLevel
                if (current > 0f) lastNonZeroVolume.floatValue = current
                val target = resolveMuteToggleVolume(
                    currentLevel = current,
                    lastNonZeroLevel = lastNonZeroVolume.floatValue,
                )
                actions.onVolumeLevelChange(target)
                actions.onVolumeCommit(target)
                val muted = target <= 0f
                actions.showHud(
                    PlayerHud(
                        icon = if (muted) AppIcons.VolumeX else AppIcons.VolumeUp,
                        text = if (muted) {
                            mutedHudLabel
                        } else {
                            resources.getString(
                                R.string.player_hud_volume,
                                VolumeGainPolicy.percentLabel(target),
                            )
                        },
                        levelFraction = target / VolumeGainPolicy.MAX_LEVEL,
                    ),
                )
                actions.touchControls()
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isVideo) Color.Black else appColors.background)
            .semantics { paneTitle = paneTitleText }
            .onPreviewKeyEvent { event ->
                val keyboardShortcut = if (
                    event.type == KeyEventType.KeyDown &&
                    canHandlePlayerKeyboardShortcuts &&
                    !modalVisible
                ) {
                    resolvePlayerKeyboardShortcut(
                        key = event.key,
                        isShiftPressed = event.isShiftPressed,
                        isCtrlPressed = event.isCtrlPressed,
                        isAltPressed = event.isAltPressed,
                        isMetaPressed = event.isMetaPressed,
                    )
                } else {
                    null
                }
                when {
                    canHandleRemoteMediaKeys &&
                        event.type == KeyEventType.KeyDown &&
                        event.key.isRemoteMediaKey() -> {
                        when (event.key) {
                            Key.MediaPlayPause -> {
                                actions.togglePlayPause()
                                onShowControlsByKey()
                            }
                            Key.MediaPlay -> {
                                if (ui.isEnded ||
                                    player.playbackState == Player.STATE_ENDED ||
                                    !player.playWhenReady
                                ) {
                                    actions.togglePlayPause()
                                }
                                onShowControlsByKey()
                            }
                            Key.MediaPause -> {
                                if (player.playWhenReady) actions.togglePlayPause()
                                onShowControlsByKey()
                            }
                            Key.MediaNext -> {
                                if (state.hasNext) actions.goNext()
                                onShowControlsByKey()
                            }
                            Key.MediaPrevious -> {
                                if (state.hasPrevious) actions.goPrevious()
                                onShowControlsByKey()
                            }
                            Key.MediaFastForward -> {
                                actions.seekTo(player.currentPosition + seekStepMs, seekStepMs)
                                onShowControlsByKey()
                            }
                            Key.MediaRewind -> {
                                actions.seekTo(player.currentPosition - seekStepMs, -seekStepMs)
                                onShowControlsByKey()
                            }
                            Key.Info, Key.Menu -> {
                                if (ui.controlsVisible) {
                                    actions.openSettingsSheet()
                                } else {
                                    onShowControlsByKey()
                                }
                            }
                            else -> Unit
                        }
                        true
                    }
                    canHandleRemoteMediaKeys &&
                        event.type == KeyEventType.KeyUp &&
                        event.key.isRemoteMediaKey() -> true
                    event.type == KeyEventType.KeyDown &&
                        canRevealControlsByKey &&
                        !ui.controlsVisible &&
                        (event.key == Key.DirectionLeft || event.key == Key.DirectionRight) -> {
                        val delta = hiddenControlsSeekDeltaMs(
                            isDirectionLeft = event.key == Key.DirectionLeft,
                            isRtl = layoutDirection == LayoutDirection.Rtl,
                            seekStepMs = seekStepMs,
                        ) ?: 0L
                        actions.seekTo(player.currentPosition + delta, delta)
                        revealControlsWithFocus()
                        true
                    }
                    event.type == KeyEventType.KeyDown &&
                        canHandlePlayerKeyboardShortcuts &&
                        !modalVisible &&
                        !televisionUi &&
                        !ui.controlsVisible &&
                        keyboardShortcut != null &&
                        shouldPreemptControlReveal(
                            shortcut = keyboardShortcut,
                            key = event.key,
                            controlsVisible = ui.controlsVisible,
                            isTelevision = televisionUi,
                        ) &&
                        shouldHandlePlayerKeyboardShortcut(
                            shortcut = keyboardShortcut,
                            rootHasFocus = rootHasFocus,
                            controlsVisible = ui.controlsVisible,
                            isVideo = isVideo,
                        ) -> {
                        handlePlayerKeyboardShortcut(keyboardShortcut)
                        true
                    }
                    event.type == KeyEventType.KeyDown &&
                        canRevealControlsByKey &&
                        !ui.controlsVisible &&
                        isControlRevealKey(event.key) -> {
                        revealControlsWithFocus()
                        true
                    }
                    event.type == KeyEventType.KeyDown &&
                        canRevealControlsByKey &&
                        ui.controlsVisible &&
                        rootHasFocus &&
                        event.key.isConfirmKey() -> {
                        actions.togglePlayPause()
                        actions.touchControls()
                        true
                    }
                    event.type == KeyEventType.KeyDown &&
                        canHandlePlayerKeyboardShortcuts &&
                        !modalVisible &&
                        keyboardShortcut != null &&
                        shouldHandlePlayerKeyboardShortcut(
                            shortcut = keyboardShortcut,
                            rootHasFocus = rootHasFocus,
                            controlsVisible = ui.controlsVisible,
                            isVideo = isVideo,
                        ) -> {
                        handlePlayerKeyboardShortcut(keyboardShortcut)
                        true
                    }
                    else -> false
                }
            }
            .focusRequester(rootFocusRequester)
            .onFocusChanged { focusState -> rootHasFocus = focusState.isFocused }
            .focusable(
                interactionSource = remember { MutableInteractionSource() },
                enabled = isPlayerRootFocusable(terminalOverlayActive),
            ),
    ) box@{
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(
                    if (baseContentIsolated) {
                        Modifier.clearAndSetSemantics { invisibleToUser() }
                    } else {
                        Modifier
                    },
                )
                .then(
                    if (ui.isControlsLocked) {
                        Modifier.pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    awaitPointerEvent(PointerEventPass.Initial).changes.forEach { change ->
                                        change.consume()
                                    }
                                }
                            }
                        }
                    } else {
                        Modifier
                    },
                ),
        ) {
            if (isVideo) {
                val videoViewportHeight = if (foldPosture.isTabletop) {
                    foldPosture.topPaneHeight
                } else {
                    this@box.maxHeight
                }
                val rootAspectRatio = if (this@box.maxWidth.value > 0f && videoViewportHeight.value > 0f) {
                    this@box.maxWidth.value / videoViewportHeight.value
                } else {
                    null
                }
                VideoSurfaceLayer(
                    player = player,
                    shouldKeepScreenOn = shouldKeepScreenOn,
                    resizeMode = PlayerResizeModes[ui.resizeIndex].first,
                    subtitleStyle = subtitleStyle,
                    viewAspectRatio = rootAspectRatio,
                    viewHeight = videoViewportHeight,
                    subtitleSafeArea = subtitleSafeArea,
                    controlsVisible = videoControlsVisible,
                    sheetVisible = modalVisible,
                    videoAspectRatio = videoAspectRatio,
                    surfaceHost = surfaceHost,
                    onPlayerViewAvailable = onPlayerViewAvailable,
                    topPaneHeight = if (foldPosture.isTabletop) foldPosture.topPaneHeight else null,
                    controlsAlphaProvider = backHideControlsProgress,
                )
            }

            PlayerGestureHost(
                player = player,
                ui = ui,
                itemUi = itemUi,
                actions = actions,
                settingsRepository = settingsRepository,
                haptic = haptic,
                seekStepMs = seekStepMs,
                isVideo = isVideo,
                enabled = !ui.touchExplorationEnabled &&
                    !isInPip &&
                    !ui.isEnded &&
                    !ui.isControlsLocked &&
                    ui.playbackErrorCategory == null,
                gestureHorizontalSeekEnabled = gestureHorizontalSeekEnabled,
                gestureDoubleTapSeekEnabled = gestureDoubleTapSeekEnabled,
                gestureLongPressSpeedEnabled = gestureLongPressSpeedEnabled,
                hapticsEnabled = hapticsEnabled,
                longPressSpeed = longPressSpeed,
                modifier = Modifier.matchParentSize(),
            )

            if (!isVideo) {
                AudioPlayerLayout(
                    item = item,
                    artworkSizeDp = artworkSizeDp,
                    isLandscape = isLandscape,
                    controlsShown = controlsShown,
                    tabletopControlsPlacement = tabletopControlsPlacement,
                    centerControls = { primaryOnly ->
                        centerControlsContent(appColors.surfaceElevated, appColors.textPrimary, primaryOnly)
                    },
                    bottomControls = { bottomControlsContent(controlsFocusModifier, false) },
                    lyricsLines = lyricsLines,
                    lyricsPositionProvider = { ui.displayedPositionMs() },
                    onOpenDirectory = if (
                        isAudioOpenDirectoryEnabled(
                            isExternalMedia = isExternalMediaId(item.id),
                            isControlsLocked = ui.isControlsLocked,
                            terminalOverlayActive = terminalOverlayActive,
                        )
                    ) {
                        { actions.onOpenDirectory(item.folderId, item.parentPath) }
                    } else {
                        null
                    },
                )
            }

            if (isVideo && canRevealControlsByKey && !ui.controlsVisible) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .semantics {
                            role = Role.Button
                            contentDescription = showControlsLabel
                            onClick(label = showControlsLabel) {
                                onShowControlsByKey()
                                true
                            }
                        },
                )
            }

            BufferingOverlayHost(
                ui = ui,
                isVideo = isVideo,
                isInPip = isInPip,
                tabletopTopPaneHeight = if (foldPosture.isTabletop) foldPosture.topPaneHeight else null,
            )

            AnimatedVisibility(
                visible = !isInPip && !ui.isControlsLocked && ui.longPressHolding,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(appTopSafeInsets())
                    .padding(top = AppPlayerLayout.topControlsClearance + tvOverscanVertical),
                enter = fadeIn(tween(MotionDuration.Micro, easing = MotionEasing.EmphasizedDecelerate)),
                exit = fadeOut(tween(MotionDuration.Standard, easing = MotionEasing.EmphasizedAccelerate)),
            ) {
                LongPressSpeedBanner(longPressSpeed = longPressSpeed)
            }

            PlayerTopBarOverlay(
                item = item,
                downFocusRequester = if (controlsShown) centerPlayFocusTarget.requester else null,
                isVideo = isVideo,
                controlsVisible = controlsShown,
                hasPlaybackError = ui.playbackErrorCategory != null,
                incognitoActive = incognitoActive,
                isInPip = isInPip,
                isEnded = ui.isEnded,
                actions = actions,
                onSettingsClick = {
                    ui.recordSheetTriggerFocus(PlayerSheet.SETTINGS, settingsTriggerFocusTarget)
                    actions.openSettingsSheet()
                },
                settingsTriggerModifier = settingsTriggerFocusTarget.modifier().then(
                    if (tagDialogReturnFocusRequester != null) {
                        Modifier.focusRequester(tagDialogReturnFocusRequester)
                    } else {
                        Modifier
                    },
                ),
                isLocked = ui.isControlsLocked,
                isLandscape = isLandscape,
                modifier = controlsFocusModifier.then(controlsGestureModifier),
                gestureHint = gestureHintSlot,
            )

            if (incognitoBadgeVisible &&
                badgePlacement == IncognitoBadgePlacement.STANDALONE
            ) {
                IncognitoBadgeHost(
                    incognitoActive = true,
                    isVideo = isVideo,
                    actions = actions,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .windowInsetsPadding(appTopSafeInsets())
                        .padding(
                            start = Spacing.s12 + tvOverscanHorizontal,
                            top = Spacing.s8 + tvOverscanVertical,
                        ),
                )
            }

            if (isVideo) {
                AnimatedVisibility(
                    visible = centerControlsVisible && tabletopCenterControlsFit,
                    modifier = if (isLandscape && !foldPosture.isTabletop) {
                        Modifier.align(Alignment.Center).then(controlsGestureModifier)
                    } else {
                        Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .offset {
                                val measuredBottomBarHeightDp = with(screenDensity) {
                                    bottomControlsHeight.heightPx.toDp().value
                                }
                                val baseBottomPaddingDp = portraitCenterControlsBottomPaddingDp(
                                    measuredBottomBarHeightDp = measuredBottomBarHeightDp,
                                    fallbackDp = AppPlayerLayout.bottomReserved.value,
                                    minGapDp = Spacing.s16.value,
                                )
                                val bottomPaddingDp = if (foldPosture.isTabletop) {
                                    tabletopControlsPlacement(measuredBottomBarHeightDp).bottomPaddingDp
                                } else {
                                    baseBottomPaddingDp
                                }
                                IntOffset(
                                    x = 0,
                                    y = -with(screenDensity) { bottomPaddingDp.dp.roundToPx() },
                                )
                            }
                            .then(controlsGestureModifier)
                    },
                    enter = fadeIn(tween(MotionDuration.Standard, easing = MotionEasing.EmphasizedDecelerate)) +
                        scaleIn(
                            tween(MotionDuration.Comfortable, easing = MotionEasing.EmphasizedDecelerate),
                            initialScale = 0.92f,
                        ),
                    exit = fadeOut(tween(MotionDuration.Fast, easing = MotionEasing.EmphasizedAccelerate)) +
                        scaleOut(
                            tween(MotionDuration.Fast, easing = MotionEasing.EmphasizedAccelerate),
                            targetScale = 0.94f,
                        ),
                ) {
                    PlayerCenterControls(
                        isPlaying = ui.playWhenReady,
                        hasPrevious = state.hasPrevious,
                        hasNext = state.hasNext,
                        stepMs = seekStepMs,
                        onPrevious = actions.goPrevious,
                        onRewind = { actions.seekTo(player.currentPosition - seekStepMs, -seekStepMs) },
                        onTogglePlayPause = actions.togglePlayPause,
                        onForward = { actions.seekTo(player.currentPosition + seekStepMs, seekStepMs) },
                        onNext = actions.goNext,
                        controlBackground = Color.Transparent,
                        foreground = MediaOverlayTokens.OverlayTextPrimary,
                        transparentBackground = true,
                        modifier = controlsFocusModifier,
                        primaryButtonModifier = videoPlayPauseFocusTarget.modifier(),
                        primaryOnly = foldPosture.isTabletop && tabletopCenterControlsCompact,
                    )
                }

                AnimatedVisibility(
                    visible = videoControlsVisible,
                    modifier = Modifier.align(Alignment.BottomCenter).then(controlsGestureModifier),
                    enter = fadeIn(tween(MotionDuration.Comfortable, easing = MotionEasing.EmphasizedDecelerate)),
                    exit = fadeOut(tween(MotionDuration.Standard, easing = MotionEasing.EmphasizedAccelerate)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(overlayScrimBrush(MediaOverlayTokens.BottomBarScrimStops))
                            .windowInsetsPadding(
                                WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal),
                            )
                            .navigationBarsPadding()
                            .onSizeChanged { size ->
                                subtitleSafeArea.updateControlsHeight(size.height)
                                bottomControlsHeight.heightPx = size.height
                                if (foldPosture.isTabletop) {
                                    val density = screenDensity.density
                                    val measuredHeightDp = if (density > 0f) {
                                        size.height / density
                                    } else {
                                        0f
                                    }
                                    val placement = tabletopControlsPlacement(measuredHeightDp)
                                    if (tabletopCenterControlsFit != placement.visible) {
                                        tabletopCenterControlsFit = placement.visible
                                    }
                                    if (tabletopCenterControlsCompact != placement.compact) {
                                        tabletopCenterControlsCompact = placement.compact
                                    }
                                }
                            },
                    ) {
                        bottomControlsContent(controlsFocusModifier, true)
                    }
                }
            }

            if (isVideo &&
                persistentChrome &&
                !isInPip &&
                !ui.isControlsLocked &&
                !ui.isEnded &&
                ui.playbackErrorCategory == null
            ) {
                PersistentChromeHost(
                    item = item,
                    ui = ui,
                    incognitoBadge = {
                        IncognitoBadgeHost(
                            incognitoActive = incognitoActive,
                            isVideo = true,
                            actions = actions,
                            modifier = Modifier.padding(top = Spacing.s8),
                        )
                    },
                )
            }

            if (isVideo && !isInPip) {
                SubtitleCueSemanticsHost(player = player)
            }

            PlayerHudOverlay(
                ui = ui,
                isInPip = isInPip,
                suppressed = modalVisible,
            )

            if (
                shouldShowRecordingIndicator(
                    isRecording = isRecording,
                    isInPip = isInPip,
                    terminalOverlayActive = terminalOverlayActive,
                )
            ) {
                RecordingIndicator(
                    onStopRecording = onStopRecording,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .windowInsetsPadding(appTopSafeInsets())
                        .padding(
                            top = AppPlayerLayout.recordingIndicatorTop + tvOverscanVertical,
                            end = AppSpacing.screenHorizontal + tvOverscanHorizontal,
                        ),
                )
            }

            if (!isInPip && !modalVisible) {
                AppSnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = AppPlayerLayout.snackbarBottomClearance + tvOverscanVertical),
                )
            }

            SheetFeedbackOverlay(
                ui = ui,
                sheetVisible = anySheetVisible,
                isInPip = isInPip,
            )
        }

        AnimatedVisibility(
            visible = !isInPip && !ui.isControlsLocked && ui.isEnded && ui.playbackErrorCategory == null,
            enter = fadeIn(tween(MotionDuration.Entrance, easing = MotionEasing.EmphasizedDecelerate)),
            exit = fadeOut(tween(MotionDuration.Standard, easing = MotionEasing.EmphasizedAccelerate)),
        ) {
            EndedOverlay(
                item = item,
                hasNext = state.hasNext && !ui.endedBySleepTimer,
                onReplay = actions.replayCurrent,
                onNext = actions.goNext,
                onBack = actions.onBack,
            )
        }

        ui.playbackErrorCategory?.let { category ->
            AnimatedVisibility(
                visible = !isInPip && !ui.isControlsLocked,
                enter = fadeIn(tween(MotionDuration.Entrance, easing = MotionEasing.EmphasizedDecelerate)),
                exit = fadeOut(tween(MotionDuration.Standard, easing = MotionEasing.EmphasizedAccelerate)),
            ) {
                ErrorOverlay(
                    message = stringResource(playbackErrorMessageRes(category)),
                    onBack = actions.onBack,
                    onRetry = actions.retryCurrent,
                    onNext = if (state.hasNext) actions.goNext else null,
                    detail = ui.playbackErrorDetail,
                    category = category,
                    onReenterExternalUrl = onReenterExternalUrl,
                    onOpenDirectory = if (isInternalMedia) {
                        { actions.onOpenDirectory(item.folderId, item.parentPath) }
                    } else {
                        null
                    },
                    onRemoveFromLibrary = if (
                        shouldOfferRemoveFromLibrary(category, isInternalMedia) &&
                        onRemoveCurrentMedia != null
                    ) {
                        {
                            onClearMediaRemovalFailure()
                            showRemoveCurrentMediaDialog = true
                        }
                    } else {
                        null
                    },
                    removeActionFocusRequester = removeMediaDialogReturnFocus,
                    reenterUrlActionFocusRequester = reenterExternalUrlFocusRequester,
                )
            }
        }
        val removeCurrentMediaAction = onRemoveCurrentMedia
        if (showRemoveCurrentMediaDialog && removeCurrentMediaAction != null && ui.playbackErrorCategory != null) {
            RemoveCurrentMediaDialog(
                errorMessage = if (removeCurrentMediaFailed) {
                    stringResource(R.string.player_error_remove_failed)
                } else {
                    null
                },
                onConfirm = {
                    if (!removingCurrentMedia) {
                        removeCurrentMediaAction()
                    }
                },
                onDismiss = {
                    if (!removingCurrentMedia) {
                        onClearMediaRemovalFailure()
                        showRemoveCurrentMediaDialog = false
                    }
                },
                returnFocusRequester = removeMediaDialogReturnFocus,
                removing = removingCurrentMedia,
            )
        }

        PlayerLockOverlay(
            locked = ui.isControlsLocked,
            unlockOverlayVisible = ui.lockOverlayVisible,
            touchExplorationEnabled = ui.touchExplorationEnabled,
            lockOverlayRevision = ui.lockOverlayRevision,
            onTapLockedScreen = actions.showLockUnlockOverlay,
            onHideUnlockOverlay = actions.hideLockUnlockOverlay,
            onUnlock = { actions.unlockControls() },
        )

        LiveAnnouncementNode(
            message = liveAnnouncement,
            revision = liveAnnouncementRevision,
        )
    }
}

@Composable
private fun SheetFeedbackOverlay(
    ui: PlayerScreenState,
    sheetVisible: Boolean,
    isInPip: Boolean,
) {
    if (!sheetVisible || isInPip) return
    val hud = ui.hud
    if (ui.hudVisible && hud != null) {
        SheetHudDialog(hud = hud, revision = ui.hudRevision)
    }
}

@Composable
private fun SheetHudDialog(
    hud: PlayerHud,
    revision: Int,
) {
    val density = LocalDensity.current
    val verticalOffsetPx = with(density) { Spacing.s112.roundToPx() }
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
        ),
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            dialogWindow?.apply {
                clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                addFlags(
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                )
                setDimAmount(0f)
                setLayout(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                )
                val params = attributes
                params.gravity = Gravity.CENTER
                params.y = -verticalOffsetPx
                attributes = params
            }
        }
        Box(contentAlignment = Alignment.Center) {
            key(revision) {
                PlayerHudPill(hud = hud)
            }
        }
    }
}

@Composable
private fun BoxScope.VideoControlsScrim(
    visible: Boolean,
    alphaProvider: () -> Float = { 1f },
) {
    AnimatedVisibility(
        visible = visible,
        modifier = Modifier.matchParentSize(),
        enter = fadeIn(tween(MotionDuration.Comfortable, easing = MotionEasing.EmphasizedDecelerate)),
        exit = fadeOut(tween(MotionDuration.Standard, easing = MotionEasing.EmphasizedAccelerate)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MediaOverlayTokens.ControlOverlayDim)
                .graphicsLayer { alpha = alphaProvider().coerceIn(0f, 1f) },
        )
    }
}

@Composable
private fun BoxScope.VideoSurfaceLayer(
    player: Player,
    shouldKeepScreenOn: Boolean,
    resizeMode: Int,
    subtitleStyle: ResolvedSubtitleStyle,
    viewAspectRatio: Float?,
    viewHeight: Dp,
    subtitleSafeArea: SubtitleSafeAreaController,
    controlsVisible: Boolean,
    sheetVisible: Boolean,
    videoAspectRatio: Float?,
    surfaceHost: PlayerSurfaceHost,
    onPlayerViewAvailable: (PlayerView?) -> Unit,
    topPaneHeight: Dp? = null,
    controlsAlphaProvider: () -> Float = { 1f },
) {
    val density = LocalDensity.current
    val viewHeightPx = with(density) { viewHeight.toPx() }
    // 底部控制层高度以非快照字段由布局回调直接刷新字幕视图，避免首帧状态回写引发字幕跳动。
    SideEffect {
        subtitleSafeArea.updateInputs(
            positionFraction = subtitleStyle.position.bottomPaddingFraction,
            controlsVisible = controlsVisible,
            sheetVisible = sheetVisible,
            resizeMode = resizeMode,
            videoAspectRatio = videoAspectRatio,
            viewAspectRatio = viewAspectRatio,
            viewHeightPx = viewHeightPx,
            controlsOverlapVideo = topPaneHeight == null,
        )
    }
    val surfaceBoxModifier = if (topPaneHeight != null) {
        Modifier
            .fillMaxWidth()
            .height(topPaneHeight)
    } else {
        Modifier.matchParentSize()
    }
    Box(modifier = surfaceBoxModifier) {
        PlayerVideoSurface(
            player = player,
            shouldKeepScreenOn = shouldKeepScreenOn,
            resizeMode = resizeMode,
            subtitleStyle = subtitleStyle,
            subtitleSafeArea = subtitleSafeArea,
            surfaceHost = surfaceHost,
            onPlayerViewAvailable = onPlayerViewAvailable,
        )
    }
    VideoControlsScrim(visible = controlsVisible, alphaProvider = controlsAlphaProvider)
}

@Composable
private fun BoxScope.SubtitleCueSemanticsHost(player: Player) {
    var subtitleText by remember { mutableStateOf("") }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onCues(cueGroup: CueGroup) {
                subtitleText = cueGroup.cues
                    .mapNotNull { cue -> cue.text?.toString()?.trim()?.takeIf { it.isNotEmpty() } }
                    .joinToString("\n")
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    if (subtitleText.isNotEmpty()) {
        SubtitleSemanticsNode(subtitleText = subtitleText)
    }
}

@Composable
private fun BoxScope.BufferingOverlayHost(
    ui: PlayerScreenState,
    isVideo: Boolean,
    isInPip: Boolean,
    tabletopTopPaneHeight: Dp? = null,
) {
    if (isInPip || ui.isEnded || ui.playbackErrorCategory != null || !ui.isBuffering) return
    BufferingOverlay(isVideo = isVideo, tabletopTopPaneHeight = tabletopTopPaneHeight)
}

@Composable
private fun BoxScope.SubtitleSemanticsNode(subtitleText: String) {
    Box(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .size(AppComponentTokens.SemanticsAnchorSize)
            .semantics {
                contentDescription = subtitleText
                liveRegion = LiveRegionMode.Polite
            },
    )
}

@Composable
private fun BoxScope.LiveAnnouncementNode(message: String, revision: Int) {
    if (message.isEmpty()) return
    key(revision) {
        Box(
            modifier = Modifier
                .size(AppComponentTokens.SemanticsAnchorSize)
                .semantics {
                    contentDescription = message
                    liveRegion = LiveRegionMode.Polite
                },
        )
    }
}

@Composable
private fun BoxScope.PersistentChromeHost(
    item: MediaItemEntity,
    ui: PlayerScreenState,
    incognitoBadge: @Composable () -> Unit = {},
) {
    PersistentTitleOverlay(item = item, ui = ui, incognitoBadge = incognitoBadge)
    PersistentProgressBar(ui = ui)
}

@Composable
private fun BoxScope.BufferingOverlay(
    isVideo: Boolean,
    tabletopTopPaneHeight: Dp? = null,
) {
    val bufferingLabel = stringResource(R.string.player_buffering)
    val placementModifier = if (tabletopTopPaneHeight != null) {
        Modifier
            .align(Alignment.TopCenter)
            .padding(
                top = ((tabletopTopPaneHeight - AppPlayerLayout.bufferingIndicatorSize) / 2f)
                    .coerceAtLeast(Spacing.none),
            )
    } else {
        Modifier.align(Alignment.Center)
    }
    AppSpinner(
        modifier = placementModifier
            .semantics {
                contentDescription = bufferingLabel
                liveRegion = LiveRegionMode.Polite
            },
        size = AppPlayerLayout.bufferingIndicatorSize,
        strokeWidth = AppComponentTokens.SpinnerLargeStroke,
        color = if (isVideo) MediaOverlayTokens.OverlayTextPrimary else appColors.textPrimary,
    )
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun PlayerVideoSurface(
    player: Player,
    shouldKeepScreenOn: Boolean,
    resizeMode: Int,
    subtitleStyle: ResolvedSubtitleStyle,
    subtitleSafeArea: SubtitleSafeAreaController,
    surfaceHost: PlayerSurfaceHost,
    onPlayerViewAvailable: (PlayerView?) -> Unit,
) {
    val currentOnPlayerViewAvailable by rememberUpdatedState(onPlayerViewAvailable)
    AndroidView(
        factory = { viewContext ->
            PlayerView(viewContext).apply {
                this.player = player
                useController = false
                this.keepScreenOn = shouldKeepScreenOn
                setKeepContentOnPlayerReset(true)
                this.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
            }.also { createdView ->
                surfaceHost.playerView = createdView
                currentOnPlayerViewAvailable(createdView)
            }
        },
        update = { playerView ->
            playerView.player = player
            playerView.keepScreenOn = shouldKeepScreenOn
            playerView.setKeepContentOnPlayerReset(true)
            playerView.resizeMode = resizeMode
            playerView.subtitleView?.let { subtitleView ->
                val captionStyle = subtitleStyle.captionStyle
                val edgeType = when (captionStyle.edgeType) {
                    SubtitleEdgeType.NONE -> CaptionStyleCompat.EDGE_TYPE_NONE
                    SubtitleEdgeType.OUTLINE -> CaptionStyleCompat.EDGE_TYPE_OUTLINE
                }
                subtitleView.setStyle(
                    CaptionStyleCompat(
                        captionStyle.foregroundColor,
                        captionStyle.backgroundColor,
                        captionStyle.windowColor,
                        edgeType,
                        captionStyle.edgeColor,
                        null,
                    ),
                )
                subtitleView.setApplyEmbeddedStyles(false)
                subtitleView.setApplyEmbeddedFontSizes(false)
                subtitleView.setFractionalTextSize(
                    subtitleViewFractionalTextSize(subtitleStyle.fractionalTextSize),
                    false,
                )
                subtitleSafeArea.bind(subtitleView)
            }
        },
        onRelease = { released ->
            released.player = null
            if (surfaceHost.playerView === released) {
                surfaceHost.playerView = null
            }
            subtitleSafeArea.bind(null)
            currentOnPlayerViewAvailable(null)
        },
        modifier = Modifier.fillMaxSize(),
    )
}

@Composable
private fun BoxScope.PersistentTitleOverlay(
    item: MediaItemEntity,
    ui: PlayerScreenState,
    incognitoBadge: @Composable () -> Unit = {},
) {
    if (ui.controlsVisible) return
    val tvOverscanHorizontal = rememberTelevisionOverscanHorizontal()
    val tvOverscanVertical = rememberTelevisionOverscanVertical()
    Box(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .background(overlayScrimBrush(MediaOverlayTokens.PersistentTitleScrimStops))
            .windowInsetsPadding(appTopSafeInsets())
            .padding(
                horizontal = AppSpacing.screenHorizontal + tvOverscanHorizontal,
                vertical = Spacing.s8 + tvOverscanVertical,
            ),
    ) {
        Column {
            val title = item.title.ifBlank { item.fileName }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MediaOverlayTokens.OverlayTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val path = item.relativePath.ifBlank { item.displayDirectory() }
            if (path.isNotEmpty()) {
                Spacer(Modifier.height(AppPlayerLayout.titleLineGap))
                Text(
                    text = path,
                    style = MaterialTheme.typography.bodySmall,
                    color = MediaOverlayTokens.OverlayTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            incognitoBadge()
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun BoxScope.PersistentProgressBar(ui: PlayerScreenState) {
    val durationMs = ui.durationMs
    val fraction = if (durationMs > 0L) {
        (ui.displayedPositionMs().toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val tvOverscanHorizontal = rememberTelevisionOverscanHorizontal()
    val tvOverscanVertical = rememberTelevisionOverscanVertical()
    Box(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
            .navigationBarsPadding()
            .padding(horizontal = tvOverscanHorizontal)
            .padding(bottom = tvOverscanVertical)
            .height(AppComponentTokens.ProgressThinHeight)
            .background(MediaOverlayTokens.ProgressTrack),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .height(AppComponentTokens.ProgressThinHeight)
                .background(MediaOverlayTokens.ProgressFill),
        )
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun GestureHintBanner(
    text: String,
    items: List<String>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dismissLabel = stringResource(R.string.player_gesture_hint_dismiss)
    val itemDot = stringResource(R.string.player_gesture_hint_dot)
    Box(
        modifier = modifier.clearAndSetSemantics {
            role = Role.Button
            contentDescription = text
            liveRegion = LiveRegionMode.Polite
            onClick(label = dismissLabel) {
                onDismiss()
                true
            }
        },
    ) {
        AppClickableSurface(
            onClick = onDismiss,
            modifier = Modifier.heightIn(min = AppComponentTokens.TouchTarget),
            shape = MaterialTheme.shapes.large,
            color = MediaOverlayTokens.LockHintScrim,
            contentColor = MediaOverlayTokens.OverlayTextPrimary,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = Spacing.s16, vertical = Spacing.s12),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s12),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s4),
                ) {
                    items.forEach { hint ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = itemDot,
                                style = MaterialTheme.typography.labelMedium,
                                color = MediaOverlayTokens.OverlayTextSecondary,
                            )
                            Spacer(Modifier.width(Spacing.s4))
                            Text(
                                text = hint,
                                style = MaterialTheme.typography.labelMedium,
                                color = MediaOverlayTokens.OverlayTextPrimary,
                            )
                        }
                    }
                }
                Spacer(Modifier.width(Spacing.s8))
                Icon(
                    imageVector = AppIcons.Close,
                    contentDescription = null,
                    tint = MediaOverlayTokens.OverlayTextSecondary,
                    modifier = Modifier.size(AppIconSize.s18),
                )
            }
        }
    }
}

@Composable
private fun RecordingIndicator(
    onStopRecording: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(R.string.player_recording_indicator)
    val stopLabel = stringResource(R.string.player_recording_indicator_stop)
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.s12, vertical = Spacing.s8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = AppIcons.StopCircle,
                contentDescription = null,
                tint = MediaOverlayTokens.OverlayTextPrimary,
                modifier = Modifier.size(AppIconSize.s16),
            )
            Spacer(Modifier.width(Spacing.s4))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MediaOverlayTokens.OverlayTextPrimary,
            )
        }
    }
    if (onStopRecording != null) {
        AppClickableSurface(
            onClick = onStopRecording,
            modifier = modifier
                .heightIn(min = AppComponentTokens.TouchTarget)
                .semantics {
                    stateDescription = stopLabel
                },
            shape = MaterialTheme.shapes.extraSmall,
            color = MediaOverlayTokens.BadgeScrim,
            contentColor = MediaOverlayTokens.OverlayTextPrimary,
            content = content,
        )
    } else {
        Surface(
            modifier = modifier.heightIn(min = AppComponentTokens.TouchTarget),
            shape = MaterialTheme.shapes.extraSmall,
            color = MediaOverlayTokens.BadgeScrim,
            contentColor = MediaOverlayTokens.OverlayTextPrimary,
            content = content,
        )
    }
}

private const val GESTURE_HINT_PREFERENCES_NAME = "player_ui_prefs"
private const val GESTURE_HINT_PREF_KEY = "gesture_hint_shown"

private fun Key.isRemoteMediaKey(): Boolean = when (this) {
    Key.MediaPlayPause,
    Key.MediaPlay,
    Key.MediaPause,
    Key.MediaNext,
    Key.MediaPrevious,
    Key.MediaFastForward,
    Key.MediaRewind,
    Key.Info,
    Key.Menu,
    -> true

    else -> false
}

/** 底栏实测高度的非快照持有器：布局回调写入、offset lambda 布局期读取，避免快照回写触发额外布局。 */
private class BottomControlsHeightHolder {
    var heightPx: Int = 0
}

/** 持有当前 PlayerView 引用与上次弹层可见性，供弹层关闭后重建视频表面。 */
private class PlayerSurfaceHost {
    var playerView: PlayerView? = null
    var hadVisibleSheet: Boolean = false
}

private fun Key.isConfirmKey(): Boolean = when (this) {
    Key.DirectionCenter,
    Key.Enter,
    Key.NumPadEnter,
    Key.Spacebar,
    -> true

    else -> false
}

/**
 * 字幕安全区非快照控制器：保存布局高度与控件参数并以直接调用刷新 SubtitleView，
 * 避免底部控制层高度经 mutableIntStateOf 在布局阶段回写触发整层重组与字幕首帧跳动。
 */
@androidx.annotation.OptIn(UnstableApi::class)
private class SubtitleSafeAreaController {
    private var subtitleView: SubtitleView? = null
    private var controlsHeightPx: Int = 0
    private var viewHeightPx: Float = 0f
    private var positionFraction: Float = 0f
    private var controlsVisible: Boolean = false
    private var sheetVisible: Boolean = false
    private var resizeMode: Int = 0
    private var videoAspectRatio: Float? = null
    private var viewAspectRatio: Float? = null
    private var controlsOverlapVideo: Boolean = true

    fun bind(view: SubtitleView?) {
        subtitleView = view
        apply()
    }

    fun updateControlsHeight(heightPx: Int) {
        if (controlsHeightPx == heightPx) return
        controlsHeightPx = heightPx
        apply()
    }

    fun updateInputs(
        positionFraction: Float,
        controlsVisible: Boolean,
        sheetVisible: Boolean,
        resizeMode: Int,
        videoAspectRatio: Float?,
        viewAspectRatio: Float?,
        viewHeightPx: Float,
        controlsOverlapVideo: Boolean = true,
    ) {
        this.positionFraction = positionFraction
        this.controlsVisible = controlsVisible
        this.sheetVisible = sheetVisible
        this.resizeMode = resizeMode
        this.videoAspectRatio = videoAspectRatio
        this.viewAspectRatio = viewAspectRatio
        this.viewHeightPx = viewHeightPx
        this.controlsOverlapVideo = controlsOverlapVideo
        apply()
    }

    private fun apply() {
        val controlsHeightFraction = if (viewHeightPx > 0f) {
            controlsHeightPx / viewHeightPx
        } else {
            0f
        }
        val fraction = SubtitleSafeAreaPolicy.bottomPaddingFraction(
            positionFraction = positionFraction,
            controlsVisible = controlsVisible,
            sheetVisible = sheetVisible,
            controlsHeightFraction = controlsHeightFraction,
            resizeMode = resizeMode,
            videoAspectRatio = videoAspectRatio,
            viewAspectRatio = viewAspectRatio,
            controlsOverlapVideo = controlsOverlapVideo,
        )
        subtitleView?.setBottomPaddingFraction(fraction)
    }
}
