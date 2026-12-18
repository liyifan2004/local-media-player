/*
[INPUT]: 依赖 android.content.Context/Intent、android.net.Uri、androidx.core.graphics.drawable.IconCompat、androidx.core.content.pm（ShortcutManagerCompat、ShortcutInfoCompat）、R.mipmap.ic_launcher、MainActivity、domain.DynamicShortcutEntry 与 DynamicShortcutPolicy、kotlinx.coroutines（Dispatchers、withContext、sync.Mutex）
[OUTPUT]: 导出 DynamicShortcutUpdater（update 刷新动态快捷方式，清空目标时移除全部动态快捷方式）
[POS]: ui/navigation 的动态快捷方式写入薄层。MainActivity 与 AppNavHost 经有界播放历史读取后调用 update；它在 IO 线程缓存 getMaxShortcutCountPerActivity、调用 DynamicShortcutPolicy 生成最多 3 个最近未看完目标并写入系统快捷方式，内存记录上次成功写入的签名以跳过重复写入，静态快捷方式不受 setDynamicShortcuts 影响继续共存；动态快捷方式图标与静态快捷方式一致使用 @mipmap/ic_launcher 带底色自适应图标；所有系统调用包裹 runCatching，失败不崩溃且不更新签名以便下次重试。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.navigation

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.liyifan.oneframe.MainActivity
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.DynamicShortcutEntry
import com.liyifan.oneframe.domain.DynamicShortcutPolicy
import com.liyifan.oneframe.domain.DynamicShortcutTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

object DynamicShortcutUpdater {
    private const val SHORTCUT_ID_PREFIX = "recent_"

    private val updateMutex = Mutex()
    private var lastAppliedSignature: String? = null

    @Volatile
    private var cachedMaxShortcutCount: Int? = null

    /**
     * 根据播放历史刷新动态快捷方式；目标为空时移除全部动态快捷方式（保留静态快捷方式）。
     * 签名与上次成功写入一致时跳过系统调用；返回本次是否已处于目标状态。
     */
    suspend fun update(context: Context, entries: List<DynamicShortcutEntry>): Boolean {
        val appContext = context.applicationContext
        return updateMutex.withLock {
            withContext(Dispatchers.IO) {
                val maxCount = cachedMaxShortcutCount ?: runCatching {
                    ShortcutManagerCompat.getMaxShortcutCountPerActivity(appContext)
                }.getOrDefault(DynamicShortcutPolicy.MAX_DYNAMIC_SHORTCUTS)
                    .also { cachedMaxShortcutCount = it }
                val targets = DynamicShortcutPolicy.buildDynamicShortcuts(
                    entries = entries,
                    maxCount = minOf(DynamicShortcutPolicy.MAX_DYNAMIC_SHORTCUTS, maxCount),
                )
                val signature = DynamicShortcutPolicy.signature(targets)
                if (!DynamicShortcutPolicy.shouldUpdate(lastAppliedSignature, targets)) {
                    return@withContext true
                }
                val applied = runCatching {
                    if (targets.isEmpty()) {
                        ShortcutManagerCompat.removeAllDynamicShortcuts(appContext)
                        true
                    } else {
                        ShortcutManagerCompat.setDynamicShortcuts(
                            appContext,
                            targets.mapIndexed { index, target ->
                                buildShortcut(appContext, target, index)
                            },
                        )
                    }
                }.getOrDefault(false)
                if (applied) {
                    lastAppliedSignature = signature
                }
                applied
            }
        }
    }

    private fun buildShortcut(
        context: Context,
        target: DynamicShortcutTarget,
        rank: Int,
    ): ShortcutInfoCompat {
        val deepLink = DynamicShortcutPolicy.deepLinkFor(target.mediaId)
            ?: error("invalid dynamic shortcut media id: ${target.mediaId}")
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = Uri.parse(deepLink)
        }
        return ShortcutInfoCompat.Builder(context, "$SHORTCUT_ID_PREFIX${target.mediaId}")
            .setShortLabel(target.shortLabel)
            .setLongLabel(target.longLabel)
            .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher))
            .setIntent(launchIntent)
            .setRank(rank)
            .build()
    }
}
