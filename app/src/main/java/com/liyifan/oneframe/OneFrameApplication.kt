/*
[INPUT]: 依赖 android.app.Application 与同包的 AppContainer
[OUTPUT]: 导出 OneFrameApplication（持有 AppContainer，并在启动时应用持久化桌面图标样式、注册更新周期检查）
[POS]: 进程入口。AndroidManifest 的 android:name 指向此文件，负责在进程启动时装配依赖容器，并向 WorkManager 注册约每 15 分钟一次的更新检查任务。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe

import android.app.Application
import com.liyifan.oneframe.system.AppIconManager
import com.liyifan.oneframe.update.UpdateScheduler

class OneFrameApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        AppIconManager.apply(this, container.settingsRepository.settings.value.appIconStyle)
        UpdateScheduler.schedulePeriodic(this)
    }
}
