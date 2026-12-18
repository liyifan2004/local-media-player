/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；依赖主源码 update（resolveCancelledDownloadReset、DownloadCancellationReset）与 update/UpdateManager.kt、update/UpdateWorkers.kt 源码
[OUTPUT]: 导出 UpdateDownloadCancellationTest（下载取消复位纯规则矩阵：离线空闲、约束丢失按需不计费网络回到等待 Wi-Fi、移动下载取消与用户已取消状态回到空闲且清除进度；UpdateManager 取消分支刷新通知与 Worker 透传 requireUnmetered 源码门禁）
[POS]: test/update 的 WorkManager 下载取消状态复位门禁。锁定任务因 Wi-Fi 约束丢失或取消时 downloading/downloadProgress/waitingForWifi 不残留、通知同步刷新，防止旧进度卡在通知栏与设置卡。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.update

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateDownloadCancellationTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun codeOf(relativePath: String): String {
        val file = File(mainJavaDir, "com/liyifan/oneframe/$relativePath")
        assertTrue("找不到源码文件 $relativePath", file.isFile)
        return KotlinSourceScanner.stripComments(file.readText(Charsets.UTF_8))
    }

    @Test
    fun cancellation_reset_matrix_clears_progress_and_chooses_waiting_wifi_or_idle() {
        val offline = resolveCancelledDownloadReset(
            wasDownloading = true,
            isOffline = true,
            requireUnmetered = true,
            onUnmeteredNetwork = false,
        )
        assertEquals(DownloadCancellationReset(false, null, false), offline)

        val constraintLost = resolveCancelledDownloadReset(
            wasDownloading = true,
            isOffline = false,
            requireUnmetered = true,
            onUnmeteredNetwork = false,
        )
        assertEquals(DownloadCancellationReset(false, null, true), constraintLost)

        val resumedOnWifi = resolveCancelledDownloadReset(
            wasDownloading = true,
            isOffline = false,
            requireUnmetered = true,
            onUnmeteredNetwork = true,
        )
        assertEquals(DownloadCancellationReset(false, null, false), resumedOnWifi)

        val mobileDownloadCancelled = resolveCancelledDownloadReset(
            wasDownloading = true,
            isOffline = false,
            requireUnmetered = false,
            onUnmeteredNetwork = false,
        )
        assertEquals(DownloadCancellationReset(false, null, false), mobileDownloadCancelled)

        val alreadyResetByUser = resolveCancelledDownloadReset(
            wasDownloading = false,
            isOffline = false,
            requireUnmetered = true,
            onUnmeteredNetwork = false,
        )
        assertEquals(
            "用户取消已清空状态后不得被取消回调复活为等待 Wi-Fi",
            DownloadCancellationReset(false, null, false),
            alreadyResetByUser,
        )
        for (reset in listOf(offline, constraintLost, resumedOnWifi, mobileDownloadCancelled, alreadyResetByUser)) {
            assertFalse("取消后不得保留 downloading", reset.downloading)
            assertNull("取消后不得保留旧下载进度", reset.downloadProgress)
        }
    }

    @Test
    fun manager_resets_download_state_and_refreshes_notification_on_cancellation() {
        val manager = codeOf("update/UpdateManager.kt")
        assertTrue(
            "UpdateManager 必须用纯规则计算取消复位",
            manager.contains("resolveCancelledDownloadReset(") &&
                manager.contains("wasDownloading = current.downloading") &&
                manager.contains("requireUnmetered = activeDownloadRequiresUnmetered") &&
                manager.contains("onUnmeteredNetwork = isOnUnmeteredNetwork()"),
        )
        assertTrue(
            "取消复位必须写回下载态三个字段",
            manager.contains("downloading = reset.downloading") &&
                manager.contains("downloadProgress = reset.downloadProgress") &&
                manager.contains("waitingForWifi = reset.waitingForWifi"),
        )
        assertTrue(
            "取消复位后必须刷新更新通知",
            manager.contains("private fun resetDownloadStateAfterCancellation()") &&
                manager.contains("refreshNotification()"),
        )
        val resetCalls = Regex("""resetDownloadStateAfterCancellation\(\)\s*throw error""")
            .findAll(manager).count()
        assertTrue(
            "下载与检查两处 CancellationException 分支都必须在重抛前重置状态，实际 $resetCalls 处",
            resetCalls >= 2,
        )
        assertTrue(
            "backgroundDownload 必须记录任务是否要求不计费网络",
            manager.contains("suspend fun backgroundDownload(requireUnmetered: Boolean = true)") &&
                manager.contains("activeDownloadRequiresUnmetered = requireUnmetered") &&
                manager.contains("activeDownloadRequiresUnmetered = false"),
        )
        assertTrue(
            "状态流收集必须复用同步通知函数",
            manager.contains("runCatching { notificationController.sync(resolveUpdateNotification(state)) }"),
        )
    }

    @Test
    fun workers_persist_require_unmetered_input_data_across_process_restart() {
        val workers = codeOf("update/UpdateWorkers.kt")
        assertTrue(
            "Work 请求必须写入 requireUnmetered 输入数据",
            workers.contains("setInputData(workDataOf(KEY_REQUIRE_UNMETERED to requireUnmetered))") &&
                workers.contains("internal const val KEY_REQUIRE_UNMETERED = \"require_unmetered\""),
        )
        assertTrue(
            "DownloadWorker 必须读取输入数据并透传给 backgroundDownload",
            workers.contains(
                "val requireUnmetered = inputData.getBoolean(UpdateScheduler.KEY_REQUIRE_UNMETERED, true)",
            ) &&
                workers.contains("manager.backgroundDownload(requireUnmetered = requireUnmetered)"),
        )
    }
}
