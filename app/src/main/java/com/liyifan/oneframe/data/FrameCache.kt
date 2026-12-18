/*
[INPUT]: 依赖 util.AppLog、android.content.Context、android.graphics.Bitmap/BitmapFactory、android.media.MediaMetadataRetriever、android.net.Uri、android.os.Build、android.util.LruCache、kotlinx.coroutines.CancellationException 与 java.io.File/java.security.MessageDigest
[OUTPUT]: 导出 FrameMemoryCache（按字节预算的 LruCache 帧内存缓存包装）、FrameDiskCache（SHA-1 文件名、预览目录/帧文件名、flat/recursive 文件收集与用量统计、清理、按最旧修改时间或自定义策略淘汰、JPEG 原子/直接落盘与异常降级）与 MediaFrameExtractor（MediaMetadataRetriever 创建/绑定失败安全释放/托管释放、普通/缩放抽帧与 OOM 降半重试、采样/配置解码、内嵌封面图像解码与缩放）
[POS]: data 层的帧提取与缓存共享内核。ThumbnailStore 用它承载 16MB 内存 LRU、thumbnails 目录 JPEG 缓存与 1 秒关键帧抽帧解码策略；ui.player.PlayerSeekPreview 用它承载 8MB 内存 LRU、seek_previews 时间桶缓存、RGB_565 磁盘解码与 RGB 抽帧策略；两处只保留目标尺寸、帧时间、写入质量、清理上限与预加载节奏等策略参数，异常与 OutOfMemoryError 在核心里统一捕获、先记录 AppLog 再经回调交由调用方补充上下文后降级返回 null。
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
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import com.liyifan.oneframe.util.AppLog

private const val TAG = "FrameCache"

/** 帧内存 LRU 公共内核：按传入的字节估算函数控制预算，行为与 android.util.LruCache 一致。 */
internal class FrameMemoryCache<K : Any>(
    maxSizeBytes: Int,
    sizeOf: (K, Bitmap) -> Int,
) {
    private val sizeCalculator: (K, Bitmap) -> Int = sizeOf
    private val cache = object : LruCache<K, Bitmap>(maxSizeBytes) {
        override fun sizeOf(key: K, value: Bitmap): Int = sizeCalculator(key, value)
    }

    fun get(key: K): Bitmap? = cache.get(key)

    fun put(key: K, value: Bitmap) {
        cache.put(key, value)
    }

    fun remove(key: K) {
        cache.remove(key)
    }

    fun evictAll() {
        cache.evictAll()
    }

    fun snapshot(): Map<K, Bitmap> = cache.snapshot()
}

/** 帧磁盘缓存公共内核：命名、统计、清理与按最旧修改时间淘汰均集中于此，不持有 Android Context。 */
internal object FrameDiskCache {
    private const val HASH_ALGORITHM = "SHA-1"

    data class Usage(
        val bytes: Long,
        val fileCount: Int,
    )

    data class ClearResult(
        val clearedBytes: Long,
        val clearedFiles: Int,
        val failed: Boolean,
        val failedFiles: Int = 0,
        val unreadableDirectory: Boolean = false,
    ) {
        val isSuccess: Boolean get() = !failed
    }

    data class TrimResult(
        val deletedFiles: Int,
        val deletedBytes: Long,
    )

    /** 媒体 URI 的 SHA-1 十六进制文件名加后缀，供 thumbnails 平铺缓存命名。 */
    fun sha1FileName(key: String, suffix: String): String {
        val digest = MessageDigest.getInstance(HASH_ALGORITHM).digest(key.toByteArray())
        return digest.joinToString("") { byte -> "%02x".format(byte) } + suffix
    }

    /** seek_previews 按媒体 URI 的哈希目录名隔离时间桶文件。 */
    fun previewDirectoryName(uri: String): String = uri.hashCode().toUInt().toString(16)

    /** seek_previews 时间桶帧文件名。 */
    fun previewFileName(bucket: Long): String = "$bucket.jpg"

    /** 收集目录下满足条件的文件；flat 模式只看直接子文件，recursive 模式深度遍历。 */
    fun collectFiles(
        root: File,
        recursive: Boolean,
        accept: (File) -> Boolean = { true },
    ): List<File> {
        if (!root.exists()) return emptyList()
        if (!recursive) {
            val children = root.listFiles() ?: return emptyList()
            return children.filter { child -> child.isFile && accept(child) }
        }
        val result = ArrayList<File>()
        val stack = ArrayDeque<File>()
        stack.addLast(root)
        while (stack.isNotEmpty()) {
            val directory = stack.removeLast()
            val children = directory.listFiles() ?: continue
            for (child in children) {
                if (child.isDirectory) {
                    stack.addLast(child)
                } else if (child.isFile && accept(child)) {
                    result += child
                }
            }
        }
        return result
    }

