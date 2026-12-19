/*
[INPUT]: 依赖 android.media（MediaCodec、MediaExtractor、MediaFormat、MediaMuxer）、util.AppLog 与 java.io.File、java.nio.ByteBuffer
[OUTPUT]: 导出 internal object ScreenRecordingAudioMerger（merge(videoFile, audioFile, outputFile)）
[POS]: recording 包的录屏音视频合流器。仅在后台线程调用：MediaExtractor 读取仅视频 MP4 与仅音频临时 MP4，按时间戳交错把样本原样写入 MediaMuxer 输出最终 MP4，视频轨不重编码；缺轨、读写异常或输出为空时记录 AppLog、删除半成品并返回 false，由 ScreenRecordingService 回退为仅视频。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.recording

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import com.liyifan.oneframe.util.AppLog
import java.io.File
import java.nio.ByteBuffer

internal object ScreenRecordingAudioMerger {
    private const val TAG = "ScreenRecordingAudioMerger"
    private const val MIME_PREFIX_VIDEO = "video/"
    private const val MIME_PREFIX_AUDIO = "audio/"
    private const val MIN_SAMPLE_BUFFER_BYTES = 2 * 1024 * 1024
    private const val MAX_SAMPLE_BUFFER_BYTES = 8 * 1024 * 1024

    fun merge(videoFile: File, audioFile: File, outputFile: File): Boolean {
        if (!videoFile.isFile || videoFile.length() <= 0L) {
            AppLog.w(TAG, "合流视频源不存在或为空 file=${videoFile.name}")
            return false
        }
        if (!audioFile.isFile || audioFile.length() <= 0L) {
            AppLog.w(TAG, "合流音频源不存在或为空 file=${audioFile.name}")
            return false
        }
        val videoExtractor = MediaExtractor()
        val audioExtractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var success = false
        try {
            videoExtractor.setDataSource(videoFile.absolutePath)
            audioExtractor.setDataSource(audioFile.absolutePath)
            val videoTrackIndex = findTrackIndex(videoExtractor, MIME_PREFIX_VIDEO)
            val audioTrackIndex = findTrackIndex(audioExtractor, MIME_PREFIX_AUDIO)
            if (videoTrackIndex < 0 || audioTrackIndex < 0) {
                AppLog.w(TAG, "合流缺少媒体轨 videoTrack=$videoTrackIndex audioTrack=$audioTrackIndex")
            } else {
                videoExtractor.selectTrack(videoTrackIndex)
                audioExtractor.selectTrack(audioTrackIndex)
                val videoFormat = videoExtractor.getTrackFormat(videoTrackIndex)
                val audioFormat = audioExtractor.getTrackFormat(audioTrackIndex)
                val outputMuxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                muxer = outputMuxer
                val outputVideoTrack = outputMuxer.addTrack(videoFormat)
                val outputAudioTrack = outputMuxer.addTrack(audioFormat)
                outputMuxer.start()
                muxerStarted = true
                copySamples(
                    videoExtractor = videoExtractor,
                    audioExtractor = audioExtractor,
                    videoFormat = videoFormat,
                    audioFormat = audioFormat,
                    muxer = outputMuxer,
                    outputVideoTrack = outputVideoTrack,
                    outputAudioTrack = outputAudioTrack,
                )
                outputMuxer.stop()
                muxerStarted = false
                success = outputFile.isFile && outputFile.length() > 0L
                if (!success) AppLog.w(TAG, "合流输出为空 file=${outputFile.name}")
            }
        } catch (error: Exception) {
            AppLog.w(TAG, "合流录屏音视频失败 video=${videoFile.name} audio=${audioFile.name}", error)
        } finally {
            if (muxerStarted) {
                runCatching { muxer?.stop() }
                    .onFailure { AppLog.w(TAG, "停止合流 MediaMuxer 失败", it) }
            }
            runCatching { muxer?.release() }
                .onFailure { AppLog.w(TAG, "释放合流 MediaMuxer 失败", it) }
            runCatching { videoExtractor.release() }
                .onFailure { AppLog.w(TAG, "释放视频 MediaExtractor 失败", it) }
            runCatching { audioExtractor.release() }
                .onFailure { AppLog.w(TAG, "释放音频 MediaExtractor 失败", it) }
        }
        if (!success) {
            runCatching { if (outputFile.exists()) outputFile.delete() }
                .onFailure { AppLog.w(TAG, "删除失败的合流临时文件失败 file=${outputFile.name}", it) }
        }
        return success
    }

    private fun findTrackIndex(extractor: MediaExtractor, mimePrefix: String): Int {
        for (index in 0 until extractor.trackCount) {
            val mime = extractor.getTrackFormat(index).getString(MediaFormat.KEY_MIME)
            if (mime != null && mime.startsWith(mimePrefix)) return index
        }
        return -1
    }

    private fun copySamples(
        videoExtractor: MediaExtractor,
        audioExtractor: MediaExtractor,
        videoFormat: MediaFormat,
        audioFormat: MediaFormat,
        muxer: MediaMuxer,
        outputVideoTrack: Int,
        outputAudioTrack: Int,
    ) {
        val videoBuffer = ByteBuffer.allocate(sampleBufferSize(videoFormat))
        val audioBuffer = ByteBuffer.allocate(sampleBufferSize(audioFormat))
        val bufferInfo = MediaCodec.BufferInfo()
        var videoEnded = false
        var audioEnded = false
        while (!videoEnded || !audioEnded) {
            val videoTimeUs = if (videoEnded) -1L else videoExtractor.sampleTime
            val audioTimeUs = if (audioEnded) -1L else audioExtractor.sampleTime
            if (!videoEnded && videoTimeUs < 0L) videoEnded = true
            if (!audioEnded && audioTimeUs < 0L) audioEnded = true
            if (videoEnded && audioEnded) break
            val pickVideo = !videoEnded && (audioEnded || videoTimeUs <= audioTimeUs)
            val copied = if (pickVideo) {
                copySample(
                    extractor = videoExtractor,
                    buffer = videoBuffer,
                    bufferInfo = bufferInfo,
                    muxer = muxer,
                    trackIndex = outputVideoTrack,
                )
            } else {
                copySample(
                    extractor = audioExtractor,
                    buffer = audioBuffer,
                    bufferInfo = bufferInfo,
                    muxer = muxer,
                    trackIndex = outputAudioTrack,
                )
            }
            if (!copied) {
                if (pickVideo) videoEnded = true else audioEnded = true
            }
        }
    }

    private fun copySample(
        extractor: MediaExtractor,
        buffer: ByteBuffer,
        bufferInfo: MediaCodec.BufferInfo,
        muxer: MediaMuxer,
        trackIndex: Int,
    ): Boolean {
        val sampleTimeUs = extractor.sampleTime
        if (sampleTimeUs < 0L) return false
        val sampleFlags = extractor.sampleFlags
        buffer.clear()
        val size = extractor.readSampleData(buffer, 0)
        if (size < 0) return false
        buffer.position(0)
        buffer.limit(size)
        bufferInfo.set(0, size, sampleTimeUs, muxerFlags(sampleFlags))
        muxer.writeSampleData(trackIndex, buffer, bufferInfo)
        extractor.advance()
        return true
    }

    private fun muxerFlags(sampleFlags: Int): Int = if (sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0) {
        MediaCodec.BUFFER_FLAG_KEY_FRAME
    } else {
        0
    }

    private fun sampleBufferSize(format: MediaFormat): Int {
        val declared = if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
            format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE)
        } else {
            0
        }
        return declared.coerceIn(MIN_SAMPLE_BUFFER_BYTES, MAX_SAMPLE_BUFFER_BYTES)
    }
}
