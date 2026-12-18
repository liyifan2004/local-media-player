/*
[INPUT]: 依赖 JUnit 4、java.io.File、test.testing.KotlinSourceScanner 与主源码 ui.player.shouldPublishCapturedMediaStoreEntry
[OUTPUT]: 导出 PlayerCapturePendingPublishTest（MediaStore IS_PENDING=0 发布成功判定纯规则、resolver.update 返回值校验后成功、失败时清理占位并记录 AppLog 的源码门禁）
[POS]: test/ui/player 的截图发布失败处理回归测试。锁定截图写入 MediaStore 后必须确认 update 影响行数，失败不得提示成功且必须删除占位条目。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PlayerCapturePendingPublishTest {
    @Test
    fun publish_succeeds_only_when_update_affects_rows() {
        assertTrue(shouldPublishCapturedMediaStoreEntry(1))
        assertTrue(shouldPublishCapturedMediaStoreEntry(2))
        assertFalse(shouldPublishCapturedMediaStoreEntry(0))
        assertFalse(shouldPublishCapturedMediaStoreEntry(-1))
    }

    @Test
    fun media_store_publish_checks_update_result_and_cleans_pending_entry_on_failure() {
        val workingDir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        val mainJavaDir = KotlinSourceScanner.resolveMainJavaDir(workingDir)
        val capture = KotlinSourceScanner.maskNonCode(
            File(mainJavaDir, "com/liyifan/oneframe/ui/player/PlayerCapture.kt")
                .readText(Charsets.UTF_8),
        )
        val updateCall = "val updatedRows = resolver.update(uri, completed, null, null)"
        val updateIndex = capture.indexOf(updateCall)
        assertTrue("截图落盘必须保存 resolver.update 返回值", updateIndex >= 0)
        val publishCheck = "if (!shouldPublishCapturedMediaStoreEntry(updatedRows))"
        val publishCheckIndex = capture.indexOf(publishCheck, updateIndex)
        assertTrue("必须在返回成功前校验 IS_PENDING=0 更新行数", publishCheckIndex > updateIndex)
        val successIndex = capture.indexOf("CaptureResult.Success(", publishCheckIndex)
        assertTrue("成功结果必须位于发布校验之后", successIndex > publishCheckIndex)
        val failureBlock = capture.substring(publishCheckIndex, successIndex)
        assertTrue(
            "发布失败必须记录 AppLog、删除占位条目并返回失败",
            failureBlock.contains("AppLog.w(TAG,") &&
                failureBlock.contains("resolver.delete(uri, null, null)") &&
                failureBlock.contains("CaptureResult.Failure("),
        )
    }
}
