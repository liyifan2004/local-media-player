/*
[INPUT]: 无外部依赖，仅使用 Kotlin 标准库
[OUTPUT]: 导出 MediaScanStage（VIDEO / AUDIO）、MediaScanProgress（阶段与已读取数量）、MediaScanProgressPolicy（REPORT_INTERVAL、initial、video、audio、shouldReport 纯规则）
[POS]: domain 层的媒体扫描进度纯规则。MediaStoreScanner 在逐条读取视频/音频光标时按间隔经回调上报，ImportViewModel 写入 ImportUiState.scanProgress 供导入页展示阶段与已读取数量；无 Android 依赖，供 JVM 单测覆盖。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

/** 系统媒体库扫描阶段：先读取视频集合，再读取音频集合。 */
enum class MediaScanStage {
    VIDEO,
    AUDIO,
}

/** 可观察扫描进度：当前阶段与累计已读取的媒体条目数量。 */
data class MediaScanProgress(
    val stage: MediaScanStage,
    val scannedCount: Int,
)

object MediaScanProgressPolicy {
    /** 每读取该数量的条目上报一次进度，避免大媒体库长时间无反馈与过度刷新。 */
    const val REPORT_INTERVAL: Int = 50

    fun initial(): MediaScanProgress = MediaScanProgress(MediaScanStage.VIDEO, 0)

    fun video(scannedCount: Int): MediaScanProgress =
        MediaScanProgress(MediaScanStage.VIDEO, scannedCount.coerceAtLeast(0))

    /** 音频阶段累计数量包含已读取的视频条目，界面展示统一总数。 */
    fun audio(videoCount: Int, audioScannedCount: Int): MediaScanProgress =
        MediaScanProgress(
            stage = MediaScanStage.AUDIO,
            scannedCount = videoCount.coerceAtLeast(0) + audioScannedCount.coerceAtLeast(0),
        )

    fun shouldReport(processedCount: Int): Boolean =
        processedCount > 0 && processedCount % REPORT_INTERVAL == 0
}
