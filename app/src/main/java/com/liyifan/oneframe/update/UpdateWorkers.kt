/*
[INPUT]: 依赖 androidx.work（CoroutineWorker、Constraints、NetworkType、PeriodicWorkRequestBuilder、OneTimeWorkRequestBuilder、ExistingPeriodicWorkPolicy、ExistingWorkPolicy、BackoffPolicy、WorkManager、WorkerParameters、workDataOf）、util.AppLog 与同包 UpdateManager/BackgroundCheckOutcome
[OUTPUT]: 导出 UpdateScheduler（schedulePeriodic、enqueueDownload(requireUnmetered) 写入 require_unmetered 输入数据、cancelDownload）、UpdateCheckWorker 与 UpdateDownloadWorker
[POS]: update 包的后台调度与 Worker。Periodic 检查每 6 小时执行一次（首次延迟 15 分钟、联网约束、ExistingPeriodicWorkPolicy.UPDATE 使周期变更生效），前台由 onHostResumed 节流即时检查；UpdateCheckWorker 按 UpdateManager.backgroundCheck 返回的 BackgroundCheckOutcome 决定成功、仅临时网络失败 Result.retry 或永久失败 Result.failure，避免失败重试风暴；检查路径只探测版本并统一经 UpdateScheduler.enqueueDownload 排队下载，不内联下载；发现新版本且不计费网络不可用时默认以 UNMETERED 约束排队（手动移动网络下载传 requireUnmetered=false 使用 CONNECTED 约束，后台/进程重启仍由 WorkManager 维持）；下载任务把 requireUnmetered 写入输入数据，UpdateDownloadWorker 读取后经 UpdateManager.backgroundDownload(requireUnmetered) 取得 BackgroundCheckOutcome 并在该 Worker 协程内执行真实下载，使约束丢失导致任务取消时能按原网络要求复位为等待 Wi-Fi 或空闲；Worker 仅对 RETRY 返回 Result.retry()（重试上限 3 次），SUCCESS 返回 Result.success()，FAILURE/永久错误直接返回 Result.failure() 不重试；Worker 复用进程内 UpdateManager 单例更新状态流；仅离线模式开启时不排队下载、取消未完成下载并让 Worker 直接成功返回，避免无限重试；离线判定读取 UpdateManager 初始化缓存避免主线程同步解析偏好；检查/下载失败与重试记录 AppLog。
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
import androidx.work.workDataOf
import com.liyifan.oneframe.util.AppLog
import java.util.concurrent.TimeUnit

object UpdateScheduler {
    private const val PERIODIC_CHECK_NAME = "update_periodic_check"
    private const val DOWNLOAD_NAME = "update_pending_download"
    private const val PERIODIC_CHECK_INTERVAL_HOURS = 6L
    private const val PERIODIC_CHECK_INITIAL_DELAY_MINUTES = 15L
    internal const val KEY_REQUIRE_UNMETERED = "require_unmetered"

    fun schedulePeriodic(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<UpdateCheckWorker>(
            PERIODIC_CHECK_INTERVAL_HOURS,
            TimeUnit.HOURS,
        )
            .setConstraints(constraints)
            .setInitialDelay(PERIODIC_CHECK_INITIAL_DELAY_MINUTES, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            PERIODIC_CHECK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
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
            .setInputData(workDataOf(KEY_REQUIRE_UNMETERED to requireUnmetered))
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
        UpdateManager.getInstance(context.applicationContext).isOfflineModeEnabled()
}

class UpdateCheckWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val manager = UpdateManager.getInstance(applicationContext)
        if (manager.isOfflineModeEnabled()) return Result.success()
        return when (manager.backgroundCheck()) {
            BackgroundCheckOutcome.SUCCESS -> Result.success()
            BackgroundCheckOutcome.RETRY -> {
                AppLog.w(TAG, "后台检查更新临时失败，安排重试 attempt=$runAttemptCount")
                Result.retry()
            }
            BackgroundCheckOutcome.FAILURE -> {
                AppLog.w(TAG, "后台检查更新永久失败，不重试 attempt=$runAttemptCount")
                Result.failure()
            }
        }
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
        val requireUnmetered = inputData.getBoolean(UpdateScheduler.KEY_REQUIRE_UNMETERED, true)
        return when (manager.backgroundDownload(requireUnmetered = requireUnmetered)) {
            BackgroundCheckOutcome.SUCCESS -> Result.success()
            BackgroundCheckOutcome.FAILURE -> {
                AppLog.w(TAG, "后台下载永久失败，不重试 attempt=$runAttemptCount")
                Result.failure()
            }
            BackgroundCheckOutcome.RETRY -> if (runAttemptCount < MAX_DOWNLOAD_RETRY_ATTEMPTS) {
                AppLog.w(TAG, "后台下载临时失败，安排重试 attempt=$runAttemptCount")
                Result.retry()
            } else {
                AppLog.e(TAG, "后台下载重试次数已用尽 attempt=$runAttemptCount")
                Result.failure()
            }
        }
    }
}
