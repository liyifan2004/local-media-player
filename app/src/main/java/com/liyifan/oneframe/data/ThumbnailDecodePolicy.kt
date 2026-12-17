/*
[INPUT]: 无外部依赖（纯 Kotlin）
[OUTPUT]: 导出 ThumbnailSize（width/height）与 ThumbnailDecodePolicy（TARGET_WIDTH 480、MIN_FALLBACK_WIDTH 120、scaledSize、frameBounds、fallbackWidth、fallbackFrameBounds、sampleSizeForWidth）
[POS]: data 层的缩略图解码尺寸纯规则。ThumbnailStore 用 frameBounds 计算缩放抽帧目标尺寸、用 fallbackFrameBounds 在 OutOfMemoryError 后降低尺寸重试、用 scaledSize 输出最终宽度并用 sampleSizeForWidth 计算磁盘 JPEG 采样率；不依赖 Android，可直接单元测试。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

data class ThumbnailSize(
    val width: Int,
    val height: Int,
)

object ThumbnailDecodePolicy {
    const val TARGET_WIDTH: Int = 480
    const val MIN_FALLBACK_WIDTH: Int = 120

    /** 按目标宽度等比缩放尺寸；源尺寸或目标宽度非法返回 null。 */
    fun scaledSize(
        sourceWidth: Int,
        sourceHeight: Int,
        targetWidth: Int = TARGET_WIDTH,
    ): ThumbnailSize? {
        if (sourceWidth <= 0 || sourceHeight <= 0 || targetWidth <= 0) return null
        if (sourceWidth <= targetWidth) return ThumbnailSize(sourceWidth, sourceHeight)
        val targetHeight = (sourceHeight.toLong() * targetWidth.toLong() / sourceWidth.toLong())
            .toInt()
            .coerceAtLeast(1)
        return ThumbnailSize(targetWidth, targetHeight)
    }

    /** 抽帧目标包围尺寸：已知源尺寸时等比缩放，源尺寸未知时用 targetWidth 方形包围。 */
    fun frameBounds(
        sourceWidth: Int,
        sourceHeight: Int,
        targetWidth: Int = TARGET_WIDTH,
    ): ThumbnailSize {
        if (sourceWidth <= 0 || sourceHeight <= 0 || targetWidth <= 0) {
            val safeWidth = targetWidth.coerceAtLeast(1)
            return ThumbnailSize(safeWidth, safeWidth)
        }
        return scaledSize(sourceWidth, sourceHeight, targetWidth)
            ?: ThumbnailSize(targetWidth, targetWidth)
    }

    /** OutOfMemoryError 后的降级宽度：减半且不低于 MIN_FALLBACK_WIDTH，否则返回 null 结束降级。 */
    fun fallbackWidth(currentWidth: Int): Int? {
        if (currentWidth <= 0) return null
        return (currentWidth / 2).takeIf { it >= MIN_FALLBACK_WIDTH }
    }

    /** 基于当前包围尺寸生成下一档等比降级尺寸；已无法继续降级时返回 null。 */
    fun fallbackFrameBounds(current: ThumbnailSize): ThumbnailSize? {
        val nextWidth = fallbackWidth(current.width) ?: return null
        val nextHeight = if (current.width > 0) {
            (current.height.toLong() * nextWidth.toLong() / current.width.toLong())
                .toInt()
                .coerceAtLeast(1)
        } else {
            nextWidth
        }
        return ThumbnailSize(nextWidth, nextHeight)
    }

    /** 磁盘 JPEG 解码采样率：保证解码宽度不小于 targetWidth 的最小 2 的幂。 */
    fun sampleSizeForWidth(
        sourceWidth: Int,
        targetWidth: Int = TARGET_WIDTH,
    ): Int {
        if (sourceWidth <= 0 || targetWidth <= 0) return 1
        var sampleSize = 1
        while (sourceWidth / (sampleSize * 2) >= targetWidth) sampleSize *= 2
        return sampleSize
    }
}
