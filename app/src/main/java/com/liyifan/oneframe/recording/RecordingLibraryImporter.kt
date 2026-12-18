/*
[INPUT]: 依赖 android.app.Application、OneFrameApplication（container.repository）、domain.PlannedImportFolder、util.AppLog、util.withAppLocale、androidx.work（OneTimeWorkRequestBuilder、ExistingWorkPolicy、BackoffPolicy、WorkManager、workDataOf）、kotlinx.coroutines（CancellationException、CoroutineScope、Dispatchers、SupervisorJob、launch）、R.string.player_recording_library_folder_name；依赖同包 RecordingSavedSegment、RecordingLibraryImportPolicy 与 RecordingLibraryImportWorker
[OUTPUT]: 导出 internal object RecordingLibraryImporter（importSavedSegments：把 API 29+ 成功保存的录屏分段排队持久化导入媒体库，载荷过大或入队失败时回退进程内 IO 导入并记录结果）
[POS]: recording 包的录屏自动入库调度器。ScreenRecordingService 在录制最终结束后调用它；常规路径以唯一任务名向 WorkManager 排队 RecordingLibraryImportWorker（进程被杀或应用退出后仍可重试并恢复），经 app.withAppLocale() 按当前应用语言读取录屏文件夹名，异常记录 AppLog 隔离不影响录屏保存与结果提示，重复 URI 由数据库唯一索引与 IGNORE 去重。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.recording

import android.app.Application
import androidx.work.BackoffPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.liyifan.oneframe.OneFrameApplication
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.PlannedImportFolder
import com.liyifan.oneframe.util.AppLog
import com.liyifan.oneframe.util.withAppLocale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

internal object RecordingLibraryImporter {
    private val fallbackScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun importSavedSegments(
        application: Application?,
        segments: List<RecordingSavedSegment>,
    ) {
        if (segments.isEmpty()) return
        val app = application ?: return
        val folderName = try {
            app.withAppLocale().getString(R.string.player_recording_library_folder_name)
        } catch (error: Exception) {
            AppLog.w(TAG, "读取录屏媒体库文件夹名失败", error)
            ""
        }
        val plan = RecordingLibraryImportPolicy.buildPlan(segments, folderName) ?: return
        val encoded = RecordingLibraryImportPolicy.encodeSegments(segments)
        val payloadChars = encoded.sumOf { it.length }
        if (payloadChars > MAX_WORK_PAYLOAD_CHARS) {
            importInProcess(app, plan)
            return
        }
        val request = OneTimeWorkRequestBuilder<RecordingLibraryImportWorker>()
            .setInputData(
                workDataOf(
                    RecordingLibraryImportWorker.KEY_SEGMENTS to encoded.toTypedArray(),
                    RecordingLibraryImportWorker.KEY_FOLDER_NAME to folderName,
                ),
            )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        val enqueueResult = runCatching {
            WorkManager.getInstance(app.applicationContext).enqueueUniqueWork(
                WORK_NAME,
                ExistingWorkPolicy.APPEND_OR_REPLACE,
                request,
            )
        }
        enqueueResult.onFailure { error ->
            AppLog.w(TAG, "排队录屏入库任务失败，改为进程内导入", error)
            importInProcess(app, plan)
        }
    }

    private fun importInProcess(app: Application, plan: PlannedImportFolder) {
        val repository = (app as? OneFrameApplication)?.container?.repository ?: return
        fallbackScope.launch {
            try {
                val summary = repository.importFolders(listOf(plan))
                AppLog.i(
                    TAG,
                    "录屏入库完成 imported=${summary.filesImported} skipped=${summary.filesSkipped}",
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                AppLog.e(
                    TAG,
                    "录屏自动入库失败 sourcePath=${plan.sourcePath} count=${plan.items.size}",
                    error,
                )
            }
        }
    }

    private const val TAG = "RecordingLibraryImporter"
    private const val WORK_NAME = "recording_library_import"
    private const val MAX_WORK_PAYLOAD_CHARS = 7_000
}
