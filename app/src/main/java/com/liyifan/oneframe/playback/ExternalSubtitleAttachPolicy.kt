/*
[INPUT]: 不依赖 Android 或 Compose，仅使用 Kotlin 标准库
[OUTPUT]: 导出 ExternalSubtitleAttachTarget（mediaId、mediaUri、generation）、ExternalSubtitleAttachOutcome 与 isExternalSubtitleAttachTargetCurrent
[POS]: playback 的外挂字幕附加目标校验纯规则。PlaybackEngine 在 IO 预处理结束后用当前播放器媒体项校验期望 mediaId 与 URI，PlayerExternalSubtitleController 另叠加界面期望媒体与请求代际，两者不匹配时丢弃临时文件并中止，防止切换媒体后旧字幕覆盖当前播放；供 JVM 单测覆盖。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.playback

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
