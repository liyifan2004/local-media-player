/*
[INPUT]: 依赖 android.appwidget.AppWidgetProvider/AppWidgetManager、android.content.Context/Intent/ComponentName、android.app.PendingIntent、android.net.Uri、util.AppLog、android.view.View、android.widget.RemoteViews、Media3 Player、MainActivity、OneFrameApplication、R（widget_*、widget_toggle_* 字符串与 ic_widget_play/ic_widget_pause 图标）、data.MediaItemEntity、domain.DynamicShortcutPolicy、domain.ExternalFilePolicy、domain.WidgetPolicy、domain.WidgetPlaybackPolicy/WidgetPlaybackAction/WidgetPlaybackIcon、domain.PlaybackResumePolicy、domain.SpeedScopePolicy、playback.PlaybackEngine 与 playback.PlaybackService 及 kotlinx.coroutines（含 withTimeoutOrNull）
[OUTPUT]: 导出 ContinueWatchingWidgetProvider（桌面继续观看小组件，含 ACTION_TOGGLE_PLAYBACK 播放/暂停按钮广播）及其 companion 方法 updateAll(context)
[POS]: widget 子包的唯一桌面挂件入口。AndroidManifest 注册 receiver 后由系统周期（30 分钟）或用户重加挂件触发 onUpdate；goAsync 工作负载收敛到共享 SupervisorJob 作用域并以 8 秒 withTimeoutOrNull 保护，在 IO 协程读取 MediaRepository.observeHistory()，筛选最新未看完条目，经 WidgetPolicy 计算标题截断/百分比/时钟并用 context 字符串资源生成中英文文案填充 RemoteViews；有可续播条目时整卡点按经 DynamicShortcutPolicy.deepLinkFor 生成 oneframe://player/{id} 以 ACTION_VIEW 深链直达播放页，空态或失败回退打开 MainActivity 首页；按钮状态经 WidgetPlaybackPolicy 结合主线程直读的播放器 isPlaying/mediaItemCount 解析（不再使用 CountDownLatch），有可播放媒体时显示播放/暂停 ImageButton（内容描述带媒体标题）并通过显式广播 Action 控制应用级 PlaybackEngine：播放中暂停，已加载媒体未播放先经 PlaybackService.ensureRunning 拉起服务再继续当前队列，无媒体时在 IO 协程读取同一可续播历史目标经 PlaybackResumePolicy 续播起点与 SpeedScopePolicy 倍速调用 prepareAndPlay 并写入 mediaId=item.id 供 PlaybackService 后台进度落盘定位媒体；后台拉起服务被系统拒绝时不播放，改为携带媒体 URI 以 ACTION_VIEW 打开 MainActivity 交前台播放器播放（失败记录 AppLog 原因），无历史/无媒体隐藏按钮只显示空态，失败回退打开 MainActivity；任何查询、渲染或广播异常记录 AppLog 后回退空态文案，不崩溃。挂件配色引用与 Zinc 调色板对齐的 values/widget_colors.xml 与 values-night/widget_colors.xml 并随系统深色模式切换，根节点 contentDescription 由 widget_content_description_format 动态生成标题与进度摘要。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import androidx.media3.common.Player
import com.liyifan.oneframe.MainActivity
import com.liyifan.oneframe.OneFrameApplication
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.DynamicShortcutPolicy
import com.liyifan.oneframe.domain.ExternalFilePolicy
import com.liyifan.oneframe.domain.PlaybackResumePolicy
import com.liyifan.oneframe.domain.SpeedScopePolicy
import com.liyifan.oneframe.domain.WidgetPlaybackAction
import com.liyifan.oneframe.domain.WidgetPlaybackIcon
import com.liyifan.oneframe.domain.WidgetPlaybackPolicy
import com.liyifan.oneframe.domain.WidgetPolicy
import com.liyifan.oneframe.playback.PlaybackEngine
import com.liyifan.oneframe.playback.PlaybackService
import com.liyifan.oneframe.util.AppLog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class ContinueWatchingWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        if (appWidgetIds.isEmpty()) return
        val appContext = context.applicationContext
        val playback = readPlaybackStateDirect(appContext)
        val pendingResult = goAsync()
        workScope.launch {
            try {
                withTimeoutOrNull(WORK_TIMEOUT_MS) {
                    val snapshot = try {
                        querySnapshot(appContext, playback)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        AppLog.w(TAG, "读取挂件快照失败", error)
                        emptySnapshot(appContext, playback)
                    }
                    val views = try {
                        buildViews(appContext, snapshot)
                    } catch (error: Exception) {
                        AppLog.w(TAG, "构建挂件视图失败", error)
                        null
                    }
                    if (views != null) {
                        try {
                            for (appWidgetId in appWidgetIds) {
                                appWidgetManager.updateAppWidget(appWidgetId, views)
                            }
                        } catch (error: Exception) {
                            AppLog.w(TAG, "更新挂件实例失败 count=${appWidgetIds.size}", error)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_TOGGLE_PLAYBACK) {
            handleToggle(context.applicationContext)
            return
        }
        super.onReceive(context, intent)
    }

    private fun handleToggle(context: Context) {
        val appContext = context.applicationContext
        val pendingResult = goAsync()
        mainScope.launch {
            try {
                withTimeoutOrNull(WORK_TIMEOUT_MS) {
                    performToggle(appContext)
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                AppLog.e(TAG, "处理挂件播放切换失败", error)
                openApp(appContext)
            } finally {
                try {
                    updateAll(appContext)
                } catch (error: Exception) {
                    AppLog.w(TAG, "刷新挂件失败", error)
                }
                pendingResult.finish()
            }
        }
    }

    private suspend fun performToggle(context: Context) {
        val application = context.applicationContext as? OneFrameApplication
        if (application == null) {
            openApp(context)
            return
        }
        val engine = try {
            application.container.playbackEngine
        } catch (error: Exception) {
            AppLog.w(TAG, "获取播放引擎失败", error)
            null
        }
        if (engine == null) {
            openApp(context)
            return
        }
        val player = engine.player
        val playback = capturePlaybackState(player)
        val loadedAction = WidgetPlaybackPolicy.resolveAction(
            isPlaying = playback.isPlaying,
            hasLoadedMedia = playback.hasLoadedMedia,
            hasResumableTarget = false,
        )
        if (loadedAction != WidgetPlaybackAction.OPEN_APP) {
            performPlayerAction(context, engine, loadedAction, target = null)
            return
        }
        val target = withContext(Dispatchers.IO) {
            try {
                queryResumableTarget(context)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                AppLog.w(TAG, "读取挂件续播目标失败", error)
                null
            }
        }
        val action = WidgetPlaybackPolicy.resolveAction(
            isPlaying = playback.isPlaying,
            hasLoadedMedia = playback.hasLoadedMedia,
            hasResumableTarget = target != null,
        )
        if (target == null || action == WidgetPlaybackAction.OPEN_APP) {
            openApp(context)
            return
        }
        performPlayerAction(context, engine, action, target)
    }

    private fun performPlayerAction(
        context: Context,
        engine: PlaybackEngine,
        action: WidgetPlaybackAction,
        target: MediaItemEntity?,
    ) {
        val player = engine.player
        when (action) {
            WidgetPlaybackAction.PAUSE -> player.pause()
            WidgetPlaybackAction.PLAY_CURRENT -> {
                val mediaUri = currentMediaUri(player)
                if (!PlaybackService.ensureRunning(context)) {
                    openApp(context, mediaUri)
                    return
                }
                player.play()
            }

            WidgetPlaybackAction.PLAY_TARGET -> {
                val item = target ?: return
                if (!PlaybackService.ensureRunning(context)) {
                    openApp(context, item.uri)
                    return
                }
                val settings = runCatching {
                    (context.applicationContext as? OneFrameApplication)
                        ?.container
                        ?.settingsRepository
                        ?.settings
                        ?.value
                }.onFailure { AppLog.w(TAG, "读取播放设置失败", it) }.getOrNull()
                val rewindMs = (settings?.resumeRewindSeconds ?: 0) * MILLIS_PER_SECOND
                val speed = settings?.let {
                    SpeedScopePolicy.speedForNewMedia(it.speedScope, it.rememberedSpeed)
                } ?: DEFAULT_PLAYBACK_SPEED
                val startPositionMs = PlaybackResumePolicy.startPositionMs(
                    savedPositionMs = item.positionMs,
                    durationMs = item.durationMs,
                    rewindMs = rewindMs,
                )
                val title = item.title.trim().ifEmpty { item.fileName.trim() }
                engine.prepareAndPlay(
                    uri = item.uri,
                    startPositionMs = startPositionMs,
                    speed = speed,
                    title = title,
                    displayTitle = title,
                    mediaId = item.id,
                )
            }

            WidgetPlaybackAction.OPEN_APP -> openApp(context)
        }
    }

    private fun currentMediaUri(player: Player): String? = runCatching {
        player.currentMediaItem
            ?.localConfiguration
            ?.uri
            ?.toString()
            ?.takeIf { uri -> ExternalFilePolicy.isSupportedIncomingUri(uri) }
    }.onFailure { AppLog.w(TAG, "读取当前媒体地址失败", it) }.getOrNull()

    private suspend fun querySnapshot(
        context: Context,
        playback: WidgetPlaybackState,
    ): WidgetSnapshot {
        val application = context.applicationContext as? OneFrameApplication
            ?: return emptySnapshot(context, playback)
        val history = application.container.repository.observeHistory().first()
        val target = resumableTarget(history) ?: return emptySnapshot(context, playback)
        val action = WidgetPlaybackPolicy.resolveAction(
            isPlaying = playback.isPlaying,
            hasLoadedMedia = playback.hasLoadedMedia,
            hasResumableTarget = true,
        )
        return WidgetSnapshot(
            title = localizedDisplayTitle(context, target.title),
            subtitle = localizedProgressLabel(context, target.positionMs, target.durationMs),
            percent = WidgetPolicy.progressPercent(target.positionMs, target.durationMs),
            updated = localizedUpdatedLabel(context, target.lastPlayedAt, System.currentTimeMillis()),
            hasItem = true,
            toggleAction = action,
            mediaId = target.id,
        )
    }

    private suspend fun queryResumableTarget(context: Context): MediaItemEntity? {
        val application = context.applicationContext as? OneFrameApplication ?: return null
        val history = application.container.repository.observeHistory().first()
        return resumableTarget(history)
    }

    private fun resumableTarget(history: List<MediaItemEntity>): MediaItemEntity? =
        history.firstOrNull { item ->
            WidgetPolicy.isResumable(positionMs = item.positionMs, durationMs = item.durationMs)
        }

    private fun emptySnapshot(
        context: Context,
        playback: WidgetPlaybackState,
    ): WidgetSnapshot = WidgetSnapshot(
        title = context.getString(R.string.widget_continue_watching_empty_title),
        subtitle = context.getString(R.string.widget_continue_watching_empty_subtitle),
        percent = 0,
        updated = "",
        hasItem = false,
        toggleAction = WidgetPlaybackPolicy.resolveAction(
            isPlaying = playback.isPlaying,
            hasLoadedMedia = playback.hasLoadedMedia,
            hasResumableTarget = false,
        ),
        mediaId = null,
    )

    private fun localizedDisplayTitle(context: Context, title: String): String {
        val normalized = title.trim().replace(WHITESPACE_REGEX, " ")
        if (normalized.isEmpty()) return context.getString(R.string.widget_unknown_title)
        return WidgetPolicy.displayTitle(normalized)
    }

    private fun localizedProgressLabel(
        context: Context,
        positionMs: Long,
        durationMs: Long,
    ): String {
        if (durationMs <= 0L) return context.getString(R.string.widget_unknown_duration)
        val percent = WidgetPolicy.progressPercent(positionMs, durationMs)
        val remainingMs = (durationMs - positionMs.coerceAtLeast(0L)).coerceAtLeast(0L)
        return context.getString(
            R.string.widget_progress_format,
            percent,
            WidgetPolicy.formatClock(remainingMs),
        )
    }

    private fun localizedUpdatedLabel(
        context: Context,
        lastPlayedAtMs: Long?,
        nowMs: Long,
    ): String {
        if (lastPlayedAtMs == null || lastPlayedAtMs <= 0L) return ""
        val elapsedMs = nowMs - lastPlayedAtMs
        if (elapsedMs <= 0L) return context.getString(R.string.widget_updated_just_now)
        val minutes = elapsedMs / MILLIS_PER_MINUTE
        return when {
            minutes < 1L -> context.getString(R.string.widget_updated_just_now)
            minutes < 60L -> context.getString(R.string.widget_updated_minutes_ago, minutes)
            elapsedMs < MILLIS_PER_DAY -> context.getString(
                R.string.widget_updated_hours_ago,
                elapsedMs / MILLIS_PER_HOUR,
            )
            else -> context.getString(
                R.string.widget_updated_days_ago,
                elapsedMs / MILLIS_PER_DAY,
            )
        }
    }

    private fun buildViews(context: Context, snapshot: WidgetSnapshot): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_continue_watching)
        views.setTextViewText(R.id.widget_title, snapshot.title)
        views.setTextViewText(R.id.widget_subtitle, snapshot.subtitle)
        views.setProgressBar(R.id.widget_progress, WidgetPolicy.PROGRESS_MAX, snapshot.percent, false)
        views.setViewVisibility(
            R.id.widget_progress,
            if (snapshot.hasItem) View.VISIBLE else View.INVISIBLE,
        )
        views.setTextViewText(R.id.widget_updated, snapshot.updated)
        views.setViewVisibility(
            R.id.widget_updated,
            if (snapshot.updated.isEmpty()) View.INVISIBLE else View.VISIBLE,
        )
        views.setContentDescription(
            R.id.widget_root,
            context.getString(R.string.widget_content_description_format, snapshot.title, snapshot.subtitle),
        )
        views.setOnClickPendingIntent(R.id.widget_root, launchPendingIntent(context, snapshot.mediaId))
        applyToggle(
            views = views,
            context = context,
            action = snapshot.toggleAction,
            mediaTitle = snapshot.title.takeIf { snapshot.hasItem },
        )
        return views
    }

    private fun applyToggle(
        views: RemoteViews,
        context: Context,
        action: WidgetPlaybackAction,
        mediaTitle: String?,
    ) {
        if (!WidgetPlaybackPolicy.isButtonVisible(action)) {
            views.setViewVisibility(R.id.widget_toggle, View.GONE)
            return
        }
        val iconRes = when (WidgetPlaybackPolicy.icon(action)) {
            WidgetPlaybackIcon.PLAY -> R.drawable.ic_widget_play
            WidgetPlaybackIcon.PAUSE -> R.drawable.ic_widget_pause
            WidgetPlaybackIcon.NONE -> {
                views.setViewVisibility(R.id.widget_toggle, View.GONE)
                return
            }
        }
        val description = when (action) {
            WidgetPlaybackAction.PAUSE -> if (mediaTitle != null) {
                context.getString(R.string.widget_toggle_pause_named, mediaTitle)
            } else {
                context.getString(R.string.widget_toggle_pause)
            }
            WidgetPlaybackAction.PLAY_CURRENT,
            WidgetPlaybackAction.PLAY_TARGET -> if (mediaTitle != null) {
                context.getString(R.string.widget_toggle_play_named, mediaTitle)
            } else {
                context.getString(R.string.widget_toggle_play)
            }

            WidgetPlaybackAction.OPEN_APP -> {
                views.setViewVisibility(R.id.widget_toggle, View.GONE)
                return
            }
        }
        views.setViewVisibility(R.id.widget_toggle, View.VISIBLE)
        views.setImageViewResource(R.id.widget_toggle, iconRes)
        views.setContentDescription(R.id.widget_toggle, description)
        views.setOnClickPendingIntent(R.id.widget_toggle, togglePendingIntent(context))
    }

    private fun launchPendingIntent(context: Context, mediaId: Long?): PendingIntent {
        val deepLink = mediaId?.let { DynamicShortcutPolicy.deepLinkFor(it) }
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (deepLink != null) {
                action = Intent.ACTION_VIEW
                data = Uri.parse(deepLink)
            }
        }
        return PendingIntent.getActivity(
            context,
            REQUEST_CODE_OPEN_APP,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun togglePendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, ContinueWatchingWidgetProvider::class.java).apply {
            action = ACTION_TOGGLE_PLAYBACK
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_TOGGLE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun openApp(context: Context, mediaUri: String? = null) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (!mediaUri.isNullOrBlank() && ExternalFilePolicy.isSupportedIncomingUri(mediaUri)) {
                action = Intent.ACTION_VIEW
                data = Uri.parse(mediaUri)
            }
        }
        try {
            context.startActivity(intent)
        } catch (error: RuntimeException) {
            AppLog.w(TAG, "从桌面挂件打开应用失败", error)
        }
    }

    private fun readPlaybackStateDirect(context: Context): WidgetPlaybackState {
        val application = context.applicationContext as? OneFrameApplication
            ?: return WidgetPlaybackState()
        return runCatching {
            capturePlaybackState(application.container.playbackEngine.player)
        }.onFailure { AppLog.w(TAG, "读取挂件播放状态失败", it) }
            .getOrDefault(WidgetPlaybackState())
    }

    private fun capturePlaybackState(player: Player): WidgetPlaybackState = runCatching {
        WidgetPlaybackState(
            isPlaying = player.isPlaying,
            hasLoadedMedia = player.mediaItemCount > 0,
        )
    }.onFailure { AppLog.w(TAG, "捕获播放器状态失败", it) }
        .getOrDefault(WidgetPlaybackState())

    private data class WidgetPlaybackState(
        val isPlaying: Boolean = false,
        val hasLoadedMedia: Boolean = false,
    )

    private data class WidgetSnapshot(
        val title: String,
        val subtitle: String,
        val percent: Int,
        val updated: String,
        val hasItem: Boolean,
        val toggleAction: WidgetPlaybackAction,
        val mediaId: Long?,
    )

    companion object {
        const val ACTION_TOGGLE_PLAYBACK =
            "com.liyifan.oneframe.widget.action.TOGGLE_PLAYBACK"

        private const val TAG = "ContinueWatchingWidget"
        private const val REQUEST_CODE_OPEN_APP = 0
        private const val REQUEST_CODE_TOGGLE = 1
        private const val MILLIS_PER_SECOND = 1_000L
        private const val DEFAULT_PLAYBACK_SPEED = 1f
        private const val WORK_TIMEOUT_MS = 8_000L
        private const val MILLIS_PER_MINUTE = 60_000L
        private const val MILLIS_PER_HOUR = 3_600_000L
        private const val MILLIS_PER_DAY = 86_400_000L
        private val WHITESPACE_REGEX = Regex("\\s+")
        private val workScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private val mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

        /** 向所有已添加的挂件实例发送刷新广播，供应用内数据变化后调用。 */
        fun updateAll(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, ContinueWatchingWidgetProvider::class.java)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(component)
            if (appWidgetIds.isEmpty()) return
            val intent = Intent(context, ContinueWatchingWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, appWidgetIds)
            }
            context.sendBroadcast(intent)
        }
    }
}
