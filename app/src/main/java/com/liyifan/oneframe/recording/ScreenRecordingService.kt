/*
[INPUT]: 依赖 android.app（Service、Notification、NotificationChannel、NotificationManager、PendingIntent）、android.content（Context、Intent、ContentValues）、android.hardware.display（DisplayManager、VirtualDisplay）、android.media（MediaRecorder）、android.media.projection（MediaProjection、MediaProjectionManager）、android.net.Uri、android.os（Build、Environment、Handler、Looper、ParcelFileDescriptor）、android.provider.MediaStore、android.util.DisplayMetrics、android.view.WindowManager、androidx.core.app（NotificationCompat、ServiceCompat）、androidx.annotation.RequiresApi；依赖 MainActivity、R.drawable.ic_notification_oneframe、R.string.player_recording_* 资源；依赖同包 ScreenRecordingPolicy、ScreenRecordingState、ScreenRecordingOutcome、ScreenRecordingError、RecordingDimensions
[OUTPUT]: 导出 ScreenRecordingService（ACTION_START 授权结果启动前台录屏、ACTION_STOP 停止并保存；companion startIntent/stopIntent）
[POS]: recording 包的屏幕录制前台服务。Activity 屏幕捕获授权回调经 startIntent 启动；onStartCommand 先以 mediaProjection 前台服务类型 startForeground（通知低优先级、不可取消、含「停止录制」Action），再获取 MediaProjection、注册 Callback、配置 MediaRecorder H264 MP4 并绑定 VirtualDisplay；API 29+ 经 MediaStore 写入 Movies/OneFrame（IS_PENDING 1→0），API 26–28 写入应用专属 Movies/OneFrame；停止或系统结束投影时安全收尾、置录屏状态与结果，启动或配置失败一律清理资源不崩溃；不录制音频。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.recording

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.liyifan.oneframe.MainActivity
import com.liyifan.oneframe.R
import java.io.File

class ScreenRecordingService : Service() {
    private var mediaProjection: MediaProjection? = null
    private var projectionCallbackRegistered: Boolean = false
    private var virtualDisplay: VirtualDisplay? = null
    private var mediaRecorder: MediaRecorder? = null
    private var recorderStarted: Boolean = false
    private var outputDescriptor: ParcelFileDescriptor? = null
    private var outputUri: Uri? = null
    private var outputFile: File? = null
    private var outputUsesMediaStore: Boolean = false
    private var recordingActive: Boolean = false
    private val mainHandler = Handler(Looper.getMainLooper())
    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            mainHandler.post {
                if (recordingActive) {
                    finishRecording(success = true)
                    stopSelfAndNotification()
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> handleStart(intent)
            ACTION_STOP -> {
                if (recordingActive) {
                    finishRecording(success = true)
                }
                stopSelfAndNotification()
            }
            else -> {
                if (!recordingActive) stopSelfAndNotification()
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        if (recordingActive) {
            finishRecording(success = true)
        }
        mainHandler.removeCallbacksAndMessages(null)
        runCatching { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
        super.onDestroy()
    }

    private fun handleStart(intent: Intent) {
        if (recordingActive) return
        val foregroundStarted = runCatching { startForegroundWithType() }.isSuccess
        if (!foregroundStarted) {
            ScreenRecordingState.publishOutcome(ScreenRecordingOutcome.FAILED)
            stopSelf()
            return
        }
        val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
        val resultData = readResultData(intent)
        if (resultCode != Activity.RESULT_OK || resultData == null) {
            failStart(ScreenRecordingError.PERMISSION_DENIED)
            return
        }
        val displaySize = resolveDisplaySize()
        val dimensions = displaySize?.let {
            ScreenRecordingPolicy.scaleEven(it.widthPixels, it.heightPixels)
        }
        if (displaySize == null || dimensions == null) {
            failStart(ScreenRecordingError.RECORDER_CONFIGURATION_FAILED)
            return
        }
        val fileName = ScreenRecordingPolicy.buildFileName(System.currentTimeMillis())
        val target = prepareOutput(fileName)
        if (target == null) {
            failStart(ScreenRecordingError.STORAGE_UNAVAILABLE)
            return
        }
        outputDescriptor = target.descriptor
        outputUri = target.mediaStoreUri
        outputFile = target.file
        outputUsesMediaStore = target.savedToMediaStore

        val recorder = runCatching { createRecorder() }.getOrNull()
        if (recorder == null) {
            failStart(ScreenRecordingError.RECORDER_CONFIGURATION_FAILED)
            return
        }
        mediaRecorder = recorder
        val configured = runCatching {
            configureRecorder(recorder, target.descriptor, dimensions)
        }.isSuccess
        if (!configured) {
            failStart(ScreenRecordingError.RECORDER_CONFIGURATION_FAILED)
            return
        }

        val projectionManager = getSystemService(MediaProjectionManager::class.java)
        val projection = runCatching {
            projectionManager?.getMediaProjection(resultCode, resultData)
        }.getOrNull()
        if (projection == null) {
            failStart(ScreenRecordingError.PROJECTION_UNAVAILABLE)
            return
        }
        mediaProjection = projection
        projectionCallbackRegistered = runCatching {
            projection.registerCallback(projectionCallback, mainHandler)
        }.isSuccess

        val display = runCatching {
            projection.createVirtualDisplay(
                VIRTUAL_DISPLAY_NAME,
                dimensions.width,
                dimensions.height,
                displaySize.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                recorder.surface,
                null,
                null,
            )
        }.getOrNull()
        if (display == null) {
            failStart(ScreenRecordingError.PROJECTION_UNAVAILABLE)
            return
        }
        virtualDisplay = display

        val started = runCatching { recorder.start() }.isSuccess
        if (!started) {
            failStart(ScreenRecordingError.RECORDING_FAILED)
            return
        }
        recorderStarted = true
        recordingActive = true
        ScreenRecordingState.setRecording(true)
        ScreenRecordingState.publishOutcome(ScreenRecordingOutcome.STARTED)
    }

    private fun finishRecording(success: Boolean) {
        if (!recordingActive) return
        recordingActive = false
        val savedToMediaStore = outputUsesMediaStore
        val recorderStopped = cleanupResources(stopRecorder = success)
        val saved = success && recorderStopped && commitOutput(savedToMediaStore)
        if (!saved) {
            discardOutput(savedToMediaStore)
        }
        clearOutputState()
        ScreenRecordingState.setRecording(false)
        ScreenRecordingState.publishOutcome(
            when {
                !saved -> ScreenRecordingOutcome.FAILED
                savedToMediaStore -> ScreenRecordingOutcome.SAVED
                else -> ScreenRecordingOutcome.SAVED_APP_STORAGE
            },
        )
    }

    private fun failStart(error: ScreenRecordingError) {
        val savedToMediaStore = outputUsesMediaStore
        cleanupResources(stopRecorder = false)
        discardOutput(savedToMediaStore)
        clearOutputState()
        recordingActive = false
        ScreenRecordingState.setRecording(false)
        ScreenRecordingState.publishOutcome(error.toOutcome())
        stopSelfAndNotification()
    }

    private fun cleanupResources(stopRecorder: Boolean): Boolean {
        var recorderStopped = false
        val recorder = mediaRecorder
        mediaRecorder = null
        if (recorder != null) {
            if (stopRecorder && recorderStarted) {
                recorderStopped = runCatching { recorder.stop() }.isSuccess
            }
            runCatching { recorder.reset() }
            runCatching { recorder.release() }
        }
        recorderStarted = false
        runCatching { virtualDisplay?.release() }
        virtualDisplay = null
        val projection = mediaProjection
        mediaProjection = null
        if (projection != null) {
            if (projectionCallbackRegistered) {
                runCatching { projection.unregisterCallback(projectionCallback) }
                projectionCallbackRegistered = false
            }
            runCatching { projection.stop() }
        }
        runCatching { outputDescriptor?.close() }
        outputDescriptor = null
        return recorderStopped
    }

    private fun commitOutput(savedToMediaStore: Boolean): Boolean {
        if (savedToMediaStore && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val uri = outputUri ?: return false
            val completed = ContentValues().apply {
                put(MediaStore.Video.Media.IS_PENDING, 0)
            }
            val updated = runCatching {
                contentResolver.update(uri, completed, null, null)
            }.getOrDefault(0)
            return updated > 0
        }
        val file = outputFile ?: return false
        return file.exists() && file.length() > 0L
    }

    private fun discardOutput(savedToMediaStore: Boolean) {
        val uri = outputUri
        if (savedToMediaStore && uri != null) {
            runCatching { contentResolver.delete(uri, null, null) }
        }
        val file = outputFile
        if (!savedToMediaStore && file != null) {
            runCatching { if (file.exists()) file.delete() }
        }
    }

    private fun clearOutputState() {
        outputUri = null
        outputFile = null
        outputUsesMediaStore = false
    }

    private fun stopSelfAndNotification() {
        runCatching { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
        stopSelf()
    }

    private fun startForegroundWithType() {
        val foregroundServiceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
        } else {
            0
        }
        ServiceCompat.startForeground(
            this,
            ScreenRecordingPolicy.NOTIFICATION_ID,
            buildNotification(),
            foregroundServiceType,
        )
    }

    private fun buildNotification(): Notification {
        ensureNotificationChannel()
        val contentIntent = PendingIntent.getActivity(
            this,
            REQUEST_OPEN,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopIntent = PendingIntent.getService(
            this,
            REQUEST_STOP,
            Intent(this, ScreenRecordingService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, ScreenRecordingPolicy.NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_oneframe)
            .setContentTitle(getString(R.string.player_recording_notification_title))
            .setContentText(getString(R.string.player_recording_notification_text))
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(0, getString(R.string.player_recording_notification_stop), stopIntent)
            .build()
    }

    private fun ensureNotificationChannel() {
        val notificationManager = getSystemService(NotificationManager::class.java) ?: return
        if (notificationManager.getNotificationChannel(ScreenRecordingPolicy.NOTIFICATION_CHANNEL_ID) != null) {
            return
        }
        val channel = NotificationChannel(
            ScreenRecordingPolicy.NOTIFICATION_CHANNEL_ID,
            getString(R.string.player_recording_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            setShowBadge(false)
            setSound(null, null)
        }
        notificationManager.createNotificationChannel(channel)
    }

    private fun readResultData(intent: Intent): Intent? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(EXTRA_RESULT_DATA)
        }

    @Suppress("DEPRECATION")
    private fun resolveDisplaySize(): DisplaySize? {
        val resourceMetrics = resources.displayMetrics
        val fallbackDensityDpi = resourceMetrics.densityDpi
            .takeIf { it > 0 }
            ?: DisplayMetrics.DENSITY_DEFAULT
        val windowManager = getSystemService(WindowManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = runCatching { windowManager?.maximumWindowMetrics?.bounds }.getOrNull()
            if (bounds != null && bounds.width() > 0 && bounds.height() > 0) {
                return DisplaySize(bounds.width(), bounds.height(), fallbackDensityDpi)
            }
        }
        val legacyMetrics = DisplayMetrics()
        runCatching { windowManager?.defaultDisplay?.getRealMetrics(legacyMetrics) }
        if (legacyMetrics.widthPixels > 0 && legacyMetrics.heightPixels > 0) {
            return DisplaySize(
                legacyMetrics.widthPixels,
                legacyMetrics.heightPixels,
                legacyMetrics.densityDpi.takeIf { it > 0 } ?: fallbackDensityDpi,
            )
        }
        if (resourceMetrics.widthPixels > 0 && resourceMetrics.heightPixels > 0) {
            return DisplaySize(
                resourceMetrics.widthPixels,
                resourceMetrics.heightPixels,
                fallbackDensityDpi,
            )
        }
        return null
    }

    private fun prepareOutput(fileName: String): OutputTarget? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            createMediaStoreOutput(fileName)
        } else {
            createAppStorageOutput(fileName)
        }

    @Suppress("DEPRECATION")
    private fun createRecorder(): MediaRecorder =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(this)
        } else {
            MediaRecorder()
        }

    private fun configureRecorder(
        recorder: MediaRecorder,
        descriptor: ParcelFileDescriptor,
        dimensions: RecordingDimensions,
    ) {
        recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE)
        recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        recorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264)
        recorder.setVideoSize(dimensions.width, dimensions.height)
        recorder.setVideoFrameRate(ScreenRecordingPolicy.VIDEO_FRAME_RATE)
        recorder.setVideoEncodingBitRate(ScreenRecordingPolicy.VIDEO_BITRATE_BPS)
        recorder.setOutputFile(descriptor.fileDescriptor)
        recorder.prepare()
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun createMediaStoreOutput(fileName: String): OutputTarget? {
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Video.Media.MIME_TYPE, ScreenRecordingPolicy.MIME_TYPE)
            put(MediaStore.Video.Media.RELATIVE_PATH, ScreenRecordingPolicy.RELATIVE_PATH)
            put(MediaStore.Video.Media.IS_PENDING, 1)
        }
        val uri = runCatching {
            contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
        }.getOrNull() ?: return null
        val descriptor = runCatching { contentResolver.openFileDescriptor(uri, "w") }.getOrNull()
        if (descriptor == null) {
            runCatching { contentResolver.delete(uri, null, null) }
            return null
        }
        return OutputTarget(
            descriptor = descriptor,
            mediaStoreUri = uri,
            file = null,
            savedToMediaStore = true,
        )
    }

    private fun createAppStorageOutput(fileName: String): OutputTarget? {
        val moviesDirectory = runCatching { getExternalFilesDir(Environment.DIRECTORY_MOVIES) }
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
        return OutputTarget(
            descriptor = descriptor,
            mediaStoreUri = null,
            file = targetFile,
            savedToMediaStore = false,
        )
    }

    private data class DisplaySize(
        val widthPixels: Int,
        val heightPixels: Int,
        val densityDpi: Int,
    )

    private data class OutputTarget(
        val descriptor: ParcelFileDescriptor,
        val mediaStoreUri: Uri?,
        val file: File?,
        val savedToMediaStore: Boolean,
    )

    companion object {
        const val ACTION_START: String = "com.liyifan.oneframe.action.SCREEN_RECORDING_START"
        const val ACTION_STOP: String = "com.liyifan.oneframe.action.SCREEN_RECORDING_STOP"
        private const val EXTRA_RESULT_CODE: String = "extra_screen_recording_result_code"
        private const val EXTRA_RESULT_DATA: String = "extra_screen_recording_result_data"
        private const val REQUEST_OPEN: Int = 3
        private const val REQUEST_STOP: Int = 4
        private const val VIRTUAL_DISPLAY_NAME: String = "OneFrameScreenRecording"

        fun startIntent(context: Context, resultCode: Int, resultData: Intent): Intent =
            Intent(context, ScreenRecordingService::class.java)
                .setAction(ACTION_START)
                .putExtra(EXTRA_RESULT_CODE, resultCode)
                .putExtra(EXTRA_RESULT_DATA, resultData)

        fun stopIntent(context: Context): Intent =
            Intent(context, ScreenRecordingService::class.java)
                .setAction(ACTION_STOP)
    }
}
