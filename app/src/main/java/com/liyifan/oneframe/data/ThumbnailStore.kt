/*
[INPUT]: 依赖 android.content.Context、android.os.Build、MediaMetadataRetriever、BitmapFactory、LruCache、R.string/R.plurals 缓存错误资源、util.AppLog、util.withAppLocale、kotlinx.coroutines（含 CancellationException）与 domain.MediaType；依赖同包 ThumbnailDecodePolicy
[OUTPUT]: 导出 ThumbnailStore（视频帧/音频内嵌封面提取、内存 LRU 与磁盘 JPEG 缓存、按 URI 清理缓存、缓存统计 cacheUsage 与全量清理 clearCache）及 ThumbnailCacheUsage、ThumbnailCacheClearResult 数据类
[POS]: data 层的媒体缩略图读取器。构造期不执行磁盘操作，thumbnails 目录在首次加载并写入缓存时于 IO 线程按需创建；UI 通过 LocalThumbnailStore 共享单例；只读 ContentResolver URI，不改动原媒体文件；提取并发限制为 2；同 URI 加载互斥使用固定 64 段 Mutex 条带（按 uri.hashCode 映射，无按 URI 增长的内存表）；API 27+ 视频经 getScaledFrameAtTime 按 ThumbnailDecodePolicy 计算的目标尺寸直接缩放抽帧，API 26 回退全尺寸抽帧后缩放；提取、磁盘解码、缩放与内嵌封面解码均捕获 OutOfMemoryError，视频抽帧按 ThumbnailDecodePolicy.fallbackFrameBounds 逐档降半重试，仍不足或其它路径内存不足时记录 AppLog 并返回 null 占位不崩溃；媒体条目移除后经 remove 按 URI 驱逐内存与磁盘缓存；每次写入磁盘缓存后经 ThumbnailCachePolicy.filesToEvict 把 thumbnails 目录压回 128MB 上限（按最旧修改时间淘汰至 85%）；cacheUsage 统计 thumbnails 目录下 JPEG 缓存文件大小与数量（异常记录 AppLog 并返回 0），clearCache 清空内存 LRU 与磁盘 JPEG 文件但保留目录本身（失败明细经当前应用语言资源读取），并用清除代数保证清理期间在途提取完成后不写回旧缓存；提取、写缓存、淘汰、释放与清理异常均记录 AppLog 后降级。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.LruCache
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.util.AppLog
import com.liyifan.oneframe.util.withAppLocale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

data class ThumbnailCacheUsage(
    val bytes: Long,
    val fileCount: Int,
)

data class ThumbnailCacheClearResult(
    val clearedBytes: Long,
    val clearedFiles: Int,
    val errorMessage: String? = null,
) {
    val isSuccess: Boolean get() = errorMessage == null
}

class ThumbnailStore(context: Context) {
    private val appContext: Context = context.applicationContext
    private val thumbnailDirectory: File by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        File(appContext.cacheDir, "thumbnails")
    }
    private val extractSemaphore = Semaphore(permits = 2)
    private val loadLocks = Array(LOAD_LOCK_STRIPES) { Mutex() }
    private val cacheMutationLock = Mutex()
    private val trimLock = Mutex()

    @Volatile
    private var cacheGeneration = 0L

    private val memoryCache = object : LruCache<String, Bitmap>(MEMORY_CACHE_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    /** 同步读取内存缓存，用于首帧立即显示已加载过的缩略图。 */
    fun peek(uri: String): Bitmap? = memoryCache.get(uri)

    suspend fun load(uri: String, mediaType: MediaType): Bitmap? {
        memoryCache.get(uri)?.let { return it }
        return withContext(Dispatchers.IO) {
            memoryCache.get(uri)?.let { return@withContext it }
            val keyMutex = loadLockFor(uri)
            keyMutex.withLock {
                memoryCache.get(uri)?.let { return@withLock it }
                val generation = cacheMutationLock.withLock { cacheGeneration }
                val cacheFile = File(thumbnailDirectory, cacheFileName(uri))
                val fromDisk = if (cacheFile.exists()) {
                    decodeFileSafely(cacheFile.absolutePath, uri)
                } else {
                    null
                }
                if (fromDisk != null) {
                    cacheMutationLock.withLock {
                        if (cacheGeneration == generation) {
                            memoryCache.put(uri, fromDisk)
                        }
                    }
                    return@withLock fromDisk
                }
                extractSemaphore.withPermit {
                    val extracted = try {
                        extractBitmap(uri, mediaType)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: OutOfMemoryError) {
                        AppLog.w(TAG, "提取缩略图内存不足，已降级跳过 uri=$uri type=$mediaType", error)
                        null
                    } catch (error: Exception) {
                        AppLog.w(TAG, "提取缩略图失败 uri=$uri type=$mediaType", error)
                        null
                    }
                    if (extracted == null) return@withPermit null
                    cacheMutationLock.withLock {
                        if (cacheGeneration == generation) {
                            try {
                                thumbnailDirectory.mkdirs()
                                cacheFile.outputStream().use { stream ->
                                    extracted.compress(Bitmap.CompressFormat.JPEG, 82, stream)
                                }
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (error: Exception) {
                                AppLog.w(TAG, "写入缩略图缓存失败 uri=$uri", error)
                            }
                            memoryCache.put(uri, extracted)
                        }
                    }
                    trimDiskCacheIfNeeded()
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
                try {
                    File(thumbnailDirectory, cacheFileName(uri)).delete()
                } catch (error: Exception) {
                    AppLog.w(TAG, "删除缩略图磁盘缓存失败 uri=$uri", error)
                }
            }
        }
    }

    /** 统计磁盘缩略图缓存大小与文件数；目录不存在或统计异常时返回 0。 */
    suspend fun cacheUsage(): ThumbnailCacheUsage = withContext(Dispatchers.IO) {
        try {
            val files = thumbnailDirectory.listFiles()
            if (files == null) {
                ThumbnailCacheUsage(bytes = 0L, fileCount = 0)
            } else {
                var bytes = 0L
                var fileCount = 0
                for (file in files) {
                    if (!file.isFile || !file.name.endsWith(CACHE_FILE_SUFFIX)) continue
                    bytes += file.length()
                    fileCount++
                }
                ThumbnailCacheUsage(bytes = bytes, fileCount = fileCount)
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            AppLog.w(TAG, "统计缩略图缓存失败", error)
            ThumbnailCacheUsage(bytes = 0L, fileCount = 0)
        }
    }

    /** 清空内存 LRU 与磁盘 JPEG 缓存文件，保留 thumbnails 目录本身，不触碰原始媒体文件与播放进度。 */
    suspend fun clearCache(): ThumbnailCacheClearResult = withContext(Dispatchers.IO) {
        try {
            cacheMutationLock.withLock {
                cacheGeneration++
                memoryCache.evictAll()
                val files = thumbnailDirectory.listFiles()
                if (files == null) {
                    if (thumbnailDirectory.exists()) {
                        ThumbnailCacheClearResult(
                            0L,
                            0,
                            appContext.withAppLocale().getString(
                                R.string.settings_cache_error_unreadable_dir,
                            ),
                        )
                    } else {
                        ThumbnailCacheClearResult(0L, 0)
                    }
                } else {
                    var clearedBytes = 0L
                    var clearedFiles = 0
                    var failedFiles = 0
                    for (file in files) {
                        if (!file.isFile || !file.name.endsWith(CACHE_FILE_SUFFIX)) continue
                        val length = file.length()
                        when {
                            file.delete() -> {
                                clearedBytes += length
                                clearedFiles++
                            }
                            file.exists() -> failedFiles++
                        }
                    }
                    if (failedFiles > 0) {
                        ThumbnailCacheClearResult(
                            clearedBytes,
                            clearedFiles,
                            appContext.withAppLocale().resources.getQuantityString(
                                R.plurals.settings_cache_error_delete_partial_format,
                                failedFiles,
                                failedFiles,
                            ),
                        )
                    } else {
                        ThumbnailCacheClearResult(clearedBytes, clearedFiles)
                    }
                }
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            AppLog.e(TAG, "清理缩略图缓存失败", error)
            ThumbnailCacheClearResult(
                0L,
                0,
                appContext.withAppLocale().getString(R.string.settings_cache_error_clear_failed),
            )
        }
    }

    private fun loadLockFor(uri: String): Mutex =
        loadLocks[(uri.hashCode() and Int.MAX_VALUE) % LOAD_LOCK_STRIPES]

    private suspend fun trimDiskCacheIfNeeded() {
        trimLock.withLock {
            try {
                cacheMutationLock.withLock {
                    val files = thumbnailDirectory.listFiles() ?: return@withLock
                    val entries = files.asSequence()
                        .filter { it.isFile && it.name.endsWith(CACHE_FILE_SUFFIX) }
                        .map { file ->
                            ThumbnailCacheFile(
                                name = file.name,
                                sizeBytes = file.length(),
                                lastModifiedMs = file.lastModified(),
                            )
                        }
                        .toList()
                    val evictedNames = ThumbnailCachePolicy.filesToEvict(entries)
                    for (name in evictedNames) {
                        try {
                            if (!File(thumbnailDirectory, name).delete()) {
                                AppLog.w(TAG, "删除淘汰缩略图缓存失败 name=$name")
                            }
                        } catch (error: Exception) {
                            AppLog.w(TAG, "删除淘汰缩略图缓存异常 name=$name", error)
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                AppLog.w(TAG, "裁剪缩略图磁盘缓存失败", error)
            }
        }
    }

    private fun extractBitmap(uri: String, mediaType: MediaType): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(appContext, Uri.parse(uri))
            if (mediaType == MediaType.VIDEO) {
                extractVideoFrame(retriever, uri)
            } else {
                extractEmbeddedPicture(retriever, uri)
            }
        } catch (error: OutOfMemoryError) {
            AppLog.w(TAG, "提取缩略图内存不足 uri=$uri type=$mediaType", error)
            null
        } finally {
            try {
                retriever.release()
            } catch (error: Exception) {
                AppLog.w(TAG, "释放 MediaMetadataRetriever 失败 uri=$uri", error)
            }
        }
    }

    private fun extractVideoFrame(retriever: MediaMetadataRetriever, uri: String): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            var target = scaledFrameBounds(retriever)
            while (true) {
                try {
                    val frame = retriever.getScaledFrameAtTime(
                        FRAME_TIME_US,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                        target.width,
                        target.height,
                    ) ?: retriever.getScaledFrameAtTime(
                        0L,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                        target.width,
                        target.height,
                    )
                    return frame
                } catch (error: OutOfMemoryError) {
                    AppLog.w(TAG, "缩放抽帧内存不足，降低尺寸重试 uri=$uri width=${target.width}", error)
                    target = ThumbnailDecodePolicy.fallbackFrameBounds(target) ?: return null
                }
            }
        }
        val raw = retriever.getFrameAtTime(FRAME_TIME_US, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            ?: retriever.getFrameAtTime()
            ?: return null
        return scaleToTarget(raw, uri)
    }

    private fun scaledFrameBounds(retriever: MediaMetadataRetriever): ThumbnailSize {
        val sourceWidth = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
            ?.toIntOrNull() ?: 0
        val sourceHeight = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
            ?.toIntOrNull() ?: 0
        val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
            ?.toIntOrNull() ?: 0
        val rotated = rotation == 90 || rotation == 270
        val displayWidth = if (rotated) sourceHeight else sourceWidth
        val displayHeight = if (rotated) sourceWidth else sourceHeight
        return ThumbnailDecodePolicy.frameBounds(displayWidth, displayHeight)
    }

    private fun extractEmbeddedPicture(retriever: MediaMetadataRetriever, uri: String): Bitmap? {
        val bytes = retriever.embeddedPicture ?: return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val sampleSize = ThumbnailDecodePolicy.sampleSizeForWidth(bounds.outWidth)
            val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options) ?: return null
            scaleToTarget(decoded, uri)
        } catch (error: OutOfMemoryError) {
            AppLog.w(TAG, "解码内嵌封面内存不足 uri=$uri", error)
            null
        }
    }

    private fun scaleToTarget(bitmap: Bitmap, uri: String): Bitmap? {
        val target = ThumbnailDecodePolicy.scaledSize(bitmap.width, bitmap.height) ?: return bitmap
        if (target.width == bitmap.width && target.height == bitmap.height) return bitmap
        return try {
            val scaled = Bitmap.createScaledBitmap(bitmap, target.width, target.height, true)
            if (scaled !== bitmap) bitmap.recycle()
            scaled
        } catch (error: OutOfMemoryError) {
            AppLog.w(TAG, "缩放缩略图内存不足 uri=$uri width=${bitmap.width} height=${bitmap.height}", error)
            runCatching { bitmap.recycle() }
            null
        }
    }

    private fun decodeFileSafely(path: String, uri: String): Bitmap? = try {
        decodeFile(path)
    } catch (error: OutOfMemoryError) {
        AppLog.w(TAG, "解码磁盘缩略图内存不足 uri=$uri", error)
        null
    }

    private fun decodeFile(path: String): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0) return null
        val sampleSize = ThumbnailDecodePolicy.sampleSizeForWidth(bounds.outWidth)
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return BitmapFactory.decodeFile(path, options)
    }

    private fun cacheFileName(uri: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(uri.toByteArray())
        return digest.joinToString("") { byte -> "%02x".format(byte) } + CACHE_FILE_SUFFIX
    }

    private companion object {
        const val TAG = "ThumbnailStore"
        const val LOAD_LOCK_STRIPES = 64
        const val MEMORY_CACHE_BYTES = 16 * 1024 * 1024
        const val FRAME_TIME_US = 1_000_000L
        const val CACHE_FILE_SUFFIX = ".jpg"
    }
}
