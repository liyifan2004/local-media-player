/*
[INPUT]: 依赖 android.content.Context、android.net.Uri、android.graphics.Bitmap/BitmapFactory、android.media.MediaMetadataRetriever、android.util.LruCache、java.io.File；依赖 Compose runtime（Composable、DisposableEffect、LaunchedEffect、getValue/setValue、mutableStateOf、remember）、ui.graphics.ImageBitmap/asImageBitmap、kotlinx.coroutines（CoroutineScope、Dispatchers、Job、SupervisorJob、delay、launch、withContext、MutableStateFlow、first、update、collectLatest、CancellationException、Mutex）与 domain.SeekPreviewPolicy
[OUTPUT]: 导出 rememberSeekFramePreview(context, uri, positionMs: () -> Long, active, durationMs) 可组合函数与内部 SeekPreviewDiskCache（seek_previews 目录统计/清理、64MB 与 2048 文件上限的最旧文件淘汰）
[POS]: ui/player 的进度条拖动帧预览器。进入视频页即在后台按时间轴预加载最多 20 个采样帧并写入磁盘 JPEG 缓存与内存 LRU（32 帧）；拖动时先同步展示最近缓存帧再以 12ms 防抖精确抽取 400ms 时间桶，保证缩略图快速且连续响应；预加载以 demandCount StateFlow 在拖动需求归零时挂起而非轮询，取消异常向上抛出；release 置位后经 IO 作用域与互斥锁等待在途抽取结束再释放 MediaMetadataRetriever，不阻塞调用线程；磁盘缓存读取时刷新最近访问时间并在每 16 次写入后裁剪最旧文件，设置页清除缓存时经 SeekPreviewDiskCache 一并统计与清理。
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val SEEK_PREVIEW_DEBOUNCE_MS = 12L

/** seek_previews 磁盘缓存边界：目录统计、清理与按最近访问时间裁剪最旧文件。 */
internal object SeekPreviewDiskCache {
    const val DIRECTORY_NAME: String = "seek_previews"
    const val MAX_BYTES: Long = 64L * 1024L * 1024L
    const val MAX_FILES: Int = 2048
    const val TRIM_EVERY_WRITES: Int = 16

    data class Usage(val bytes: Long, val fileCount: Int)

    data class ClearResult(
        val clearedBytes: Long,
        val clearedFiles: Int,
        val failed: Boolean,
    ) {
        val isSuccess: Boolean get() = !failed
    }

    data class TrimResult(
        val deletedFiles: Int,
        val deletedBytes: Long,
    )

    private val writesSinceTrim = AtomicInteger(0)

    fun rootDirectory(cacheDir: File): File = File(cacheDir, DIRECTORY_NAME)

    /** 每次写入后登记；达到固定间隔返回 true 触发一次裁剪，避免每帧全目录扫描。 */
    fun recordWriteAndShouldTrim(): Boolean =
        writesSinceTrim.incrementAndGet() % TRIM_EVERY_WRITES == 0

    fun usage(cacheDir: File): Usage = runCatching {
        val files = collectFiles(rootDirectory(cacheDir))
        Usage(bytes = files.sumOf { it.length() }, fileCount = files.size)
    }.getOrDefault(Usage(bytes = 0L, fileCount = 0))

    /** 清空 seek_previews 下全部文件与子目录，保留根目录本身。 */
    fun clear(cacheDir: File): ClearResult = runCatching {
        val root = rootDirectory(cacheDir)
        if (!root.exists()) ClearResult(clearedBytes = 0L, clearedFiles = 0, failed = false)
        else clearChildren(root)
    }.getOrElse { ClearResult(clearedBytes = 0L, clearedFiles = 0, failed = true) }

    /**
     * 按 lastModified 从旧到新删除文件，直到总字节数不超过 maxBytes 且文件数不超过 maxFiles。
     * 删除后清理空子目录；根目录保留。供写入后裁剪与纯 JVM 单测直接调用。
     */
    fun trim(
        cacheDir: File,
        maxBytes: Long = MAX_BYTES,
        maxFiles: Int = MAX_FILES,
    ): TrimResult {
        if (maxBytes < 0L || maxFiles < 0) return TrimResult(deletedFiles = 0, deletedBytes = 0L)
        return runCatching {
            val root = rootDirectory(cacheDir)
            val files = collectFiles(root)
            if (files.isEmpty()) return TrimResult(deletedFiles = 0, deletedBytes = 0L)
            var totalBytes = files.sumOf { it.length() }
            var totalFiles = files.size
            if (totalBytes <= maxBytes && totalFiles <= maxFiles) {
                return TrimResult(deletedFiles = 0, deletedBytes = 0L)
            }
            val oldestFirst = files.sortedWith(
                compareBy<File> { file -> file.lastModified() }.thenBy { file -> file.path },
            )
            var deletedFiles = 0
            var deletedBytes = 0L
            for (file in oldestFirst) {
                if (totalBytes <= maxBytes && totalFiles <= maxFiles) break
                val length = file.length()
                if (file.delete()) {
                    totalBytes -= length
                    totalFiles--
                    deletedFiles++
                    deletedBytes += length
                }
            }
            pruneEmptyDirectories(root)
            TrimResult(deletedFiles = deletedFiles, deletedBytes = deletedBytes)
        }.getOrDefault(TrimResult(deletedFiles = 0, deletedBytes = 0L))
    }

