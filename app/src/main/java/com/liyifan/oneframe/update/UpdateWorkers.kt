/*
[INPUT]: 依赖 androidx.work（CoroutineWorker、Constraints、NetworkType、PeriodicWorkRequestBuilder、OneTimeWorkRequestBuilder、ExistingPeriodicWorkPolicy、ExistingWorkPolicy、BackoffPolicy、WorkManager、WorkerParameters）、domain.SettingsCodec、util.AppLog 与同包 UpdateManager
[OUTPUT]: 导出 UpdateScheduler（schedulePeriodic、enqueueDownload(requireUnmetered)、cancelDownload）、UpdateCheckWorker 与 UpdateDownloadWorker
[POS]: update 包的后台调度与 Worker。Periodic 检查约每 15 分钟执行一次（联网约束）；发现新版本但不计费网络不可用时，默认以 UNMETERED 约束排队下载（手动移动网络下载传 requireUnmetered=false 使用 CONNECTED 约束，后台/进程重启仍由 WorkManager 维持）；Worker 复用进程内 UpdateManager 单例更新状态流；仅离线模式开启时不排队下载、取消未完成下载并让 Worker 直接成功返回，避免无限重试；检查/下载失败与重试记录 AppLog。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.update

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.liyifan.oneframe.domain.SettingsCodec
import com.liyifan.oneframe.util.AppLog
import java.util.concurrent.TimeUnit

object UpdateScheduler {
    private const val PERIODIC_CHECK_NAME = "update_periodic_check"
    private const val DOWNLOAD_NAME = "update_pending_download"

    fun schedulePeriodic(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<UpdateCheckWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            PERIODIC_CHECK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }

    fun enqueueDownload(context: Context, requireUnmetered: Boolean = true) {
        if (isOfflineModeEnabled(context)) return
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(if (requireUnmetered) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<UpdateDownloadWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            DOWNLOAD_NAME,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    fun cancelDownload(context: Context) {
        WorkManager.getInstance(context.applicationContext).cancelUniqueWork(DOWNLOAD_NAME)
    }

    private fun isOfflineModeEnabled(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(SettingsCodec.PREFERENCES_NAME, Context.MODE_PRIVATE)
            .getBoolean(SettingsCodec.KEY_OFFLINE_MODE, false)
}

class UpdateCheckWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val manager = UpdateManager.getInstance(applicationContext)
        if (manager.isOfflineModeEnabled()) return Result.success()
        val succeeded = manager.backgroundCheck()
        if (!succeeded) {
            AppLog.w(TAG, "后台检查更新未成功，安排重试 attempt=$runAttemptCount")
        }
        return if (succeeded) Result.success() else Result.retry()
    }
}

private const val MAX_DOWNLOAD_RETRY_ATTEMPTS = 3
private const val TAG = "UpdateWorkers"

class UpdateDownloadWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val manager = UpdateManager.getInstance(applicationContext)
        if (manager.isOfflineModeEnabled()) return Result.success()
        val finished = manager.backgroundDownload()
        return if (finished) {
            Result.success()
        } else if (runAttemptCount < MAX_DOWNLOAD_RETRY_ATTEMPTS) {
            AppLog.w(TAG, "后台下载未完成，安排重试 attempt=$runAttemptCount")
            Result.retry()
        } else {
            AppLog.e(TAG, "后台下载多次失败 attempt=$runAttemptCount")
            Result.failure()
        }
    }
}
