/*
[INPUT]: 依赖 JUnit 4、androidx.media3.common.C、androidx.media3.common.audio.AudioProcessor、androidx.media3.common.util.UnstableApi、java.nio.ByteBuffer/ByteOrder 与主源码 playback.GainAudioProcessor
[OUTPUT]: 导出 GainAudioProcessorTest（PCM16 与 PCM Float 缓冲按软件增益放大并保持线性区采样、增益 1x 原样透传）
[POS]: test/playback 的软件增益处理器纯 JVM 单元测试；锁定 ENG-53 对 GainAudioProcessor 缓冲处理路径的直接覆盖，不依赖 ExoPlayer 实例或 Android 运行时。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.playback

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import org.junit.Assert.assertEquals
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

@androidx.annotation.OptIn(UnstableApi::class)
class GainAudioProcessorTest {
    @Test
    fun pcm16_buffer_is_scaled_by_software_gain() {
        val processor = GainAudioProcessor()
        processor.setGain(2f)
        val configured = processor.configure(
            AudioProcessor.AudioFormat(44_100, 2, C.ENCODING_PCM_16BIT),
        )
        assertEquals(C.ENCODING_PCM_16BIT, configured.encoding)
        processor.flush()
        val input = ByteBuffer.allocateDirect(4).order(ByteOrder.LITTLE_ENDIAN).apply {
            putShort(500)
            putShort((-500).toShort())
            flip()
        }
        processor.queueInput(input)
        val output = processor.output.order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(4, output.remaining())
        assertEquals(1000.toShort(), output.short)
        assertEquals((-1000).toShort(), output.short)
    }

    @Test
    fun pcm_float_buffer_is_scaled_by_software_gain() {
        val processor = GainAudioProcessor()
        processor.setGain(2f)
        processor.configure(AudioProcessor.AudioFormat(48_000, 2, C.ENCODING_PCM_FLOAT))
        processor.flush()
        val input = ByteBuffer.allocateDirect(8).order(ByteOrder.nativeOrder()).apply {
            putFloat(0.25f)
            putFloat(-0.25f)
            flip()
        }
        processor.queueInput(input)
        val output = processor.output.order(ByteOrder.nativeOrder())
        assertEquals(8, output.remaining())
        assertEquals(0.5f, output.float, 0.0001f)
        assertEquals(-0.5f, output.float, 0.0001f)
    }

    @Test
    fun unity_gain_keeps_pcm16_samples_unchanged() {
        val processor = GainAudioProcessor()
        processor.configure(AudioProcessor.AudioFormat(44_100, 1, C.ENCODING_PCM_16BIT))
        processor.flush()
        val input = ByteBuffer.allocateDirect(4).order(ByteOrder.LITTLE_ENDIAN).apply {
            putShort(1234)
            putShort((-4321).toShort())
            flip()
        }
        processor.queueInput(input)
        val output = processor.output.order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(1234.toShort(), output.short)
        assertEquals((-4321).toShort(), output.short)
    }
}
