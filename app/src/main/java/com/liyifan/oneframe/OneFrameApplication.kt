/*
[INPUT]: 依赖 android.app.Application、android.util.Log、kotlinx.coroutines（CoroutineScope、Dispatchers、SupervisorJob、launch）、java.util.concurrent.atomic.AtomicBoolean 与同包的 AppContainer、system.AppIconManager、update.UpdateScheduler
[OUTPUT]: 导出 OneFrameApplication（持有 AppContainer；onCreate 仅装配容器，并把桌面图标样式应用与周期更新调度提交到后台 IO 作用域各执行一次）
[POS]: 进程入口。AndroidManifest 的 android:name 指向此文件，负责在进程启动时装配延迟初始化的依赖容器，并在后台线程应用持久化桌面图标样式、向 WorkManager 注册约每 15 分钟一次的更新检查任务（失败记录日志不崩溃）。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe

import android.app.Application
import android.util.Log
import com.liyifan.oneframe.system.AppIconManager
import com.liyifan.oneframe.update.UpdateScheduler
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class OneFrameApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val startupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val startupTasksStarted = AtomicBoolean(false)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        if (!startupTasksStarted.compareAndSet(false, true)) return
        startupScope.launch {
            runCatching {
                AppIconManager.apply(
                    this@OneFrameApplication,
                    container.settingsRepository.settings.value.appIconStyle,
                )
            }.onFailure { error ->
                Log.w(TAG, "应用桌面图标样式失败", error)
            }
            runCatching {
                UpdateScheduler.schedulePeriodic(this@OneFrameApplication)
            }.onFailure { error ->
                Log.w(TAG, "注册周期更新检查失败", error)
            }
        }
    }

    private companion object {
        const val TAG = "OneFrameApplication"
    }
}
