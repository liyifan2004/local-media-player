/*
[INPUT]: 依赖 android.content.Context、android.net.Uri、android.media.audiofx.Equalizer、java.util.concurrent.atomic.AtomicInteger、Media3 ExoPlayer/Player、DefaultRenderersFactory、DefaultAudioSink、AudioSink、DefaultLoadControl、DefaultMediaSourceFactory、DefaultHttpDataSource、DefaultLoadErrorHandlingPolicy、TrackSelectionOverride、Tracks、C、AudioAttributes、MediaItem、util.AppLog；依赖同包 GainAudioProcessor、domain.VolumeGainPolicy、domain.AudioEqualizerPolicy、domain.EqualizerPreset、domain.PlaybackTransportPolicy
[OUTPUT]: 导出 PlaybackEngine（单例播放内核，按 URI 切换本地/网络唤醒模式，配置网络 HTTP 超时/重试与起播/最大缓冲阈值，内置软限幅软件增益处理器，支持附加/清除外挂字幕并强制选中外挂文本轨、按 ExoPlayer audioSessionId 绑定并在会话变化时重绑 Android Equalizer、restoreEqualizerState 恢复持久化均衡器状态与当前增益读取，失败记录 AppLog 并降级；prepareAndPlay 可写入标题元数据供系统媒体通知显示，自动处理拔耳机暂停；acquireScreenProgressObserver/releaseScreenProgressObserver/isScreenProgressObserverActive 统计前台播放页进度观察者以协调服务兜底写进度）与 LocalPlaybackEngine
[POS]: playback 层的全局播放引擎。AppContainer 创建唯一 ExoPlayer；PlayerScreen 通过 LocalPlaybackEngine 复用它以支持息屏/后台播放，并统一应用 0–200% 应用内音量；存在前台播放页进度观察者时 PlaybackService 跳过兜底落盘避免重复写入；外挂字幕以 MediaItem.SubtitleConfiguration（固定 track id）附加并在原位重建当前媒体项，onTracksChanged 确认后强制选中该外挂文本轨；均衡器以 5 段预设 dB 表或自定义 5 段增益映射到设备实际段数与毫贝范围，onAudioSessionIdChanged 自动重绑，stopAndClear 时关闭并释放避免残留影响其他应用；挂件刷新、均衡器与字幕等异常路径记录 AppLog 后降级。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.playback

import android.content.Context
import android.media.audiofx.Equalizer
import android.net.Uri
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
import com.liyifan.oneframe.domain.AudioEqualizerPolicy
import com.liyifan.oneframe.domain.EqualizerPreset
import com.liyifan.oneframe.domain.PlaybackTransportPolicy
import com.liyifan.oneframe.domain.VolumeGainPolicy
import com.liyifan.oneframe.util.AppLog
import com.liyifan.oneframe.widget.ContinueWatchingWidgetProvider
import java.util.concurrent.atomic.AtomicInteger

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

    /** 绑定到当前 ExoPlayer audioSessionId 的系统均衡器；设备不支持时为 null。 */
    private var equalizer: Equalizer? = null
    private var equalizerBoundSessionId: Int = 0
    private var equalizerEnabled: Boolean = AudioEqualizerPolicy.DEFAULT_ENABLED
    private var equalizerPreset: EqualizerPreset = AudioEqualizerPolicy.DEFAULT_PRESET
    private var equalizerCustomBands: List<Short> =
        AudioEqualizerPolicy.valuesFor(EqualizerPreset.FLAT)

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

    /** 播放状态变化时刷新桌面小组件播放/暂停按钮（无挂件时 updateAll 直接返回）。 */
    private fun refreshExternalSurfaces() {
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
            return applyEqualizerState(existing)
        }
        if (existing != null) releaseEqualizerHandle(existing)
        equalizer = null
        equalizerBoundSessionId = 0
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
        if (!applyEqualizerState(created)) {
            equalizer = null
            equalizerBoundSessionId = 0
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
    }

    private fun applyEqualizerState(handle: Equalizer): Boolean {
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
            true
        } catch (error: Exception) {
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
    ) {
        val mediaItemBuilder = MediaItem.Builder().setUri(uri)
        if (mediaId != null) {
            mediaItemBuilder.setMediaId(mediaId.toString())
        }
        if (title != null || displayTitle != null) {
            val metadataBuilder = MediaMetadata.Builder()
            if (title != null) metadataBuilder.setTitle(title)
            if (displayTitle != null) metadataBuilder.setDisplayTitle(displayTitle)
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
        player.playWhenReady = true
    }

    /** 清空待附加的外挂字幕配置，仅用于后台准备下一条媒体前避免沿用上一条字幕。 */
    fun clearExternalSubtitleForNextItem() {
        externalSubtitleConfig = null
    }

    /** 为当前媒体项附加外挂字幕，保留当前播放位置与播放状态并强制启用字幕轨道。 */
    fun attachExternalSubtitle(uri: String, mimeType: String, language: String?, label: String) {
        val currentItem = player.currentMediaItem ?: return
        val subtitleConfig = MediaItem.SubtitleConfiguration.Builder(Uri.parse(uri))
            .setId(EXTERNAL_SUBTITLE_TRACK_ID)
            .setMimeType(mimeType)
            .apply { if (language != null) setLanguage(language) }
            .setLabel(label)
            .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
            .build()
        val previousExternal = externalSubtitleConfig
        externalSubtitleConfig = subtitleConfig
        val existing = currentItem.localConfiguration?.subtitleConfigurations.orEmpty()
            .filterNot { previousExternal != null && it.matches(previousExternal) }
        val updatedItem = currentItem.buildUpon()
            .setSubtitleConfigurations(existing + subtitleConfig)
            .build()
        replaceCurrentMediaItem(updatedItem, enableTextTracks = true)
    }

    /** 移除当前媒体项的外挂字幕并保留播放位置与播放状态。 */
    fun clearExternalSubtitle() {
        val removed = externalSubtitleConfig ?: return
        externalSubtitleConfig = null
        clearExternalSubtitleOverride()
        val currentItem = player.currentMediaItem ?: return
        val existing = currentItem.localConfiguration?.subtitleConfigurations.orEmpty()
        if (existing.none { it.matches(removed) }) return
        val remaining = existing.filterNot { it.matches(removed) }
        val updatedItem = currentItem.buildUpon()
            .setSubtitleConfigurations(remaining)
            .build()
        replaceCurrentMediaItem(updatedItem, enableTextTracks = false)
    }

    fun stopAndClear() {
        externalSubtitleConfig = null
        clearExternalSubtitleOverride()
        releaseEqualizer()
        equalizerEnabled = AudioEqualizerPolicy.DEFAULT_ENABLED
        equalizerPreset = AudioEqualizerPolicy.DEFAULT_PRESET
        equalizerCustomBands = AudioEqualizerPolicy.valuesFor(EqualizerPreset.FLAT)
        player.stop()
        player.clearMediaItems()
    }

    private fun replaceCurrentMediaItem(mediaItem: MediaItem, enableTextTracks: Boolean) {
        val positionMs = player.currentPosition.coerceAtLeast(0L)
        val keepPlaying = player.playWhenReady
        val wasPrepared = player.playbackState != Player.STATE_IDLE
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
        player.playWhenReady = keepPlaying
    }

    /** 外挂字幕轨道进入 Tracks 后强制选中该文本轨，避免被内嵌默认字幕抢占。 */
    private fun ensureExternalSubtitleSelected(tracks: Tracks) {
        if (externalSubtitleConfig == null) return
        val textGroup = tracks.groups.firstOrNull { group ->
            group.type == C.TRACK_TYPE_TEXT &&
                (0 until group.length).any { index ->
                    group.getTrackFormat(index).id == EXTERNAL_SUBTITLE_TRACK_ID
                }
        } ?: return
        val parameters = player.trackSelectionParameters
        if (parameters.overrides.containsKey(textGroup.mediaTrackGroup)) return
        val trackIndex = (0 until textGroup.length).firstOrNull { index ->
            textGroup.getTrackFormat(index).id == EXTERNAL_SUBTITLE_TRACK_ID
        } ?: 0
        player.trackSelectionParameters = parameters.buildUpon()
            .setOverrideForType(TrackSelectionOverride(textGroup.mediaTrackGroup, trackIndex))
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .build()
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
        const val EXTERNAL_SUBTITLE_TRACK_ID = "oneframe-external-subtitle"
    }
}

val LocalPlaybackEngine = staticCompositionLocalOf<PlaybackEngine> {
    error("LocalPlaybackEngine 未提供：请在 MainActivity 注入 AppContainer.playbackEngine")
}
