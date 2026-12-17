/*
[INPUT]: 依赖 android.content.Context、android.widget.Toast、androidx.navigation.NavHostController、R.string 的 home_deep_link_invalid_* 资源；依赖 domain（DeepLinkPolicy、DeepLinkTarget）、ui.player.EXTERNAL_MEDIA_ID 与同包 Routes
[OUTPUT]: 导出 internal openDeepLink(pending, context, navController, currentEngineMediaId)、internal shouldIgnorePlayerDeepLink(currentRoute, currentRouteMediaId, currentEngineMediaId, targetMediaId)、PLAYER_ROUTE_PATTERN 与 internal deepLinkErrorMessageRes(raw)
[POS]: ui/navigation 的应用内深链导航适配层。AppNavHost 在消费 PendingDeepLink 时传入安全读取的引擎当前媒体 id；解析 domain.DeepLinkPolicy 结果并导航至播放器、会话播放页或目录路由，若当前已在播放页且目标媒体与当前路由参数或引擎媒体一致则忽略导航避免 pop 重建丢失队列/随机/循环状态；PlayerSession（外部媒体通知）已在播放页时忽略，返回栈存在播放页时 popBackStack 回栈顶保留状态，否则创建外部队列播放页；无效格式与失效目标分别映射到不同 Toast 文案；Route 常量由同包 AppNavHost 提供。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.navigation

import android.content.Context
import android.widget.Toast
import androidx.navigation.NavHostController
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.DeepLinkPolicy
import com.liyifan.oneframe.domain.DeepLinkTarget
import com.liyifan.oneframe.ui.player.EXTERNAL_MEDIA_ID

internal const val PLAYER_ROUTE_PATTERN = "player/{mediaId}"

/**
 * 当前位于播放页且目标 mediaId 与播放页路由参数或引擎当前媒体一致时忽略导航：
 * 避免通知/锁屏/同目标深链 pop 重建播放页导致队列、随机与循环状态丢失。
 */
internal fun shouldIgnorePlayerDeepLink(
    currentRoute: String?,
    currentRouteMediaId: Long?,
    currentEngineMediaId: Long?,
    targetMediaId: Long,
): Boolean {
    if (currentRoute != PLAYER_ROUTE_PATTERN) return false
    return currentRouteMediaId == targetMediaId || currentEngineMediaId == targetMediaId
}

/** 解析应用内深链并导航：Player 直达播放器（同目标忽略），Folder 带可选相对路径直达目录页；无效链接 Toast 提示。 */
internal fun openDeepLink(
    pending: PendingDeepLink,
    context: Context,
    navController: NavHostController,
    currentEngineMediaId: Long? = null,
) {
    val target = DeepLinkPolicy.parseDeepLink(pending.raw)
    if (target == null) {
        Toast.makeText(context, deepLinkErrorMessageRes(pending.raw), Toast.LENGTH_LONG).show()
        return
    }
    val currentRoute = navController.currentDestination?.route
    when (target) {
        is DeepLinkTarget.Player -> {
            val currentRouteMediaId = if (currentRoute == Routes.PLAYER) {
                navController.currentBackStackEntry?.arguments?.getLong(Routes.ARG_MEDIA_ID)
            } else {
                null
            }
            if (shouldIgnorePlayerDeepLink(
                    currentRoute = currentRoute,
                    currentRouteMediaId = currentRouteMediaId,
                    currentEngineMediaId = currentEngineMediaId,
                    targetMediaId = target.mediaId,
                )
            ) {
                return
            }
            if (currentRoute != Routes.PLAYER && currentEngineMediaId == target.mediaId) {
                // 返回栈已有播放页且引擎正在播放目标媒体时只回退到该页，保留队列/随机/循环状态。
                if (navController.popBackStack(Routes.PLAYER, inclusive = false)) {
                    return
                }
            }
            if (currentRoute == Routes.PLAYER) navController.popBackStack()
            navController.navigate(Routes.player(target.mediaId)) {
                popUpTo(Routes.HOME) { inclusive = false }
            }
        }
        is DeepLinkTarget.Folder -> {
            if (currentRoute == Routes.FOLDER) navController.popBackStack()
            navController.navigate(Routes.folder(target.folderId, target.path)) {
                popUpTo(Routes.HOME) { inclusive = false }
            }
        }
        DeepLinkTarget.PlayerSession -> {
            if (currentRoute == Routes.PLAYER) return
            if (navController.popBackStack(Routes.PLAYER, inclusive = false)) return
            navController.navigate(Routes.player(EXTERNAL_MEDIA_ID)) {
                popUpTo(Routes.HOME) { inclusive = false }
            }
        }
    }
}

/** 无效深链的原因文案：已知目标前缀判定为目标失效，其余判定为格式错误。 */
internal fun deepLinkErrorMessageRes(raw: String): Int = if (
    raw.startsWith("oneframe://player/") ||
    raw.startsWith("oneframe://folder/")
) {
    R.string.home_deep_link_invalid_target
} else {
    R.string.home_deep_link_invalid_format
}
