/*
[INPUT]: 依赖 android.content.Context、android.net.Uri、android.graphics.Bitmap、android.media.MediaMetadataRetriever、android.util.LruCache；依赖 Compose runtime（Composable、DisposableEffect、LaunchedEffect、getValue/setValue、mutableStateOf、remember）、ui.graphics.ImageBitmap/asImageBitmap、kotlinx.coroutines（Dispatchers、Mutex、delay、withContext）
[OUTPUT]: 导出 rememberSeekFramePreview(context, uri, positionMs, active) 可组合函数
[POS]: ui/player 的进度条拖动帧预览器。拖动时以 35ms 防抖在 IO 线程复用单个 MediaMetadataRetriever 抽取目标时间附近关键帧并缩放到 ≤640px 宽，按 400ms 时间桶缓存最近 8 帧，供 PlayerSeekBar 放大预览气泡快速展示缩略图。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val SEEK_PREVIEW_DEBOUNCE_MS = 35L
private const val SEEK_PREVIEW_BUCKET_MS = 400L
private const val SEEK_PREVIEW_MAX_WIDTH_PX = 640
private const val SEEK_PREVIEW_CACHE_ENTRIES = 8

@Composable
internal fun rememberSeekFramePreview(
    context: Context,
    uri: String,
    positionMs: Long,
    active: Boolean,
): ImageBitmap? {
    val loader = remember(context, uri) {
        if (uri.isBlank()) null else SeekFramePreviewLoader(context.applicationContext, uri)
    }
    DisposableEffect(loader) {
        onDispose { loader?.release() }
    }
    var preview by remember(loader) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(loader, positionMs, active) {
        if (!active || loader == null) {
            preview = null
            return@LaunchedEffect
        }
        delay(SEEK_PREVIEW_DEBOUNCE_MS)
        val bitmap = loader.load(positionMs.coerceAtLeast(0L))
        if (bitmap != null) {
            preview = bitmap.asImageBitmap()
        }
    }
    return if (active) preview else null
}

private class SeekFramePreviewLoader(
    private val context: Context,
    private val uri: String,
) {
    private val uriValue = Uri.parse(uri)
    private val mutex = Mutex()
    private val cache = LruCache<Long, Bitmap>(SEEK_PREVIEW_CACHE_ENTRIES)
    private var retriever: MediaMetadataRetriever? = null

    suspend fun load(positionMs: Long): Bitmap? = withContext(Dispatchers.IO) {
        mutex.withLock {
            val bucket = positionMs / SEEK_PREVIEW_BUCKET_MS
            cache.get(bucket)?.let { return@withLock it }
            val frame = extractFrame(bucket * SEEK_PREVIEW_BUCKET_MS) ?: return@withLock null
            cache.put(bucket, frame)
            frame
        }
    }

    private fun extractFrame(positionMs: Long): Bitmap? {
        return runCatching {
            val activeRetriever = retriever ?: MediaMetadataRetriever().also { created ->
                created.setDataSource(context, uriValue)
                retriever = created
            }
            val timeUs = positionMs * 1_000L
            val frame = activeRetriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: activeRetriever.getFrameAtTime(timeUs)
                ?: return@runCatching null
            if (frame.width > SEEK_PREVIEW_MAX_WIDTH_PX && frame.width > 0) {
                val height = (frame.height * (SEEK_PREVIEW_MAX_WIDTH_PX.toFloat() / frame.width))
                    .toInt()
                    .coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(frame, SEEK_PREVIEW_MAX_WIDTH_PX, height, true)
                if (scaled !== frame) frame.recycle()
                scaled
            } else {
                frame
            }
        }.getOrNull()
    }

    fun release() {
        runCatching { retriever?.release() }
        retriever = null
        cache.evictAll()
    }
}
