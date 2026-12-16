/*
[INPUT]: 依赖 android.app.Application 与同包的 AppContainer
[OUTPUT]: 导出 LocalMediaPlayerApplication（持有 AppContainer）
[POS]: 进程入口。AndroidManifest 的 android:name 指向此文件，负责在进程启动时装配依赖容器。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer

import android.app.Application

class LocalMediaPlayerApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
