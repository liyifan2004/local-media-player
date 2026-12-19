/*
[INPUT]: 依赖 android.app.Service、android.content（Context、Intent）、util.withAppLocale、android.hardware.display（DisplayManager、VirtualDisplay）、android.media（MediaRecorder）、android.media.projection（MediaProjection、MediaProjectionManager）、android.os（Build、Handler、IBinder、Looper）、util.AppLog、android.view.Display、androidx.core.app.ServiceCompat、androidx.core.content.FileProvider、kotlinx.coroutines（CancellationException、Channel、CoroutineScope、Dispatchers、SupervisorJob、launch、withContext）与 java.io.File；依赖同包 ScreenRecordingPolicy、ScreenRecordingAudioMode、ScreenRecordingState、ScreenRecordingOutcome、ScreenRecordingError、RecordingDimensions、ScreenRecordingDevice、ScreenRecordingOutputTarget、RecordingSavedSegment、RecordingLibraryImporter、ScreenRecordingNotifications、ScreenRecordingAudioRecorder
[OUTPUT]: 导出 ScreenRecordingService（ACTION_START 授权结果启动前台录屏、ACTION_STOP 停止并保存、ACTION_PAUSE/ACTION_RESUME 暂停与继续录制；companion startIntent/stopIntent）
[POS]: recording 包的屏幕录制前台服务。attachBaseContext 经 withAppLocale 按当前应用语言包装服务上下文，通知不可见提示 Toast 同样使用当前语言上下文；Activity 屏幕捕获授权回调经 startIntent 启动（无音频额外参数，按 API 决定音频模式）；onStartCommand 在后台命令队列执行状态机，主线程仅处理 Service 生命周期、前台通知 startForeground/stopForeground/stopSelf、MediaProjection 与 VirtualDisplay 调用及 Handler 回调编排。单一串行后台队列按入队顺序执行 MediaRecorder 创建/配置/prepare/start/pause/resume/stop/reset/release、内部音频录制启停、音视频合流（MediaExtractor/MediaMuxer）、临时文件复制删除、MediaStore insert/update/query/delete 等阻塞 I/O，命令之间可经 Main.immediate 回主线程完成投影与虚拟屏操作。onStartCommand 先经 ScreenRecordingNotifications 按 ScreenRecordingPolicy.foregroundMode 仅以 mediaProjection 前台服务类型 startForeground（通知低优先级、不可取消、含暂停/继续与「停止录制」Action 及基于 setUsesChronometer 的已录时长计时（暂停时隐藏计时，继续时扣除暂停时长），内部声音生效时显示内部声音提示文案；通知不可见时经 Toast 提示离开播放器后可能无法从通知栏停止录屏），再获取 MediaProjection、注册 Callback、经 ScreenRecordingDevice 配置仅视频 H264 MP4 MediaRecorder 写入缓存临时视频文件并绑定 VirtualDisplay；API 29+ 经 ScreenRecordingAudioRecorder 在专用后台线程用 AudioPlaybackCapture（USAGE_MEDIA）采集内部播放音频并编码写入临时音频文件，API 26–28 不录音频；内部音频启动失败记录 AppLog 并降级为仅视频，后续分段保持降级态；API 29+ 经 MediaStore 写入 Movies/OneFrame（IS_PENDING 1→0），API 26–28 写入应用专属 Movies/OneFrame；录制中经 DisplayListener 与 API 34 onCapturedContentResize 检测旋转/尺寸变化，先在旧段录制期间准备新尺寸 MediaRecorder 再收尾当前片段，保留 MediaProjection 并复用 VirtualDisplay resize/setSurface 启动新段（新段准备失败时保留当前尺寸继续录制不中止整场；暂停态跨分段保持；分段文件名带序号，各分段重新启动内部音频采集）；每段收尾时停止音频录制并通过 ScreenRecordingDevice 把视频临时文件与音频临时文件经 MediaExtractor → MediaMuxer 合流为最终 MP4（视频不重编码），再复制到输出目标提交，合流失败记录 AppLog 并回退仅视频，临时文件随后删除；每个 API 29+ 成功保存分段的 MediaStore 元数据收集为 RecordingSavedSegment，停止或系统结束投影时保存全部已成功片段、置录屏状态与结果（含分段数）并以进程级 IO 协程经 RecordingLibraryImporter 将已收集分段静默导入媒体库「录屏」文件夹（导入失败不影响保存结果，旧版应用专属目录不导入），失败一律清理资源不崩溃并记录日志；onCreate 在后台命令队列首项调用 ScreenRecordingDevice.cleanupStalePendingOutputs 清理上次异常退出遗留的 IS_PENDING 条目并调用 cleanupWorkingFiles 清理遗留临时媒体文件；onDestroy 入队收尾清理后关闭命令通道并取消协程作用域，不泄漏线程。；启动内部音频前校验 RECORD_AUDIO 权限，缺失时降级仅视频
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.recording

import android.Manifest
import android.app.Activity
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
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
import android.widget.Toast
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.liyifan.oneframe.R
import com.liyifan.oneframe.util.AppLog
import com.liyifan.oneframe.util.withAppLocale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class ScreenRecordingService : Service() {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base.withAppLocale())
    }

    private val device: ScreenRecordingDevice by lazy { ScreenRecordingDevice(this) }
    private val notifications: ScreenRecordingNotifications by lazy {
        ScreenRecordingNotifications(this)
    }
    private val workerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val commands = Channel<suspend () -> Unit>(Channel.UNLIMITED)

    @Volatile
    private var destroyed: Boolean = false
    private var mediaProjection: MediaProjection? = null
    private var projectionCallbackRegistered: Boolean = false
    private var virtualDisplay: VirtualDisplay? = null
    private var mediaRecorder: MediaRecorder? = null
    private var recorderStarted: Boolean = false
    private var outputTarget: ScreenRecordingOutputTarget? = null

    @Volatile
    private var recordingActive: Boolean = false
    private var activeDimensions: RecordingDimensions? = null
    private var activeDensityDpi: Int = 0
    private var activeRotation: Int = 0
    private var pendingCapturedDimensions: RecordingDimensions? = null
    private var segmentNumber: Int = 0
    private var savedSegmentCount: Int = 0
    private val savedSegments = mutableListOf<RecordingSavedSegment>()
    private val savedShareUris = mutableListOf<String>()
    private var libraryImportRequested: Boolean = false
    private var lastSavedToMediaStore: Boolean = false
    private var audioCaptureActive: Boolean = false
    private var internalAudioDegraded: Boolean = false
    private var activeVideoFile: File? = null
    private var activeAudioRecorder: ScreenRecordingAudioRecorder? = null
    private var activeAudioFile: File? = null
    private var recordingStartedAtWallMs: Long = 0L

    @Volatile
    private var recordingPaused: Boolean = false
    private var pausedAtWallMs: Long = 0L
    private var displayListenerRegistered: Boolean = false
    private val mainHandler = Handler(Looper.getMainLooper())
    private val resizeCheckRunnable = Runnable { enqueue { runResizeCheck() } }
    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit

        override fun onDisplayRemoved(displayId: Int) = Unit

        override fun onDisplayChanged(displayId: Int) {
            if (displayId != Display.DEFAULT_DISPLAY) return
            enqueue {
                if (!recordingActive) return@enqueue
                val info = device.resolveDisplayInfo() ?: return@enqueue
                if (info.rotation != activeRotation) {
                    scheduleResizeCheck()
                }
            }
        }
    }
    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            enqueue {
                if (recordingActive) {
                    finishRecording(success = true)
                    stopSelfAndNotification()
                }
            }
        }

        override fun onCapturedContentResize(width: Int, height: Int) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return
            enqueue {
                if (!recordingActive) return@enqueue
                val dimensions = ScreenRecordingPolicy.scaleEven(width, height) ?: return@enqueue
                pendingCapturedDimensions = dimensions
                scheduleResizeCheck()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        workerScope.launch {
            try {
                for (command in commands) {
                    try {
                        command()
                    } catch (cancellation: CancellationException) {
                        throw cancellation
                    } catch (error: Exception) {
                        AppLog.e(TAG, "录屏后台命令执行失败", error)
                    }
                }
            } finally {
                workerScope.cancel()
            }
        }
        enqueue {
            runCatching { device.cleanupStalePendingOutputs() }
                .onFailure { AppLog.w(TAG, "清理遗留 IS_PENDING 录屏条目失败", it) }
            runCatching { device.cleanupWorkingFiles() }
                .onFailure { AppLog.w(TAG, "清理遗留录屏临时文件失败", it) }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                if (intent != null) {
                    val request = prepareForegroundStart(intent)
                    if (request != null) {
                        enqueue { handleStart(request) }
                    }
                }
            }
            ACTION_STOP -> enqueue {
                if (recordingActive) {
                    finishRecording(success = true)
                }
                stopSelfAndNotification()
            }
            ACTION_PAUSE -> enqueue { pauseRecording() }
            ACTION_RESUME -> enqueue { resumeRecording() }
            else -> enqueue {
                if (!recordingActive) stopSelfAndNotification()
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        destroyed = true
        mainHandler.removeCallbacksAndMessages(null)
        runCatching { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
            .onFailure { AppLog.w(TAG, "停止录屏前台通知失败", it) }
        val sent = commands.trySend { runDestroyCleanup() }
        commands.close()
        if (sent.isFailure) {
            AppLog.w(TAG, "入队列录屏销毁清理失败", sent.exceptionOrNull())
            workerScope.cancel()
        }
        super.onDestroy()
    }

    private fun enqueue(command: suspend () -> Unit) {
        if (destroyed) return
        val result = commands.trySend(command)
        if (result.isFailure) {
            AppLog.w(TAG, "入队列录屏命令失败", result.exceptionOrNull())
        }
    }

    private fun prepareForegroundStart(intent: Intent): StartRequest? {
        if (recordingActive) return null
        val foregroundStarted = runCatching {
            notifications.startForeground(
                internalAudio = ScreenRecordingPolicy.shouldRecordAudio(Build.VERSION.SDK_INT),
            )
        }.onFailure { AppLog.w(TAG, "启动录屏前台通知失败", it) }.isSuccess
        if (!foregroundStarted) {
            ScreenRecordingState.publishOutcome(ScreenRecordingOutcome.FAILED)
            stopSelf()
            return null
        }
        if (!areRecordingNotificationsVisible(this)) {
            mainHandler.post {
                runCatching {
                    Toast.makeText(
                        withAppLocale(),
                        R.string.player_recording_notifications_disabled_toast,
                        Toast.LENGTH_LONG,
                    ).show()
                }.onFailure { AppLog.w(TAG, "显示录屏通知不可用提示失败", it) }
            }
        }
        return StartRequest(
            resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED),
            resultData = readResultData(intent),
        )
    }

    private suspend fun handleStart(request: StartRequest) {
        if (recordingActive) return
        audioCaptureActive = false
        internalAudioDegraded = false
        val resultData = request.resultData
        if (request.resultCode != Activity.RESULT_OK || resultData == null) {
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
        savedSegments.clear()
        savedShareUris.clear()
        libraryImportRequested = false
        lastSavedToMediaStore = false
        segmentNumber = 1
        recordingPaused = false
        pausedAtWallMs = 0L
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
        activeVideoFile = segment.videoFile
        val recorderSurface = runCatching { recorder.surface }
            .onFailure { AppLog.w(TAG, "获取 MediaRecorder Surface 失败", it) }
            .getOrNull()
        val projectionManager = getSystemService(MediaProjectionManager::class.java)
        val setup = withContext(Dispatchers.Main.immediate) {
            val projection = runCatching {
                projectionManager?.getMediaProjection(request.resultCode, resultData)
            }.onFailure { AppLog.w(TAG, "获取 MediaProjection 失败", it) }.getOrNull()
                ?: return@withContext ProjectionSetup(null, false, null)
            val callbackRegistered = runCatching {
                projection.registerCallback(projectionCallback, mainHandler)
            }.onFailure { AppLog.w(TAG, "注册 MediaProjection 回调失败", it) }.isSuccess
            val display = if (recorderSurface == null) {
                null
            } else {
                runCatching {
                    projection.createVirtualDisplay(
                        VIRTUAL_DISPLAY_NAME,
                        dimensions.width,
                        dimensions.height,
                        displayInfo.densityDpi,
                        DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                        recorderSurface,
                        null,
                        null,
                    )
                }.onFailure { AppLog.w(TAG, "创建 VirtualDisplay 失败", it) }.getOrNull()
            }
            ProjectionSetup(projection, callbackRegistered, display)
        }
        val projection = setup.projection
        if (projection == null) {
            failStart(ScreenRecordingError.PROJECTION_UNAVAILABLE)
            return
        }
        mediaProjection = projection
        projectionCallbackRegistered = setup.callbackRegistered
        val display = setup.virtualDisplay
        if (display == null) {
            failStart(ScreenRecordingError.PROJECTION_UNAVAILABLE)
            return
        }
        virtualDisplay = display

        val started = runCatching { recorder.start() }
            .onFailure { AppLog.w(TAG, "MediaRecorder 启动失败", it) }.isSuccess
        if (!started) {
            failStart(ScreenRecordingError.RECORDING_FAILED)
            return
        }
        recorderStarted = true
        recordingActive = true
        recordingStartedAtWallMs = System.currentTimeMillis()
        recordingPaused = false
        pausedAtWallMs = 0L
        activeDimensions = dimensions
        activeDensityDpi = displayInfo.densityDpi
        activeRotation = displayInfo.rotation
        startResizeObservation()
        startInternalAudioCapture(projection)
        notifications.update(
            internalAudio = audioCaptureActive,
            startedAtWallMs = recordingStartedAtWallMs,
        )
        ScreenRecordingState.setRecording(true)
        ScreenRecordingState.publishOutcome(ScreenRecordingOutcome.STARTED)
    }

    private fun scheduleResizeCheck() {
        if (!recordingActive) return
        mainHandler.removeCallbacks(resizeCheckRunnable)
        mainHandler.postDelayed(resizeCheckRunnable, RESIZE_SETTLE_DELAY_MS)
    }

    private suspend fun runResizeCheck() {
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

    private suspend fun restartSegment(
        targetDimensions: RecordingDimensions,
        densityDpi: Int,
        rotation: Int,
    ) {
        if (!recordingActive) return
        val nextSegmentNumber = segmentNumber + 1
        val baseFileName = ScreenRecordingPolicy.buildFileName(System.currentTimeMillis())
        val fileName = ScreenRecordingPolicy.uniqueSegmentFileName(baseFileName, nextSegmentNumber)
        // 先在旧段仍录制时准备新段 MediaRecorder，缩短停止到启动间的断流窗口；
        // 准备失败时保留当前尺寸继续录制，不中止整场录屏。
        val prepared = prepareSegmentRecorder(fileName, targetDimensions)
        if (prepared is SegmentRecorderResult.Failed) {
            AppLog.w(TAG, "新尺寸分段准备失败，保持当前尺寸继续录制 error=${prepared.error}")
            activeRotation = rotation
            activeDensityDpi = densityDpi
            pendingCapturedDimensions = null
            return
        }
        val segment = prepared as SegmentRecorderResult.Ready
        segmentNumber = nextSegmentNumber
        val previousAudioActive = audioCaptureActive
        finalizeCurrentSegment(stopRecorder = true)
        val recorder = segment.recorder
        outputTarget = segment.target
        mediaRecorder = recorder
        activeVideoFile = segment.videoFile
        val recorderSurface = runCatching { recorder.surface }
            .onFailure { AppLog.w(TAG, "获取分段 MediaRecorder Surface 失败", it) }
            .getOrNull()
        val rebound = if (recorderSurface == null) {
            false
        } else {
            withContext(Dispatchers.Main.immediate) {
                val display = virtualDisplay
                if (display == null) return@withContext false
                runCatching {
                    display.resize(targetDimensions.width, targetDimensions.height, densityDpi)
                    display.setSurface(recorderSurface)
                }.onFailure { AppLog.w(TAG, "调整 VirtualDisplay 尺寸失败", it) }.isSuccess
            }
        }
        if (!rebound) {
            abortAfterSegmentFailure(ScreenRecordingError.PROJECTION_UNAVAILABLE)
            return
        }
        val started = runCatching { recorder.start() }
            .onFailure { AppLog.w(TAG, "分段 MediaRecorder 启动失败", it) }.isSuccess
        if (!started) {
            abortAfterSegmentFailure(ScreenRecordingError.RECORDING_FAILED)
            return
        }
        mediaProjection?.let { startInternalAudioCapture(it) }
        if (audioCaptureActive != previousAudioActive) {
            notifications.update(
                internalAudio = audioCaptureActive,
                startedAtWallMs = recordingStartedAtWallMs,
                paused = recordingPaused,
            )
        }
        if (recordingPaused) {
            runCatching { recorder.pause() }
                .onFailure { error ->
                    AppLog.w(TAG, "分段切换后恢复暂停态失败", error)
                    recordingPaused = false
                    pausedAtWallMs = 0L
                    resumeInternalAudio()
                    notifications.update(
                        internalAudio = audioCaptureActive,
                        startedAtWallMs = recordingStartedAtWallMs,
                        paused = false,
                    )
                }
        }
        recorderStarted = true
        activeDimensions = targetDimensions
        activeDensityDpi = densityDpi
        activeRotation = rotation
        pendingCapturedDimensions = null
    }

    /** 暂停当前录制段（MediaRecorder.pause 自 API 24 可用，minSdk 26 安全）；通知切换为「继续」并隐藏计时。 */
    private fun pauseRecording() {
        if (!recordingActive || recordingPaused) return
        val recorder = mediaRecorder ?: return
        if (!recorderStarted) return
        runCatching { recorder.pause() }
            .onSuccess {
                pauseInternalAudio()
                recordingPaused = true
                pausedAtWallMs = System.currentTimeMillis()
                notifications.update(
                    internalAudio = audioCaptureActive,
                    startedAtWallMs = recordingStartedAtWallMs,
                    paused = true,
                )
            }
            .onFailure { AppLog.w(TAG, "暂停录屏失败", it) }
    }

    /** 继续录制并把暂停时长从已录计时基准中扣除，避免通知计时包含暂停时间。 */
    private fun resumeRecording() {
        if (!recordingActive || !recordingPaused) return
        val recorder = mediaRecorder ?: return
        if (!recorderStarted) return
        runCatching { recorder.resume() }
            .onSuccess {
                resumeInternalAudio()
                recordingStartedAtWallMs = ScreenRecordingPolicy.adjustedChronometerStartMs(
                    startedAtWallMs = recordingStartedAtWallMs,
                    pausedAtWallMs = pausedAtWallMs,
                    resumedAtWallMs = System.currentTimeMillis(),
                )
                recordingPaused = false
                pausedAtWallMs = 0L
                notifications.update(
                    internalAudio = audioCaptureActive,
                    startedAtWallMs = recordingStartedAtWallMs,
                    paused = false,
                )
            }
            .onFailure { AppLog.w(TAG, "继续录屏失败", it) }
    }

    private suspend fun finishRecording(
        success: Boolean,
        fallbackOutcome: ScreenRecordingOutcome = ScreenRecordingOutcome.FAILED,
    ) {
        if (!recordingActive) return
        recordingActive = false
        audioCaptureActive = false
        internalAudioDegraded = false
        recordingStartedAtWallMs = 0L
        stopResizeObservation()
        finalizeCurrentSegment(success)
        recordingPaused = false
        pausedAtWallMs = 0L
        releaseVirtualDisplay()
        releaseProjection()
        activeDimensions = null
        pendingCapturedDimensions = null
        ScreenRecordingState.setRecording(false)
        publishFinalOutcome(fallbackOutcome)
        importSavedSegmentsToLibrary()
    }

    private suspend fun runDestroyCleanup() {
        if (recordingActive) {
            finishRecording(success = true)
        } else {
            if (outputTarget != null ||
                mediaRecorder != null ||
                activeVideoFile != null ||
                activeAudioRecorder != null
            ) {
                finalizeCurrentSegment(stopRecorder = false)
            }
            stopResizeObservation()
            releaseVirtualDisplay()
            releaseProjection()
        }
        importSavedSegmentsToLibrary()
    }

    private fun importSavedSegmentsToLibrary() {
        if (libraryImportRequested) return
        val segments = savedSegments.toList()
        if (segments.isEmpty()) return
        libraryImportRequested = true
        runCatching {
            RecordingLibraryImporter.importSavedSegments(application, segments)
        }.onFailure { AppLog.w(TAG, "发起录屏自动入库失败", it) }
    }

    private suspend fun abortAfterSegmentFailure(error: ScreenRecordingError) {
        AppLog.w(TAG, "录屏分段失败：$error")
        finishRecording(success = false, fallbackOutcome = error.toOutcome())
        stopSelfAndNotification()
    }

    private suspend fun failStart(error: ScreenRecordingError) {
        AppLog.w(TAG, "录屏启动失败：$error")
        recordingActive = false
        audioCaptureActive = false
        internalAudioDegraded = false
        recordingStartedAtWallMs = 0L
        recordingPaused = false
        pausedAtWallMs = 0L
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
        val audioRecorder = activeAudioRecorder
        val audioFile = activeAudioFile
        activeAudioRecorder = null
        activeAudioFile = null
        audioCaptureActive = false
        val audioStopped = stopAudioRecorder(audioRecorder, stopRecorder)
        val videoFile = activeVideoFile
        activeVideoFile = null
        val target = outputTarget
        outputTarget = null
        if (target == null) {
            deleteTempFile(videoFile)
            deleteTempFile(audioFile)
            return false
        }
        val written = if (stopRecorder && recorderStopped) {
            writeSegmentOutput(
                target = target,
                videoFile = videoFile,
                audioFile = audioFile.takeIf { audioStopped && audioRecorder != null },
            )
        } else {
            false
        }
        runCatching { target.descriptor.close() }
            .onFailure { AppLog.w(TAG, "关闭输出描述符失败", it) }
        val saved = if (written && device.commitOutput(target)) {
            recordSavedSegment(target)
            true
        } else {
            device.discardOutput(target)
            false
        }
        deleteTempFile(videoFile)
        deleteTempFile(audioFile)
        return saved
    }

    private fun recordSavedSegment(target: ScreenRecordingOutputTarget) {
        savedSegmentCount += 1
        lastSavedToMediaStore = target.savedToMediaStore
        if (target.savedToMediaStore) {
            target.mediaStoreUri?.toString()?.let { savedShareUris += it }
            runCatching { device.readSavedSegment(target) }
                .onFailure { AppLog.w(TAG, "读取已保存分段元数据失败", it) }
                .getOrNull()
                ?.let { savedSegments += it }
        } else {
            val file = target.file
            if (file != null) {
                runCatching {
                    FileProvider.getUriForFile(this, "$packageName.fileprovider", file).toString()
                }.onSuccess { savedShareUris += it }
                    .onFailure { AppLog.w(TAG, "生成应用专属录屏分享 URI 失败", it) }
            }
        }
    }

    private fun pauseInternalAudio() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        activeAudioRecorder?.pause()
    }

    private fun resumeInternalAudio() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        activeAudioRecorder?.resume()
    }

    private fun stopAudioRecorder(audioRecorder: ScreenRecordingAudioRecorder?, stopRecorder: Boolean): Boolean {
        if (audioRecorder == null) return false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        val stopped = runCatching { audioRecorder.stop() }
            .onFailure { AppLog.w(TAG, "停止内部音频录制失败", it) }
            .getOrDefault(false)
        if (!stopRecorder) return false
        if (!stopped) {
            AppLog.w(TAG, "内部音频录制未正常结束，本段回退为仅视频")
            return false
        }
        return true
    }

    private fun writeSegmentOutput(
        target: ScreenRecordingOutputTarget,
        videoFile: File?,
        audioFile: File?,
    ): Boolean {
        if (videoFile == null || !videoFile.isFile || videoFile.length() <= 0L) {
            AppLog.w(TAG, "录屏视频临时文件缺失或为空 fileName=${target.fileName}")
            return false
        }
        val sourceFile = if (audioFile != null && audioFile.isFile && audioFile.length() > 0L) {
            val mergedFile = device.mergeVideoWithAudio(videoFile, audioFile)
            if (mergedFile != null) {
                mergedFile
            } else {
                AppLog.w(TAG, "音视频合流失败，回退为仅视频 fileName=${target.fileName}")
                videoFile
            }
        } else {
            if (audioFile != null) {
                AppLog.w(TAG, "内部音频临时文件无效，回退为仅视频 fileName=${target.fileName}")
            }
            videoFile
        }
        val written = device.writeOutputFromFile(target, sourceFile)
        if (sourceFile != videoFile) {
            deleteTempFile(sourceFile)
        }
        if (!written) {
            AppLog.w(TAG, "写入录屏输出失败 fileName=${target.fileName}")
        }
        return written
    }

    private fun deleteTempFile(file: File?) {
        if (file == null) return
        runCatching { if (file.exists()) file.delete() }
            .onFailure { AppLog.w(TAG, "删除录屏临时文件失败 file=${file.name}", it) }
    }

    /** 启动当前分段的内部播放音频采集；仅 API 29+ 生效，失败记录日志并保持仅视频降级态。 */
    private fun startInternalAudioCapture(projection: MediaProjection) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        if (ScreenRecordingPolicy.audioMode(Build.VERSION.SDK_INT) != ScreenRecordingAudioMode.INTERNAL_PLAYBACK) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            AppLog.w(TAG, "未授予录音权限，内部音频录制不可用，降级为仅视频")
            internalAudioDegraded = true
            audioCaptureActive = false
            return
        }
        if (internalAudioDegraded) {
            audioCaptureActive = false
            return
        }
        val audioFile = device.createTempMediaFile(
            prefix = "audio_$segmentNumber",
            extension = AUDIO_TEMP_EXTENSION,
        )
        if (audioFile == null) {
            AppLog.w(TAG, "创建内部音频临时文件失败，降级为仅视频")
            internalAudioDegraded = true
            audioCaptureActive = false
            return
        }
        val audioRecorder = ScreenRecordingAudioRecorder()
        val started = runCatching { audioRecorder.start(projection, audioFile) }
            .onFailure { AppLog.w(TAG, "启动内部音频录制失败", it) }
            .getOrDefault(false)
        if (!started) {
            AppLog.w(TAG, "内部音频录制不可用，降级为仅视频")
            deleteTempFile(audioFile)
            internalAudioDegraded = true
            audioCaptureActive = false
            return
        }
        if (recordingPaused) {
            audioRecorder.pause()
        }
        activeAudioRecorder = audioRecorder
        activeAudioFile = audioFile
        audioCaptureActive = true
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
            shareUris = if (totalSaved > 0) savedShareUris.toList() else emptyList(),
        )
    }

    private fun stopAndReleaseRecorder(stopRecorder: Boolean): Boolean {
        var recorderStopped = false
        val recorder = mediaRecorder
        mediaRecorder = null
        if (recorder != null) {
            if (stopRecorder && recorderStarted) {
                if (recordingPaused) {
                    runCatching { recorder.resume() }
                        .onFailure { AppLog.w(TAG, "停止前恢复暂停的 MediaRecorder 失败", it) }
                }
                recorderStopped = runCatching { recorder.stop() }
                    .onFailure { AppLog.w(TAG, "MediaRecorder 停止失败", it) }.isSuccess
            }
            runCatching { recorder.reset() }
                .onFailure { AppLog.w(TAG, "MediaRecorder 重置失败", it) }
            runCatching { recorder.release() }
                .onFailure { AppLog.w(TAG, "MediaRecorder 释放失败", it) }
        }
        recorderStarted = false
        return recorderStopped
    }

    private suspend fun releaseVirtualDisplay() {
        val display = virtualDisplay
        virtualDisplay = null
        if (display != null) {
            withContext(Dispatchers.Main.immediate) {
                runCatching { display.release() }
                    .onFailure { AppLog.w(TAG, "释放 VirtualDisplay 失败", it) }
            }
        }
    }

    private suspend fun releaseProjection() {
        val projection = mediaProjection
        val callbackRegistered = projectionCallbackRegistered
        mediaProjection = null
        projectionCallbackRegistered = false
        if (projection != null) {
            withContext(Dispatchers.Main.immediate) {
                if (callbackRegistered) {
                    runCatching { projection.unregisterCallback(projectionCallback) }
                        .onFailure { AppLog.w(TAG, "注销 MediaProjection 回调失败", it) }
                }
                runCatching { projection.stop() }
                    .onFailure { AppLog.w(TAG, "停止 MediaProjection 失败", it) }
            }
        }
    }

    private fun startResizeObservation() {
        stopResizeObservation()
        val displayManager = getSystemService(DisplayManager::class.java) ?: return
        displayListenerRegistered = runCatching {
            displayManager.registerDisplayListener(displayListener, mainHandler)
        }.onFailure { AppLog.w(TAG, "注册显示监听失败", it) }.isSuccess
    }

    private fun stopResizeObservation() {
        mainHandler.removeCallbacks(resizeCheckRunnable)
        if (displayListenerRegistered) {
            val displayManager = getSystemService(DisplayManager::class.java)
            runCatching { displayManager?.unregisterDisplayListener(displayListener) }
                .onFailure { AppLog.w(TAG, "注销显示监听失败", it) }
            displayListenerRegistered = false
        }
        pendingCapturedDimensions = null
    }

    private data class StartRequest(
        val resultCode: Int,
        val resultData: Intent?,
    )

    private data class ProjectionSetup(
        val projection: MediaProjection?,
        val callbackRegistered: Boolean,
        val virtualDisplay: VirtualDisplay?,
    )

    private sealed class SegmentRecorderResult {
        data class Ready(
            val recorder: MediaRecorder,
            val target: ScreenRecordingOutputTarget,
            val videoFile: File,
        ) : SegmentRecorderResult()

        data class Failed(val error: ScreenRecordingError) : SegmentRecorderResult()
    }

    private fun prepareSegmentRecorder(
        fileName: String,
        dimensions: RecordingDimensions,
    ): SegmentRecorderResult {
        val target = device.prepareOutput(fileName)
        if (target == null) {
            AppLog.w(TAG, "准备录屏输出目标失败")
            return SegmentRecorderResult.Failed(ScreenRecordingError.STORAGE_UNAVAILABLE)
        }
        val videoFile = device.createTempMediaFile(
            prefix = "video_$segmentNumber",
            extension = ScreenRecordingPolicy.FILE_EXTENSION,
        )
        if (videoFile == null) {
            AppLog.w(TAG, "创建录屏视频临时文件失败")
            discardOutputTarget(target)
            return SegmentRecorderResult.Failed(ScreenRecordingError.STORAGE_UNAVAILABLE)
        }
        return configureVideoRecorder(target, videoFile, dimensions)
    }

    private fun configureVideoRecorder(
        target: ScreenRecordingOutputTarget,
        videoFile: File,
        dimensions: RecordingDimensions,
    ): SegmentRecorderResult {
        val recorder = runCatching { device.createRecorder() }
            .onFailure { AppLog.w(TAG, "创建 MediaRecorder 失败", it) }.getOrNull()
        if (recorder == null) {
            deleteTempFile(videoFile)
            discardOutputTarget(target)
            return SegmentRecorderResult.Failed(ScreenRecordingError.RECORDER_CONFIGURATION_FAILED)
        }
        val configured = runCatching {
            device.configureRecorder(recorder, videoFile, dimensions)
        }.onFailure { AppLog.w(TAG, "配置 MediaRecorder 失败", it) }.isSuccess
        if (!configured) {
            runCatching { recorder.reset() }
                .onFailure { AppLog.w(TAG, "重置 MediaRecorder 失败", it) }
            runCatching { recorder.release() }
                .onFailure { AppLog.w(TAG, "释放 MediaRecorder 失败", it) }
            deleteTempFile(videoFile)
            discardOutputTarget(target)
            return SegmentRecorderResult.Failed(ScreenRecordingError.RECORDER_CONFIGURATION_FAILED)
        }
        return SegmentRecorderResult.Ready(recorder = recorder, target = target, videoFile = videoFile)
    }

    private fun discardOutputTarget(target: ScreenRecordingOutputTarget) {
        runCatching { target.descriptor.close() }
            .onFailure { AppLog.w(TAG, "关闭输出描述符失败", it) }
        device.discardOutput(target)
    }

    private suspend fun stopSelfAndNotification() {
        withContext(Dispatchers.Main.immediate) {
            runCatching {
                ServiceCompat.stopForeground(
                    this@ScreenRecordingService,
                    ServiceCompat.STOP_FOREGROUND_REMOVE,
                )
            }.onFailure { AppLog.w(TAG, "停止录屏前台通知失败", it) }
            stopSelf()
        }
    }

    private fun readResultData(intent: Intent): Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
    } else {
        @Suppress("DEPRECATION")
        intent.getParcelableExtra(EXTRA_RESULT_DATA)
    }

    companion object {
        private const val TAG: String = "ScreenRecordingService"
        const val ACTION_START: String = "com.liyifan.oneframe.action.SCREEN_RECORDING_START"
        const val ACTION_STOP: String = "com.liyifan.oneframe.action.SCREEN_RECORDING_STOP"
        const val ACTION_PAUSE: String = "com.liyifan.oneframe.action.SCREEN_RECORDING_PAUSE"
        const val ACTION_RESUME: String = "com.liyifan.oneframe.action.SCREEN_RECORDING_RESUME"
        private const val EXTRA_RESULT_CODE: String = "extra_screen_recording_result_code"
        private const val EXTRA_RESULT_DATA: String = "extra_screen_recording_result_data"
        private const val VIRTUAL_DISPLAY_NAME: String = "OneFrameScreenRecording"
        private const val RESIZE_SETTLE_DELAY_MS: Long = 250L
        private const val AUDIO_TEMP_EXTENSION: String = "m4a"

        fun startIntent(
            context: Context,
            resultCode: Int,
            resultData: Intent,
        ): Intent = Intent(context, ScreenRecordingService::class.java)
            .setAction(ACTION_START)
            .putExtra(EXTRA_RESULT_CODE, resultCode)
            .putExtra(EXTRA_RESULT_DATA, resultData)

        fun stopIntent(context: Context): Intent = Intent(context, ScreenRecordingService::class.java)
            .setAction(ACTION_STOP)
    }
}
