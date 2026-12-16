/*
[INPUT]: 依赖 android.Manifest、android.app（Service、Notification、NotificationChannel、NotificationManager、PendingIntent）、android.content（Context、Intent）、android.content.pm（PackageManager、ServiceInfo）、android.hardware.display（DisplayManager、VirtualDisplay）、android.media（MediaRecorder）、android.media.projection（MediaProjection、MediaProjectionManager）、android.os（Build、Handler、IBinder、Looper）、android.view.Display、androidx.core.app（NotificationCompat、ServiceCompat）、androidx.core.content.ContextCompat；依赖 MainActivity、R.drawable.ic_notification_oneframe、R.string.player_recording_* 资源；依赖同包 ScreenRecordingPolicy、ScreenRecordingForegroundMode、ScreenRecordingState、ScreenRecordingOutcome、ScreenRecordingError、RecordingDimensions、ScreenRecordingDevice、ScreenRecordingOutputTarget
[OUTPUT]: 导出 ScreenRecordingService（ACTION_START 授权结果启动前台录屏、ACTION_STOP 停止并保存；companion startIntent/stopIntent）
[POS]: recording 包的屏幕录制前台服务。Activity 屏幕捕获授权回调经 startIntent 启动（EXTRA_RECORD_AUDIO 默认 false）；onStartCommand 先按 ScreenRecordingPolicy.foregroundMode 以 mediaProjection 或 mediaProjection|microphone 前台服务类型 startForeground（组合类型启动失败时降级为仅 mediaProjection；通知低优先级、不可取消、含「停止录制」Action，录音频时显示含麦克风提示文案），再获取 MediaProjection、注册 Callback、经 ScreenRecordingDevice 配置 H264 MP4（可选 MIC AAC 单声道）MediaRecorder 并绑定 VirtualDisplay；麦克风配置失败时丢弃当前输出、重建描述符并自动降级为仅视频，后续分段保持降级态；API 29+ 经 MediaStore 写入 Movies/OneFrame（IS_PENDING 1→0），API 26–28 写入应用专属 Movies/OneFrame；录制中经 DisplayListener 与 API 34 onCapturedContentResize 检测旋转/尺寸变化，安全收尾当前片段后保留 MediaProjection，复用 VirtualDisplay resize/setSurface 并新建 MediaRecorder 以新尺寸继续分段录制（分段文件名带序号，成功录音频后各分段沿用音频配置），停止或系统结束投影时保存全部已成功片段、置录屏状态与结果（含分段数），失败一律清理资源不崩溃。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.recording

import android.Manifest
import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Display
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.liyifan.oneframe.MainActivity
import com.liyifan.oneframe.R

class ScreenRecordingService : Service() {
    private val device: ScreenRecordingDevice by lazy { ScreenRecordingDevice(this) }
    private var mediaProjection: MediaProjection? = null
    private var projectionCallbackRegistered: Boolean = false
    private var virtualDisplay: VirtualDisplay? = null
    private var mediaRecorder: MediaRecorder? = null
    private var recorderStarted: Boolean = false
    private var outputTarget: ScreenRecordingOutputTarget? = null
    private var recordingActive: Boolean = false
    private var activeDimensions: RecordingDimensions? = null
    private var activeDensityDpi: Int = 0
    private var activeRotation: Int = 0
    private var pendingCapturedDimensions: RecordingDimensions? = null
    private var segmentNumber: Int = 0
    private var savedSegmentCount: Int = 0
    private var lastSavedToMediaStore: Boolean = false
    private var audioRecordingEnabled: Boolean = false
    private var displayListenerRegistered: Boolean = false
    private val mainHandler = Handler(Looper.getMainLooper())
    private val resizeCheckRunnable = Runnable { runResizeCheck() }
    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit

        override fun onDisplayRemoved(displayId: Int) = Unit

        override fun onDisplayChanged(displayId: Int) {
            if (displayId != Display.DEFAULT_DISPLAY || !recordingActive) return
            val info = device.resolveDisplayInfo() ?: return
            if (info.rotation != activeRotation) {
                scheduleResizeCheck()
            }
        }
    }
    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            mainHandler.post {
                if (recordingActive) {
                    finishRecording(success = true)
                    stopSelfAndNotification()
                }
            }
        }

        override fun onCapturedContentResize(width: Int, height: Int) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return
            mainHandler.post {
                if (!recordingActive) return@post
                val dimensions = ScreenRecordingPolicy.scaleEven(width, height) ?: return@post
                pendingCapturedDimensions = dimensions
                scheduleResizeCheck()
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
        } else {
            if (outputTarget != null || mediaRecorder != null) {
                finalizeCurrentSegment(stopRecorder = false)
            }
            stopResizeObservation()
            releaseVirtualDisplay()
            releaseProjection()
        }
        mainHandler.removeCallbacksAndMessages(null)
        runCatching { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
        super.onDestroy()
    }

    private fun handleStart(intent: Intent) {
        if (recordingActive) return
        val requestedAudio = intent.getBooleanExtra(EXTRA_RECORD_AUDIO, false)
        var recordAudio = ScreenRecordingPolicy.shouldRecordAudio(
            requested = requestedAudio,
            permissionGranted = hasRecordAudioPermission(),
        )
        val foregroundStarted = runCatching {
            startForegroundWithTypes(recordAudio)
        }.isSuccess || (recordAudio && runCatching {
            recordAudio = false
            startForegroundWithTypes(recordAudio)
        }.isSuccess)
        if (!foregroundStarted) {
            ScreenRecordingState.publishOutcome(ScreenRecordingOutcome.FAILED)
            stopSelf()
            return
        }
        audioRecordingEnabled = recordAudio
        val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
        val resultData = readResultData(intent)
        if (resultCode != Activity.RESULT_OK || resultData == null) {
            failStart(ScreenRecordingError.PERMISSION_DENIED)
            return
        }
        val displayInfo = device.resolveDisplayInfo()
        val dimensions = displayInfo?.let {
            ScreenRecordingPolicy.scaleEven(it.widthPixels, it.heightPixels)
        }
        if (displayInfo == null || dimensions == null) {
            failStart(ScreenRecordingError.RECORDER_CONFIGURATION_FAILED)
            return
        }
        savedSegmentCount = 0
        lastSavedToMediaStore = false
        segmentNumber = 1
        pendingCapturedDimensions = null
        val fileName = ScreenRecordingPolicy.buildFileName(System.currentTimeMillis())
        val segment = when (val prepared = prepareSegmentRecorder(fileName, dimensions)) {
            is SegmentRecorderResult.Ready -> prepared
            is SegmentRecorderResult.Failed -> {
                failStart(prepared.error)
                return
            }
        }
        val target = segment.target
        val recorder = segment.recorder
        outputTarget = target
        mediaRecorder = recorder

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
                displayInfo.densityDpi,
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
        activeDimensions = dimensions
        activeDensityDpi = displayInfo.densityDpi
        activeRotation = displayInfo.rotation
        startResizeObservation()
        ScreenRecordingState.setRecording(true)
        ScreenRecordingState.publishOutcome(ScreenRecordingOutcome.STARTED)
    }

    private fun scheduleResizeCheck() {
        if (!recordingActive) return
        mainHandler.removeCallbacks(resizeCheckRunnable)
        mainHandler.postDelayed(resizeCheckRunnable, RESIZE_SETTLE_DELAY_MS)
    }

    private fun runResizeCheck() {
        if (!recordingActive) return
        val info = device.resolveDisplayInfo() ?: return
        val displayDimensions = ScreenRecordingPolicy.scaleEven(info.widthPixels, info.heightPixels)
            ?: return
        val rotationChanged = info.rotation != activeRotation
        val captured = pendingCapturedDimensions
        pendingCapturedDimensions = null
        val targetDimensions = if (rotationChanged) displayDimensions else captured ?: displayDimensions
        if (targetDimensions == activeDimensions) {
            activeRotation = info.rotation
            activeDensityDpi = info.densityDpi
            return
        }
        restartSegment(targetDimensions, info.densityDpi, info.rotation)
    }

    private fun restartSegment(
        targetDimensions: RecordingDimensions,
        densityDpi: Int,
        rotation: Int,
    ) {
        if (!recordingActive) return
        finalizeCurrentSegment(stopRecorder = true)
        segmentNumber += 1
        val baseFileName = ScreenRecordingPolicy.buildFileName(System.currentTimeMillis())
        val fileName = ScreenRecordingPolicy.uniqueSegmentFileName(baseFileName, segmentNumber)
        val segment = when (val prepared = prepareSegmentRecorder(fileName, targetDimensions)) {
            is SegmentRecorderResult.Ready -> prepared
            is SegmentRecorderResult.Failed -> {
                abortAfterSegmentFailure(prepared.error)
                return
            }
        }
        val recorder = segment.recorder
        outputTarget = segment.target
        mediaRecorder = recorder
        val display = virtualDisplay
        if (display == null) {
            abortAfterSegmentFailure(ScreenRecordingError.PROJECTION_UNAVAILABLE)
            return
        }
        val rebound = runCatching {
            display.resize(targetDimensions.width, targetDimensions.height, densityDpi)
            display.setSurface(recorder.surface)
        }.isSuccess
        if (!rebound) {
            abortAfterSegmentFailure(ScreenRecordingError.PROJECTION_UNAVAILABLE)
            return
        }
        val started = runCatching { recorder.start() }.isSuccess
        if (!started) {
            abortAfterSegmentFailure(ScreenRecordingError.RECORDING_FAILED)
            return
        }
        recorderStarted = true
        activeDimensions = targetDimensions
        activeDensityDpi = densityDpi
        activeRotation = rotation
        pendingCapturedDimensions = null
    }

    private fun finishRecording(
        success: Boolean,
        fallbackOutcome: ScreenRecordingOutcome = ScreenRecordingOutcome.FAILED,
    ) {
        if (!recordingActive) return
        recordingActive = false
        audioRecordingEnabled = false
        stopResizeObservation()
        finalizeCurrentSegment(success)
        releaseVirtualDisplay()
        releaseProjection()
        activeDimensions = null
        pendingCapturedDimensions = null
        ScreenRecordingState.setRecording(false)
        publishFinalOutcome(fallbackOutcome)
    }

    private fun abortAfterSegmentFailure(error: ScreenRecordingError) {
        finishRecording(success = false, fallbackOutcome = error.toOutcome())
        stopSelfAndNotification()
    }

    private fun failStart(error: ScreenRecordingError) {
        recordingActive = false
        audioRecordingEnabled = false
        stopResizeObservation()
        finalizeCurrentSegment(stopRecorder = false)
        releaseVirtualDisplay()
        releaseProjection()
        activeDimensions = null
        pendingCapturedDimensions = null
        ScreenRecordingState.setRecording(false)
        ScreenRecordingState.publishOutcome(error.toOutcome())
        stopSelfAndNotification()
    }

    private fun finalizeCurrentSegment(stopRecorder: Boolean): Boolean {
        val recorderStopped = stopAndReleaseRecorder(stopRecorder)
        val target = outputTarget
        outputTarget = null
        runCatching { target?.descriptor?.close() }
        if (target == null) return false
        val saved = stopRecorder && recorderStopped && device.commitOutput(target)
        if (saved) {
            savedSegmentCount += 1
            lastSavedToMediaStore = target.savedToMediaStore
        } else {
            device.discardOutput(target)
        }
        return saved
    }

    private fun publishFinalOutcome(fallbackOutcome: ScreenRecordingOutcome) {
        val totalSaved = savedSegmentCount
        val outcome = if (totalSaved > 0) {
            if (lastSavedToMediaStore) ScreenRecordingOutcome.SAVED else ScreenRecordingOutcome.SAVED_APP_STORAGE
        } else {
            fallbackOutcome
        }
        ScreenRecordingState.publishOutcome(
            outcome = outcome,
            segmentCount = totalSaved.coerceAtLeast(1),
        )
    }

    private fun stopAndReleaseRecorder(stopRecorder: Boolean): Boolean {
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
        return recorderStopped
    }

    private fun releaseVirtualDisplay() {
        runCatching { virtualDisplay?.release() }
        virtualDisplay = null
    }

    private fun releaseProjection() {
        val projection = mediaProjection
        mediaProjection = null
        if (projection != null) {
            if (projectionCallbackRegistered) {
                runCatching { projection.unregisterCallback(projectionCallback) }
                projectionCallbackRegistered = false
            }
            runCatching { projection.stop() }
        }
    }

    private fun startResizeObservation() {
        stopResizeObservation()
        val displayManager = getSystemService(DisplayManager::class.java) ?: return
        displayListenerRegistered = runCatching {
            displayManager.registerDisplayListener(displayListener, mainHandler)
        }.isSuccess
    }

    private fun stopResizeObservation() {
        mainHandler.removeCallbacks(resizeCheckRunnable)
        if (displayListenerRegistered) {
            val displayManager = getSystemService(DisplayManager::class.java)
            runCatching { displayManager?.unregisterDisplayListener(displayListener) }
            displayListenerRegistered = false
        }
        pendingCapturedDimensions = null
    }

    private sealed class SegmentRecorderResult {
        data class Ready(
            val recorder: MediaRecorder,
            val target: ScreenRecordingOutputTarget,
        ) : SegmentRecorderResult()

        data class Failed(val error: ScreenRecordingError) : SegmentRecorderResult()
    }

    private fun prepareSegmentRecorder(
        fileName: String,
        dimensions: RecordingDimensions,
    ): SegmentRecorderResult {
        val target = device.prepareOutput(fileName)
            ?: return SegmentRecorderResult.Failed(ScreenRecordingError.STORAGE_UNAVAILABLE)
        if (audioRecordingEnabled) {
            val audioRecorder = runCatching { device.createRecorder() }.getOrNull()
            if (audioRecorder != null) {
                val configured = runCatching {
                    device.configureRecorder(
                        audioRecorder,
                        target.descriptor,
                        dimensions,
                        includeAudio = true,
                    )
                }.isSuccess
                if (configured) {
                    return SegmentRecorderResult.Ready(recorder = audioRecorder, target = target)
                }
                runCatching { audioRecorder.reset() }
                runCatching { audioRecorder.release() }
            }
            discardOutputTarget(target)
            audioRecordingEnabled = false
            updateRecordingNotification(recordAudio = false)
            val fallbackTarget = device.prepareOutput(fileName)
                ?: return SegmentRecorderResult.Failed(ScreenRecordingError.STORAGE_UNAVAILABLE)
            return configureVideoOnlyRecorder(fallbackTarget, dimensions)
        }
        return configureVideoOnlyRecorder(target, dimensions)
    }

    private fun configureVideoOnlyRecorder(
        target: ScreenRecordingOutputTarget,
        dimensions: RecordingDimensions,
    ): SegmentRecorderResult {
        val recorder = runCatching { device.createRecorder() }.getOrNull()
        if (recorder == null) {
            discardOutputTarget(target)
            return SegmentRecorderResult.Failed(ScreenRecordingError.RECORDER_CONFIGURATION_FAILED)
        }
        val configured = runCatching {
            device.configureRecorder(recorder, target.descriptor, dimensions, includeAudio = false)
        }.isSuccess
        if (!configured) {
            runCatching { recorder.reset() }
            runCatching { recorder.release() }
            discardOutputTarget(target)
            return SegmentRecorderResult.Failed(ScreenRecordingError.RECORDER_CONFIGURATION_FAILED)
        }
        return SegmentRecorderResult.Ready(recorder = recorder, target = target)
    }

    private fun discardOutputTarget(target: ScreenRecordingOutputTarget) {
        runCatching { target.descriptor.close() }
        device.discardOutput(target)
    }

    private fun hasRecordAudioPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    private fun stopSelfAndNotification() {
        runCatching { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
        stopSelf()
    }

    private fun startForegroundWithTypes(recordAudio: Boolean) {
        val mode = ScreenRecordingPolicy.foregroundMode(recordAudio, Build.VERSION.SDK_INT)
        ServiceCompat.startForeground(
            this,
            ScreenRecordingPolicy.NOTIFICATION_ID,
            buildNotification(recordAudio),
            foregroundServiceTypeFor(mode),
        )
    }

    private fun foregroundServiceTypeFor(mode: ScreenRecordingForegroundMode): Int = when (mode) {
        ScreenRecordingForegroundMode.NONE -> 0
        ScreenRecordingForegroundMode.MEDIA_PROJECTION ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            } else {
                0
            }
        ScreenRecordingForegroundMode.MEDIA_PROJECTION_AND_MICROPHONE ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION or
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            } else {
                0
            }
    }

    private fun updateRecordingNotification(recordAudio: Boolean) {
        val notificationManager = getSystemService(NotificationManager::class.java) ?: return
        runCatching {
            notificationManager.notify(
                ScreenRecordingPolicy.NOTIFICATION_ID,
                buildNotification(recordAudio),
            )
        }
    }

    private fun buildNotification(recordAudio: Boolean): Notification {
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
        val contentText = if (recordAudio) {
            getString(R.string.player_recording_notification_text_with_audio)
        } else {
            getString(R.string.player_recording_notification_text)
        }
        return NotificationCompat.Builder(this, ScreenRecordingPolicy.NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_oneframe)
            .setContentTitle(getString(R.string.player_recording_notification_title))
            .setContentText(contentText)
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

    companion object {
        const val ACTION_START: String = "com.liyifan.oneframe.action.SCREEN_RECORDING_START"
        const val ACTION_STOP: String = "com.liyifan.oneframe.action.SCREEN_RECORDING_STOP"
        private const val EXTRA_RESULT_CODE: String = "extra_screen_recording_result_code"
        private const val EXTRA_RESULT_DATA: String = "extra_screen_recording_result_data"
        private const val EXTRA_RECORD_AUDIO: String = "extra_screen_recording_record_audio"
        private const val REQUEST_OPEN: Int = 3
        private const val REQUEST_STOP: Int = 4
        private const val VIRTUAL_DISPLAY_NAME: String = "OneFrameScreenRecording"
        private const val RESIZE_SETTLE_DELAY_MS: Long = 250L

        fun startIntent(
            context: Context,
            resultCode: Int,
            resultData: Intent,
            recordAudio: Boolean = false,
        ): Intent =
            Intent(context, ScreenRecordingService::class.java)
                .setAction(ACTION_START)
                .putExtra(EXTRA_RESULT_CODE, resultCode)
                .putExtra(EXTRA_RESULT_DATA, resultData)
                .putExtra(EXTRA_RECORD_AUDIO, recordAudio)

        fun stopIntent(context: Context): Intent =
            Intent(context, ScreenRecordingService::class.java)
                .setAction(ACTION_STOP)
    }
}