    /** 统计缓存目录文件总字节数与文件数；目录缺失、不可读或异常时返回 0 并经 onError 记录。 */
    fun usage(
        root: File,
        recursive: Boolean,
        accept: (File) -> Boolean = { true },
        onError: ((Exception) -> Unit)? = null,
    ): Usage = try {
        val files = collectFiles(root, recursive, accept)
        Usage(bytes = files.sumOf { it.length() }, fileCount = files.size)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        AppLog.w(TAG, "帧缓存操作失败", error)
        onError?.invoke(error)
        Usage(bytes = 0L, fileCount = 0)
    }

    /** 平铺目录清理：只删除满足 accept 的直接子文件，保留目录本身与其余文件。 */
    fun clearFlat(
        root: File,
        accept: (File) -> Boolean = { true },
    ): ClearResult {
        val children = root.listFiles()
        if (children == null) {
            return if (root.exists()) {
                ClearResult(
                    clearedBytes = 0L,
                    clearedFiles = 0,
                    failed = true,
                    failedFiles = 1,
                    unreadableDirectory = true,
                )
            } else {
                ClearResult(clearedBytes = 0L, clearedFiles = 0, failed = false)
            }
        }
        var clearedBytes = 0L
        var clearedFiles = 0
        var failedFiles = 0
        for (child in children) {
            if (!child.isFile || !accept(child)) continue
            val length = child.length()
            if (child.delete()) {
                clearedBytes += length
                clearedFiles++
            } else if (child.exists()) {
                failedFiles++
            }
        }
        return ClearResult(
            clearedBytes = clearedBytes,
            clearedFiles = clearedFiles,
            failed = failedFiles > 0,
            failedFiles = failedFiles,
        )
    }

    /** 递归清理目录下全部文件与子目录，保留根目录本身。 */
    fun clearRecursive(root: File): ClearResult {
        if (!root.exists()) return ClearResult(clearedBytes = 0L, clearedFiles = 0, failed = false)
        return clearChildren(root)
    }

    private fun clearChildren(directory: File): ClearResult {
        val children = directory.listFiles()
            ?: return ClearResult(
                clearedBytes = 0L,
                clearedFiles = 0,
                failed = true,
                failedFiles = 1,
                unreadableDirectory = true,
            )
        var clearedBytes = 0L
        var clearedFiles = 0
        var failedFiles = 0
        for (child in children) {
            if (child.isDirectory) {
                val nested = clearChildren(child)
                clearedBytes += nested.clearedBytes
                clearedFiles += nested.clearedFiles
                failedFiles += nested.failedFiles
                if (child.exists() && !child.delete() && child.exists()) failedFiles++
            } else {
                val length = child.length()
                if (child.delete()) {
                    clearedBytes += length
                    clearedFiles++
                } else if (child.exists()) {
                    failedFiles++
                }
            }
        }
        return ClearResult(
            clearedBytes = clearedBytes,
            clearedFiles = clearedFiles,
            failed = failedFiles > 0,
            failedFiles = failedFiles,
        )
    }

    /** 按 lastModified 升序、同时间按路径稳定排序，供最旧优先淘汰复用。 */
    fun oldestFirst(files: List<File>): List<File> =
        files.sortedWith(compareBy<File> { file -> file.lastModified() }.thenBy { file -> file.path })

