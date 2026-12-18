/*
[INPUT]: 不依赖 Android 或 Compose，仅使用 Kotlin 标准库
[OUTPUT]: 导出 EXTERNAL_SUBTITLE_TRACK_ID、isExternalSubtitleTrackId、ExternalSubtitleAttachTarget（mediaId、mediaUri、generation）、ExternalSubtitleAttachOutcome、isExternalSubtitleAttachTargetCurrent、ExternalSubtitleSourceIdentity、externalSubtitleSourceRevisionKey 与 ExternalSubtitleSelectionAction/resolveExternalSubtitleSelectionAction
[POS]: playback 的外挂字幕附加目标校验、源修订键与选中决策纯规则。PlaybackEngine 在 IO 预处理结束后用当前播放器媒体项校验期望 mediaId 与 URI，并用 externalSubtitleSourceRevisionKey 生成随外挂字幕 URI/MIME/语言/标签变化的 customCacheKey，使 Media3 replaceMediaItem 在字幕增删或变换时重建媒体源、配置不变时原地更新；PlayerExternalSubtitleController 另叠加界面期望媒体与请求代际，两者不匹配时丢弃临时文件并中止，防止切换媒体后旧字幕覆盖当前播放；强制选中外挂字幕轨只在首次出现或主动附加后生效一次，用户关闭字幕或改选内嵌轨道后不再回选；供 JVM 单测覆盖。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.playback

/** 外挂字幕在 MediaItem.SubtitleConfiguration 与 Media3 TrackFormat 中使用的固定轨道 id。 */
const val EXTERNAL_SUBTITLE_TRACK_ID: String = "oneframe-external-subtitle"

/** 文本轨道格式是否属于外挂字幕轨；字幕选项列表据此过滤，避免与外挂字幕节重复展示。 */
fun isExternalSubtitleTrackId(trackId: String?): Boolean = trackId == EXTERNAL_SUBTITLE_TRACK_ID

/** 外挂字幕附加目标：媒体 id、媒体 URI 与可选请求代际。 */
data class ExternalSubtitleAttachTarget(
    val mediaId: String,
    val mediaUri: String,
    val generation: Int? = null,
)

/** 外挂字幕附加结果：成功附加或目标已切换（需静默丢弃临时文件）。 */
enum class ExternalSubtitleAttachOutcome {
    ATTACHED,
    TARGET_CHANGED,
}

/**
 * 校验外挂字幕附加目标是否仍为期望媒体：当前目标为空、mediaId 不同、URI 不同
 * （同一 id 修改网络链接）或双方代际不一致时返回 false。
 */
fun isExternalSubtitleAttachTargetCurrent(
    expected: ExternalSubtitleAttachTarget,
    current: ExternalSubtitleAttachTarget?,
): Boolean {
    if (current == null) return false
    if (expected.mediaId != current.mediaId) return false
    if (expected.mediaUri != current.mediaUri) return false
    if (expected.generation != null &&
        current.generation != null &&
        expected.generation != current.generation
    ) {
        return false
    }
    return true
}

/** 外挂字幕源身份摘要：Media3 1.5.1 的 canUpdateMediaItem 不比较 subtitleConfigurations，需借缓存键变化驱动媒体源重建。 */
data class ExternalSubtitleSourceIdentity(
    val trackId: String?,
    val uri: String?,
    val mimeType: String?,
    val language: String?,
    val label: String?,
)

/**
 * 生成外挂字幕源修订键：无外挂字幕或 URI 为空返回 null；配置不变返回同一键使 Media3 原地更新媒体项，
 * 字幕 URI/MIME/语言/标签变化返回新键使 replaceMediaItem 重建媒体源并加载新字幕。
 */
fun externalSubtitleSourceRevisionKey(identity: ExternalSubtitleSourceIdentity?): String? {
    if (identity == null) return null
    val uri = identity.uri?.takeIf { it.isNotBlank() } ?: return null
    return listOf(
        EXTERNAL_SUBTITLE_TRACK_ID,
        identity.trackId.orEmpty(),
        uri,
        identity.mimeType.orEmpty(),
        identity.language.orEmpty(),
        identity.label.orEmpty(),
    ).joinToString("|")
}

/** 外挂字幕轨强制选中动作：一次性强制、已选中、尊重用户选择、等待轨道出现或无需处理。 */
enum class ExternalSubtitleSelectionAction {
    SELECT_EXTERNAL,
    ALREADY_SELECTED,
    RESPECT_USER_SELECTION,
    WAIT_FOR_TRACK,
    NONE,
}

/**
 * 决定 onTracksChanged 时是否强制选中外挂字幕轨：
 * - 未处于一次性强制状态或未配置外挂字幕返回 NONE；
 * - 用户禁用文本轨（关闭字幕）或已有其他文本轨覆盖（内嵌字幕）返回 RESPECT_USER_SELECTION；
 * - 外挂轨已被覆盖选中返回 ALREADY_SELECTED；
 * - 外挂轨尚未出现在轨道列表返回 WAIT_FOR_TRACK；
 * - 其余情况返回 SELECT_EXTERNAL，仅强制选中一次。
 */
fun resolveExternalSubtitleSelectionAction(
    forceSelectionPending: Boolean,
    externalSubtitleConfigured: Boolean,
    externalTrackAvailable: Boolean,
    hasExternalTextOverride: Boolean,
    hasOtherTextOverride: Boolean,
    textTracksDisabled: Boolean,
): ExternalSubtitleSelectionAction {
    if (!forceSelectionPending || !externalSubtitleConfigured) {
        return ExternalSubtitleSelectionAction.NONE
    }
    if (textTracksDisabled || hasOtherTextOverride) {
        return ExternalSubtitleSelectionAction.RESPECT_USER_SELECTION
    }
    if (hasExternalTextOverride) {
        return ExternalSubtitleSelectionAction.ALREADY_SELECTED
    }
    if (!externalTrackAvailable) {
        return ExternalSubtitleSelectionAction.WAIT_FOR_TRACK
    }
    return ExternalSubtitleSelectionAction.SELECT_EXTERNAL
}
