/*
[INPUT]: 依赖 android.content.Context、android.widget.Toast、androidx.navigation.NavHostController、R.string.shortcut_continue_empty、AppDependencies、domain（ContinueWatchingPolicy、ResumeHistoryEntry）、kotlinx.coroutines（CancellationException、flow.first）
[OUTPUT]: 导出 internal suspend openContinueWatchingShortcut(dependencies, navController, context)
[POS]: ui/navigation 的快捷方式导航适配层。AppNavHost 消费 CONTINUE_WATCHING 静态快捷方式时调用；读取播放历史选取最近未看完目标直达播放器；无记录时媒体库为空则导航到导入页提供导入引导，否则回到首页，并统一 Toast 说明。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.navigation

import android.content.Context
import android.widget.Toast
import androidx.navigation.NavHostController
import com.liyifan.oneframe.AppDependencies
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.ContinueWatchingPolicy
import com.liyifan.oneframe.domain.ResumeHistoryEntry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

/** 读取播放历史并打开最近未看完媒体；无记录时回到首页（媒体库为空则前往导入页）并提示，读取失败按无记录处理。 */
internal suspend fun openContinueWatchingShortcut(
    dependencies: AppDependencies,
    navController: NavHostController,
    context: Context,
) {
    val history = try {
        dependencies.repository.observeHistory().first()
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (_: Exception) {
        emptyList()
    }
    val targetId = ContinueWatchingPolicy.latestResumable(
        history.map { item ->
            ResumeHistoryEntry(
                id = item.id,
                lastPlayedAtMs = item.lastPlayedAt,
                positionMs = item.positionMs,
                durationMs = item.durationMs,
            )
        },
    )
    if (targetId != null) {
        navController.navigate(Routes.player(targetId)) {
            popUpTo(Routes.HOME) { inclusive = false }
            launchSingleTop = true
        }
        return
    }
    val libraryEmpty = try {
        dependencies.repository.observeFolders().first().isEmpty()
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (_: Exception) {
        false
    }
    if (libraryEmpty) {
        navController.navigate(Routes.IMPORT) {
            launchSingleTop = true
        }
    } else if (!navController.popBackStack(Routes.HOME, inclusive = false)) {
        navController.navigate(Routes.HOME) {
            launchSingleTop = true
        }
    }
    Toast.makeText(context, R.string.shortcut_continue_empty, Toast.LENGTH_SHORT).show()
}
