/*
[INPUT]: 依赖 android.content.Context、androidx.work（CoroutineWorker、WorkerParameters、Result）、OneFrameApplication（container.repository）、util.AppLog、kotlinx.coroutines.CancellationException；依赖同包 RecordingLibraryImportPolicy
[OUTPUT]: 导出 RecordingLibraryImportWorker（一次性后台 Worker：解码分段载荷、构建导入计划、调用 MediaRepository.importFolders 并记录 ImportSummary 或失败重试）
[POS]: recording 包的录屏入库后台任务。RecordingLibraryImporter 以唯一任务名排队，进程被杀或应用退出后由 WorkManager 重试；失败记录 AppLog，最多重试 MAX_RETRY_ATTEMPTS 次。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.recording

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.liyifan.oneframe.OneFrameApplication
import com.liyifan.oneframe.util.AppLog
import kotlinx.coroutines.CancellationException

class RecordingLibraryImportWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val encoded = inputData.getStringArray(KEY_SEGMENTS)?.toList().orEmpty()
        val folderName = inputData.getString(KEY_FOLDER_NAME).orEmpty()
        val segments = RecordingLibraryImportPolicy.decodeSegments(encoded)
        val plan = RecordingLibraryImportPolicy.buildPlan(segments, folderName) ?: return Result.success()
        val container = (applicationContext as? OneFrameApplication)?.container ?: return Result.failure()
        return try {
            val summary = container.repository.importFolders(listOf(plan))
            AppLog.i(
                TAG,
                "录屏入库完成 imported=${summary.filesImported} skipped=${summary.filesSkipped}",
            )
            Result.success()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            AppLog.w(TAG, "录屏入库失败 attempt=${runAttemptCount + 1}", error)
            if (runAttemptCount < MAX_RETRY_ATTEMPTS) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val KEY_SEGMENTS = "recording_segments"
        const val KEY_FOLDER_NAME = "recording_folder_name"
        private const val TAG = "RecordingLibraryImportWorker"
        private const val MAX_RETRY_ATTEMPTS = 3
    }
}
