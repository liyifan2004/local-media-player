/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；依赖主源码 playback.shouldServicePersistOnTick、shouldServicePersistProgress、domain.PlaybackResumePolicy 与 playback/PlaybackService.kt 源码
[OUTPUT]: 导出 PlaybackServiceProgressTest（播放中节拍准入纯规则测试、5 秒节流延时替代 500ms 主线程轮询的源码门禁、暂停/结束/销毁取消与暂停/seek 立即落盘不遗漏门禁、Media3 自启经 super 放行后显式返回 START_NOT_STICKY、不取消进度会话且不重复执行启动命令的门禁）
[POS]: test/playback 的服务端兜底进度协程门禁。锁定 PlaybackService 仅在播放中按 PlaybackResumePolicy.SAVE_INTERVAL_MS 节流落盘，暂停或进入 IDLE/ENDED 时取消协程，Media3 前台自启不打断进行中的播放会话与进度落盘。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.playback

import com.liyifan.oneframe.domain.PlaybackResumePolicy
import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackServiceProgressTest {
    @Test
    fun service_persist_tick_requires_playing_and_eligible_progress() {
        assertTrue(shouldServicePersistOnTick(12L, 60_000L, true, false, false))
        assertFalse("暂停态不得写入", shouldServicePersistOnTick(12L, 60_000L, false, false, false))
        assertFalse("前台播放页观察者存在时不写入", shouldServicePersistOnTick(12L, 60_000L, true, true, false))
        assertFalse("无痕播放不写入", shouldServicePersistOnTick(12L, 60_000L, true, false, true))
        assertFalse("外部媒体不写入", shouldServicePersistOnTick(null, 60_000L, true, false, false))
        assertFalse("非正媒体 id 不写入", shouldServicePersistOnTick(0L, 60_000L, true, false, false))
        assertFalse("时长未知不写入", shouldServicePersistOnTick(12L, 0L, true, false, false))
        assertTrue("节流间隔保持 5 秒", PlaybackResumePolicy.SAVE_INTERVAL_MS >= 5_000L)
    }

    @Test
    fun playback_service_replaces_fixed_500ms_polling_with_playing_only_throttled_loop() {
        val workingDir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        val mainJavaDir = KotlinSourceScanner.resolveMainJavaDir(workingDir)
        val code = KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first {
                KotlinSourceScanner.relativePath(it, mainJavaDir) == "playback/PlaybackService.kt"
            }
            .readText(Charsets.UTF_8)
            .let { KotlinSourceScanner.maskNonCode(it) }

        assertFalse("不得保留 500ms 轮询常量", code.contains("PROGRESS_POLL_INTERVAL_MS"))
        assertFalse(
            "不得使用固定 500ms 延时轮询",
            Regex("""delay\(\s*500L?\s*\)""").containsMatchIn(code),
        )
        assertFalse("不得保留 startProgressObserver 轮询入口", code.contains("startProgressObserver"))
        assertTrue(
            "兜底协程必须按 PlaybackResumePolicy.SAVE_INTERVAL_MS 节流延时",
            code.contains("delay(PlaybackResumePolicy.SAVE_INTERVAL_MS)"),
        )
        val isPlayingBlock = code
            .substringAfter("override fun onIsPlayingChanged(isPlaying: Boolean)")
            .substringBefore("override fun onPlaybackStateChanged")
        assertTrue("播放开始必须启动兜底协程", isPlayingBlock.contains("startProgressPersistLoop()"))
        assertTrue(
            "播放开始必须取消前台启动看门狗",
            isPlayingBlock.contains("foregroundWatchdogJob?.cancel()"),
        )
        assertTrue("播放暂停必须取消兜底协程", isPlayingBlock.contains("cancelProgressPersistLoop()"))
        assertTrue("播放暂停仍须立即落盘", isPlayingBlock.contains("persistProgressOnPause()"))
        val stateBlock = code
            .substringAfter("override fun onPlaybackStateChanged(playbackState: Int)")
            .substringBefore("override fun onPositionDiscontinuity")
        assertTrue(
            "进入 IDLE/ENDED 必须取消兜底协程",
            stateBlock.contains("cancelProgressPersistLoop()") &&
                stateBlock.contains("Player.STATE_IDLE") &&
                stateBlock.contains("Player.STATE_ENDED"),
        )
        val destroyBlock = code.substringAfter("override fun onDestroy()")
        assertTrue(
            "服务销毁必须取消兜底协程并补写进度",
            destroyBlock.contains("cancelProgressPersistLoop()") &&
                destroyBlock.contains("persistProgressBeforeDestroy()"),
        )
        val pauseBlock = code
            .substringAfter("private fun persistProgressOnPause()")
            .substringBefore("private fun persistProgressAfterSeek()")
        assertTrue(
            "暂停路径必须保留 saveProgressInBackground 落盘",
            pauseBlock.contains("container.repository.saveProgressInBackground(mediaId, persistable)"),
        )
        val seekBlock = code
            .substringAfter("private fun persistProgressAfterSeek(")
            .substringBefore("private fun startProgressPersistLoop()")
        assertTrue(
            "seek 路径必须保留 saveProgressInBackground 落盘",
            seekBlock.contains("container.repository.saveProgressInBackground(mediaId, persistable)"),
        )
        val loopBlock = code
            .substringAfter("private fun startProgressPersistLoop()")
            .substringBefore("private fun cancelProgressPersistLoop()")
        assertTrue(
            "兜底循环必须检查播放态并使用节拍准入规则",
            loopBlock.contains("if (!player.isPlaying) break") &&
                loopBlock.contains("shouldServicePersistOnTick("),
        )

        val onStartCommand = code
            .substringAfter("override fun onStartCommand(")
            .substringBefore("private fun armForegroundStartWatchdog()")
        assertTrue(
            "Media3 前台自启必须经自启规则放行",
            onStartCommand.contains("isMedia3SelfStartCommand(") &&
                onStartCommand.contains("isPlaybackOngoing()"),
        )
        assertTrue(
            "放行的 Media3 自启交给 super 处理后直接返回 START_NOT_STICKY",
            onStartCommand
                .substringAfter("super.onStartCommand(intent, flags, startId)")
                .contains("if (!isAuthorizedCommand) return START_NOT_STICKY") &&
                Regex("""when \(action\)\s*\{[\s\S]*?\}\s*return START_NOT_STICKY""").containsMatchIn(onStartCommand),
        )
        assertFalse(
            "onStartCommand 不得取消播放中的兜底进度协程",
            onStartCommand.contains("cancelProgressPersistLoop()"),
        )
        val postSuperDispatch = onStartCommand
            .substringAfter("if (!isAuthorizedCommand) return START_NOT_STICKY")
            .substringBefore("return START_NOT_STICKY")
        assertTrue(
            "应用内动作分发只在授权命令分支内执行",
            postSuperDispatch.contains("when (action)") &&
                postSuperDispatch.contains("armForegroundStartWatchdog()"),
        )
        assertFalse(
            "Media3 自启标记不得进入应用内动作分发",
            postSuperDispatch.contains("isMedia3SelfStart"),
        )
    }
}
