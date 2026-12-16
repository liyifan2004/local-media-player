/*
[INPUT]: 依赖 android.appwidget.AppWidgetProvider/AppWidgetManager、android.content.Context/Intent/ComponentName、android.app.PendingIntent、android.view.View、android.widget.RemoteViews、MainActivity、OneFrameApplication、R（widget_*、widget_continue_watching_empty_* 字符串资源）、domain.WidgetPolicy 与 kotlinx.coroutines
[OUTPUT]: 导出 ContinueWatchingWidgetProvider（桌面继续观看小组件）及其 companion 方法 updateAll(context)
[POS]: widget 子包的唯一桌面挂件入口。AndroidManifest 注册 receiver 后由系统周期（30 分钟）或用户重加挂件触发 onUpdate；使用 goAsync 在 IO 协程读取 MediaRepository.observeHistory()，筛选最新未看完条目，经 WidgetPolicy 计算标题截断/百分比/时钟并用 context 字符串资源生成中英文文案填充 RemoteViews，点按打开 MainActivity；任何查询或渲染失败都回退空态文案，不崩溃。挂件配色固定为纸白墨色卡片，不跟随应用内主题。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.liyifan.oneframe.MainActivity
import com.liyifan.oneframe.OneFrameApplication
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.WidgetPolicy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ContinueWatchingWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        if (appWidgetIds.isEmpty()) return
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val snapshot = runCatching { querySnapshot(appContext) }
                    .getOrElse { emptySnapshot(appContext) }
                val views = runCatching { buildViews(appContext, snapshot) }.getOrNull()
                if (views != null) {
                    runCatching {
                        for (appWidgetId in appWidgetIds) {
                            appWidgetManager.updateAppWidget(appWidgetId, views)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun querySnapshot(context: Context): WidgetSnapshot {
        val application = context.applicationContext as? OneFrameApplication
            ?: return emptySnapshot(context)
        val history = application.container.repository.observeHistory().first()
        val nowMs = System.currentTimeMillis()
        val target = history.firstOrNull { item ->
            WidgetPolicy.isResumable(positionMs = item.positionMs, durationMs = item.durationMs)
        } ?: return emptySnapshot(context)
        return WidgetSnapshot(
            title = localizedDisplayTitle(context, target.title),
            subtitle = localizedProgressLabel(context, target.positionMs, target.durationMs),
            percent = WidgetPolicy.progressPercent(target.positionMs, target.durationMs),
            updated = localizedUpdatedLabel(context, target.lastPlayedAt, nowMs),
            hasItem = true,
        )
    }

    private fun emptySnapshot(context: Context): WidgetSnapshot = WidgetSnapshot(
        title = context.getString(R.string.widget_continue_watching_empty_title),
        subtitle = context.getString(R.string.widget_continue_watching_empty_subtitle),
        percent = 0,
        updated = "",
        hasItem = false,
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

    private fun buildViews(context: Context, snapshot: WidgetSnapshot): RemoteViews =
        RemoteViews(context.packageName, R.layout.widget_continue_watching).apply {
            setTextViewText(R.id.widget_title, snapshot.title)
            setTextViewText(R.id.widget_subtitle, snapshot.subtitle)
            setProgressBar(R.id.widget_progress, WidgetPolicy.PROGRESS_MAX, snapshot.percent, false)
            setViewVisibility(
                R.id.widget_progress,
                if (snapshot.hasItem) View.VISIBLE else View.INVISIBLE,
            )
            setTextViewText(R.id.widget_updated, snapshot.updated)
            setViewVisibility(
                R.id.widget_updated,
                if (snapshot.updated.isEmpty()) View.INVISIBLE else View.VISIBLE,
            )
            setOnClickPendingIntent(R.id.widget_root, launchPendingIntent(context))
        }

    private fun launchPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            REQUEST_CODE_OPEN_APP,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private data class WidgetSnapshot(
        val title: String,
        val subtitle: String,
        val percent: Int,
        val updated: String,
        val hasItem: Boolean,
    )

    companion object {
        private const val REQUEST_CODE_OPEN_APP = 0
        private const val MILLIS_PER_MINUTE = 60_000L
        private const val MILLIS_PER_HOUR = 3_600_000L
        private const val MILLIS_PER_DAY = 86_400_000L
        private val WHITESPACE_REGEX = Regex("\\s+")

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
