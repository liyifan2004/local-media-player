/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test.testing.KotlinSourceScanner；读取主源码 recording（ScreenRecordingAudioRecorder、ScreenRecordingAudioMerger、ScreenRecordingDevice、ScreenRecordingService、ScreenRecordingNotifications、ScreenRecordingPolicy）、ui/player/PlayerScreenRecording.kt、AndroidManifest.xml 与 values/values-en 的 strings_player.xml
[OUTPUT]: 导出 ScreenRecordingInternalAudioGateTest（API 29+ 内部播放音频采集接线、视频不重编码合流与失败回退日志、后台线程与停止路径不阻塞主线程、清单与 UI 移除麦克风权限和流程、中英内部声音与版本提示文案五组源码门禁）
[POS]: test/recording 的 PL-36 内部声音接入门禁测试。锁定录屏只采集内部播放声音（AudioPlaybackCapture）、API 26–28 仅录画面、内部声音模式按 API 要求请求 RECORD_AUDIO 权限（不采集麦克风）且不使用麦克风前台服务类型，以及临时文件清理与降级日志不可回退。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.recording

import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ScreenRecordingInternalAudioGateTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun rawSource(relativePath: String): String {
        val file = File(mainJavaDir, "com/liyifan/oneframe/$relativePath")
        assertTrue("找不到源码：$relativePath", file.isFile)
        return file.readText(Charsets.UTF_8)
    }

    private fun source(relativePath: String): String = KotlinSourceScanner.maskNonCode(rawSource(relativePath))

    private fun manifestFile(): File {
        val candidates = listOf(
            File(workingDir, "src/main/AndroidManifest.xml"),
            File(workingDir, "app/src/main/AndroidManifest.xml"),
        )
        return candidates.firstOrNull { it.isFile } ?: error("找不到 AndroidManifest.xml")
    }

    private fun stringsFile(localeDir: String): File {
        val candidates = listOf(
            File(workingDir, "src/main/res/$localeDir/strings_player.xml"),
            File(workingDir, "app/src/main/res/$localeDir/strings_player.xml"),
        )
        return candidates.firstOrNull { it.isFile } ?: error("找不到 $localeDir/strings_player.xml")
    }

    @Test
    fun internal_audio_capture_uses_playback_capture_and_aac_encoder_on_api_29_plus() {
        val recorder = KotlinSourceScanner.maskNonCode(rawSource("recording/ScreenRecordingAudioRecorder.kt"))
        val recorderRaw = rawSource("recording/ScreenRecordingAudioRecorder.kt")
        assertTrue(
            "内部音频录制器必须限定 API 29+ 并声明专用后台线程",
            recorder.contains("@RequiresApi(Build.VERSION_CODES.Q)") &&
                recorder.contains("Thread(") &&
                recorder.contains("THREAD_NAME") &&
                recorder.contains("thread.isDaemon = true"),
        )
        assertTrue(
            "内部音频必须经 AudioPlaybackCaptureConfiguration 匹配 USAGE_MEDIA 并由 AudioRecord 采集",
            recorder.contains("AudioPlaybackCaptureConfiguration.Builder(projection)") &&
                recorder.contains(".addMatchingUsage(AudioAttributes.USAGE_MEDIA)") &&
                recorder.contains("AudioRecord.Builder()") &&
                recorder.contains(".setAudioPlaybackCaptureConfig(captureConfiguration)") &&
                recorder.contains("AudioFormat.ENCODING_PCM_16BIT"),
        )
        assertTrue(
            "内部音频必须经 MediaCodec AAC 编码并写入 MediaMuxer 临时文件",
            recorder.contains("MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)") &&
                recorder.contains("MediaCodecInfo.CodecProfileLevel.AACObjectLC") &&
                recorder.contains("ScreenRecordingPolicy.AUDIO_ENCODING_BITRATE_BPS") &&
                recorder.contains("MediaMuxer(outputFile.absolutePath") &&
                recorder.contains("muxer.writeSampleData("),
        )
        assertTrue(
            "内部音频录制器提供暂停继续与停止并记录失败日志",
            recorder.contains("fun pause()") &&
                recorder.contains("fun resume()") &&
                recorder.contains("fun stop(): Boolean") &&
                recorder.contains("AppLog.w(TAG") &&
                recorderRaw.contains("音频临时 MediaMuxer") &&
                recorderRaw.contains("内部音频编码线程异常"),
        )
        val device = source("recording/ScreenRecordingDevice.kt")
        assertTrue(
            "MediaRecorder 仅配置视频源不再携带音频源或音频编码参数",
            device.contains("recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE)") &&
                device.contains("recorder.setOutputFile(outputFile.absolutePath)") &&
                !device.contains("includeAudio") &&
                !device.contains("setAudioSource") &&
                !device.contains("setAudioEncoder") &&
                !device.contains("AudioSource"),
        )
        val service = source("recording/ScreenRecordingService.kt")
        assertTrue(
            "服务按音频模式与 API 判定启动内部音频采集并同步暂停继续",
            service.contains("ScreenRecordingPolicy.audioMode(Build.VERSION.SDK_INT) != ScreenRecordingAudioMode.INTERNAL_PLAYBACK") &&
                service.contains("Build.VERSION.SDK_INT < Build.VERSION_CODES.Q") &&
                service.contains("ScreenRecordingAudioRecorder()") &&
                service.contains("audioRecorder.start(projection, audioFile)") &&
                service.contains("activeAudioRecorder?.pause()") &&
                service.contains("activeAudioRecorder?.resume()") &&
                service.contains("stopAudioRecorder("),
        )
        assertTrue(
            "录屏服务在启动内部音频前显式校验 RECORD_AUDIO 权限",
            service.contains("Manifest.permission.RECORD_AUDIO") &&
                service.contains("ContextCompat.checkSelfPermission("),
        )
        assertFalse(
            "录屏服务不得使用麦克风音源或录音开关参数",
            service.contains("hasRecordAudioPermission") ||
                service.contains("AudioSource.MIC") ||
                service.contains("EXTRA_RECORD_AUDIO"),
        )
    }

    @Test
    fun muxing_copies_video_without_reencoding_and_falls_back_with_logs() {
        val merger = source("recording/ScreenRecordingAudioMerger.kt")
        val mergerRaw = rawSource("recording/ScreenRecordingAudioMerger.kt")
        assertTrue(
            "合流器经 MediaExtractor 读取双轨并交 MediaMuxer 按时间戳写入",
            merger.contains("MediaExtractor()") &&
                merger.contains("MediaMuxer(outputFile.absolutePath") &&
                merger.contains("addTrack(videoFormat)") &&
                merger.contains("addTrack(audioFormat)") &&
                merger.contains("writeSampleData(") &&
                merger.contains("sampleTime") &&
                merger.contains("sampleFlags"),
        )
        assertFalse(
            "合流不得创建解码器或编码器重编码视频轨",
            merger.contains("createDecoderByType") ||
                merger.contains("createEncoderByType") ||
                merger.contains("MediaCodec.create"),
        )
        assertTrue(
            "合流失败记录 AppLog 并删除半成品",
            mergerRaw.contains("合流录屏音视频失败") &&
                merger.contains("AppLog.w(TAG") &&
                merger.contains("outputFile.delete()"),
        )
        val device = source("recording/ScreenRecordingDevice.kt")
        val deviceRaw = rawSource("recording/ScreenRecordingDevice.kt")
        assertTrue(
            "设备层合流失败返回 null 并清理合流文件，最终输出经文件复制到目标描述符",
            device.contains("ScreenRecordingAudioMerger.merge(videoFile, audioFile, mergedFile)") &&
                device.contains("delete()") &&
                device.contains("ParcelFileDescriptor.AutoCloseOutputStream(target.descriptor)") &&
                deviceRaw.contains("写入录屏输出失败"),
        )
        val service = source("recording/ScreenRecordingService.kt")
        val serviceRaw = rawSource("recording/ScreenRecordingService.kt")
        assertTrue(
            "分段收尾合流失败回退仅视频并删除视频音频解合流临时文件",
            service.contains("device.mergeVideoWithAudio(videoFile, audioFile)") &&
                serviceRaw.contains("音视频合流失败，回退为仅视频") &&
                serviceRaw.contains("内部音频录制不可用，降级为仅视频") &&
                serviceRaw.contains("内部音频录制未正常结束，本段回退为仅视频") &&
                serviceRaw.contains("创建内部音频临时文件失败，降级为仅视频") &&
                service.contains("deleteTempFile(videoFile)") &&
                service.contains("deleteTempFile(audioFile)") &&
                service.contains("deleteTempFile(sourceFile)"),
        )
        assertTrue(
            "内部音频启动失败后会话保持降级态并在分段切换时刷新通知",
            service.contains("internalAudioDegraded = true") &&
                service.contains("if (internalAudioDegraded)") &&
                service.contains("notifications.update(") &&
                service.contains("internalAudio = audioCaptureActive"),
        )
    }

    @Test
    fun stop_and_merge_run_on_background_queue_not_main_thread() {
        val service = source("recording/ScreenRecordingService.kt")
        val stopBranch = service.substringAfter("ACTION_STOP -> enqueue")
            .substringBefore("ACTION_PAUSE -> enqueue")
        assertTrue(
            "ACTION_STOP 停止与保存必须在后台命令队列执行",
            stopBranch.contains("finishRecording(success = true)") &&
                stopBranch.contains("stopSelfAndNotification()"),
        )
        assertTrue(
            "finishRecording 收尾分段并释放投影",
            service.contains("private suspend fun finishRecording(") &&
                service.contains("finalizeCurrentSegment(success)"),
        )
        val finalizeBlock = service.substringAfter("private fun finalizeCurrentSegment(")
            .substringBefore("private fun recordSavedSegment(")
        assertTrue(
            "分段收尾在后台队列停止音频并写入合流输出，不含主线程切换",
            finalizeBlock.contains("stopAudioRecorder(audioRecorder, stopRecorder)") &&
                finalizeBlock.contains("writeSegmentOutput(") &&
                finalizeBlock.contains("device.commitOutput(target)") &&
                !finalizeBlock.contains("Dispatchers.Main"),
        )
        val writeBlock = service.substringAfter("private fun writeSegmentOutput(")
            .substringBefore("private fun deleteTempFile(")
        assertTrue(
            "合流与写输出步骤不在主线程执行",
            writeBlock.contains("device.mergeVideoWithAudio(") &&
                writeBlock.contains("device.writeOutputFromFile(") &&
                !writeBlock.contains("Dispatchers.Main"),
        )
        val audioStartBlock = service.substringAfter("private fun startInternalAudioCapture(")
            .substringBefore("private fun publishFinalOutcome(")
        assertTrue(
            "内部音频启动在后台队列内完成，主线程只负责投影与虚拟屏",
            audioStartBlock.contains("audioRecorder.start(projection, audioFile)") &&
                !audioStartBlock.contains("Dispatchers.Main") &&
                service.contains("withContext(Dispatchers.Main.immediate)"),
        )
        val recorder = source("recording/ScreenRecordingAudioRecorder.kt")
        val recorderRaw = rawSource("recording/ScreenRecordingAudioRecorder.kt")
        val merger = source("recording/ScreenRecordingAudioMerger.kt")
        assertTrue(
            "录制器与合流器不切换主线程且录制器停止等待有界",
            !recorder.contains("Dispatchers.Main") &&
                !merger.contains("Dispatchers.Main") &&
                recorder.contains("thread.join(STOP_JOIN_TIMEOUT_MS)") &&
                recorderRaw.contains("内部音频录制线程未在超时内结束"),
        )
        assertTrue(
            "工作缓存清理随服务启动后台清理执行",
            service.contains("device.cleanupWorkingFiles()") &&
                source("recording/ScreenRecordingDevice.kt").contains("fun cleanupWorkingFiles()"),
        )
    }

    @Test
    fun manifest_and_ui_remove_microphone_permissions_and_flows() {
        val manifest = manifestFile().readText(Charsets.UTF_8)
            .replace(Regex("<!--.*?-->", RegexOption.DOT_MATCHES_ALL), "")
        assertTrue(
            "清单必须声明 RECORD_AUDIO（AudioPlaybackCapture 配置构建要求）",
            manifest.contains("RECORD_AUDIO"),
        )
        assertFalse(
            "清单不得声明 FOREGROUND_SERVICE_MICROPHONE",
            manifest.contains("FOREGROUND_SERVICE_MICROPHONE"),
        )
        assertFalse("清单不得声明麦克风硬件特性", manifest.contains("android.hardware.microphone"))
        assertTrue(
            "ScreenRecordingService 仅声明 mediaProjection 前台服务类型",
            manifest.contains("android:foregroundServiceType=\"mediaProjection\"") &&
                !manifest.contains("mediaProjection|microphone"),
        )
        val policy = source("recording/ScreenRecordingPolicy.kt")
        assertFalse(
            "纯规则不再按请求与麦克风权限判定录音",
            policy.contains("permissionGranted") || policy.contains("AudioSource"),
        )
        val notifications = source("recording/ScreenRecordingNotifications.kt")
        assertFalse(
            "通知不得再组合麦克风前台服务类型",
            notifications.contains("FOREGROUND_SERVICE_TYPE_MICROPHONE") ||
                notifications.contains("MEDIA_PROJECTION_AND_MICROPHONE"),
        )
        assertTrue(
            "通知以内部声音文案与仅 mediaProjection 前台类型启动",
            notifications.contains("internalAudio: Boolean") &&
                notifications.contains("ScreenRecordingPolicy.foregroundMode(Build.VERSION.SDK_INT)") &&
                notifications.contains("player_recording_notification_text_with_audio"),
        )
        val service = source("recording/ScreenRecordingService.kt")
        assertTrue(
            "startIntent 不再携带录音开关参数",
            service.contains("fun startIntent(") &&
                service.contains("resultCode: Int") &&
                service.contains("resultData: Intent") &&
                !service.contains("recordAudio"),
        )
        val recordingRaw = rawSource("ui/player/PlayerScreenRecording.kt")
        val recording = source("ui/player/PlayerScreenRecording.kt")
        assertTrue(
            "播放页录屏在内部声音模式下先请求 RECORD_AUDIO 权限，拒绝后提供仅录画面选项",
            recordingRaw.contains("Manifest.permission.RECORD_AUDIO") &&
                recording.contains("AppInitiatedRequestPermissionContract") &&
                recording.contains("PlayerRecordingAudioPermissionDeniedDialog(") &&
                !recordingRaw.contains("record_with_mic"),
        )
        assertFalse(
            "播放页录屏不再保留麦克风选择与麦克风被拒弹窗",
            recording.contains("PlayerRecordingAudioChoiceDialog") ||
                recording.contains("PlayerRecordingMicDeniedDialog") ||
                recording.contains("RecordingMic"),
        )
        assertTrue(
            "API 26–28 展示内部声音不支持提示弹窗并可继续仅录画面",
            recording.contains("ScreenRecordingPolicy.audioMode(Build.VERSION.SDK_INT) == ScreenRecordingAudioMode.INTERNAL_PLAYBACK") &&
                recording.contains("PlayerRecordingLegacyAudioDialog(") &&
                recording.contains("player_record_internal_audio_unsupported_title") &&
                recording.contains("player_record_internal_audio_unsupported_continue"),
        )
    }

    @Test
    fun strings_and_notification_copy_describe_internal_audio_and_legacy_limit() {
        val zh = stringsFile("values").readText(Charsets.UTF_8)
        val en = stringsFile("values-en").readText(Charsets.UTF_8)
        val newKeys = listOf(
            "player_record_internal_audio_unsupported_title",
            "player_record_internal_audio_unsupported_message",
            "player_record_internal_audio_unsupported_continue",
            "player_record_internal_audio_unsupported_cancel",
        )
        for (key in newKeys) {
            assertTrue("中文缺少 $key", zh.contains("name=\"$key\""))
            assertTrue("英文缺少 $key", en.contains("name=\"$key\""))
        }
        assertTrue(
            "中文版本提示必须写明此系统版本不支持录制内部声音",
            zh.contains("此系统版本不支持录制内部声音"),
        )
        val removedKeys = listOf(
            "player_record_screen_audio_denied",
            "player_record_audio_dialog_title",
            "player_record_audio_dialog_message",
            "player_record_audio_switch",
            "player_record_audio_dialog_start",
            "player_record_audio_dialog_cancel",
            "player_record_audio_denied_dialog_title",
            "player_record_audio_denied_dialog_message",
            "player_record_audio_denied_retry",
            "player_record_audio_denied_continue",
        )
        for (key in removedKeys) {
            assertFalse("中文仍残留已废弃麦克风文案键 $key", zh.contains("name=\"$key\""))
            assertFalse("英文仍残留已废弃麦克风文案键 $key", en.contains("name=\"$key\""))
        }
        assertTrue(
            "中文通知文案说明录制内部声音且不再提麦克风",
            zh.contains("正在录制屏幕和内部声音") && !zh.contains("和麦克风"),
        )
        assertTrue(
            "英文通知文案说明录制内部声音且不再提麦克风",
            en.contains("Recording screen and internal audio") &&
                !en.contains("screen and microphone", ignoreCase = true) &&
                !en.contains("Record microphone", ignoreCase = true),
        )
    }
}