    private fun clearChildren(directory: File): ClearResult {
        val children = directory.listFiles()
            ?: return ClearResult(clearedBytes = 0L, clearedFiles = 0, failed = true)
        var clearedBytes = 0L
        var clearedFiles = 0
        var failed = false
        for (child in children) {
            if (child.isDirectory) {
                val nested = clearChildren(child)
                clearedBytes += nested.clearedBytes
                clearedFiles += nested.clearedFiles
                failed = failed || nested.failed
                if (child.exists() && !child.delete() && child.exists()) failed = true
            } else {
                val length = child.length()
                if (child.delete()) {
                    clearedBytes += length
                    clearedFiles++
                } else if (child.exists()) {
                    failed = true
                }
            }
        }
        return ClearResult(clearedBytes = clearedBytes, clearedFiles = clearedFiles, failed = failed)
    }

    private fun collectFiles(root: File): List<File> {
        if (!root.exists()) return emptyList()
        val result = ArrayList<File>()
        val stack = ArrayDeque<File>()
        stack.addLast(root)
        while (stack.isNotEmpty()) {
            val directory = stack.removeLast()
            val children = directory.listFiles() ?: continue
            for (child in children) {
                if (child.isDirectory) {
                    stack.addLast(child)
                } else if (child.isFile) {
                    result += child
                }
            }
        }
        return result
    }

    private fun pruneEmptyDirectories(directory: File) {
        val children = directory.listFiles() ?: return
        for (child in children) {
            if (!child.isDirectory) continue
            pruneEmptyDirectories(child)
            if (child.list()?.isEmpty() == true) runCatching { child.delete() }
        }
    }
}

@Composable
internal fun rememberSeekFramePreview(
    context: Context,
    uri: String,
    positionMs: () -> Long,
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
    val currentPositionMs by rememberUpdatedState(positionMs)
    LaunchedEffect(loader, active) {
        if (!active || loader == null) {
            preview = null
            return@LaunchedEffect
        }
        snapshotFlow { currentPositionMs() }.collectLatest { targetPositionMs ->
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
    private val demandCount = MutableStateFlow(0)
    private val diskDir = File(
        SeekPreviewDiskCache.rootDirectory(appContext.cacheDir),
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
                demandCount.first { it <= 0 }
                if (released) return@launch
                try {
                    mutex.withLock {
                        if (released || demandCount.value > 0) return@withLock
                        if (memory.get(bucket) == null) {
                            loadBucketLocked(bucket)
                        }
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                }
            }
        }
    }

    suspend fun load(positionMs: Long): Bitmap? {
        if (released) return null
        demandCount.update { it + 1 }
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
            demandCount.update { (it - 1).coerceAtLeast(0) }
        }
    }

    private fun loadBucketLocked(bucket: Long): Bitmap? {
        memory.get(bucket)?.let { return it }
        val file = File(diskDir, "$bucket.jpg")
        if (file.isFile) {
            val fromDisk = runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
            if (fromDisk != null) {
                runCatching { file.setLastModified(System.currentTimeMillis()) }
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
        val written = runCatching {
            diskDir.mkdirs()
            val temp = File(diskDir, "${file.name}.tmp")
            temp.outputStream().use { stream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 84, stream)
            }
            if (!temp.renameTo(file)) {
                temp.copyTo(file, overwrite = true)
                temp.delete()
            }
            true
        }.getOrDefault(false)
        if (written && SeekPreviewDiskCache.recordWriteAndShouldTrim()) {
            runCatching { SeekPreviewDiskCache.trim(appContext.cacheDir) }
        }
    }

    /**
     * 异步释放：先置 released 阻止新任务取用 retriever，再在 IO 作用域内等待互斥锁，
     * 保证在途抽取结束后才释放 MediaMetadataRetriever，不阻塞调用线程。
     */
    fun release() {
        if (released) return
        released = true
        preloadJob?.cancel()
        val cleanupJob = scope.launch {
            mutex.withLock {
                runCatching { retriever?.release() }
                retriever = null
            }
            memory.evictAll()
        }
        cleanupJob.invokeOnCompletion { scope.cancel() }
    }
}
