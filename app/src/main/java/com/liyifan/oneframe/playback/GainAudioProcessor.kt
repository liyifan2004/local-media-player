/*
[INPUT]: 依赖 Media3 BaseAudioProcessor、AudioProcessor、C.ENCODING_PCM_16BIT 与 C.ENCODING_PCM_FLOAT、java.nio.ByteBuffer/ByteOrder 与 domain.VolumeGainPolicy
[OUTPUT]: 导出 GainAudioProcessor（可在线调整软件增益的 PCM16 与 PCM Float 音频处理器）
[POS]: playback 层的音频增益处理器，接入 ExoPlayer 的 DefaultAudioSink 处理器链。增益为 1x 时原样透传缓冲不改写采样；音量超过 100% 时放大 PCM16 采样或 PCM Float 采样并经 VolumeGainPolicy 软限幅平滑压缩到 [-1, 1]，其它编码格式自动旁路。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.playback

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.liyifan.oneframe.domain.VolumeGainPolicy
import java.nio.ByteBuffer
import java.nio.ByteOrder

@androidx.annotation.OptIn(UnstableApi::class)
class GainAudioProcessor : BaseAudioProcessor() {
    @Volatile
    private var gain: Float = 1f

    @Volatile
    private var activeEncoding: Int = C.ENCODING_INVALID

    fun setGain(value: Float) {
        gain = if (value.isFinite()) value.coerceAtLeast(1f) else 1f
    }

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        return when (inputAudioFormat.encoding) {
            C.ENCODING_PCM_16BIT, C.ENCODING_PCM_FLOAT -> {
                activeEncoding = inputAudioFormat.encoding
                inputAudioFormat
            }
            else -> {
                activeEncoding = C.ENCODING_INVALID
                AudioProcessor.AudioFormat.NOT_SET
            }
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining <= 0) return
        val outputBuffer = replaceOutputBuffer(remaining)
        val currentGain = gain
        if (currentGain <= 1f) {
            outputBuffer.put(inputBuffer)
        } else {
            when (activeEncoding) {
                C.ENCODING_PCM_FLOAT -> processFloat(inputBuffer, outputBuffer, currentGain)
                C.ENCODING_PCM_16BIT -> processPcm16(inputBuffer, outputBuffer, currentGain)
                else -> outputBuffer.put(inputBuffer)
            }
        }
        outputBuffer.flip()
    }

    private fun processFloat(inputBuffer: ByteBuffer, outputBuffer: ByteBuffer, currentGain: Float) {
        val nativeOrder = ByteOrder.nativeOrder()
        inputBuffer.order(nativeOrder)
        outputBuffer.order(nativeOrder)
        while (inputBuffer.remaining() >= FLOAT_BYTES) {
            val processed = VolumeGainPolicy.applyGainPcmFloat(inputBuffer.float, currentGain)
            outputBuffer.putFloat(processed)
        }
        while (inputBuffer.hasRemaining()) outputBuffer.put(inputBuffer.get())
    }

    private fun processPcm16(inputBuffer: ByteBuffer, outputBuffer: ByteBuffer, currentGain: Float) {
        while (inputBuffer.remaining() >= PCM16_BYTES) {
            val low = inputBuffer.get().toInt() and 0xFF
            val high = inputBuffer.get().toInt()
            val sample = ((high shl 8) or low).toShort()
            val processed = VolumeGainPolicy.applyGainPcm16(sample, currentGain)
            outputBuffer.put((processed.toInt() and 0xFF).toByte())
            outputBuffer.put(((processed.toInt() shr 8) and 0xFF).toByte())
        }
        while (inputBuffer.hasRemaining()) outputBuffer.put(inputBuffer.get())
    }

    private companion object {
        const val PCM16_BYTES = 2
        const val FLOAT_BYTES = 4
    }
}
