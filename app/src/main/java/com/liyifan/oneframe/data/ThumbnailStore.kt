/*
[INPUT]: 依赖 android.content.Context、MediaMetadataRetriever、BitmapFactory、LruCache、kotlinx.coroutines 与 domain.MediaType
[OUTPUT]: 导出 ThumbnailStore（视频帧/音频内嵌封面提取、内存 LRU 与磁盘 JPEG 缓存、按 URI 清理缓存）
[POS]: data 层的媒体缩略图读取器。UI 通过 LocalThumbnailStore 共享单例；只读 ContentResolver URI，不改动原媒体文件；提取并发限制为 2；媒体条目移除后经 remove 按 URI 驱逐内存与磁盘缓存。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import com.liyifan.oneframe.domain.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

class ThumbnailStore(context: Context) {
    private val appContext: Context = context.applicationContext
    private val thumbnailDirectory: File = File(appContext.cacheDir, "thumbnails").apply { mkdirs() }
    private val extractSemaphore = Semaphore(permits = 2)
    private val inFlight = mutableMapOf<String, Mutex>()
    private val inFlightLock = Mutex()

    private val memoryCache = object : LruCache<String, Bitmap>(MEMORY_CACHE_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    /** 同步读取内存缓存，用于首帧立即显示已加载过的缩略图。 */
    fun peek(uri: String): Bitmap? = memoryCache.get(uri)

    suspend fun load(uri: String, mediaType: MediaType): Bitmap? {
        memoryCache.get(uri)?.let { return it }
        return withContext(Dispatchers.IO) {
            memoryCache.get(uri)?.let { return@withContext it }
            val keyMutex = inFlightLock.withLock { inFlight.getOrPut(uri) { Mutex() } }
            keyMutex.withLock {
                memoryCache.get(uri)?.let { return@withLock it }
                val cacheFile = File(thumbnailDirectory, cacheFileName(uri))
                val fromDisk = if (cacheFile.exists()) decodeFile(cacheFile.absolutePath) else null
                if (fromDisk != null) {
                    memoryCache.put(uri, fromDisk)
                    return@withLock fromDisk
                }
                extractSemaphore.withPermit {
                    val extracted = runCatching { extractBitmap(uri, mediaType) }.getOrNull()
                        ?: return@withPermit null
                    runCatching {
                        cacheFile.outputStream().use { stream ->
                            extracted.compress(Bitmap.CompressFormat.JPEG, 82, stream)
                        }
                    }
                    memoryCache.put(uri, extracted)
                    extracted
                }
            }
        }
    }

    /** 按 URI 驱逐内存与磁盘缩略图缓存；不触碰原始媒体文件，空列表直接返回。 */
    suspend fun remove(uris: Collection<String>) {
        val uniqueUris = uris.filter { it.isNotBlank() }.distinct()
        if (uniqueUris.isEmpty()) return
        withContext(Dispatchers.IO) {
            for (uri in uniqueUris) {
                memoryCache.remove(uri)
                runCatching { File(thumbnailDirectory, cacheFileName(uri)).delete() }
            }
        }
    }

    private fun extractBitmap(uri: String, mediaType: MediaType): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(appContext, Uri.parse(uri))
            val raw = if (mediaType == MediaType.VIDEO) {
                retriever.getFrameAtTime(FRAME_TIME_US, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: retriever.getFrameAtTime()
            } else {
                retriever.embeddedPicture?.let { bytes -> BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }
            }
            raw?.let { scaleToTarget(it) }
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun scaleToTarget(bitmap: Bitmap): Bitmap {
        if (bitmap.width <= TARGET_WIDTH) return bitmap
        val targetHeight = (bitmap.height * (TARGET_WIDTH.toFloat() / bitmap.width.toFloat()))
            .toInt()
            .coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(bitmap, TARGET_WIDTH, targetHeight, true)
        if (scaled !== bitmap) bitmap.recycle()
        return scaled
    }

    private fun decodeFile(path: String): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0) return null
        var sampleSize = 1
        while (bounds.outWidth / (sampleSize * 2) >= TARGET_WIDTH) sampleSize *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return BitmapFactory.decodeFile(path, options)
    }

    private fun cacheFileName(uri: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(uri.toByteArray())
        return digest.joinToString("") { byte -> "%02x".format(byte) } + ".jpg"
    }

    private companion object {
        const val MEMORY_CACHE_BYTES = 16 * 1024 * 1024
        const val TARGET_WIDTH = 480
        const val FRAME_TIME_US = 1_000_000L
    }
}