    /** 递归/平铺裁剪：总字节数与文件数任一超过上限时按最旧优先删除，直至两项均满足。 */
    fun trimToLimits(
        root: File,
        maxBytes: Long,
        maxFiles: Int,
        recursive: Boolean,
        accept: (File) -> Boolean = { true },
        pruneEmptyDirs: Boolean = false,
        onDeleteFailure: ((File, Throwable?) -> Unit)? = null,
        onError: ((Exception) -> Unit)? = null,
    ): TrimResult {
        if (maxBytes < 0L || maxFiles < 0) return TrimResult(deletedFiles = 0, deletedBytes = 0L)
        return try {
            val files = collectFiles(root, recursive, accept)
            if (files.isEmpty()) return TrimResult(deletedFiles = 0, deletedBytes = 0L)
            var totalBytes = files.sumOf { it.length() }
            var totalFiles = files.size
            if (totalBytes <= maxBytes && totalFiles <= maxFiles) {
                return TrimResult(deletedFiles = 0, deletedBytes = 0L)
            }
            var deletedFiles = 0
            var deletedBytes = 0L
            for (file in oldestFirst(files)) {
                if (totalBytes <= maxBytes && totalFiles <= maxFiles) break
                val length = file.length()
                try {
                    if (file.delete()) {
                        totalBytes -= length
                        totalFiles--
                        deletedFiles++
                        deletedBytes += length
                    } else if (file.exists()) {
                        onDeleteFailure?.invoke(file, null)
                    }
                } catch (error: Exception) {
                    AppLog.w(TAG, "帧缓存操作失败", error)
                    onDeleteFailure?.invoke(file, error)
                }
            }
            if (pruneEmptyDirs) pruneEmptyDirectories(root)
            TrimResult(deletedFiles = deletedFiles, deletedBytes = deletedBytes)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            AppLog.w(TAG, "帧缓存操作失败", error)
            onError?.invoke(error)
            TrimResult(deletedFiles = 0, deletedBytes = 0L)
        }
    }

    /** 按自定义选择器（如缩略图 85% 目标策略）删除选中文件，共享收集、删除与异常日志路径。 */
    fun trimSelected(
        root: File,
        recursive: Boolean,
        accept: (File) -> Boolean,
        pruneEmptyDirs: Boolean = false,
        onDeleteFailure: ((File, Throwable?) -> Unit)? = null,
        onError: ((Exception) -> Unit)? = null,
        select: (List<File>) -> List<File>,
    ): TrimResult {
        return try {
            val files = collectFiles(root, recursive, accept)
            if (files.isEmpty()) return TrimResult(deletedFiles = 0, deletedBytes = 0L)
            val selected = select(files)
            var deletedFiles = 0
            var deletedBytes = 0L
            for (file in selected) {
                val length = file.length()
                try {
                    if (file.delete()) {
                        deletedFiles++
                        deletedBytes += length
                    } else {
                        onDeleteFailure?.invoke(file, null)
                    }
                } catch (error: Exception) {
                    AppLog.w(TAG, "帧缓存操作失败", error)
                    onDeleteFailure?.invoke(file, error)
                }
            }
            if (pruneEmptyDirs) pruneEmptyDirectories(root)
            TrimResult(deletedFiles = deletedFiles, deletedBytes = deletedBytes)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            AppLog.w(TAG, "帧缓存操作失败", error)
            onError?.invoke(error)
            TrimResult(deletedFiles = 0, deletedBytes = 0L)
        }
    }

