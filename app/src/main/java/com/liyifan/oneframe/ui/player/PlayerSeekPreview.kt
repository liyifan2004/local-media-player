/*
[INPUT]: 依赖 android.content.Context、android.net.Uri、android.graphics.Bitmap、android.media.MediaMetadataRetriever；依赖 Compose runtime（Composable、LaunchedEffect、mutableStateOf、remember、getValue、setValue）、ui.graphics.ImageBitmap/asImageBitmap、kotlinx.coroutines（Dispatchers、delay、withContext）
[OUTPUT]: 导出 rememberSeekFramePreview(context, uri, positionMs, active) 可组合函数
[POS]: ui/player 的进度条拖动帧预览器。仅在拖动进度条时按 70ms 防抖在 IO 线程用 MediaMetadataRetriever 抽取目标时间附近关键帧并缩放到 ≤320px 宽，供 PlayerSeekBar 在时间气泡上方展示缩略图。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
internal fun rememberSeekFramePreview(
    context: Context,
    uri: String,
    positionMs: Long,
    active: Boolean,
): ImageBitmap? {
    var preview by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(uri, positionMs, active) {
        if (!active || uri.isBlank()) {
            preview = null
            return@LaunchedEffect
        }
        delay(70)
        val bitmap = withContext(Dispatchers.IO) {
            extractFrame(context, uri, positionMs)
        }
        if (bitmap != null) {
            preview = bitmap.asImageBitmap()
        }
    }
    return if (active) preview else null
}

private fun extractFrame(context: Context, uri: String, positionMs: Long): Bitmap? {
    return runCatching {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, Uri.parse(uri))
            val timeUs = (positionMs.coerceAtLeast(0L)) * 1_000L
            val frame = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.getFrameAtTime(timeUs)
                ?: return@runCatching null
            val maxWidth = 320
            if (frame.width > maxWidth && frame.width > 0) {
                val height = (frame.height * (maxWidth.toFloat() / frame.width)).toInt().coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(frame, maxWidth, height, true)
                if (scaled !== frame) frame.recycle()
                scaled
            } else {
                frame
            }
        } finally {
            runCatching { retriever.release() }
        }
    }.getOrNull()
}
