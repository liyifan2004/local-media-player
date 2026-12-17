/*
[INPUT]: 依赖 android.content.Context、android.net.Uri、android.graphics.Bitmap/BitmapFactory、android.media.MediaMetadataRetriever、android.util.LruCache、java.io.File；依赖 Compose runtime（Composable、DisposableEffect、LaunchedEffect、getValue/setValue、mutableStateOf、remember）、ui.graphics.ImageBitmap/asImageBitmap、kotlinx.coroutines（CoroutineScope、Dispatchers、Job、SupervisorJob、delay、launch、withContext）、domain.SeekPreviewPolicy
[OUTPUT]: 导出 rememberSeekFramePreview(context, uri, positionMs, active, durationMs) 可组合函数
[POS]: ui/player 的进度条拖动帧预览器。进入视频页即在后台按时间轴预加载最多 20 个采样帧并写入磁盘 JPEG 缓存与内存 LRU（32 帧）；拖动时先同步展示最近缓存帧再以 12ms 防抖精确抽取 400ms 时间桶，保证缩略图快速且连续响应。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.liyifan.oneframe.domain.SeekPreviewPolicy
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val SEEK_PREVIEW_DEBOUNCE_MS = 12L

@Composable
internal fun rememberSeekFramePreview(
    context: Context,
    uri: String,
    positionMs: Long,
    active: Boolean,
    durationMs: Long = 0L,
): ImageBitmap? {
    val loader = remember(context, uri) {
        if (uri.isBlank()) null else SeekFramePreviewLoader(context.applicationContext, uri)
    }
    DisposableEffect(loader) {
        onDispose { loader?.release() }
    }
    LaunchedEffect(loader, durationMs) {
        if (loader != null && durationMs > 0L) {
            loader.requestTimelinePreload(durationMs)
        }
    }
    var preview by remember(loader) { mutableStateOf<ImageBitmap?>(null) }
    val latestPositionMs by rememberUpdatedState(positionMs)
    LaunchedEffect(loader, active) {
        if (!active || loader == null) {
            preview = null
            return@LaunchedEffect
        }
        snapshotFlow { latestPositionMs }.collectLatest { targetPositionMs ->
            loader.nearestCached(targetPositionMs)?.let { cached ->
                preview = cached.asImageBitmap()
            }
            delay(SEEK_PREVIEW_DEBOUNCE_MS)
            val bitmap = loader.load(targetPositionMs)
            if (bitmap != null) {
                preview = bitmap.asImageBitmap()
            }
        }
    }
    return if (active) preview else null
}

private class SeekFramePreviewLoader(
    context: Context,
    uri: String,
) {
    private val appContext = context.applicationContext
    private val uriValue = Uri.parse(uri)
    private val memory = LruCache<Long, Bitmap>(SeekPreviewPolicy.CACHE_ENTRIES)
    private val mutex = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val demandCount = AtomicInteger(0)
    private val diskDir = File(
        File(appContext.cacheDir, "seek_previews"),
        uri.hashCode().toUInt().toString(16),
    )
    private var retriever: MediaMetadataRetriever? = null
    private var preloadJob: Job? = null
    private var preloadedDurationMs: Long = -1L
    @Volatile private var released = false

    fun nearestCached(positionMs: Long): Bitmap? {
        val snapshot = memory.snapshot()
        if (snapshot.isEmpty()) return null
        val bucket = SeekPreviewPolicy.nearestBucket(positionMs, snapshot.keys) ?: return null
        return snapshot[bucket]
    }

    fun requestTimelinePreload(durationMs: Long) {
        if (released || durationMs <= 0L) return
        if (durationMs == preloadedDurationMs && preloadJob?.isActive == true) return
        preloadedDurationMs = durationMs
        preloadJob?.cancel()
        val buckets = SeekPreviewPolicy.timelineBuckets(durationMs)
        preloadJob = scope.launch {
            for (bucket in buckets) {
                if (released) return@launch
                while (!released && demandCount.get() > 0) {
                    delay(8)
                }
                runCatching {
                    mutex.withLock {
                        if (released) return@withLock
                        if (memory.get(bucket) == null) {
                            loadBucketLocked(bucket)
                        }
                    }
                }
            }
        }
    }

    suspend fun load(positionMs: Long): Bitmap? {
        if (released) return null
        demandCount.incrementAndGet()
        return try {
            withContext(Dispatchers.IO) {
                mutex.withLock {
                    if (released) return@withLock null
                    loadBucketLocked(SeekPreviewPolicy.bucketFor(positionMs))
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } finally {
            demandCount.decrementAndGet()
        }
    }

    private fun loadBucketLocked(bucket: Long): Bitmap? {
        memory.get(bucket)?.let { return it }
        val file = File(diskDir, "$bucket.jpg")
        if (file.isFile) {
            val fromDisk = runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
            if (fromDisk != null) {
                memory.put(bucket, fromDisk)
                return fromDisk
            }
        }
        val frame = extractFrame(SeekPreviewPolicy.bucketStartMs(bucket)) ?: return null
        memory.put(bucket, frame)
        writeDiskCache(file, frame)
        return frame
    }

    private fun extractFrame(positionMs: Long): Bitmap? {
        return runCatching {
            val activeRetriever = retriever ?: MediaMetadataRetriever().also { created ->
                created.setDataSource(appContext, uriValue)
                retriever = created
            }
            val timeUs = positionMs * 1_000L
            val frame = activeRetriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: activeRetriever.getFrameAtTime(timeUs)
                ?: return@runCatching null
            if (frame.width > SeekPreviewPolicy.MAX_WIDTH_PX && frame.width > 0) {
                val height = (frame.height * (SeekPreviewPolicy.MAX_WIDTH_PX.toFloat() / frame.width))
                    .toInt()
                    .coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(frame, SeekPreviewPolicy.MAX_WIDTH_PX, height, true)
                if (scaled !== frame) frame.recycle()
                scaled
            } else {
                frame
            }
        }.getOrNull()
    }

    private fun writeDiskCache(file: File, bitmap: Bitmap) {
        runCatching {
            diskDir.mkdirs()
            val temp = File(diskDir, "${file.name}.tmp")
            temp.outputStream().use { stream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 84, stream)
            }
            if (!temp.renameTo(file)) {
                temp.copyTo(file, overwrite = true)
                temp.delete()
            }
        }
    }

    fun release() {
        released = true
        preloadJob?.cancel()
        scope.cancel()
        runCatching { retriever?.release() }
        retriever = null
        memory.evictAll()
    }
}
