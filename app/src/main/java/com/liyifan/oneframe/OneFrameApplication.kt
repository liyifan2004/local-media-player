/*
[INPUT]: 依赖 android.app.Application、android.content.Context、android.content.res.Configuration、domain.resolveResourceLocaleOverride、data.AppSettingsRepository、android.os.StrictMode、BuildConfig、util.AppLog、kotlinx.coroutines（CoroutineScope、Dispatchers、SupervisorJob、cancel、launch）、java.util.concurrent.atomic.AtomicBoolean 与同包的 AppContainer、recording.ScreenRecordingDevice、system.AppIconManager、update（UpdateScheduler、UpdateManager）
[OUTPUT]: 导出 OneFrameApplication（持有 AppContainer；onCreate 在 DEBUG 构建启用磁盘/网络/慢调用与泄漏检测的 StrictMode 日志策略，仅装配容器并把录屏遗留 IS_PENDING 条目清理、桌面图标样式应用与周期更新调度提交到后台 IO 作用域各执行一次；onTerminate 释放更新单例并取消启动作用域）
[POS]: 进程入口。AndroidManifest 的 android:name 指向此文件，负责在进程启动时装配延迟初始化的依赖容器（attachBaseContext 读取持久化应用语言并经 resolveResourceLocaleOverride 解析资源 Locale：显式选择覆盖系统语言，SYSTEM 时非中/英系统语言归一英文资源），并在后台 IO 协程幂等清理上次进程被杀遗留的 IS_PENDING 录屏 MediaStore 条目（经 ScreenRecordingDevice.cleanupStalePendingOutputs，异常经 AppLog 记录不崩溃）、应用持久化桌面图标样式、向 WorkManager 注册约每 15 分钟一次的更新检查任务（失败经 AppLog 记录不崩溃）；调试构建的 StrictMode 为主线程 IO/IPC 问题提供可重复日志信号。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import android.os.StrictMode
import com.liyifan.oneframe.data.AppSettingsRepository
import com.liyifan.oneframe.domain.resolveResourceLocaleOverride
import com.liyifan.oneframe.recording.ScreenRecordingDevice
import com.liyifan.oneframe.system.AppIconManager
import com.liyifan.oneframe.update.UpdateManager
import com.liyifan.oneframe.update.UpdateScheduler
import com.liyifan.oneframe.util.AppLog
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class OneFrameApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val startupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val startupTasksStarted = AtomicBoolean(false)

    override fun attachBaseContext(base: Context) {
        val appLanguage = AppSettingsRepository.readPersistedAppLanguage(base)
        val overrideLocale = resolveResourceLocaleOverride(
            base.resources.configuration.locales[0],
            appLanguage,
        )
        val resolvedBase = if (overrideLocale == null) {
            base
        } else {
            val configuration = Configuration(base.resources.configuration).apply {
                setLocale(overrideLocale)
            }
            base.createConfigurationContext(configuration)
        }
        super.attachBaseContext(resolvedBase)
    }

    override fun onCreate() {
        if (BuildConfig.DEBUG) installDebugStrictMode()
        super.onCreate()
        container = AppContainer(this)
        if (!startupTasksStarted.compareAndSet(false, true)) return
        startupScope.launch {
            runCatching {
                ScreenRecordingDevice(this@OneFrameApplication).cleanupStalePendingOutputs()
            }.onFailure { error ->
                AppLog.w(TAG, "清理遗留 IS_PENDING 录屏条目失败", error)
            }
            runCatching {
                AppIconManager.apply(
                    this@OneFrameApplication,
                    container.settingsRepository.settings.value.appIconStyle,
                )
            }.onFailure { error ->
                AppLog.w(TAG, "应用桌面图标样式失败", error)
            }
            runCatching {
                UpdateScheduler.schedulePeriodic(this@OneFrameApplication)
            }.onFailure { error ->
                AppLog.w(TAG, "注册周期更新检查失败", error)
            }
        }
    }

    /** DEBUG 构建启用 StrictMode：仅记录日志不崩溃，用于暴露主线程磁盘/网络/慢调用与资源泄漏。 */
    private fun installDebugStrictMode() {
        StrictMode.setThreadPolicy(
            StrictMode.ThreadPolicy.Builder()
                .detectDiskReads()
                .detectDiskWrites()
                .detectNetwork()
                .detectCustomSlowCalls()
                .penaltyLog()
                .build(),
        )
        StrictMode.setVmPolicy(
            StrictMode.VmPolicy.Builder()
                .detectLeakedClosableObjects()
                .detectLeakedRegistrationObjects()
                .detectActivityLeaks()
                .penaltyLog()
                .build(),
        )
    }

    override fun onTerminate() {
        UpdateManager.releaseInstance()
        startupScope.cancel()
        super.onTerminate()
    }

    private companion object {
        const val TAG = "OneFrameApplication"
    }
}
