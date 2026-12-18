/*
[INPUT]: 依赖 JUnit 4、java.io.File、test/testing.KotlinSourceScanner 与主源码 ui.player.MediaInfoGridPolicy；读取 ui/player/QueueMediaInfoSection.kt
[OUTPUT]: 导出 MediaInfoGridPolicyTest（短字段两列块宽度与字体倍率退化纯 JVM 边界测试，及 QueueMediaInfoSection 短字段两列块与长内容整行源码门禁，3 个用例）
[POS]: test/ui/player 的媒体信息分组测试。锁定类型/时长/大小/播放进度短字段两列排布、窄屏或大字号单列退化，以及文件名/相对路径/技术信息长行独占整行。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaInfoGridPolicyTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun codeOf(path: String): String =
        KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
            .let { KotlinSourceScanner.maskNonCode(it.readText(Charsets.UTF_8)) }

    @Test
    fun short_fields_use_two_columns_until_narrow_width_boundary() {
        val threshold = MediaInfoGridPolicy.twoColumnMinWidth.value
        assertTrue(MediaInfoGridPolicy.shouldUseSingleColumn(threshold - 0.1f, fontScale = 1f))
        assertFalse(MediaInfoGridPolicy.shouldUseSingleColumn(threshold, fontScale = 1f))
        assertFalse(MediaInfoGridPolicy.shouldUseSingleColumn(threshold + 60f, fontScale = 1f))
    }

    @Test
    fun short_fields_degrade_to_single_column_at_large_font_scale() {
        assertTrue(MediaInfoGridPolicy.shouldUseSingleColumn(600f, fontScale = 1.3f))
        assertFalse(MediaInfoGridPolicy.shouldUseSingleColumn(600f, fontScale = 1.29f))
    }

    @Test
    fun media_info_groups_short_fields_in_two_column_block_and_keeps_long_rows_full_width() {
        val code = codeOf("ui/player/QueueMediaInfoSection.kt")
        assertTrue(
            "短字段必须经 MediaInfoShortGrid 两列块渲染并按可用宽度与字体倍率退化",
            code.contains("MediaInfoShortGrid(") &&
                code.contains("MediaInfoGridPolicy.shouldUseSingleColumn(") &&
                code.contains("BoxWithConstraints(") &&
                code.contains("Modifier.weight(1f)"),
        )
        assertTrue(
            "短字段格保留标签与值的合并语义",
            code.contains("private fun MediaInfoCell(") &&
                code.contains("mergeDescendants = true") &&
                code.contains(".tabular()"),
        )
        assertTrue(
            "长内容保持独立整行 MediaInfoRow",
            code.contains("MediaInfoRow(\n            label = stringResource(R.string.player_media_info_file_name)") &&
                code.contains("label = stringResource(R.string.player_media_info_relative_path)") &&
                code.contains("label = stringResource(R.string.player_media_info_video)") &&
                code.contains("label = stringResource(R.string.player_media_info_audio)"),
        )
    }
}
