/*
[INPUT]: 依赖 android.content.Context、kotlinx.coroutines、同包的 data.MediaLibraryDatabase、data.MediaRepository、data.MediaAccessChecker、data.ContentResolverMediaAccessChecker、data.SubtitleAssociationStore 与数据层三个 DAO
[OUTPUT]: 导出 AppDependencies 接口（repository、thumbnailStore、settingsRepository、playbackEngine）与实现它的 AppContainer 手动依赖注入容器（额外暴露 updateManager）；全部重型依赖按首次访问延迟初始化
[POS]: 应用根部的对象组装点。OneFrameApplication 创建唯一实例；MainActivity 通过它向下传递 MediaRepository，并把 ThumbnailStore 注入 CompositionLocal；MediaRepository 注入 ThumbnailStore 与 SubtitleAssociationStore 用于批量移除后的缓存与字幕关联清理，注入 TagDao 提供标签持久化，并注入 ContentResolverMediaAccessChecker 供设置页扫描失效媒体。持有应用级协程作用域，专用于退出界面后仍需完成的进度写入。未访问播放器/数据库的后台进程不构造 ExoPlayer、Room 与 UpdateManager，各 lazy 字段首次访问线程安全。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe

import android.content.Context
import com.liyifan.oneframe.data.ContentResolverMediaAccessChecker
import com.liyifan.oneframe.data.MediaLibraryDatabase
import com.liyifan.oneframe.data.AppSettingsRepository
import com.liyifan.oneframe.data.MediaRepository
import com.liyifan.oneframe.data.LyricsAssociationStore
import com.liyifan.oneframe.data.SubtitleAssociationStore
import com.liyifan.oneframe.data.ThumbnailStore
import com.liyifan.oneframe.playback.PlaybackEngine
import com.liyifan.oneframe.update.UpdateManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

interface AppDependencies {
    val repository: MediaRepository
    val thumbnailStore: ThumbnailStore
    val settingsRepository: AppSettingsRepository
    val playbackEngine: PlaybackEngine
}

class AppContainer(context: Context) : AppDependencies {
    private val appContext: Context = context.applicationContext

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val database: MediaLibraryDatabase by lazy {
        MediaLibraryDatabase.create(appContext)
    }

    override val thumbnailStore: ThumbnailStore by lazy {
        ThumbnailStore(appContext)
    }

    private val subtitleAssociationStore: SubtitleAssociationStore by lazy {
        SubtitleAssociationStore(appContext)
    }

    private val lyricsAssociationStore: LyricsAssociationStore by lazy {
        LyricsAssociationStore(appContext)
    }

    override val repository: MediaRepository by lazy {
        MediaRepository(
            folderDao = database.importedFolderDao(),
            mediaItemDao = database.mediaItemDao(),
            externalScope = applicationScope,
            thumbnailStore = thumbnailStore,
            subtitleAssociationStore = subtitleAssociationStore,
            lyricsAssociationStore = lyricsAssociationStore,
            tagDao = database.tagDao(),
            mediaAccessChecker = ContentResolverMediaAccessChecker(appContext),
            resumeStateDao = database.mediaResumeStateDao(),
        )
    }

    override val settingsRepository: AppSettingsRepository by lazy {
        AppSettingsRepository(appContext)
    }

    override val playbackEngine: PlaybackEngine by lazy {
        PlaybackEngine(appContext)
    }

    val updateManager: UpdateManager by lazy {
        UpdateManager.getInstance(appContext)
    }
}
