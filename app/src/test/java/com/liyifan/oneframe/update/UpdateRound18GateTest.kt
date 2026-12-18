/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取主源码 update/UpdateDownloader.kt、update/UpdateManager.kt、update/UpdateNotification.kt、update/UpdateWorkers.kt
[OUTPUT]: 导出 UpdateRound18GateTest（下载取消中止与清理源码门禁、206 续传 Content-Range 校验门禁、检查只探测入队与 Worker 统一下载门禁、下载中检查不取消下载门禁、通知接收器 goAsync 后台处理与偏好初始化缓存门禁，5 个用例）
[POS]: test/update 的第十八轮更新链路验收门禁。锁定下载取消可立即中断并清理半成品、206 起点不匹配全量重下、Wi-Fi 自动下载统一经 WorkManager Worker 执行、前台检查不打断下载、冷进程通知与前台判定不在主线程同步解析 SharedPreferences。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.update

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateRound18GateTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun source(relativePath: String): String =
        KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == relativePath }
            .readText(Charsets.UTF_8)

    private fun code(relativePath: String): String =
        KotlinSourceScanner.maskNonCode(source(relativePath))

    private fun functionBody(code: String, signature: String, nextSignature: String): String {
        val start = code.indexOf(signature)
        val end = code.indexOf(nextSignature, start + signature.length)
        assertTrue("找不到函数 $signature 或边界 $nextSignature", start >= 0 && end > start)
        return code.substring(start, end)
    }

    @Test
    fun downloader_checks_cancellation_in_read_loop_and_cleans_files_on_cancel() {
        val downloader = code("update/UpdateDownloader.kt")
        val readBody = functionBody(
            downloader,
            "private suspend fun readBody(",
            "private fun validateDownloadedApk(",
        )
        assertTrue(
            "读循环每块读取前必须检查协程取消状态",
            readBody.contains("while (true) {") &&
                readBody.contains("currentCoroutineContext().ensureActive()") &&
                readBody.contains("val read = stream.read(buffer)"),
        )
        assertTrue(
            "取消监听协程必须在取消时关闭输入流并断开连接以唤醒阻塞读取",
            readBody.contains("awaitCancellation()") &&
                readBody.contains("runCatching { activeInput.getAndSet(null)?.close() }") &&
                readBody.contains("runCatching { connection.disconnect() }") &&
                readBody.contains("cancellationCloser.cancel()"),
        )
        val download = functionBody(
            downloader,
            "suspend fun download(",
            "private fun updatesDirectory(",
        )
        assertTrue(
            "下载协程取消时必须清理临时文件与目标文件后再重抛",
            Regex(
                """catch \(cancelled: CancellationException\) \{\s*runCatching \{ tempFile\.delete\(\) \}\s*runCatching \{ targetFile\.delete\(\) \}\s*throw cancelled\s*\}""",
            ).containsMatchIn(download),
        )
        assertTrue(
            "取消可能以 IOException 返回时必须先 ensureActive 再判定重试",
            download.contains("if (error is CancellationException) throw error") &&
                Regex("""if \(error is CancellationException\) throw error\s+currentCoroutineContext\(\)\.ensureActive\(\)""")
                    .containsMatchIn(download),
        )
    }

    @Test
    fun downloader_rejects_mismatched_content_range_and_restarts_full_download() {
        val rawDownloadToFile = functionBody(
            KotlinSourceScanner.stripComments(source("update/UpdateDownloader.kt")),
            "private suspend fun downloadToFile(",
            "private suspend fun readBody(",
        )
        assertTrue(
            "206 续传必须校验 Content-Range 起点与请求偏移一致，不匹配时删除临时文件重新全量下载",
            rawDownloadToFile.contains("if (code == 206 && existingBytes > 0L &&") &&
                rawDownloadToFile.contains("!isPartialContentRangeValid(connection.getHeaderField(\"Content-Range\"), existingBytes)") &&
                rawDownloadToFile.contains("destination.delete()") &&
                rawDownloadToFile.contains("continue"),
        )
        assertEquals(100L, UpdateDownloader.parseContentRangeStart("bytes 100-999/1000"))
        assertTrue(UpdateDownloader.isPartialContentRangeValid("bytes 100-999/1000", 100L))
        assertFalse(UpdateDownloader.isPartialContentRangeValid("bytes 0-999/1000", 100L))
    }

    @Test
    fun check_only_probes_and_enqueues_while_worker_owns_download() {
        val manager = code("update/UpdateManager.kt")
        val checkLocked = functionBody(
            manager,
            "private suspend fun checkInternalLocked(",
            "private suspend fun backgroundDownloadLocked(",
        )
        assertFalse(
            "检查路径不得内联调用下载器",
            checkLocked.contains("downloader.download"),
        )
        assertTrue(
            "检查发现新版本后必须统一经 UpdateScheduler.enqueueDownload 交给 Worker",
            checkLocked.contains("UpdateScheduler.enqueueDownload(appContext, requireUnmetered = true)") &&
                checkLocked.contains("downloading = onUnmetered") &&
                checkLocked.contains("waitingForWifi = !onUnmetered"),
        )
        val backgroundDownload = functionBody(
            manager,
            "private suspend fun backgroundDownloadLocked(",
            "private fun handleDownloadError(",
        )
        assertTrue(
            "真实下载只在 Worker 调用的 backgroundDownloadLocked 内执行",
            backgroundDownload.contains("downloader.download(latest)") &&
                backgroundDownload.contains("downloading = true") &&
                backgroundDownload.contains("readyVersionName = latest.versionName"),
        )
        val backgroundDownloadPublic = functionBody(
            manager,
            "suspend fun backgroundDownload(",
            "fun cancelWaitingDownload()",
        )
        assertTrue(
            "backgroundDownload 必须等待初始化并串行进入 Worker 下载",
            backgroundDownloadPublic.contains("initialization.await()") &&
                backgroundDownloadPublic.contains("mutex.withLock") &&
                backgroundDownloadPublic.contains("backgroundDownloadLocked(manual = manual)"),
        )
        val networkChanged = functionBody(
            manager,
            "private fun onNetworkEnvironmentChanged()",
            "private fun startCheckJob(",
        )
        assertTrue(
            "等待 Wi-Fi 切到 Wi-Fi 时必须重新入队 Worker 而不是在进程 scope 内联下载",
            networkChanged.contains("UpdateScheduler.enqueueDownload(appContext, requireUnmetered = true)") &&
                !networkChanged.contains("startCheckJob(") &&
                !networkChanged.contains("cancelDownload("),
        )
        val workers = code("update/UpdateWorkers.kt")
        assertTrue(
            "UpdateCheckWorker 仅调用 backgroundCheck 探测入队，UpdateDownloadWorker 才调用 backgroundDownload",
            workers.contains("manager.backgroundCheck()") &&
                workers.contains("manager.backgroundDownload(requireUnmetered = requireUnmetered)"),
        )
    }

    @Test
    fun foreground_and_manual_check_do_not_cancel_download_job() {
        val manager = code("update/UpdateManager.kt")
        val foreground = functionBody(
            manager,
            "fun checkOnForeground()",
            "fun manualCheck()",
        )
        val manual = functionBody(
            manager,
            "fun manualCheck()",
            "suspend fun backgroundCheck()",
        )
        assertTrue(
            "下载中前台检查必须直接返回，不启动新检查任务取消下载",
            foreground.contains("if (_state.value.downloading) return") &&
                foreground.contains("startCheckJob(manual = false)"),
        )
        assertTrue(
            "下载中手动检查必须直接返回，不取消 Worker 下载",
            manual.contains("if (_state.value.downloading) return") &&
                manual.contains("startCheckJob(manual = true)"),
        )
        val checkLocked = functionBody(
            manager,
            "private suspend fun checkInternalLocked(",
            "private suspend fun backgroundDownloadLocked(",
        )
        assertTrue(
            "检查开始发现 downloading 时直接成功返回且不重置下载状态",
            checkLocked.contains("if (_state.value.downloading) {\n            return BackgroundCheckOutcome.SUCCESS\n        }"),
        )
        val checkCancellationStart = checkLocked.lastIndexOf("catch (error: CancellationException)")
        assertTrue("检查必须区分取消分支", checkCancellationStart >= 0)
        val checkCancellation = checkLocked.substring(checkCancellationStart)
        assertFalse(
            "检查任务取消不得重置 Worker 的下载状态",
            checkCancellation.contains("resetDownloadStateAfterCancellation()"),
        )
        val backgroundDownload = functionBody(
            manager,
            "private suspend fun backgroundDownloadLocked(",
            "private fun handleDownloadError(",
        )
        assertTrue(
            "Worker 下载协程取消在重抛前必须经 resolveCancelledDownloadReset 复位下载态",
            Regex("""resetDownloadStateAfterCancellation\(\)\s*throw error""")
                .findAll(backgroundDownload).count() >= 1,
        )
    }

    @Test
    fun notification_receiver_and_manager_prefs_reads_stay_off_main_thread() {
        val notification = code("update/UpdateNotification.kt")
        val receiver = notification.substringAfter("class UpdateNotificationActionReceiver")
        assertTrue(
            "通知动作接收器必须立即 goAsync 并在 IO 协程处理动作、finally finish",
            notification.contains("updateNotificationActionScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)") &&
                receiver.contains("val pendingResult = goAsync()") &&
                receiver.contains("updateNotificationActionScope.launch") &&
                receiver.contains("UPDATE_ACTION_RETRY_DOWNLOAD -> UpdateManager.getInstance(appContext).retryDownload()") &&
                receiver.contains("pendingResult.finish()"),
        )
        val manager = code("update/UpdateManager.kt")
        val offlineGetter = functionBody(
            manager,
            "fun isOfflineModeEnabled()",
            "fun setOfflineMode(",
        )
        assertTrue(
            "isOfflineModeEnabled 必须返回 IO 初始化时读取的缓存而不直接读偏好",
            offlineGetter.contains("fun isOfflineModeEnabled(): Boolean = cachedOfflineMode") &&
                !offlineGetter.contains("settingsPreferences.getBoolean"),
        )
        val refresh = functionBody(
            manager,
            "private fun refreshDismissedReminderIfDue()",
            "fun skipCurrentVersion()",
        )
        assertTrue(
            "稍后提醒到期判定必须使用 IO 初始化缓存，不在调用线程读 app_update",
            refresh.contains("cachedDismissedVersion") &&
                refresh.contains("cachedDismissedAtMs") &&
                !refresh.contains("preferences.getString") &&
                !refresh.contains("preferences.getLong"),
        )
        val init = functionBody(
            manager,
            "private fun initializeOnIo()",
            "private fun connectivityManager()",
        )
        assertTrue(
            "初始化 IO 协程必须把离线模式与稍后提醒缓存写入内存",
            init.contains("cachedOfflineMode = initial.offlineMode") &&
                init.contains("offlineMode = if (offlineModeTouched) current.offlineMode else initial.offlineMode"),
        )
        val workers = code("update/UpdateWorkers.kt")
        assertFalse(
            "UpdateScheduler 不得直接 getSharedPreferences 同步解析偏好",
            workers.contains("getSharedPreferences("),
        )
    }
}
