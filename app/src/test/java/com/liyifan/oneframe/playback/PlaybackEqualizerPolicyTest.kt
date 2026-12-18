/*
[INPUT]: 依赖 JUnit 4、java.io.File、test/testing.KotlinSourceScanner 与主源码 playback（equalizerBandRangeFromMb、equalizerMappedBandLevelsMb、equalizerStateSignature）及 domain（EqualizerPreset）
[OUTPUT]: 导出 PlaybackEqualizerPolicyTest（均衡器 dB 区间换算、5 段到设备段数毫贝映射与夹取、状态签名去重、PlaybackEngine 均衡器 Binder 操作经单线程执行器 off-main 串行执行源码门禁）
[POS]: test/playback 的均衡器纯规则单元测试，锁定均衡器换算与线程纪律，验证主线程不执行 Equalizer 创建与频段 Binder 写入。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.playback

import com.liyifan.oneframe.domain.EqualizerPreset
import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PlaybackEqualizerPolicyTest {
    @Test
    fun band_range_converts_millibels_to_outward_db_interval() {
        assertEquals(-15..15, equalizerBandRangeFromMb(-1500, 1500))
        assertEquals(-15..15, equalizerBandRangeFromMb(1500, -1500))
        assertEquals(-13..13, equalizerBandRangeFromMb(-1201, 1201))
        assertEquals(0..0, equalizerBandRangeFromMb(0, 0))
    }

    @Test
    fun mapped_levels_expand_preset_and_clamp_to_device_millibel_range() {
        assertEquals(
            listOf<Short>(0, 0, 0, 0, 0),
            equalizerMappedBandLevelsMb(
                preset = EqualizerPreset.FLAT,
                customBands = emptyList(),
                bandCount = 5,
                minMb = -1500,
                maxMb = 1500,
            ),
        )
        val rock = equalizerMappedBandLevelsMb(
            preset = EqualizerPreset.ROCK,
            customBands = emptyList(),
            bandCount = 5,
            minMb = -1500,
            maxMb = 1500,
        )
        assertEquals(listOf<Short>(400, 200, -100, 200, 300), rock)
        val clamped = equalizerMappedBandLevelsMb(
            preset = EqualizerPreset.CUSTOM,
            customBands = listOf<Short>(0, 4, -1, 2, 3),
            bandCount = 5,
            minMb = -100,
            maxMb = 100,
        )
        assertEquals(listOf<Short>(0, 100, -100, 100, 100), clamped)
        val singleBand = equalizerMappedBandLevelsMb(
            preset = EqualizerPreset.ROCK,
            customBands = emptyList(),
            bandCount = 1,
            minMb = -1500,
            maxMb = 1500,
        )
        assertEquals(listOf<Short>(400), singleBand)
        assertTrue(
            equalizerMappedBandLevelsMb(
                preset = EqualizerPreset.ROCK,
                customBands = emptyList(),
                bandCount = 0,
                minMb = -1500,
                maxMb = 1500,
            ).isEmpty(),
        )
    }

    @Test
    fun state_signature_changes_with_session_enabled_preset_or_bands() {
        val base = equalizerStateSignature(3, true, EqualizerPreset.ROCK, emptyList())
        assertEquals(base, equalizerStateSignature(3, true, EqualizerPreset.ROCK, emptyList()))
        assertNotEquals(base, equalizerStateSignature(4, true, EqualizerPreset.ROCK, emptyList()))
        assertNotEquals(base, equalizerStateSignature(3, false, EqualizerPreset.ROCK, emptyList()))
        assertNotEquals(base, equalizerStateSignature(3, true, EqualizerPreset.POP, emptyList()))
        val custom = equalizerStateSignature(
            sessionId = 3,
            enabled = true,
            preset = EqualizerPreset.CUSTOM,
            customBands = listOf<Short>(0, 1, 2, 3, 4),
        )
        assertNotEquals(
            custom,
            equalizerStateSignature(
                sessionId = 3,
                enabled = true,
                preset = EqualizerPreset.CUSTOM,
                customBands = listOf<Short>(0, 1, 2, 3, 5),
            ),
        )
    }

    @Test
    fun equalizer_binder_work_runs_on_dedicated_executor_not_caller_thread() {
        val workingDir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        val mainJavaDir = KotlinSourceScanner.resolveMainJavaDir(workingDir)
        val source = KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first {
                KotlinSourceScanner.relativePath(it, mainJavaDir) == "playback/PlaybackEngine.kt"
            }
            .readText(Charsets.UTF_8)
        val code = KotlinSourceScanner.maskNonCode(source)
        assertTrue(
            "均衡器需使用专用单线程执行器",
            code.contains("Executors.newSingleThreadExecutor") &&
                code.contains("private val equalizerExecutor"),
        )
        assertTrue(
            "均衡器同步任务需提交到执行器并在任务内检查 epoch 后执行",
            code.contains("equalizerExecutor.execute") &&
                code.contains("isEqualizerEpochCurrent(epoch)") &&
                code.contains("performEqualizerSync()"),
        )
        val createdInWorker = Regex(
            """private fun performEqualizerSync\(\): Boolean \{.*?Equalizer\(0, targetSessionId\).*?applyEqualizerState\(""",
            RegexOption.DOT_MATCHES_ALL,
        )
        assertTrue(
            "Equalizer 创建与频段写入必须在后台同步任务内完成",
            createdInWorker.containsMatchIn(code),
        )
        val bandWritesInWorker = Regex(
            """private fun applyEqualizerState\([^)]*\): Boolean \{.*?handle\.setBandLevel\(.*?\}""",
            RegexOption.DOT_MATCHES_ALL,
        )
        assertTrue(
            "setBandLevel 频段写入必须在后台同步任务内完成",
            bandWritesInWorker.containsMatchIn(code),
        )
        assertFalse(
            "主线程回调 onAudioSessionIdChanged 不得直接同步创建均衡器",
            Regex("""onAudioSessionIdChanged\([^)]*\)\s*\{[^}]*ensureEqualizer\(\)""").containsMatchIn(code),
        )
    }
}