    /** 将 Bitmap 压缩为 JPEG：atomic 模式写临时文件后改名覆盖，直接模式顺序写入。 */
    fun writeJpeg(
        file: File,
        bitmap: Bitmap,
        quality: Int,
        atomic: Boolean,
        onFailure: ((Exception) -> Unit)? = null,
    ): Boolean = try {
        file.parentFile?.mkdirs()
        if (atomic) {
            val temp = File(file.parentFile, "${file.name}.tmp")
            temp.outputStream().use { stream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, stream)
            }
            if (!temp.renameTo(file)) {
                temp.copyTo(file, overwrite = true)
                temp.delete()
            }
        } else {
            file.outputStream().use { stream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, stream)
            }
        }
        true
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        AppLog.w(TAG, "帧缓存操作失败", error)
        onFailure?.invoke(error)
        false
    }

    /** 删除单个缓存文件，异常经 onError 记录并返回 false。 */
    fun deleteFile(file: File, onError: ((Exception) -> Unit)? = null): Boolean = try {
        file.delete()
    } catch (error: Exception) {
        AppLog.w(TAG, "帧缓存操作失败", error)
        onError?.invoke(error)
        false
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

/** 帧提取与解码公共内核：统一 MediaMetadataRetriever 生命周期、抽帧、采样/缩放与 OOM 降级。 */
internal object MediaFrameExtractor {
    enum class FallbackKind {
        SAME_TIME,
        FIRST_FRAME,
    }

    /**
     * 创建并绑定数据源；setDataSource 失败时立即安全释放 retriever 后原样抛出，
     * 避免网络直链/失效权限 URI 反复拖动时累积未释放的 native retriever。
     */
    fun createRetriever(context: Context, uri: Uri): MediaMetadataRetriever =
        bindOrRelease(
            create = { MediaMetadataRetriever() },
            bind = { retriever -> retriever.setDataSource(context, uri) },
            release = { retriever -> releaseSafely(retriever) },
        )

    /**
     * 通用绑定托管：bind 抛错时先 release 资源再原样抛出原始异常，
     * 释放异常仅记录日志不掩盖绑定失败原因。
     */
    internal fun <T> bindOrRelease(
        create: () -> T,
        bind: (T) -> Unit,
        release: (T) -> Unit,
    ): T {
        val resource = create()
        return try {
            bind(resource)
            resource
        } catch (error: Throwable) {
            try {
                release(resource)
            } catch (releaseError: Throwable) {
                AppLog.w(TAG, "帧缓存操作失败", releaseError)
            }
            throw error
        }
    }

    /** 释放 retriever 并吞掉释放异常，经 onError 记录。 */
    fun releaseSafely(
        retriever: MediaMetadataRetriever?,
        onError: ((Exception) -> Unit)? = null,
    ) {
        if (retriever == null) return
        try {
            retriever.release()
        } catch (error: Exception) {
            AppLog.w(TAG, "帧缓存操作失败", error)
            onError?.invoke(error)
        }
    }

    /** 托管一次性 retriever：绑定 URI、执行抽取、捕获 OOM/异常降级并始终释放。 */
    fun extractWithRetriever(
        context: Context,
        uri: Uri,
        onOutOfMemory: ((OutOfMemoryError) -> Unit)? = null,
        onError: ((Exception) -> Unit)? = null,
        onReleaseError: ((Exception) -> Unit)? = null,
        block: (MediaMetadataRetriever) -> Bitmap?,
    ): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            block(retriever)
        } catch (error: OutOfMemoryError) {
            onOutOfMemory?.invoke(error)
            null
        } catch (error: Exception) {
            AppLog.w(TAG, "帧缓存操作失败", error)
            onError?.invoke(error)
            null
        } finally {
            releaseSafely(retriever, onReleaseError)
        }
    }

    /** 抽取指定时间帧并按 FallbackKind 兜底，捕获 OOM/异常降级返回 null。 */
    fun extractFrame(
        retriever: MediaMetadataRetriever,
        timeUs: Long,
        option: Int,
        fallback: FallbackKind,
        onOutOfMemory: ((OutOfMemoryError) -> Unit)? = null,
        onError: ((Exception) -> Unit)? = null,
    ): Bitmap? = try {
        retriever.getFrameAtTime(timeUs, option) ?: when (fallback) {
            FallbackKind.SAME_TIME -> retriever.getFrameAtTime(timeUs)
            FallbackKind.FIRST_FRAME -> retriever.getFrameAtTime()
        }
    } catch (error: OutOfMemoryError) {
        onOutOfMemory?.invoke(error)
        null
    } catch (error: Exception) {
        AppLog.w(TAG, "帧缓存操作失败", error)
        onError?.invoke(error)
        null
    }

    /**
     * 视频帧抽取：API 27+ 按目标包围尺寸调用 getScaledFrameAtTime，OOM 时经 fallbackBounds 降档重试；
     * API 26 回退 getFrameAtTime 全尺寸抽帧，由调用方按 policy 缩放。
     */
    fun extractScaledVideoFrame(
        retriever: MediaMetadataRetriever,
        timeUs: Long,
        option: Int,
        initialBounds: ThumbnailSize,
        fallbackBounds: (ThumbnailSize) -> ThumbnailSize?,
        onOutOfMemory: (OutOfMemoryError, ThumbnailSize) -> Unit = { _, _ -> },
        onError: ((Exception) -> Unit)? = null,
    ): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            var target = initialBounds
            while (true) {
                try {
                    return retriever.getScaledFrameAtTime(
                        timeUs,
                        option,
                        target.width,
                        target.height,
                    ) ?: retriever.getScaledFrameAtTime(
                        0L,
                        option,
                        target.width,
                        target.height,
                    )
                } catch (error: OutOfMemoryError) {
                    onOutOfMemory(error, target)
                    target = fallbackBounds(target) ?: return null
                } catch (error: Exception) {
                    AppLog.w(TAG, "帧缓存操作失败", error)
                    onError?.invoke(error)
                    return null
                }
            }
        }
        return extractFrame(
            retriever = retriever,
            timeUs = timeUs,
            option = option,
            fallback = FallbackKind.FIRST_FRAME,
            onOutOfMemory = { error -> onOutOfMemory(error, initialBounds) },
            onError = onError,
        )
    }

    /** 磁盘帧解码：可带 RGB_565 等 Options 或按采样率解码，OOM 与异常均降级返回 null。 */
    fun decodeFile(
        file: File,
        options: BitmapFactory.Options? = null,
        onOutOfMemory: ((OutOfMemoryError) -> Unit)? = null,
        onError: ((Exception) -> Unit)? = null,
    ): Bitmap? = try {
        if (options == null) {
            BitmapFactory.decodeFile(file.absolutePath)
        } else {
            BitmapFactory.decodeFile(file.absolutePath, options)
        }
    } catch (error: OutOfMemoryError) {
        onOutOfMemory?.invoke(error)
        null
    } catch (error: Exception) {
        AppLog.w(TAG, "帧缓存操作失败", error)
        onError?.invoke(error)
        null
    }

    /** 磁盘 JPEG 先读边界再按 sampleSizeForWidth 采样解码，避免整图解码 OOM。 */
    fun decodeSampledFile(
        file: File,
        sampleSizeForWidth: (Int) -> Int,
        onOutOfMemory: ((OutOfMemoryError) -> Unit)? = null,
        onError: ((Exception) -> Unit)? = null,
    ): Bitmap? = try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0) {
            null
        } else {
            val options = BitmapFactory.Options().apply {
                inSampleSize = sampleSizeForWidth(bounds.outWidth)
            }
            BitmapFactory.decodeFile(file.absolutePath, options)
        }
    } catch (error: OutOfMemoryError) {
        onOutOfMemory?.invoke(error)
        null
    } catch (error: Exception) {
        AppLog.w(TAG, "帧缓存操作失败", error)
        onError?.invoke(error)
        null
    }

    /** 解码音频内嵌封面字节：先读边界再按 sampleSizeForWidth 采样。 */
    fun decodeEmbeddedPicture(
        bytes: ByteArray,
        sampleSizeForWidth: (Int) -> Int,
        onOutOfMemory: ((OutOfMemoryError) -> Unit)? = null,
        onError: ((Exception) -> Unit)? = null,
    ): Bitmap? = try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val sampleSize = sampleSizeForWidth(bounds.outWidth)
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    } catch (error: OutOfMemoryError) {
        onOutOfMemory?.invoke(error)
        null
    } catch (error: Exception) {
        AppLog.w(TAG, "帧缓存操作失败", error)
        onError?.invoke(error)
        null
    }

    /** 等比缩放到最大宽度：仅当宽于上限时计算目标高度并缩放，供进度预览使用。 */
    fun scaledHeightForMaxWidth(sourceWidth: Int, sourceHeight: Int, maxWidthPx: Int): Int =
        (sourceHeight * (maxWidthPx.toFloat() / sourceWidth))
            .toInt()
            .coerceAtLeast(1)

    /** 按目标宽高缩放并回收原图，OOM 时按 recycleOnFailure 决定是否回收并返回 null。 */
    fun scaleBitmap(
        bitmap: Bitmap,
        targetWidth: Int,
        targetHeight: Int,
        onOutOfMemory: ((OutOfMemoryError, Bitmap) -> Unit)? = null,
        recycleOnFailure: Boolean = true,
    ): Bitmap? {
        if (targetWidth == bitmap.width && targetHeight == bitmap.height) return bitmap
        return try {
            val scaled = Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
            if (scaled !== bitmap) bitmap.recycle()
            scaled
        } catch (error: OutOfMemoryError) {
            onOutOfMemory?.invoke(error, bitmap)
            if (recycleOnFailure) runCatching { bitmap.recycle() }
            null
        }
    }

    /** 宽度超过上限时等比缩小到 maxWidthPx；不超限直接返回原图。 */
    fun scaleDownToMaxWidth(
        bitmap: Bitmap,
        maxWidthPx: Int,
    ): Bitmap? {
        if (bitmap.width <= maxWidthPx || bitmap.width <= 0) return bitmap
        val targetHeight = scaledHeightForMaxWidth(bitmap.width, bitmap.height, maxWidthPx)
        return scaleBitmap(
            bitmap = bitmap,
            targetWidth = maxWidthPx,
            targetHeight = targetHeight,
            recycleOnFailure = false,
        )
    }
}
