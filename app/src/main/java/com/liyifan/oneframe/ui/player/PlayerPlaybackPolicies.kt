/*
[INPUT]: 不依赖 Android 或 Compose，仅使用 Kotlin 标准库与 Float/Long/Int 运算；依赖 domain（ScreenLayoutPolicy、ScreenWidthClass、IncognitoPolicy、PlaybackResumePolicy）
[OUTPUT]: 导出 SubtitleSafeAreaPolicy（visibleVideoRect、bottomPaddingFraction）、hiddenControlsSeekDeltaMs、abRepeatEndLoopTargetMs、isEngineAlreadyPreparedForItem、shouldReusePreparedEngine、isCompactDeviceConfiguration、canApplyPlayerOrientation、shouldPrepareQueueSwitchInSession、queueSwitchProgressToPersist 与 subtitleViewFractionalTextSize
[POS]: ui/player 的播放页纯规则集合。SubtitleSafeAreaPolicy 按实际可见视频矩形（适应屏幕的信箱留边 / 铺满裁剪）与实际控制层高度比例计算字幕底部安全区；hiddenControlsSeekDeltaMs 编码控制层隐藏时方向键快进快退与 RTL 镜像；abRepeatEndLoopTargetMs 判断片尾是否回到 A 点而非自动连播；isEngineAlreadyPreparedForItem 判断配置重建后引擎是否已持有当前媒体（含负值外部 id）；shouldReusePreparedEngine 区分配置重建复用与用户重播请求；isCompactDeviceConfiguration 以 min(width,height) 判定紧凑手机（isTv 排除电视），避免横屏宽度越过 600dp 阈值；canApplyPlayerOrientation 统一紧凑手机、TV、多窗口与 PiP 的方向生效判定，供全屏按钮显示、会话方向应用与设置页显示共用；shouldPrepareQueueSwitchInSession 判定队列命令是否由 ViewModel 直接准备引擎（不依赖播放页组合）；queueSwitchProgressToPersist 判定切集前进度落盘准入；subtitleViewFractionalTextSize 将字幕倍率换算为 Media3 fraction。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.domain.IncognitoPolicy
import com.liyifan.oneframe.domain.PlaybackResumePolicy
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.domain.ScreenWidthClass

internal data class VisibleVideoRect(
    val bottomInsetFraction: Float,
    val heightFraction: Float,
)

internal object SubtitleSafeAreaPolicy {
    const val MAX_BOTTOM_PADDING_FRACTION: Float = 0.6f
    private const val DEFAULT_CONTROLS_CLEARANCE_FRACTION: Float = 0.16f
    private const val MAX_CONTROLS_CLEARANCE_FRACTION: Float = 0.5f
    private const val RESIZE_MODE_FIT: Int = 0

    fun visibleVideoRect(
        resizeMode: Int,
        videoAspectRatio: Float?,
        viewAspectRatio: Float?,
    ): VisibleVideoRect {
        if (resizeMode != RESIZE_MODE_FIT) {
            // 铺满裁剪与拉伸填充下画面覆盖整个视图，安全区按完整视图高度计算。
            return VisibleVideoRect(bottomInsetFraction = 0f, heightFraction = 1f)
        }
        val videoAspect = videoAspectRatio?.takeIf { it.isFinite() && it > 0f }
        val viewAspect = viewAspectRatio?.takeIf { it.isFinite() && it > 0f }
        if (videoAspect == null || viewAspect == null) {
            return VisibleVideoRect(bottomInsetFraction = 0f, heightFraction = 1f)
        }
        val heightFraction = if (videoAspect > viewAspect) {
            (viewAspect / videoAspect).coerceIn(0f, 1f)
        } else {
            1f
        }
        val bottomInset = ((1f - heightFraction) / 2f).coerceAtLeast(0f)
        return VisibleVideoRect(bottomInsetFraction = bottomInset, heightFraction = heightFraction)
    }

    fun bottomPaddingFraction(
        positionFraction: Float,
        controlsVisible: Boolean,
        sheetVisible: Boolean,
        controlsHeightFraction: Float,
        resizeMode: Int,
        videoAspectRatio: Float?,
        viewAspectRatio: Float?,
    ): Float {
        val base = positionFraction.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
        val rect = visibleVideoRect(resizeMode, videoAspectRatio, viewAspectRatio)
        val videoRelative = rect.bottomInsetFraction + base * rect.heightFraction
        val clearance = if (controlsVisible || sheetVisible) {
            val measured = controlsHeightFraction.takeIf { it.isFinite() && it > 0f }
            (measured ?: DEFAULT_CONTROLS_CLEARANCE_FRACTION)
                .coerceIn(0f, MAX_CONTROLS_CLEARANCE_FRACTION)
        } else {
            0f
        }
        return (videoRelative + clearance).coerceIn(0f, MAX_BOTTOM_PADDING_FRACTION)
    }
}

/** 控制层隐藏时方向键快进/快退增量（毫秒）；非方向键返回 null。 */
internal fun hiddenControlsSeekDeltaMs(
    isDirectionLeft: Boolean,
    isRtl: Boolean,
    seekStepMs: Long,
): Long? {
    if (seekStepMs <= 0L) return null
    val forward = if (isDirectionLeft) isRtl else !isRtl
    return if (forward) seekStepMs else -seekStepMs
}

