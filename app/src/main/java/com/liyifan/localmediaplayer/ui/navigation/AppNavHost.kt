/*
[INPUT]: 依赖 androidx.navigation.compose、androidx.lifecycle.viewmodel.compose；依赖同级的 AppContainer 与 ui 下三个界面（library、importflow、player）
[OUTPUT]: 导出 AppNavHost 可组合函数与路由常量
[POS]: ui/navigation 的导航唯一入口。MainActivity 调用它；它负责创建三个界面的 ViewModel 并传递导航与导入结果事件。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.ui.navigation

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.liyifan.localmediaplayer.AppContainer
import com.liyifan.localmediaplayer.data.ImportResult
import com.liyifan.localmediaplayer.ui.importflow.ImportRoute
import com.liyifan.localmediaplayer.ui.importflow.ImportViewModel
import com.liyifan.localmediaplayer.ui.library.LibraryRoute
import com.liyifan.localmediaplayer.ui.library.LibraryViewModel
import com.liyifan.localmediaplayer.ui.player.PlayerRoute
import com.liyifan.localmediaplayer.ui.player.PlayerViewModel

object Routes {
    const val LIBRARY = "library"
    const val IMPORT = "import"
    const val PLAYER = "player/{mediaId}"
    const val KEY_IMPORT_RESULT = "import_result"
    const val KEY_MEDIA_ID = "mediaId"

    fun player(mediaId: Long): String = "player/$mediaId"
}

@Composable
fun AppNavHost(container: AppContainer) {
    val navController = rememberNavController()
    val application = LocalContext.current.applicationContext as Application

    NavHost(
        navController = navController,
        startDestination = Routes.LIBRARY,
    ) {
        composable(Routes.LIBRARY) { backStackEntry ->
            val importResultMessage by backStackEntry.savedStateHandle
                .getStateFlow<String?>(Routes.KEY_IMPORT_RESULT, null)
                .collectAsStateWithLifecycle()
            LibraryRoute(
                viewModel = viewModel(
                    factory = LibraryViewModel.factory(container.repository),
                ),
                importResultMessage = importResultMessage,
                onImportResultMessageShown = {
                    backStackEntry.savedStateHandle[Routes.KEY_IMPORT_RESULT] = null
                },
                onImportClick = { navController.navigate(Routes.IMPORT) },
                onItemClick = { mediaId -> navController.navigate(Routes.player(mediaId)) },
            )
        }

        composable(Routes.IMPORT) {
            ImportRoute(
                viewModel = viewModel(
                    factory = ImportViewModel.factory(
                        application = application,
                        repository = container.repository,
                    ),
                ),
                onBack = { navController.popBackStack() },
                onImported = { result ->
                    navController.previousBackStackEntry?.savedStateHandle?.set(
                        Routes.KEY_IMPORT_RESULT,
                        formatImportResult(result),
                    )
                    navController.popBackStack()
                },
            )
        }

        composable(
            route = Routes.PLAYER,
            arguments = listOf(navArgument(Routes.KEY_MEDIA_ID) { type = NavType.LongType }),
        ) { backStackEntry ->
            val mediaId = backStackEntry.arguments?.getLong(Routes.KEY_MEDIA_ID) ?: 0L
            PlayerRoute(
                viewModel = viewModel(
                    key = "player-$mediaId",
                    factory = PlayerViewModel.factory(
                        repository = container.repository,
                        mediaId = mediaId,
                    ),
                ),
                onBack = { navController.popBackStack() },
            )
        }
    }
}

private fun formatImportResult(result: ImportResult): String = when {
    result.importedCount > 0 && result.skippedCount > 0 ->
        "已导入 ${result.importedCount} 个，跳过 ${result.skippedCount} 个已在媒体库中的文件"
    result.importedCount > 0 -> "已导入 ${result.importedCount} 个媒体文件"
    else -> "所选文件都已在媒体库中"
}
