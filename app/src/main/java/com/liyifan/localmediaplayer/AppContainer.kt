/*
[INPUT]: 依赖 android.content.Context、kotlinx.coroutines、同包的 data.MediaLibraryDatabase、data.MediaRepository 与数据层两个 DAO
[OUTPUT]: 导出 AppContainer（手动依赖注入容器，提供 repository、thumbnailStore、settingsRepository 与 playbackEngine）
[POS]: 应用根部的对象组装点。LocalMediaPlayerApplication 创建唯一实例；MainActivity 通过它向下传递 MediaRepository，并把 ThumbnailStore 注入 CompositionLocal。持有应用级协程作用域，专用于退出界面后仍需完成的进度写入。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer

import android.content.Context
import com.liyifan.localmediaplayer.data.MediaLibraryDatabase
import com.liyifan.localmediaplayer.data.AppSettingsRepository
import com.liyifan.localmediaplayer.data.MediaRepository
import com.liyifan.localmediaplayer.data.ThumbnailStore
import com.liyifan.localmediaplayer.playback.PlaybackEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class AppContainer(context: Context) {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val database: MediaLibraryDatabase = MediaLibraryDatabase.create(context)

    val repository: MediaRepository = MediaRepository(
        folderDao = database.importedFolderDao(),
        mediaItemDao = database.mediaItemDao(),
        externalScope = applicationScope,
    )

    val thumbnailStore: ThumbnailStore = ThumbnailStore(context)

    val settingsRepository: AppSettingsRepository = AppSettingsRepository(context)

    val playbackEngine: PlaybackEngine = PlaybackEngine(context)
}
