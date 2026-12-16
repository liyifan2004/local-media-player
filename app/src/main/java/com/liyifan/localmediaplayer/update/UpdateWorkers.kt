/*
[INPUT]: 依赖 androidx.work（CoroutineWorker、Constraints、NetworkType、PeriodicWorkRequestBuilder、OneTimeWorkRequestBuilder、ExistingPeriodicWorkPolicy、ExistingWorkPolicy、BackoffPolicy、WorkManager、WorkerParameters）与同包 UpdateManager
[OUTPUT]: 导出 UpdateScheduler（schedulePeriodic、enqueueDownload）、UpdateCheckWorker 与 UpdateDownloadWorker
[POS]: update 包的后台调度与 Worker。Periodic 检查约每 15 分钟执行一次（联网约束）；发现新版本但不计费网络不可用时，以 UNMETERED 约束排队下载；Worker 复用进程内 UpdateManager 单例更新状态流。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.update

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

    fun enqueueDownload(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.UNMETERED)
            .build()
        val request = OneTimeWorkRequestBuilder<UpdateDownloadWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            DOWNLOAD_NAME,
            ExistingWorkPolicy.KEEP,
            request,
        )
    }
}

class UpdateCheckWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        UpdateManager.getInstance(applicationContext).backgroundCheck()
        return Result.success()
    }
}

class UpdateDownloadWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val finished = UpdateManager.getInstance(applicationContext).backgroundDownload()
        return if (finished) Result.success() else Result.retry()
    }
}
