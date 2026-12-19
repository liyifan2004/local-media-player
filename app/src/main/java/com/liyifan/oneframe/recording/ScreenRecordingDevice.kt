/*
[INPUT]: 依赖 android.content（Context、ContentValues）、android.hardware.display.DisplayManager、android.media.MediaRecorder、android.net.Uri、android.os（Build、Environment、ParcelFileDescriptor）、android.provider.MediaStore、android.util.DisplayMetrics、util.AppLog、android.view（Display、Surface、WindowManager）与 java.io.File；依赖同包 PendingMediaDisposition、RecordingDimensions、ScreenRecordingPolicy、RecordingSavedSegment、ScreenRecordingAudioMerger
[OUTPUT]: 导出 ScreenRecordingDisplayInfo（当前窗口方向尺寸、densityDpi 与 rotation）、ScreenRecordingOutputTarget（描述符、文件名、MediaStore URI、应用文件与落盘模式）与 ScreenRecordingDevice（resolveDisplayInfo、prepareOutput、commitOutput、discardOutput、readSavedSegment、cleanupStalePendingOutputs、createRecorder、configureRecorder、createTempMediaFile、mergeVideoWithAudio、writeOutputFromFile、cleanupWorkingFiles）
[POS]: recording 包的设备适配层。ScreenRecordingService 经它读取当前方向的显示尺寸与旋转、准备 MediaStore 或应用专属目录输出目标、在工作缓存目录创建临时媒体文件、构造并配置仅视频 H264 MP4 MediaRecorder（固定无音频源，配置顺序为 source → outputFormat → outputFile → video encoder → rates → prepare）、经 ScreenRecordingAudioMerger 把临时视频与内部音频合流为最终 MP4、把已完成媒体复制到目标描述符、提交或删除输出（失败均记录 AppLog）；MediaStore 待提交条目的 URI 记入 SharedPreferences，提交或删除成功后移除；cleanupStalePendingOutputs 按 ScreenRecordingPolicy.pendingMediaDisposition 清理进程被杀遗留的 IS_PENDING 条目，经 ScreenRecordingPolicy.remainingPendingUris 只从当前集合移除本次已处置 URI（保留未处置与并发新增 URI，可重复调用幂等），应用启动后台 IO 协程与 ScreenRecordingService 启动时均调用，异常记录 AppLog 不抛出；cleanupWorkingFiles 清空录屏工作缓存目录遗留的临时视频、音频与合流文件；提交后经 readSavedSegment 查询 MediaStore 分段的 SIZE/DURATION/DATE_ADDED 生成入库轻量数据（失败记录 AppLog 并回退 0，仅 API 29+ MediaStore 目标返回）；不持有任何资源生命周期，描述符关闭与释放由服务负责。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.recording

import android.content.ContentValues
import android.content.Context
import android.hardware.display.DisplayManager
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.util.DisplayMetrics
import android.view.Display
import android.view.Surface
import android.view.WindowManager
import androidx.annotation.RequiresApi
import com.liyifan.oneframe.util.AppLog
import java.io.File

internal data class ScreenRecordingDisplayInfo(
    val widthPixels: Int,
    val heightPixels: Int,
    val densityDpi: Int,
    val rotation: Int,
)

internal data class ScreenRecordingOutputTarget(
    val descriptor: ParcelFileDescriptor,
    val fileName: String,
    val mediaStoreUri: Uri?,
    val file: File?,
    val savedToMediaStore: Boolean,
)

internal class ScreenRecordingDevice(private val context: Context) {
    @Suppress("DEPRECATION")
    fun resolveDisplayInfo(): ScreenRecordingDisplayInfo? {
        val resourceMetrics = context.resources.displayMetrics
        val fallbackDensityDpi = resourceMetrics.densityDpi
            .takeIf { it > 0 }
            ?: DisplayMetrics.DENSITY_DEFAULT
        val windowManager = context.getSystemService(WindowManager::class.java)
        val displayManager = context.getSystemService(DisplayManager::class.java)
        val display = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
            ?: windowManager?.defaultDisplay
        val rotation = display?.rotation ?: Surface.ROTATION_0
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = runCatching { windowManager?.maximumWindowMetrics?.bounds }
                .onFailure { AppLog.w(TAG, "读取窗口尺寸失败", it) }
                .getOrNull()
            if (bounds != null && bounds.width() > 0 && bounds.height() > 0) {
                return ScreenRecordingDisplayInfo(
                    widthPixels = bounds.width(),
                    heightPixels = bounds.height(),
                    densityDpi = fallbackDensityDpi,
                    rotation = rotation,
                )
            }
        }
        val legacyMetrics = DisplayMetrics()
        runCatching { display?.getRealMetrics(legacyMetrics) }
            .onFailure { AppLog.w(TAG, "读取旧版显示指标失败", it) }
        if (legacyMetrics.widthPixels > 0 && legacyMetrics.heightPixels > 0) {
            return ScreenRecordingDisplayInfo(
                widthPixels = legacyMetrics.widthPixels,
                heightPixels = legacyMetrics.heightPixels,
                densityDpi = legacyMetrics.densityDpi.takeIf { it > 0 } ?: fallbackDensityDpi,
                rotation = rotation,
            )
        }
        if (resourceMetrics.widthPixels > 0 && resourceMetrics.heightPixels > 0) {
            return ScreenRecordingDisplayInfo(
                widthPixels = resourceMetrics.widthPixels,
                heightPixels = resourceMetrics.heightPixels,
                densityDpi = fallbackDensityDpi,
                rotation = rotation,
            )
        }
        return null
    }

    fun prepareOutput(fileName: String): ScreenRecordingOutputTarget? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        createMediaStoreOutput(fileName)
    } else {
        createAppStorageOutput(fileName)
    }

    fun commitOutput(target: ScreenRecordingOutputTarget): Boolean {
        if (target.savedToMediaStore && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val uri = target.mediaStoreUri ?: return false
            val completed = ContentValues().apply {
                put(MediaStore.Video.Media.IS_PENDING, 0)
            }
            val updated = runCatching {
                context.contentResolver.update(uri, completed, null, null)
            }.onFailure { AppLog.e(TAG, "提交录屏 MediaStore 输出失败 uri=$uri", it) }
                .getOrDefault(0)
            if (updated > 0) clearPendingUri(uri)
            return updated > 0
        }
        val file = target.file ?: return false
        return file.exists() && file.length() > 0L
    }

    fun discardOutput(target: ScreenRecordingOutputTarget) {
        val uri = target.mediaStoreUri
        if (target.savedToMediaStore && uri != null) {
            runCatching { context.contentResolver.delete(uri, null, null) }
                .onSuccess { clearPendingUri(uri) }
                .onFailure { AppLog.w(TAG, "删除录屏 MediaStore 条目失败 uri=$uri", it) }
        }
        val file = target.file
        if (!target.savedToMediaStore && file != null) {
            runCatching { if (file.exists()) file.delete() }
                .onFailure { AppLog.w(TAG, "删除录屏本地文件失败 file=${file.name}", it) }
        }
    }

    /**
     * 清理上次进程异常退出遗留的 IS_PENDING MediaStore 条目，避免永久不可见占用存储。
     * 仅从当前待清理集合移除本次已处置 URI，保留查询失败/删除失败与并发新增 URI，可重复调用幂等。
     */
    fun cleanupStalePendingOutputs() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        try {
            val pending = synchronized(pendingLock) { pendingUris() }
            if (pending.isEmpty()) return
            val resolved = mutableSetOf<String>()
            for (uriValue in pending) {
                val uri = runCatching { Uri.parse(uriValue) }.getOrNull()
                if (uri == null) {
                    resolved.add(uriValue)
                    continue
                }
                val queryResult = queryPendingState(uri)
                when (
                    ScreenRecordingPolicy.pendingMediaDisposition(
                        queryFailed = queryResult == null,
                        entryFound = queryResult?.entryFound == true,
                        isPending = queryResult?.isPending == true,
                    )
                ) {
                    PendingMediaDisposition.KEEP -> Unit
                    PendingMediaDisposition.FORGET -> resolved.add(uriValue)
                    PendingMediaDisposition.DELETE -> {
                        val deleteFailed = runCatching {
                            context.contentResolver.delete(uri, null, null)
                        }.onFailure {
                            AppLog.w(TAG, "删除遗留 IS_PENDING 录屏条目失败 uri=$uri", it)
                        }.isFailure
                        if (!deleteFailed) resolved.add(uriValue)
                    }
                }
            }
            if (resolved.isEmpty()) return
            synchronized(pendingLock) {
                val current = pendingUris()
                val updated = ScreenRecordingPolicy.remainingPendingUris(current, resolved)
                if (updated != current) {
                    pendingPreferences().edit().putStringSet(KEY_PENDING_URIS, updated).commit()
                }
            }
        } catch (error: RuntimeException) {
            AppLog.w(TAG, "清理遗留 IS_PENDING 录屏条目失败", error)
        }
    }

    private data class PendingQueryResult(val entryFound: Boolean, val isPending: Boolean)

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun queryPendingState(uri: Uri): PendingQueryResult? = runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(MediaStore.Video.Media.IS_PENDING),
            null,
            null,
            null,
        )?.use { cursor ->
            if (!cursor.moveToFirst()) {
                return@use PendingQueryResult(entryFound = false, isPending = false)
            }
            val pendingIndex = cursor.getColumnIndex(MediaStore.Video.Media.IS_PENDING)
            val isPending = pendingIndex >= 0 &&
                !cursor.isNull(pendingIndex) &&
                cursor.getInt(pendingIndex) != 0
            PendingQueryResult(entryFound = true, isPending = isPending)
        } ?: PendingQueryResult(entryFound = false, isPending = false)
    }.onFailure { AppLog.w(TAG, "查询遗留录屏条目失败 uri=$uri", it) }.getOrNull()

    fun readSavedSegment(target: ScreenRecordingOutputTarget): RecordingSavedSegment? {
        if (!target.savedToMediaStore || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val uri = target.mediaStoreUri ?: return null
        var sizeBytes = 0L
        var durationMs = 0L
        var dateAddedMs = 0L
        runCatching {
            val projection = arrayOf(
                MediaStore.MediaColumns.SIZE,
                MediaStore.MediaColumns.DURATION,
                MediaStore.MediaColumns.DATE_ADDED,
            )
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (!cursor.moveToFirst()) return@use
                val sizeColumn = cursor.getColumnIndex(MediaStore.MediaColumns.SIZE)
                val durationColumn = cursor.getColumnIndex(MediaStore.MediaColumns.DURATION)
                val dateAddedColumn = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_ADDED)
                if (sizeColumn >= 0 && !cursor.isNull(sizeColumn)) {
                    sizeBytes = cursor.getLong(sizeColumn).coerceAtLeast(0L)
                }
                if (durationColumn >= 0 && !cursor.isNull(durationColumn)) {
                    durationMs = cursor.getLong(durationColumn).coerceAtLeast(0L)
                }
                if (dateAddedColumn >= 0 && !cursor.isNull(dateAddedColumn)) {
                    dateAddedMs = cursor.getLong(dateAddedColumn).coerceAtLeast(0L) * 1_000L
                }
            }
        }.onFailure { AppLog.w(TAG, "读取录屏分段元数据失败 uri=$uri", it) }
        return RecordingSavedSegment(
            uri = uri.toString(),
            fileName = target.fileName,
            sizeBytes = sizeBytes,
            durationMs = durationMs,
            dateAddedMs = dateAddedMs,
        )
    }

    @Suppress("DEPRECATION")
    fun createRecorder(): MediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        MediaRecorder(context)
    } else {
        MediaRecorder()
    }

    fun configureRecorder(
        recorder: MediaRecorder,
        outputFile: File,
        dimensions: RecordingDimensions,
    ) {
        recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE)
        recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        recorder.setOutputFile(outputFile.absolutePath)
        recorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264)
        recorder.setVideoSize(dimensions.width, dimensions.height)
        recorder.setVideoFrameRate(ScreenRecordingPolicy.VIDEO_FRAME_RATE)
        recorder.setVideoEncodingBitRate(ScreenRecordingPolicy.VIDEO_BITRATE_BPS)
        recorder.prepare()
    }

    /** 在应用缓存工作目录创建唯一临时文件路径（不预创建文件，MediaRecorder/MediaMuxer 自行创建）。 */
    fun createTempMediaFile(prefix: String, extension: String): File? {
        val workDirectory = runCatching {
            File(context.cacheDir, WORK_DIRECTORY_NAME).apply { if (!exists()) mkdirs() }
        }.onFailure { AppLog.w(TAG, "创建录屏工作目录失败", it) }.getOrNull() ?: return null
        if (!workDirectory.isDirectory) {
            AppLog.w(TAG, "录屏工作目录不可用 ${workDirectory.absolutePath}")
            return null
        }
        return File(workDirectory, "${prefix}_${System.currentTimeMillis()}.$extension")
    }

    /** 用 ScreenRecordingAudioMerger 把临时视频与内部音频合流为临时 MP4；失败删除半成品并返回 null。 */
    fun mergeVideoWithAudio(videoFile: File, audioFile: File): File? {
        val mergedFile = createTempMediaFile("merged", ScreenRecordingPolicy.FILE_EXTENSION) ?: return null
        if (!ScreenRecordingAudioMerger.merge(videoFile, audioFile, mergedFile)) {
            runCatching { if (mergedFile.exists()) mergedFile.delete() }
                .onFailure { AppLog.w(TAG, "删除失败的合流临时文件失败 file=${mergedFile.name}", it) }
            return null
        }
        return mergedFile
    }

    /** 把已完成媒体文件复制到已打开的目标描述符并关闭描述符；失败记录 AppLog 并返回 false。 */
    fun writeOutputFromFile(target: ScreenRecordingOutputTarget, sourceFile: File): Boolean {
        if (!sourceFile.isFile || sourceFile.length() <= 0L) {
            AppLog.w(TAG, "录屏待写入媒体文件不存在或为空 file=${sourceFile.name}")
            return false
        }
        return runCatching {
            ParcelFileDescriptor.AutoCloseOutputStream(target.descriptor).use { output ->
                sourceFile.inputStream().use { input ->
                    input.copyTo(output)
                }
                output.flush()
            }
            true
        }.onFailure { AppLog.w(TAG, "写入录屏输出失败 fileName=${target.fileName}", it) }.getOrDefault(false)
    }

    /** 清空录屏工作缓存目录中上次异常退出遗留的临时媒体文件。 */
    fun cleanupWorkingFiles() {
        val workDirectory = File(context.cacheDir, WORK_DIRECTORY_NAME)
        if (!workDirectory.isDirectory) return
        val children = workDirectory.listFiles() ?: return
        for (child in children) {
            if (child.isFile) {
                runCatching { child.delete() }
                    .onFailure { AppLog.w(TAG, "删除遗留录屏临时文件失败 file=${child.name}", it) }
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun createMediaStoreOutput(fileName: String): ScreenRecordingOutputTarget? {
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Video.Media.MIME_TYPE, ScreenRecordingPolicy.MIME_TYPE)
            put(MediaStore.Video.Media.RELATIVE_PATH, ScreenRecordingPolicy.RELATIVE_PATH)
            put(MediaStore.Video.Media.IS_PENDING, 1)
        }
        val uri = runCatching {
            context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
        }.onFailure { AppLog.e(TAG, "创建 MediaStore 录屏输出失败 fileName=$fileName", it) }
            .getOrNull() ?: return null
        recordPendingUri(uri)
        val descriptor = runCatching { context.contentResolver.openFileDescriptor(uri, "w") }
            .onFailure { AppLog.e(TAG, "打开录屏输出描述符失败 uri=$uri", it) }
            .getOrNull()
        if (descriptor == null) {
            runCatching { context.contentResolver.delete(uri, null, null) }
                .onSuccess { clearPendingUri(uri) }
                .onFailure { AppLog.w(TAG, "回滚录屏 MediaStore 条目失败 uri=$uri", it) }
            return null
        }
        return ScreenRecordingOutputTarget(
            descriptor = descriptor,
            fileName = fileName,
            mediaStoreUri = uri,
            file = null,
            savedToMediaStore = true,
        )
    }

    private fun createAppStorageOutput(fileName: String): ScreenRecordingOutputTarget? {
        val moviesDirectory = runCatching { context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) }
            .onFailure { AppLog.e(TAG, "获取应用 Movies 目录失败 fileName=$fileName", it) }
            .getOrNull() ?: return null
        val targetDirectory = File(moviesDirectory, ScreenRecordingPolicy.DIRECTORY_NAME)
        if (!targetDirectory.exists() && !targetDirectory.mkdirs()) return null
        val targetFile = File(targetDirectory, fileName)
        val descriptor = runCatching {
            ParcelFileDescriptor.open(
                targetFile,
                ParcelFileDescriptor.MODE_WRITE_ONLY or
                    ParcelFileDescriptor.MODE_CREATE or
                    ParcelFileDescriptor.MODE_TRUNCATE,
            )
        }.onFailure { AppLog.e(TAG, "创建录屏本地输出文件失败 file=${targetFile.name}", it) }
            .getOrNull()
        if (descriptor == null) {
            runCatching { if (targetFile.exists()) targetFile.delete() }
                .onFailure { AppLog.w(TAG, "清理录屏本地输出文件失败 file=${targetFile.name}", it) }
            return null
        }
        return ScreenRecordingOutputTarget(
            descriptor = descriptor,
            fileName = fileName,
            mediaStoreUri = null,
            file = targetFile,
            savedToMediaStore = false,
        )
    }

    private fun pendingPreferences() = context.applicationContext.getSharedPreferences(PENDING_PREFERENCES_NAME, Context.MODE_PRIVATE)

    private fun pendingUris(): Set<String> = pendingPreferences().getStringSet(KEY_PENDING_URIS, emptySet())?.toSet().orEmpty()

    private fun recordPendingUri(uri: Uri) {
        synchronized(pendingLock) {
            val updated = pendingUris() + uri.toString()
            pendingPreferences().edit().putStringSet(KEY_PENDING_URIS, updated).commit()
        }
    }

    private fun clearPendingUri(uri: Uri) {
        synchronized(pendingLock) {
            val current = pendingUris()
            val updated = current - uri.toString()
            if (updated == current) return
            pendingPreferences().edit().putStringSet(KEY_PENDING_URIS, updated).commit()
        }
    }

    private companion object {
        const val TAG = "ScreenRecordingDevice"
        const val PENDING_PREFERENCES_NAME = "screen_recording_pending"
        const val KEY_PENDING_URIS = "pending_uris"
        const val WORK_DIRECTORY_NAME = "screen_recording_work"
        val pendingLock = Any()
    }
}
