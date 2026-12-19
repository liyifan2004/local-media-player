/*
[INPUT]: 依赖 android.media（AudioAttributes、AudioFormat、AudioPlaybackCaptureConfiguration、AudioRecord、MediaCodec、MediaCodecInfo、MediaFormat、MediaMuxer）、android.media.projection.MediaProjection、android.os.Build、androidx.annotation.RequiresApi、util.AppLog、ScreenRecordingPolicy 与 java.io.File
[OUTPUT]: 导出 internal class ScreenRecordingAudioRecorder（start(projection, outputFile)、pause、resume、stop）
[POS]: recording 包的内部播放音频录制器（仅 API 29+）。在专用后台线程把 AudioPlaybackCapture（USAGE_MEDIA）PCM 经 MediaCodec AAC 编码并由 MediaMuxer 写入音频临时 MP4；暂停时继续读取并丢弃样本且不推进时间轴；停止时发送 EOS 排空编码器并释放全部原生资源。启动或编码失败记录 AppLog 并返回失败，由 ScreenRecordingService 回退仅视频并清理临时文件。；构建采集配置要求 RECORD_AUDIO 权限（应用不采集麦克风）
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.recording

import android.Manifest
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioPlaybackCaptureConfiguration
import android.media.AudioRecord
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.projection.MediaProjection
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission
import com.liyifan.oneframe.util.AppLog
import java.io.File

@RequiresApi(Build.VERSION_CODES.Q)
internal class ScreenRecordingAudioRecorder {
    private val lock = Any()

    @Volatile
    private var audioRecord: AudioRecord? = null

    @Volatile
    private var stopRequested: Boolean = false

    @Volatile
    private var paused: Boolean = false

    @Volatile
    private var completedSuccessfully: Boolean = false

    private var worker: Thread? = null

    @RequiresPermission(Manifest.permission.RECORD_AUDIO)
    fun start(projection: MediaProjection, outputFile: File): Boolean {
        synchronized(lock) {
            if (worker != null || stopRequested) return false
        }
        val sampleRate = ScreenRecordingPolicy.AUDIO_SAMPLING_RATE_HZ
        val channelMask = AudioFormat.CHANNEL_IN_MONO
        val minBufferSize = AudioRecord.getMinBufferSize(
            sampleRate,
            channelMask,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        if (minBufferSize <= 0) {
            AppLog.w(TAG, "获取内部音频最小缓冲区失败 minBufferSize=$minBufferSize")
            return false
        }
        val bufferSizeBytes = maxOf(minBufferSize, MIN_AUDIO_BUFFER_BYTES)
        val captureConfiguration = runCatching {
            AudioPlaybackCaptureConfiguration.Builder(projection)
                .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
                .build()
        }.onFailure { AppLog.w(TAG, "创建内部音频采集配置失败", it) }.getOrNull()
        if (captureConfiguration == null) return false
        val record = runCatching {
            AudioRecord.Builder()
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(channelMask)
                        .build(),
                )
                .setBufferSizeInBytes(bufferSizeBytes)
                .setAudioPlaybackCaptureConfig(captureConfiguration)
                .build()
        }.onFailure { AppLog.w(TAG, "创建内部音频 AudioRecord 失败", it) }.getOrNull()
        if (record == null) return false
        if (record.state != AudioRecord.STATE_INITIALIZED) {
            AppLog.w(TAG, "内部音频 AudioRecord 未初始化 state=${record.state}")
            releaseResource("未初始化 AudioRecord") { record.release() }
            return false
        }
        val encoderFormat = MediaFormat.createAudioFormat(
            MediaFormat.MIMETYPE_AUDIO_AAC,
            sampleRate,
            ScreenRecordingPolicy.AUDIO_CHANNEL_COUNT,
        ).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, ScreenRecordingPolicy.AUDIO_ENCODING_BITRATE_BPS)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, MAX_ENCODER_INPUT_BYTES)
        }
        val encoder = runCatching { MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC) }
            .onFailure { AppLog.w(TAG, "创建 AAC 编码器失败", it) }
            .getOrNull()
        if (encoder == null) {
            releaseResource("AudioRecord") { record.release() }
            return false
        }
        val encoderStarted = runCatching {
            encoder.configure(encoderFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            encoder.start()
        }.onFailure { AppLog.w(TAG, "启动 AAC 编码器失败", it) }.isSuccess
        if (!encoderStarted) {
            releaseResource("AAC 编码器") { encoder.release() }
            releaseResource("AudioRecord") { record.release() }
            return false
        }
        val muxer = runCatching {
            MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        }.onFailure { AppLog.w(TAG, "创建音频临时 MediaMuxer 失败 file=${outputFile.name}", it) }.getOrNull()
        if (muxer == null) {
            releaseResource("AAC 编码器") {
                encoder.stop()
                encoder.release()
            }
            releaseResource("AudioRecord") { record.release() }
            return false
        }
        val recordingStarted = runCatching {
            record.startRecording()
            record.recordingState == AudioRecord.RECORDSTATE_RECORDING
        }.onFailure { AppLog.w(TAG, "启动内部音频采集失败", it) }.getOrDefault(false)
        if (!recordingStarted) {
            AppLog.w(TAG, "内部音频采集未进入录制状态")
            releaseResource("音频临时 MediaMuxer") { muxer.release() }
            releaseResource("AAC 编码器") {
                encoder.stop()
                encoder.release()
            }
            releaseResource("AudioRecord") { record.release() }
            return false
        }
        audioRecord = record
        val thread = Thread(
            { runEncodeLoop(record, encoder, muxer, outputFile, sampleRate) },
            THREAD_NAME,
        )
        thread.isDaemon = true
        synchronized(lock) {
            worker = thread
        }
        thread.start()
        return true
    }

    fun pause() {
        paused = true
    }

    fun resume() {
        paused = false
    }

    /** 请求停止并等待后台线程收尾；阻塞调用方仅限服务的后台命令线程。 */
    fun stop(): Boolean {
        stopRequested = true
        val thread = synchronized(lock) { worker } ?: return false
        runCatching { thread.join(STOP_JOIN_TIMEOUT_MS) }
            .onFailure { AppLog.w(TAG, "等待内部音频录制线程结束失败", it) }
        if (thread.isAlive) {
            releaseResource("AudioRecord.stop") { audioRecord?.stop() }
            runCatching { thread.join(STOP_JOIN_TIMEOUT_MS) }
                .onFailure { AppLog.w(TAG, "等待内部音频录制线程二次结束失败", it) }
        }
        if (thread.isAlive) {
            AppLog.w(TAG, "内部音频录制线程未在超时内结束")
            return false
        }
        synchronized(lock) {
            worker = null
        }
        return completedSuccessfully
    }

    private fun runEncodeLoop(
        record: AudioRecord,
        encoder: MediaCodec,
        muxer: MediaMuxer,
        outputFile: File,
        sampleRate: Int,
    ) {
        val state = EncodeState()
        val bufferInfo = MediaCodec.BufferInfo()
        val pcm = ByteArray(READ_CHUNK_BYTES)
        var totalSamples = 0L
        var pendingRead = 0
        var pendingOffset = 0
        var pendingPtsUs = 0L
        var loopFailed = false
        try {
            while (!stopRequested) {
                if (pendingOffset >= pendingRead) {
                    pendingRead = 0
                    pendingOffset = 0
                    val read = record.read(pcm, 0, pcm.size, AudioRecord.READ_BLOCKING)
                    if (read < 0) {
                        AppLog.w(TAG, "读取内部音频失败 code=$read")
                        loopFailed = true
                        break
                    }
                    drainEncoder(encoder, muxer, state, bufferInfo, 0L)
                    if (read > 0 && !paused) {
                        pendingRead = read
                        pendingPtsUs = totalSamples * MICROS_PER_SECOND / sampleRate
                        totalSamples += read / BYTES_PER_SAMPLE
                    }
                    if (state.failed) {
                        loopFailed = true
                        break
                    }
                }
                if (pendingOffset < pendingRead) {
                    val fed = feedEncoder(
                        encoder = encoder,
                        pcm = pcm,
                        pendingRead = pendingRead,
                        pendingOffset = pendingOffset,
                        pendingPtsUs = pendingPtsUs,
                        sampleRate = sampleRate,
                    )
                    if (fed < 0) {
                        loopFailed = true
                        break
                    }
                    pendingOffset += fed
                }
                drainEncoder(encoder, muxer, state, bufferInfo, 0L)
                if (state.failed) {
                    loopFailed = true
                    break
                }
            }
            if (!loopFailed) {
                finishEncoder(encoder, muxer, state, bufferInfo, totalSamples, sampleRate)
                loopFailed = state.failed
            }
        } catch (error: Exception) {
            AppLog.w(TAG, "内部音频编码线程异常", error)
            loopFailed = true
        } finally {
            if (state.muxerStarted && !state.muxerStopped) {
                runCatching { muxer.stop() }
                    .onFailure { AppLog.w(TAG, "停止音频临时 MediaMuxer 失败", it) }
            }
            releaseResource("音频临时 MediaMuxer") { muxer.release() }
            releaseResource("AAC 编码器") {
                encoder.stop()
                encoder.release()
            }
            releaseResource("AudioRecord") {
                record.stop()
                record.release()
            }
            audioRecord = null
            completedSuccessfully = !loopFailed &&
                state.muxerStarted &&
                state.muxerStopped &&
                outputFile.isFile &&
                outputFile.length() > 0L
            if (!completedSuccessfully && outputFile.exists()) {
                runCatching { outputFile.delete() }
                    .onFailure { AppLog.w(TAG, "删除失败的音频临时文件失败 file=${outputFile.name}", it) }
            }
        }
    }

    /** 把 PCM 剩余字节送入编码器输入缓冲；返回 0 表示当前无可用输入缓冲，负数表示失败。 */
    private fun feedEncoder(
        encoder: MediaCodec,
        pcm: ByteArray,
        pendingRead: Int,
        pendingOffset: Int,
        pendingPtsUs: Long,
        sampleRate: Int,
    ): Int {
        val inputIndex = encoder.dequeueInputBuffer(INPUT_TIMEOUT_US)
        if (inputIndex < 0) return 0
        val inputBuffer = encoder.getInputBuffer(inputIndex)
        if (inputBuffer == null) {
            AppLog.w(TAG, "获取 AAC 编码器输入缓冲失败 index=$inputIndex")
            return -1
        }
        inputBuffer.clear()
        val capacity = inputBuffer.capacity()
        if (capacity <= 0) {
            AppLog.w(TAG, "AAC 编码器输入缓冲容量非法 capacity=$capacity")
            return -1
        }
        val remaining = pendingRead - pendingOffset
        val chunk = minOf(remaining, capacity)
        inputBuffer.put(pcm, pendingOffset, chunk)
        val chunkPtsUs = pendingPtsUs + (pendingOffset / BYTES_PER_SAMPLE).toLong() * MICROS_PER_SECOND / sampleRate
        encoder.queueInputBuffer(inputIndex, 0, chunk, chunkPtsUs, 0)
        return chunk
    }

    private fun finishEncoder(
        encoder: MediaCodec,
        muxer: MediaMuxer,
        state: EncodeState,
        bufferInfo: MediaCodec.BufferInfo,
        totalSamples: Long,
        sampleRate: Int,
    ) {
        val endPtsUs = totalSamples * MICROS_PER_SECOND / sampleRate
        val queueDeadlineNs = System.nanoTime() + EOS_QUEUE_TIMEOUT_NS
        var endQueued = false
        while (!endQueued && !state.failed && System.nanoTime() < queueDeadlineNs) {
            val inputIndex = encoder.dequeueInputBuffer(INPUT_TIMEOUT_US)
            if (inputIndex >= 0) {
                encoder.queueInputBuffer(
                    inputIndex,
                    0,
                    0,
                    endPtsUs,
                    MediaCodec.BUFFER_FLAG_END_OF_STREAM,
                )
                endQueued = true
            }
            drainEncoder(encoder, muxer, state, bufferInfo, 0L)
        }
        if (!endQueued) {
            AppLog.w(TAG, "AAC 编码器排队 EOS 超时")
            state.failed = true
            return
        }
        val drainDeadlineNs = System.nanoTime() + EOS_DRAIN_TIMEOUT_NS
        while (!state.endOfStreamReceived && !state.failed && System.nanoTime() < drainDeadlineNs) {
            drainEncoder(encoder, muxer, state, bufferInfo, INPUT_TIMEOUT_US)
        }
        if (!state.endOfStreamReceived) {
            AppLog.w(TAG, "AAC 编码器排空超时")
            state.failed = true
            return
        }
        if (!state.muxerStarted) {
            AppLog.w(TAG, "AAC 编码器未输出轨道格式")
            state.failed = true
            return
        }
        runCatching { muxer.stop() }
            .onSuccess { state.muxerStopped = true }
            .onFailure {
                AppLog.w(TAG, "停止音频临时 MediaMuxer 失败", it)
                state.failed = true
            }
    }

    @Suppress("DEPRECATION")
    private fun drainEncoder(
        encoder: MediaCodec,
        muxer: MediaMuxer,
        state: EncodeState,
        bufferInfo: MediaCodec.BufferInfo,
        timeoutUs: Long,
    ) {
        while (!state.failed) {
            val outputIndex = encoder.dequeueOutputBuffer(bufferInfo, timeoutUs)
            when {
                outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> return
                outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    if (state.muxerStarted) {
                        AppLog.w(TAG, "AAC 编码器输出格式重复变更")
                        state.failed = true
                        return
                    }
                    val outputFormat = encoder.outputFormat
                    state.trackIndex = muxer.addTrack(outputFormat)
                    muxer.start()
                    state.muxerStarted = true
                }

                outputIndex == MediaCodec.INFO_OUTPUT_BUFFERS_CHANGED -> Unit
                outputIndex >= 0 -> {
                    if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) {
                        bufferInfo.size = 0
                    }
                    val outputBuffer = encoder.getOutputBuffer(outputIndex)
                    if (bufferInfo.size > 0 && state.muxerStarted && outputBuffer != null) {
                        outputBuffer.position(bufferInfo.offset)
                        outputBuffer.limit(bufferInfo.offset + bufferInfo.size)
                        muxer.writeSampleData(state.trackIndex, outputBuffer, bufferInfo)
                    } else if (bufferInfo.size > 0 && !state.muxerStarted) {
                        AppLog.w(TAG, "AAC 编码器在轨道格式就绪前输出数据，已丢弃 size=${bufferInfo.size}")
                    }
                    encoder.releaseOutputBuffer(outputIndex, false)
                    if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                        state.endOfStreamReceived = true
                        return
                    }
                }

                else -> return
            }
        }
    }

    private fun releaseResource(label: String, block: () -> Unit) {
        runCatching(block).onFailure { AppLog.w(TAG, "释放$label 失败", it) }
    }

    private class EncodeState {
        var muxerStarted: Boolean = false
        var muxerStopped: Boolean = false
        var trackIndex: Int = -1
        var endOfStreamReceived: Boolean = false
        var failed: Boolean = false
    }

    private companion object {
        const val TAG = "ScreenRecordingAudioRecorder"
        const val THREAD_NAME = "OneFrameInternalAudio"
        const val BYTES_PER_SAMPLE = 2
        const val MICROS_PER_SECOND = 1_000_000L
        const val MIN_AUDIO_BUFFER_BYTES = 4_096
        const val READ_CHUNK_BYTES = 4_096
        const val MAX_ENCODER_INPUT_BYTES = 16_384
        const val INPUT_TIMEOUT_US = 10_000L
        const val STOP_JOIN_TIMEOUT_MS = 1_500L
        const val EOS_QUEUE_TIMEOUT_NS = 1_000_000_000L
        const val EOS_DRAIN_TIMEOUT_NS = 2_000_000_000L
    }
}
