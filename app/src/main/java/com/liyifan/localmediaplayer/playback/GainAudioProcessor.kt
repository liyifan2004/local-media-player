/*
[INPUT]: 依赖 Media3 BaseAudioProcessor、AudioProcessor、C.ENCODING_PCM_16BIT 与 domain.VolumeGainPolicy
[OUTPUT]: 导出 GainAudioProcessor（可在线调整软件增益的 PCM16 音频处理器）
[POS]: playback 层的音频增益处理器，接入 ExoPlayer 的 DefaultAudioSink 处理器链。音量超过 100% 时放大 PCM16 采样并用 VolumeGainPolicy 削波，非 PCM16 格式自动旁路。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.playback

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.liyifan.localmediaplayer.domain.VolumeGainPolicy
import java.nio.ByteBuffer

@androidx.annotation.OptIn(UnstableApi::class)
class GainAudioProcessor : BaseAudioProcessor() {
    @Volatile
    private var gain: Float = 1f

    fun setGain(value: Float) {
        gain = value.coerceAtLeast(1f)
    }

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        return if (inputAudioFormat.encoding == C.ENCODING_PCM_16BIT) {
            inputAudioFormat
        } else {
            AudioProcessor.AudioFormat.NOT_SET
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining <= 0) return
        val outputBuffer = replaceOutputBuffer(remaining)
        val currentGain = gain
        while (inputBuffer.hasRemaining()) {
            val low = inputBuffer.get().toInt() and 0xFF
            val high = inputBuffer.get().toInt()
            val sample = ((high shl 8) or low).toShort()
            val processed = VolumeGainPolicy.applyGainPcm16(sample, currentGain)
            outputBuffer.put((processed.toInt() and 0xFF).toByte())
            outputBuffer.put(((processed.toInt() shr 8) and 0xFF).toByte())
        }
        outputBuffer.flip()
    }
}
