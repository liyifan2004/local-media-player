/*
[INPUT]: 不依赖 Android 或 Compose，仅使用 Kotlin 标准库与 Float/Long/Int 运算
[OUTPUT]: 导出 SubtitleSafeAreaPolicy（visibleVideoRect、bottomPaddingFraction）、hiddenControlsSeekDeltaMs、abRepeatEndLoopTargetMs 与 isEngineAlreadyPreparedForItem
[POS]: ui/player 的播放页纯规则集合。SubtitleSafeAreaPolicy 按实际可见视频矩形（适应屏幕的信箱留边 / 铺满裁剪）与实际控制层高度比例计算字幕底部安全区；hiddenControlsSeekDeltaMs 编码控制层隐藏时方向键快进快退与 RTL 镜像；abRepeatEndLoopTargetMs 判断片尾是否回到 A 点而非自动连播；isEngineAlreadyPreparedForItem 判断配置重建后引擎是否已持有当前媒体（含负值外部 id），避免重复准备打断播放。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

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