/** 片尾仍处于 A-B 循环区间且非定时播完停止时，返回应回到的 A 点时间（毫秒）；否则返回 null。 */
internal fun abRepeatEndLoopTargetMs(
    abRepeatEnabled: Boolean,
    aMs: Long?,
    bMs: Long?,
    endedBySleepTimer: Boolean,
): Long? {
    if (!abRepeatEnabled || endedBySleepTimer) return null
    val start = aMs ?: return null
    val end = bMs ?: return null
    if (end <= start) return null
    return start
}

/** 配置重建后引擎是否已准备同一媒体：mediaId 匹配且播放列表非空且未处于 IDLE；支持负值外部媒体 id。 */
internal fun isEngineAlreadyPreparedForItem(
    itemId: Long,
    currentMediaId: String?,
    mediaItemCount: Int,
    isIdle: Boolean,
): Boolean = currentMediaId == itemId.toString() && mediaItemCount > 0 && !isIdle

/**
 * 以窗口较短边（min(宽,高)）判定紧凑手机：横屏手机宽度超过 600dp 仍保持紧凑，平板与折叠屏不误判。
 * TV（如 960×540dp）即使短边落入紧凑区间也不视为紧凑手机，由调用方传入 [isTv] 排除。
 */
internal fun isCompactDeviceConfiguration(
    widthDp: Float,
    heightDp: Float,
    isTv: Boolean = false,
): Boolean {
    if (isTv) return false
    return ScreenLayoutPolicy.widthClass(minOf(widthDp, heightDp)) == ScreenWidthClass.COMPACT
}

/**
 * 播放器横竖屏切换与方向偏好是否在某窗口生效：仅在紧凑手机、非 TV、非多窗口、非画中画时生效。
 * 全屏按钮显示、会话方向应用与设置页方向显示统一引用此判定，避免分屏下按钮可点但无效果。
 */
internal fun canApplyPlayerOrientation(
    widthDp: Float,
    heightDp: Float,
    isTv: Boolean,
    isInMultiWindow: Boolean,
    isInPip: Boolean = false,
): Boolean {
    if (isTv || isInMultiWindow || isInPip) return false
    return isCompactDeviceConfiguration(widthDp, heightDp, isTv = false)
}

/**
 * 队列命令（MediaSession 上一首/下一首）切集后是否由 ViewModel 直接准备引擎：
 * 持有引擎与设置仓库即直接准备，不依赖播放页组合是否存活（应用后台时 Compose 重组可能暂停）；
 * 播放页在前台时 LaunchedEffect 通过 shouldReusePreparedEngine 识别引擎已准备并跳过重复准备。
 */
internal fun shouldPrepareQueueSwitchInSession(
    hasPlaybackEngine: Boolean,
    hasSettingsRepository: Boolean,
): Boolean = hasPlaybackEngine && hasSettingsRepository

/**
 * 队列切集前当前条目进度落盘值：mediaId 非零、时长已知且非无痕时返回持久化位置，否则返回 null。
 * 供 PlayerViewModel 在切集前保存当前媒体进度，避免后台切歌丢失续播位置。
 */
internal fun queueSwitchProgressToPersist(
    mediaId: Long,
    positionMs: Long,
    durationMs: Long,
    incognitoPlayback: Boolean,
): Long? {
    if (mediaId == 0L || durationMs <= 0L) return null
    if (!IncognitoPolicy.shouldPersistProgress(incognitoPlayback)) return null
    return PlaybackResumePolicy.persistablePositionMs(positionMs, durationMs)
}

/** Media3 SubtitleView 默认文字高度比例（0.0533），字幕倍率相对它换算为实际 fraction。 */
internal const val DEFAULT_SUBTITLE_TEXT_SIZE_FRACTION: Float = 0.0533f

internal fun subtitleViewFractionalTextSize(styleFractionalTextSize: Float): Float =
    styleFractionalTextSize * DEFAULT_SUBTITLE_TEXT_SIZE_FRACTION

/**
 * 是否复用引擎已准备的当前媒体：
 * - 后台已准备（preparedExternally）直接复用；
 * - 引擎未持有目标媒体或处于 IDLE（错误后）必须重新 prepareAndPlay；
 * - 引擎处于 ENDED 时仅当本次 playRequestId 已由当前会话处理过（配置重建/返回页面）才复用显示结束态，
 *   用户重播/切集等新请求必须重新准备并起播。
 */
internal fun shouldReusePreparedEngine(
    itemId: Long,
    currentMediaId: String?,
    mediaItemCount: Int,
    isIdle: Boolean,
    isEnded: Boolean,
    playRequestId: Int,
    handledPlayRequestId: Int,
    preparedExternally: Boolean = false,
): Boolean {
    if (preparedExternally) return true
    if (!isEngineAlreadyPreparedForItem(itemId, currentMediaId, mediaItemCount, isIdle)) return false
    if (isEnded) return handledPlayRequestId == playRequestId
    return true
}
