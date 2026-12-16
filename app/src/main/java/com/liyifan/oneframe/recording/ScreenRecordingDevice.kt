/*
[INPUT]: 依赖 android.content（Context、ContentValues）、android.hardware.display.DisplayManager、android.media.MediaRecorder、android.net.Uri、android.os（Build、Environment、ParcelFileDescriptor）、android.provider.MediaStore、android.util.DisplayMetrics、android.view（Display、Surface、WindowManager）与 java.io.File；依赖同包 RecordingDimensions、ScreenRecordingPolicy
[OUTPUT]: 导出 ScreenRecordingDisplayInfo（当前窗口方向尺寸、densityDpi 与 rotation）、ScreenRecordingOutputTarget（描述符、MediaStore URI、应用文件与落盘模式）与 ScreenRecordingDevice（resolveDisplayInfo、prepareOutput、commitOutput、discardOutput、createRecorder、configureRecorder）
[POS]: recording 包的设备适配层。ScreenRecordingService 经它读取当前方向的显示尺寸与旋转、准备 MediaStore 或应用专属目录输出目标、构造并配置 H264 MP4 MediaRecorder（includeAudio=true 时追加 MIC 源与 AAC 单声道 44.1kHz/128kbps，配置顺序为 source → outputFormat → outputFile → encoders → rates → prepare）、提交或删除输出；不持有任何资源生命周期，描述符关闭与释放由服务负责。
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
import java.io.File

internal data class ScreenRecordingDisplayInfo(
    val widthPixels: Int,
    val heightPixels: Int,
    val densityDpi: Int,
    val rotation: Int,
)

internal data class ScreenRecordingOutputTarget(
    val descriptor: ParcelFileDescriptor,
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
            val bounds = runCatching { windowManager?.maximumWindowMetrics?.bounds }.getOrNull()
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

    fun prepareOutput(fileName: String): ScreenRecordingOutputTarget? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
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
            }.getOrDefault(0)
            return updated > 0
        }
        val file = target.file ?: return false
        return file.exists() && file.length() > 0L
    }

    fun discardOutput(target: ScreenRecordingOutputTarget) {
        val uri = target.mediaStoreUri
        if (target.savedToMediaStore && uri != null) {
            runCatching { context.contentResolver.delete(uri, null, null) }
        }
        val file = target.file
        if (!target.savedToMediaStore && file != null) {
            runCatching { if (file.exists()) file.delete() }
        }
    }

    @Suppress("DEPRECATION")
    fun createRecorder(): MediaRecorder =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            MediaRecorder()
        }

    fun configureRecorder(
        recorder: MediaRecorder,
        descriptor: ParcelFileDescriptor,
        dimensions: RecordingDimensions,
        includeAudio: Boolean = false,
    ) {
        recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE)
        if (includeAudio) {
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
        }
        recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        recorder.setOutputFile(descriptor.fileDescriptor)
        recorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264)
        recorder.setVideoSize(dimensions.width, dimensions.height)
        recorder.setVideoFrameRate(ScreenRecordingPolicy.VIDEO_FRAME_RATE)
        recorder.setVideoEncodingBitRate(ScreenRecordingPolicy.VIDEO_BITRATE_BPS)
        if (includeAudio) {
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            recorder.setAudioSamplingRate(ScreenRecordingPolicy.AUDIO_SAMPLING_RATE_HZ)
            recorder.setAudioEncodingBitRate(ScreenRecordingPolicy.AUDIO_ENCODING_BITRATE_BPS)
            recorder.setAudioChannels(ScreenRecordingPolicy.AUDIO_CHANNEL_COUNT)
        }
        recorder.prepare()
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
        }.getOrNull() ?: return null
        val descriptor = runCatching { context.contentResolver.openFileDescriptor(uri, "w") }
            .getOrNull()
        if (descriptor == null) {
            runCatching { context.contentResolver.delete(uri, null, null) }
            return null
        }
        return ScreenRecordingOutputTarget(
            descriptor = descriptor,
            mediaStoreUri = uri,
            file = null,
            savedToMediaStore = true,
        )
    }

    private fun createAppStorageOutput(fileName: String): ScreenRecordingOutputTarget? {
        val moviesDirectory = runCatching { context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) }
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
        }.getOrNull()
        if (descriptor == null) {
            runCatching { if (targetFile.exists()) targetFile.delete() }
            return null
        }
        return ScreenRecordingOutputTarget(
            descriptor = descriptor,
            mediaStoreUri = null,
            file = targetFile,
            savedToMediaStore = false,
        )
    }
}
