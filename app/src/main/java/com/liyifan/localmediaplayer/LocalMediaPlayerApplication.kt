/*
[INPUT]: 依赖 android.app.Application 与同包的 AppContainer
[OUTPUT]: 导出 LocalMediaPlayerApplication（持有 AppContainer，并在启动时注册更新周期检查）
[POS]: 进程入口。AndroidManifest 的 android:name 指向此文件，负责在进程启动时装配依赖容器，并向 WorkManager 注册约每 15 分钟一次的更新检查任务。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer

import android.app.Application
import com.liyifan.localmediaplayer.update.UpdateScheduler

class LocalMediaPlayerApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        UpdateScheduler.schedulePeriodic(this)
    }
}
