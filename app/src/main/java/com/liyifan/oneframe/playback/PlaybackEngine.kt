/*
[INPUT]: 依赖 android.app.Activity、android.app.Application、android.content.Context、android.net.Uri、android.media.audiofx.Equalizer、android.os（Handler、Looper）、java.io.File、java.util.concurrent.atomic.AtomicInteger、Media3 ExoPlayer/Player、DefaultRenderersFactory、DefaultAudioSink、AudioSink、DefaultLoadControl、DefaultMediaSourceFactory、DefaultHttpDataSource、DefaultLoadErrorHandlingPolicy、TrackSelectionOverride、Tracks、C、AudioAttributes、MediaItem、util.AppLog、OneFrameApplication、domain.VolumeGainPolicy、domain.AudioEqualizerPolicy、domain.EqualizerPreset、domain.PlaybackTransportPolicy、domain.SubtitleFilePolicy、kotlinx.coroutines（Dispatchers、withContext）；依赖同包 GainAudioProcessor、ExternalSubtitleAttachPolicy（EXTERNAL_SUBTITLE_TRACK_ID、ExternalSubtitleAttachTarget、ExternalSubtitleAttachOutcome、ExternalSubtitleSelectionAction、isExternalSubtitleAttachTargetCurrent、resolveExternalSubtitleSelectionAction）与 shouldPauseOnActivityStop
[OUTPUT]: 导出 PlaybackEngine（单例播放内核，按 URI 切换本地/网络唤醒模式，配置网络 HTTP 超时/重试与起播/最大缓冲阈值，内置软限幅软件增益处理器，支持外挂字幕验证/编码归一化/一次性强制选中/移除时从 MediaItem 去掉字幕配置、attachExternalSubtitle(forceSelect) 按期望 mediaId/URI 与 isTargetStillCurrent 在 IO 前后校验目标并返回 ExternalSubtitleAttachOutcome、记录已附加字幕原始 URI 并在同源字幕已附加时跳过重建、按 ExoPlayer audioSessionId 绑定并在会话变化时重绑 Android Equalizer（同状态跳过重复频段写入）、restoreEqualizerState 恢复持久化均衡器状态与当前增益读取，失败记录 AppLog 并降级；prepareAndPlay 可写入标题/艺术家（默认应用名）/封面地址元数据供系统媒体通知与锁屏展示，并可按 playWhenReady=false 仅准备不自动开播（进程恢复暂停态）；ensurePreparedForPlayback/playFromCurrentState 供挂件、磁贴与画中画从 STATE_ENDED（先 seekToDefaultPosition）或 STATE_IDLE（prepare）安全恢复播放；自动处理拔耳机暂停；播放状态变更经 400ms 防抖合并刷新桌面挂件；acquireScreenProgressObserver/releaseScreenProgressObserver/isScreenProgressObserverActive 统计前台播放页进度观察者以协调服务兜底写进度；注册应用级 ActivityLifecycleCallbacks 在非配置重建且非画中画的后台 STOP 按 backgroundPlayback 设置暂停播放），导出 LocalPlaybackEngine 与惰性提供者 LocalPlaybackEngineProvider
[POS]: playback 层的全局播放引擎。AppContainer 创建唯一 ExoPlayer；MainActivity 经 LocalPlaybackEngineProvider 在播放页首次组合时惰性获取该引擎，PlayerScreen 通过 LocalPlaybackEngine 或提供者复用它以支持息屏/后台播放，并统一应用 0–200% 应用内音量；存在前台播放页进度观察者时 PlaybackService 跳过兜底落盘避免重复写入；外挂字幕在 IO 线程读取并按 BOM/UTF-8/UTF-16/GB18030 解码、校验结构，非 UTF-8 内容写入缓存 UTF-8 副本；以 MediaItem.SubtitleConfiguration（固定 track id）附加并在原位重建当前媒体项，IO 返回后与替换媒体项前按 ExternalSubtitleAttachPolicy 复核当前播放媒体与期望目标一致，不匹配时删除临时文件并返回 TARGET_CHANGED 防旧字幕覆盖当前播放；onTracksChanged 只在附加后的一站式强制标记下选中外挂文本轨一次，并通过 ExternalSubtitleSelectionAction 尊重用户已关闭字幕或其他文本轨覆盖；移除外挂字幕从当前 MediaItem 去掉外挂 SubtitleConfiguration 并保持播放位置、速度与播放状态；isExternalSubtitleAttached 判定当前媒体是否已附加同源外挂字幕，避免旋转/返回页面重复重建与重缓冲；均衡器以 5 段预设 dB 表或自定义 5 段增益映射到设备实际段数与毫贝范围，onAudioSessionIdChanged 自动重绑，stopAndClear 时关闭并释放避免残留影响其他应用；后台暂停生命周期回调不依赖界面组合，配置重建不暂停；挂件刷新、均衡器与字幕等异常路径记录 AppLog 后降级。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.playback

import android.app.Activity
import android.app.Application
import android.content.Context
import android.media.audiofx.Equalizer
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import com.liyifan.oneframe.OneFrameApplication
import com.liyifan.oneframe.domain.AudioEqualizerPolicy
import com.liyifan.oneframe.domain.EqualizerPreset
import com.liyifan.oneframe.domain.PlaybackTransportPolicy
import com.liyifan.oneframe.domain.SubtitleFilePolicy
import com.liyifan.oneframe.domain.VolumeGainPolicy
import com.liyifan.oneframe.util.AppLog
import com.liyifan.oneframe.widget.ContinueWatchingWidgetProvider
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@androidx.annotation.OptIn(UnstableApi::class)
class PlaybackEngine(context: Context) {
    private val appContext: Context = context.applicationContext
    private val gainProcessor = GainAudioProcessor()

    private val renderersFactory = object : DefaultRenderersFactory(appContext) {
        override fun buildAudioSink(
            context: Context,
            enableFloatOutput: Boolean,
            enableAudioTrackPlaybackParams: Boolean,
        ): AudioSink {
            return DefaultAudioSink.Builder(context)
                .setEnableFloatOutput(enableFloatOutput)
                .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                .setAudioProcessors(arrayOf<androidx.media3.common.audio.AudioProcessor>(gainProcessor))
                .build()
        }
    }

    private val mediaSourceFactory = DefaultMediaSourceFactory(
        DefaultHttpDataSource.Factory()
            .setConnectTimeoutMs(PlaybackTransportPolicy.NETWORK_CONNECT_TIMEOUT_MS)
            .setReadTimeoutMs(PlaybackTransportPolicy.NETWORK_READ_TIMEOUT_MS),
    ).setLoadErrorHandlingPolicy(
        DefaultLoadErrorHandlingPolicy(PlaybackTransportPolicy.NETWORK_LOAD_ERROR_RETRY_COUNT),
    )

    private val loadControl = DefaultLoadControl.Builder()
        .setBufferDurationsMs(
            PlaybackTransportPolicy.LOAD_CONTROL_MIN_BUFFER_MS,
            PlaybackTransportPolicy.LOAD_CONTROL_MAX_BUFFER_MS,
            PlaybackTransportPolicy.LOAD_CONTROL_BUFFER_FOR_PLAYBACK_MS,
            PlaybackTransportPolicy.LOAD_CONTROL_BUFFER_FOR_PLAYBACK_AFTER_REBUFFER_MS,
        )
        .build()

    val player: ExoPlayer = ExoPlayer.Builder(appContext, renderersFactory)
        .setMediaSourceFactory(mediaSourceFactory)
        .setLoadControl(loadControl)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build(),
            true,
        )
        .build()

    init {
        player.setWakeMode(C.WAKE_MODE_LOCAL)
        player.setHandleAudioBecomingNoisy(true)
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                refreshExternalSurfaces()
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                applyWakeModeForUri(mediaItem?.localConfiguration?.uri?.toString())
                refreshExternalSurfaces()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY || playbackState == Player.STATE_ENDED) {
                    refreshExternalSurfaces()
                }
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                if (equalizerEnabled && audioSessionId != 0) {
                    runCatching { ensureEqualizer() }
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                ensureExternalSubtitleSelected(tracks)
            }
        })
        registerBackgroundPauseCallbacks()
    }

    /**
     * 应用级 Activity 生命周期监听：主 Activity 真正退到后台（非配置重建、非画中画）且
     * backgroundPlayback 关闭时暂停共享 ExoPlayer，不依赖 PlayerScreen 组合。
     */
    private fun registerBackgroundPauseCallbacks() {
        val application = appContext as? Application ?: return
        application.registerActivityLifecycleCallbacks(
            object : Application.ActivityLifecycleCallbacks {
                override fun onActivityStopped(activity: Activity) {
                    val isInPictureInPicture = runCatching { activity.isInPictureInPictureMode }
                        .getOrDefault(false)
                    val isChangingConfigurations = activity.isChangingConfigurations
                    val backgroundPlayback = runCatching {
                        (appContext.applicationContext as? OneFrameApplication)
                            ?.container
                            ?.settingsRepository
                            ?.settings
                            ?.value
                            ?.backgroundPlayback
                    }.getOrNull() ?: return
                    if (shouldPauseOnActivityStop(
                            backgroundPlayback = backgroundPlayback,
                            isInPictureInPicture = isInPictureInPicture,
                            isChangingConfigurations = isChangingConfigurations,
                        )
                    ) {
                        runCatching { player.pause() }
                            .onFailure { AppLog.w(TAG, "后台暂停播放失败", it) }
                    }
                }

                override fun onActivityCreated(activity: Activity, savedInstanceState: android.os.Bundle?) = Unit
                override fun onActivityStarted(activity: Activity) = Unit
                override fun onActivityResumed(activity: Activity) = Unit
                override fun onActivityPaused(activity: Activity) = Unit
                override fun onActivitySaveInstanceState(activity: Activity, outState: android.os.Bundle) = Unit
                override fun onActivityDestroyed(activity: Activity) = Unit
            },
        )
    }

    /** 网络直链使用 WAKE_MODE_NETWORK 同时持有 WifiLock，本地媒体保持 WAKE_MODE_LOCAL。 */
    private fun applyWakeModeForUri(uri: String?) {
        val mode = if (PlaybackTransportPolicy.isRemoteUri(uri)) {
            C.WAKE_MODE_NETWORK
        } else {
            C.WAKE_MODE_LOCAL
        }
        runCatching { player.setWakeMode(mode) }
    }

    /** 当前媒体项附加的外挂字幕配置；无外挂字幕时为 null。 */
    private var externalSubtitleConfig: MediaItem.SubtitleConfiguration? = null

    /** 当前外挂字幕对应的原始字幕 URI（变换前），用于判定同源字幕是否已附加。 */
    private var externalSubtitleSourceUri: String? = null

    /** 外挂字幕选中一次性标记：仅在主动附加或首次出现外挂轨时强制选中一次，之后尊重用户选择。 */
    private var externalSubtitleForceSelectionPending: Boolean = false

    /** 非 UTF-8 字幕改写为 UTF-8 后生成的缓存文件；切换字幕或清理会话时删除。 */
    private var currentSubtitleTempFile: File? = null
    private val staleSubtitleTempFiles = mutableSetOf<File>()

    /** 绑定到当前 ExoPlayer audioSessionId 的系统均衡器；设备不支持时为 null。 */
    private var equalizer: Equalizer? = null
    private var equalizerBoundSessionId: Int = 0
    private var equalizerAppliedSignature: String? = null
    private var equalizerEnabled: Boolean = AudioEqualizerPolicy.DEFAULT_ENABLED
    private var equalizerPreset: EqualizerPreset = AudioEqualizerPolicy.DEFAULT_PRESET
    private var equalizerCustomBands: List<Short> =
        AudioEqualizerPolicy.valuesFor(EqualizerPreset.FLAT)

    /** 桌面挂件播放状态刷新经主线程防抖合并，避免连续播放状态回调触发广播风暴。 */
    private val mainHandler = Handler(Looper.getMainLooper())
    private val widgetRefreshRunnable = Runnable { updateWidgetsNow() }

    /**
     * 前台播放页进度观察者计数：播放页自身的进度轮询负责落盘期间，
     * PlaybackService 的兜底进度观察跳过写入，避免同一媒体重复落盘。
     */
    private val screenProgressObservers = AtomicInteger(0)

    fun acquireScreenProgressObserver() {
        screenProgressObservers.incrementAndGet()
    }

    fun releaseScreenProgressObserver() {
        screenProgressObservers.updateAndGet { count -> (count - 1).coerceAtLeast(0) }
    }

    fun isScreenProgressObserverActive(): Boolean = screenProgressObservers.get() > 0

    /** 播放状态变化时防抖刷新桌面小组件播放/暂停按钮（无挂件时 updateAll 直接返回）。 */
    private fun refreshExternalSurfaces() {
        mainHandler.removeCallbacks(widgetRefreshRunnable)
        mainHandler.postDelayed(widgetRefreshRunnable, WIDGET_REFRESH_DEBOUNCE_MS)
    }

    private fun updateWidgetsNow() {
        try {
            ContinueWatchingWidgetProvider.updateAll(appContext)
        } catch (error: Exception) {
            AppLog.w(TAG, "刷新桌面挂件失败", error)
        }
    }

    /** 应用 0–200% 应用内音量：先写入软件增益再写入播放器音量，跨 100% 边界不产生瞬时尖峰或跌落。 */
    fun applyVolumeLevel(level: Float) {
        gainProcessor.setGain(VolumeGainPolicy.softwareGain(level))
        player.volume = VolumeGainPolicy.playerVolume(level)
    }

    fun isEqualizerEnabled(): Boolean = equalizerEnabled

    fun currentEqualizerPreset(): EqualizerPreset = equalizerPreset

    /** 当前生效的 5 段增益（dB）：CUSTOM 返回自定义值，其他预设返回预设表。 */
    fun currentEqualizerBandValues(): List<Int> = when (equalizerPreset) {
        EqualizerPreset.CUSTOM -> AudioEqualizerPolicy.normalizeValues(
            EqualizerPreset.CUSTOM,
            equalizerCustomBands,
        ).map { it.toInt() }

        else -> AudioEqualizerPolicy.valuesFor(equalizerPreset).map { it.toInt() }
    }

    fun isEqualizerAvailable(): Boolean = equalizer != null

    /** 均衡器实际可用段数；尚未绑定或不可用时返回 0。 */
    fun equalizerBandCount(): Int = try {
        equalizer?.numberOfBands?.toInt() ?: 0
    } catch (error: Exception) {
        AppLog.w(TAG, "读取均衡器段数失败", error)
        0
    }

    /** 均衡器实际增益范围（dB，向上向外取整）；不可用时返回 null。 */
    fun equalizerBandRange(): IntRange? {
        val handle = equalizer ?: return null
        return try {
            val range = handle.bandLevelRange
            if (range.size < 2) return null
            val lowMb = minOf(range[0].toInt(), range[1].toInt())
            val highMb = maxOf(range[0].toInt(), range[1].toInt())
            val minDb = kotlin.math.floor(lowMb / 100.0).toInt()
            val maxDb = kotlin.math.ceil(highMb / 100.0).toInt()
            minDb..maxDb
        } catch (error: Exception) {
            AppLog.w(TAG, "读取均衡器增益范围失败", error)
            null
        }
    }

    /**
     * 延迟创建或重建系统均衡器：读取 ExoPlayer 当前 audioSessionId，
     * session 为 0 时返回 false 等待音频轨创建；设备不支持或创建失败时静默返回 false。
     */
    fun ensureEqualizer(): Boolean {
        val sessionId = try {
            player.audioSessionId
        } catch (error: Exception) {
            AppLog.w(TAG, "读取音频会话 ID 失败", error)
            0
        }
        if (sessionId == 0) return equalizer != null
        val existing = equalizer
        if (existing != null && equalizerBoundSessionId == sessionId) {
            if (equalizerAppliedSignature == equalizerStateSignature(sessionId)) return true
            return applyEqualizerState(existing, sessionId)
        }
        if (existing != null) releaseEqualizerHandle(existing)
        equalizer = null
        equalizerBoundSessionId = 0
        equalizerAppliedSignature = null
        val created = try {
            Equalizer(0, sessionId)
        } catch (error: Exception) {
            AppLog.w(TAG, "创建系统均衡器失败 sessionId=$sessionId", error)
            null
        }
        if (created == null) return false
        val usable = try {
            created.numberOfBands > 0
        } catch (error: Exception) {
            AppLog.w(TAG, "读取均衡器段数失败 sessionId=$sessionId", error)
            false
        }
        if (!usable) {
            releaseEqualizerHandle(created)
            return false
        }
        equalizer = created
        equalizerBoundSessionId = sessionId
        if (!applyEqualizerState(created, sessionId)) {
            equalizer = null
            equalizerBoundSessionId = 0
            equalizerAppliedSignature = null
            releaseEqualizerHandle(created)
            return false
        }
        return true
    }

    /** 开启或关闭均衡器；开启时延迟绑定，失败返回 false 并保持关闭状态。 */
    fun setEqualizerEnabled(enabled: Boolean): Boolean {
        equalizerEnabled = enabled
        if (!enabled) {
            try {
                equalizer?.setEnabled(false)
            } catch (error: Exception) {
                AppLog.w(TAG, "关闭均衡器失败", error)
            }
            return true
        }
        if (!ensureEqualizer()) {
            equalizerEnabled = false
            return false
        }
        return true
    }

    /**
     * 恢复持久化的均衡器期望状态：无论音频会话是否就绪都记录开关、预设与 5 段自定义增益，
     * 会话就绪时立即尝试绑定并应用；关闭时不主动绑定。会话未就绪或设备不支持时静默降级，
     * 返回当前是否已成功绑定并应用均衡器。
     */
    fun restoreEqualizerState(
        enabled: Boolean,
        preset: EqualizerPreset,
        bandValues: List<Int>,
    ): Boolean {
        equalizerPreset = preset
        equalizerCustomBands = AudioEqualizerPolicy.normalizeBandValues(bandValues).map { it.toShort() }
        equalizerEnabled = enabled
        if (!enabled) {
            try {
                equalizer?.setEnabled(false)
            } catch (error: Exception) {
                AppLog.w(TAG, "关闭均衡器失败", error)
            }
            return false
        }
        val sessionId = try {
            player.audioSessionId
        } catch (error: Exception) {
            AppLog.w(TAG, "读取音频会话 ID 失败", error)
            0
        }
        val bound = ensureEqualizer()
        if (!bound && sessionId != 0) {
            equalizerEnabled = false
        }
        return bound
    }

    /**
     * 应用预设并开启均衡器。
     * CUSTOM 且传入 customBands 时更新自定义 5 段增益（非法列表回退全 0）；
     * CUSTOM 且未传入时沿用上次保存的自定义增益（初始全 0）。
     */
    fun applyEqualizerPreset(
        preset: EqualizerPreset,
        customBands: List<Short>? = null,
    ): Boolean {
        equalizerPreset = preset
        if (preset == EqualizerPreset.CUSTOM && customBands != null) {
            equalizerCustomBands = AudioEqualizerPolicy.normalizeValues(preset, customBands)
        }
        equalizerEnabled = true
        if (!ensureEqualizer()) {
            equalizerEnabled = false
            return false
        }
        return true
    }

    /**
     * 应用自定义 5 段增益（dB）并开启均衡器：逐段夹取后按设备实际段数映射，
     * 再按设备毫贝范围夹取写入；设备不支持或会话未就绪时安全返回 false，不抛异常。
     * 传入值恰好匹配某个内置预设时，当前预设同步归为该预设。
     */
    fun applyEqualizerBandValues(values: List<Int>): Boolean {
        val normalized = AudioEqualizerPolicy.normalizeBandValues(values)
        equalizerPreset = AudioEqualizerPolicy.assignedPresetAfterManualEdit(normalized)
        equalizerCustomBands = normalized.map { it.toShort() }
        equalizerEnabled = true
        if (!ensureEqualizer()) {
            equalizerEnabled = false
            return false
        }
        return true
    }

    /** 关闭并释放系统均衡器句柄；不重置期望的开关与预设状态。 */
    fun releaseEqualizer() {
        equalizer?.let(::releaseEqualizerHandle)
        equalizer = null
        equalizerBoundSessionId = 0
        equalizerAppliedSignature = null
    }

    private fun equalizerStateSignature(sessionId: Int): String {
        val values = currentEqualizerBandValues().joinToString(",")
        return "$sessionId|$equalizerEnabled|${equalizerPreset.name}|$values"
    }

    private fun applyEqualizerState(handle: Equalizer, sessionId: Int): Boolean {
        return try {
            val bandCount = handle.numberOfBands.toInt()
            if (bandCount <= 0) return false
            val range = handle.bandLevelRange
            if (range.size < 2) return false
            val minMb = minOf(range[0].toInt(), range[1].toInt())
            val maxMb = maxOf(range[0].toInt(), range[1].toInt())
            val sourceValues = if (equalizerPreset == EqualizerPreset.CUSTOM) {
                AudioEqualizerPolicy.normalizeValues(EqualizerPreset.CUSTOM, equalizerCustomBands)
            } else {
                AudioEqualizerPolicy.valuesFor(equalizerPreset)
            }
            val mappedValues = AudioEqualizerPolicy.mapValuesToBandCount(sourceValues, bandCount)
            mappedValues.forEachIndexed { index, levelDb ->
                val levelMb = (levelDb.toInt() * 100).coerceIn(minMb, maxMb).toShort()
                handle.setBandLevel(index.toShort(), levelMb)
            }
            handle.setEnabled(equalizerEnabled)
            equalizerAppliedSignature = equalizerStateSignature(sessionId)
            true
        } catch (error: Exception) {
            equalizerAppliedSignature = null
            AppLog.w(
                TAG,
                "应用均衡器状态失败 preset=$equalizerPreset enabled=$equalizerEnabled",
                error,
            )
            false
        }
    }

    private fun releaseEqualizerHandle(handle: Equalizer) {
        try {
            handle.setEnabled(false)
        } catch (error: Exception) {
            AppLog.w(TAG, "停用均衡器失败", error)
        }
        try {
            handle.release()
        } catch (error: Exception) {
            AppLog.w(TAG, "释放均衡器失败", error)
        }
    }

    fun prepareAndPlay(
        uri: String,
        startPositionMs: Long,
        speed: Float,
        title: String? = null,
        displayTitle: String? = null,
        mediaId: Long? = null,
        artist: String? = null,
        artworkUri: String? = null,
        playWhenReady: Boolean = true,
    ) {
        val mediaItemBuilder = MediaItem.Builder().setUri(uri)
        if (mediaId != null) {
            mediaItemBuilder.setMediaId(mediaId.toString())
        }
        val resolvedArtist = artist?.takeIf { it.isNotBlank() } ?: runCatching {
            appContext.applicationInfo.loadLabel(appContext.packageManager)?.toString()
        }.getOrNull()?.takeIf { it.isNotBlank() }
        if (title != null || displayTitle != null || resolvedArtist != null ||
            artworkUri != null
        ) {
            val metadataBuilder = MediaMetadata.Builder()
            if (title != null) metadataBuilder.setTitle(title)
            if (displayTitle != null) metadataBuilder.setDisplayTitle(displayTitle)
            if (resolvedArtist != null) metadataBuilder.setArtist(resolvedArtist)
            if (artworkUri != null) {
                runCatching { metadataBuilder.setArtworkUri(Uri.parse(artworkUri)) }
                    .onFailure { AppLog.w(TAG, "解析媒体封面地址失败 uri=$artworkUri", it) }
            }
            mediaItemBuilder.setMediaMetadata(metadataBuilder.build())
        }
        externalSubtitleConfig?.let { subtitleConfig ->
            mediaItemBuilder.setSubtitleConfigurations(listOf(subtitleConfig))
        }
        applyWakeModeForUri(uri)
        player.setMediaItem(mediaItemBuilder.build(), startPositionMs)
        player.setPlaybackSpeed(speed)
        player.prepare()
        if (equalizerEnabled) {
            try {
                ensureEqualizer()
            } catch (error: Exception) {
                AppLog.w(TAG, "播放前绑定均衡器失败 uri=$uri", error)
            }
        }
        player.playWhenReady = playWhenReady
        cleanupStaleSubtitleTempFiles()
    }

    /**
     * 安全准备当前已加载媒体以从任意可播状态恢复：
     * 结束态先 seekToDefaultPosition 回到开头，空闲态重新 prepare；无已加载媒体或失败返回 false。
     * 供挂件、磁贴、画中画等外部播放入口在调用 play() 前统一恢复结束态/空闲态。
     */
    fun ensurePreparedForPlayback(): Boolean {
        if (player.mediaItemCount <= 0) return false
        return runCatching {
            when (player.playbackState) {
                Player.STATE_ENDED -> player.seekToDefaultPosition()
                Player.STATE_IDLE -> player.prepare()
                else -> Unit
            }
        }.onFailure { AppLog.w(TAG, "播放前恢复准备状态失败 state=${player.playbackState}", it) }
            .isSuccess
    }

    /** 从当前媒体安全恢复播放：先经 ensurePreparedForPlayback 处理结束态/空闲态，再置 playWhenReady。 */
    fun playFromCurrentState(): Boolean {
        if (!ensurePreparedForPlayback()) return false
        return runCatching { player.play() }
            .onFailure { AppLog.w(TAG, "恢复播放失败", it) }
            .isSuccess
    }

    /** 清空待附加的外挂字幕配置，仅用于后台准备下一条媒体前避免沿用上一条字幕。 */
    fun clearExternalSubtitleForNextItem() {
        externalSubtitleConfig = null
        externalSubtitleSourceUri = null
        externalSubtitleForceSelectionPending = false
        retireCurrentSubtitleTempFile()
    }

    /** 当前媒体是否已附加同一原始字幕文件与 MIME 的外挂字幕轨道。 */
    fun isExternalSubtitleAttached(originalUri: String, mimeType: String): Boolean {
        val config = externalSubtitleConfig ?: return false
        if (externalSubtitleSourceUri != originalUri || config.mimeType != mimeType) return false
        val currentItem = player.currentMediaItem ?: return false
        return currentItem.localConfiguration?.subtitleConfigurations.orEmpty()
            .any { it.id == EXTERNAL_SUBTITLE_TRACK_ID }
    }

    /**
     * 为当前媒体项附加外挂字幕：在 IO 线程读取并检测编码（UTF-8/UTF-16/GB18030），
     * 非 UTF-8 内容改写为应用缓存中的 UTF-8 副本，结构校验失败时抛出异常由调用方提示添加失败；
     * IO 返回后与替换媒体项前按目标媒体 id/URI 与调用方 isTargetStillCurrent 重新校验，
     * 切换媒体导致不匹配时删除临时文件并返回 TARGET_CHANGED，避免旧字幕覆盖当前播放；
     * 成功后保留当前播放位置与播放状态并强制启用字幕轨道。
     * forceSelect=false（自动恢复）时不覆盖用户已禁用的字幕轨或其他字幕轨选择。
     */
    suspend fun attachExternalSubtitle(
        uri: String,
        mimeType: String,
        language: String?,
        label: String,
        originalUri: String = uri,
        expectedMediaId: String? = null,
        expectedMediaUri: String? = null,
        isTargetStillCurrent: (() -> Boolean)? = null,
        forceSelect: Boolean = true,
    ): ExternalSubtitleAttachOutcome {
        fun isTargetCurrent(item: MediaItem?): Boolean {
            if (item == null) return false
            if (isTargetStillCurrent?.invoke() == false) return false
            return isExternalSubtitleAttachTargetCurrent(
                expected = ExternalSubtitleAttachTarget(
                    mediaId = expectedMediaId ?: item.mediaId,
                    mediaUri = expectedMediaUri ?: item.localConfiguration?.uri?.toString().orEmpty(),
                ),
                current = ExternalSubtitleAttachTarget(
                    mediaId = item.mediaId,
                    mediaUri = item.localConfiguration?.uri?.toString().orEmpty(),
                ),
            )
        }
        val currentItem = player.currentMediaItem ?: return ExternalSubtitleAttachOutcome.TARGET_CHANGED
        if (!isTargetCurrent(currentItem)) return ExternalSubtitleAttachOutcome.TARGET_CHANGED
        if (isExternalSubtitleAttached(originalUri, mimeType) && externalSubtitleConfig?.uri?.toString() == uri) {
            externalSubtitleForceSelectionPending = true
            ensureExternalSubtitleSelected(player.currentTracks)
            return ExternalSubtitleAttachOutcome.ATTACHED
        }
        val prepared = prepareExternalSubtitle(uri, mimeType)
        val latestItem = player.currentMediaItem
        if (latestItem == null || !isTargetCurrent(latestItem)) {
            prepared.tempFile?.let { file -> runCatching { file.delete() } }
            return ExternalSubtitleAttachOutcome.TARGET_CHANGED
        }
        val subtitleConfig = MediaItem.SubtitleConfiguration.Builder(Uri.parse(prepared.uri))
            .setId(EXTERNAL_SUBTITLE_TRACK_ID)
            .setMimeType(mimeType)
            .apply { if (language != null) setLanguage(language) }
            .setLabel(label)
            .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
            .build()
        retireCurrentSubtitleTempFile()
        currentSubtitleTempFile = prepared.tempFile
        externalSubtitleConfig = subtitleConfig
        externalSubtitleSourceUri = originalUri
        externalSubtitleForceSelectionPending = true
        val existing = latestItem.localConfiguration?.subtitleConfigurations.orEmpty()
            .filterNot { it.id == EXTERNAL_SUBTITLE_TRACK_ID }
        val updatedItem = latestItem.buildUpon()
            .setSubtitleConfigurations(existing + subtitleConfig)
            .build()
        replaceCurrentMediaItem(updatedItem, enableTextTracks = forceSelect)
        cleanupStaleSubtitleTempFiles()
        return ExternalSubtitleAttachOutcome.ATTACHED
    }

    /**
     * 移除当前媒体项的外挂字幕：从未重建配置的 MediaItem 去掉外挂 SubtitleConfiguration，
     * 保留播放位置、速度与播放状态并清除外挂轨覆盖；用户关闭字幕状态保持不变。
     */
    fun clearExternalSubtitle() {
        val removed = externalSubtitleConfig ?: return
        externalSubtitleConfig = null
        externalSubtitleSourceUri = null
        externalSubtitleForceSelectionPending = false
        retireCurrentSubtitleTempFile()
        val currentItem = player.currentMediaItem ?: return
        val existing = currentItem.localConfiguration?.subtitleConfigurations.orEmpty()
        val remaining = existing.filterNot { config ->
            isExternalSubtitleTrackId(config.id) || config.matches(removed)
        }
        if (remaining.size == existing.size) {
            deselectExternalTextTrack()
            cleanupStaleSubtitleTempFiles()
            return
        }
        clearExternalSubtitleOverride()
        val updatedItem = currentItem.buildUpon()
            .setSubtitleConfigurations(remaining)
            .build()
        replaceCurrentMediaItem(updatedItem, enableTextTracks = false)
        cleanupStaleSubtitleTempFiles()
    }

    fun stopAndClear() {
        externalSubtitleConfig = null
        externalSubtitleSourceUri = null
        externalSubtitleForceSelectionPending = false
        retireCurrentSubtitleTempFile()
        cleanupStaleSubtitleTempFiles()
        clearExternalSubtitleOverride()
        releaseEqualizer()
        equalizerEnabled = AudioEqualizerPolicy.DEFAULT_ENABLED
        equalizerPreset = AudioEqualizerPolicy.DEFAULT_PRESET
        equalizerCustomBands = AudioEqualizerPolicy.valuesFor(EqualizerPreset.FLAT)
        player.stop()
        player.clearMediaItems()
    }

    private data class PreparedSubtitle(
        val uri: String,
        val tempFile: File?,
    )

    private suspend fun prepareExternalSubtitle(uri: String, mimeType: String): PreparedSubtitle =
        withContext(Dispatchers.IO) {
            val bytes = readSubtitleBytes(uri)
            val decoded = SubtitleFilePolicy.decodeContent(bytes) ?: run {
                AppLog.w(TAG, "外挂字幕编码无法识别 uri=$uri")
                throw IllegalArgumentException("外挂字幕编码无法识别")
            }
            if (!SubtitleFilePolicy.isValidContent(mimeType, decoded.text)) {
                AppLog.w(TAG, "外挂字幕内容无效 uri=$uri mimeType=$mimeType")
                throw IllegalArgumentException("外挂字幕内容无效")
            }
            if (!decoded.requiresUtf8Rewrite) {
                return@withContext PreparedSubtitle(uri = uri, tempFile = null)
            }
            val directory = File(appContext.cacheDir, SUBTITLE_CACHE_DIR).apply { mkdirs() }
            val file = File(directory, "subtitle-${System.nanoTime()}.txt")
            file.writeText(decoded.text, Charsets.UTF_8)
            PreparedSubtitle(uri = Uri.fromFile(file).toString(), tempFile = file)
        }

    private fun readSubtitleBytes(uri: String): ByteArray {
        val input = appContext.contentResolver.openInputStream(Uri.parse(uri))
            ?: throw IllegalArgumentException("无法读取外挂字幕")
        return input.use { stream ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(SUBTITLE_READ_BUFFER_BYTES)
            var total = 0
            while (true) {
                val read = stream.read(buffer)
                if (read < 0) break
                total += read
                if (total > SubtitleFilePolicy.MAX_SUBTITLE_BYTES) {
                    throw IllegalArgumentException("外挂字幕文件过大")
                }
                output.write(buffer, 0, read)
            }
            output.toByteArray()
        }
    }

    private fun retireCurrentSubtitleTempFile() {
        currentSubtitleTempFile?.let { staleSubtitleTempFiles += it }
        currentSubtitleTempFile = null
    }

    private fun cleanupStaleSubtitleTempFiles() {
        val iterator = staleSubtitleTempFiles.iterator()
        while (iterator.hasNext()) {
            val file = iterator.next()
            runCatching { if (file.exists()) file.delete() }
                .onFailure { AppLog.w(TAG, "删除外挂字幕缓存失败 file=${file.name}", it) }
            iterator.remove()
        }
    }

    /** 移除外挂字幕选择：不重建当前媒体项，仅更新轨道选择参数。 */
    private fun deselectExternalTextTrack() {
        val tracks = player.currentTracks
        val embedded = tracks.groups.firstNotNullOfOrNull { group ->
            if (group.type != C.TRACK_TYPE_TEXT) return@firstNotNullOfOrNull null
            val trackIndex = (0 until group.length).firstOrNull { index ->
                group.getTrackFormat(index).id != EXTERNAL_SUBTITLE_TRACK_ID &&
                    group.isTrackSupported(index)
            } ?: return@firstNotNullOfOrNull null
            group to trackIndex
        }
        val builder = player.trackSelectionParameters.buildUpon()
            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
        val updated = if (embedded != null) {
            builder
                .setOverrideForType(
                    TrackSelectionOverride(embedded.first.mediaTrackGroup, embedded.second),
                )
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .build()
        } else {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true).build()
        }
        player.trackSelectionParameters = updated
    }

    private fun replaceCurrentMediaItem(mediaItem: MediaItem, enableTextTracks: Boolean) {
        val positionMs = player.currentPosition.coerceAtLeast(0L)
        val keepPlaying = player.playWhenReady
        val wasPrepared = player.playbackState != Player.STATE_IDLE
        val playbackSpeed = player.playbackParameters.speed
        player.setMediaItem(mediaItem, positionMs)
        if (enableTextTracks) {
            player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .build()
        }
        if (wasPrepared) {
            player.prepare()
        }
        player.setPlaybackSpeed(playbackSpeed)
        player.playWhenReady = keepPlaying
    }

    /**
     * 外挂字幕轨道进入 Tracks 后按一次性标记强制选中外挂文本轨；
     * 用户已关闭字幕或改选内嵌字幕时消费标记并保留用户选择。
     */
    private fun ensureExternalSubtitleSelected(tracks: Tracks) {
        val parameters = player.trackSelectionParameters
        val externalTextGroup = tracks.groups.firstOrNull { group ->
            group.type == C.TRACK_TYPE_TEXT &&
                (0 until group.length).any { index ->
                    isExternalSubtitleTrackId(group.getTrackFormat(index).id)
                }
        }
        val hasExternalOverride = parameters.overrides.keys.any { group ->
            group.type == C.TRACK_TYPE_TEXT &&
                (0 until group.length).any { index ->
                    isExternalSubtitleTrackId(group.getFormat(index).id)
                }
        }
        val hasOtherTextOverride = parameters.overrides.keys.any { group ->
            group.type == C.TRACK_TYPE_TEXT &&
                (0 until group.length).none { index ->
                    isExternalSubtitleTrackId(group.getFormat(index).id)
                }
        }
        val action = resolveExternalSubtitleSelectionAction(
            forceSelectionPending = externalSubtitleForceSelectionPending,
            externalSubtitleConfigured = externalSubtitleConfig != null,
            externalTrackAvailable = externalTextGroup != null,
            hasExternalTextOverride = hasExternalOverride,
            hasOtherTextOverride = hasOtherTextOverride,
            textTracksDisabled = parameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT),
        )
        when (action) {
            ExternalSubtitleSelectionAction.SELECT_EXTERNAL -> {
                val group = externalTextGroup ?: return
                val trackIndex = (0 until group.length).firstOrNull { index ->
                    isExternalSubtitleTrackId(group.getTrackFormat(index).id)
                } ?: return
                externalSubtitleForceSelectionPending = false
                player.trackSelectionParameters = parameters.buildUpon()
                    .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, trackIndex))
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                    .build()
            }

            ExternalSubtitleSelectionAction.ALREADY_SELECTED,
            ExternalSubtitleSelectionAction.RESPECT_USER_SELECTION,
            -> externalSubtitleForceSelectionPending = false

            ExternalSubtitleSelectionAction.WAIT_FOR_TRACK,
            ExternalSubtitleSelectionAction.NONE,
            -> Unit
        }
    }

    private fun clearExternalSubtitleOverride() {
        val parameters = player.trackSelectionParameters
        val externalGroups = parameters.overrides.keys.filter { group ->
            (0 until group.length).any { index ->
                group.getFormat(index).id == EXTERNAL_SUBTITLE_TRACK_ID
            }
        }
        if (externalGroups.isEmpty()) return
        var builder = parameters.buildUpon()
        externalGroups.forEach { group ->
            builder = builder.clearOverride(group)
        }
        player.trackSelectionParameters = builder.build()
    }

    private fun MediaItem.SubtitleConfiguration.matches(other: MediaItem.SubtitleConfiguration): Boolean =
        uri == other.uri && mimeType == other.mimeType && label == other.label

    private companion object {
        const val TAG = "PlaybackEngine"
        const val SUBTITLE_CACHE_DIR = "external_subtitles"
        const val SUBTITLE_READ_BUFFER_BYTES = 16 * 1024
        const val WIDGET_REFRESH_DEBOUNCE_MS = 400L
    }
}

val LocalPlaybackEngine = staticCompositionLocalOf<PlaybackEngine> {
    error("LocalPlaybackEngine 未提供：请在 MainActivity 注入 AppContainer.playbackEngine")
}

/**
 * 惰性播放引擎提供者：MainActivity 只注入工厂，由播放页首次组合时再访问 container.playbackEngine，
 * 避免冷启动主线程构造 ExoPlayer；测试直接注入 LocalPlaybackEngine 时回退该提供者。
 */
val LocalPlaybackEngineProvider = staticCompositionLocalOf<(() -> PlaybackEngine)?> { null }
