/*
[INPUT]: 依赖 android.content.Context、android.widget.Toast、androidx.navigation.NavHostController、R.string 的 home_deep_link_invalid_* 资源；依赖 domain（DeepLinkPolicy、DeepLinkTarget）与同包 Routes
[OUTPUT]: 导出 internal openDeepLink(pending, context, navController) 与 internal deepLinkErrorMessageRes(raw)
[POS]: ui/navigation 的应用内深链导航适配层。AppNavHost 在消费 PendingDeepLink 时调用；解析 domain.DeepLinkPolicy 结果并导航至播放器或目录路由，无效格式与失效目标分别映射到不同 Toast 文案；Route 常量由同包 AppNavHost 提供。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.navigation

import android.content.Context
import android.widget.Toast
import androidx.navigation.NavHostController
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.DeepLinkPolicy
import com.liyifan.oneframe.domain.DeepLinkTarget

/** 解析应用内深链并导航：Player 直达播放器，Folder 带可选相对路径直达目录页；无效链接 Toast 提示。 */
internal fun openDeepLink(
    pending: PendingDeepLink,
    context: Context,
    navController: NavHostController,
) {
    val target = DeepLinkPolicy.parseDeepLink(pending.raw)
    if (target == null) {
        Toast.makeText(context, deepLinkErrorMessageRes(pending.raw), Toast.LENGTH_LONG).show()
        return
    }
    val currentRoute = navController.currentDestination?.route
    when (target) {
        is DeepLinkTarget.Player -> {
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
