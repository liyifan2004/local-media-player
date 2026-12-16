/*
[INPUT]: 依赖 android.content.Context、android.net.Uri、androidx.navigation.compose、androidx.lifecycle.viewmodel.compose、androidx.compose.runtime.LaunchedEffect、ui.platform.LocalContext 与 R.string 的 import_result_* 字符串资源；依赖 应用根包 AppDependencies 接口；依赖 ui.home、ui.search、ui.importflow、ui.folder、ui.player（EXTERNAL_MEDIA_ID）、ui.about、ui.history、ui.favorites、ui.tags 九个界面；依赖 domain.ImportSummary
[OUTPUT]: 导出 AppNavHost 可组合函数、Routes 路由常量（含 search、history、favorites、tags 与 about 路由）、ShortcutActions 快捷 action 常量与 AppShortcut 快捷方式枚举
[POS]: ui/navigation 的导航唯一入口。MainActivity 调用它并传入 pendingShortcut；它负责装配首页、搜索、播放历史、收藏聚合页、设置、标签管理、关于、导入文件夹、目录浏览、播放器十屏与转场（220ms 强 ease-out 进入、140ms 退出），消费 pendingShortcut 导航到搜索/导入并回调清空，创建各自 ViewModel（播放器工厂读取 settingsRepository 的续播回退秒数并换算为毫秒传入，标签管理工厂注入 MediaRepository），并传递首页历史/收藏/网络媒体入口（网络媒体导航到 Routes.player(EXTERNAL_MEDIA_ID) 即 player/-1）、按当前语言经 Context 资源格式化的导入结果提示、设置与搜索入口、设置到标签管理与关于页、搜索结果/历史/收藏点击播放的跳转及收藏页返回媒体库跳转。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.navigation

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.liyifan.oneframe.AppDependencies
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.ImportSummary
import com.liyifan.oneframe.ui.about.AboutRoute
import com.liyifan.oneframe.ui.favorites.FavoritesRoute
import com.liyifan.oneframe.ui.favorites.FavoritesViewModel
import com.liyifan.oneframe.ui.folder.FolderRoute
import com.liyifan.oneframe.ui.folder.FolderViewModel
import com.liyifan.oneframe.ui.history.HistoryRoute
import com.liyifan.oneframe.ui.history.HistoryViewModel
import com.liyifan.oneframe.ui.home.HomeRoute
import com.liyifan.oneframe.ui.home.HomeViewModel
import com.liyifan.oneframe.ui.importflow.ImportRoute
import com.liyifan.oneframe.ui.importflow.ImportViewModel
import com.liyifan.oneframe.ui.player.EXTERNAL_MEDIA_ID
import com.liyifan.oneframe.ui.player.PlayerRoute
import com.liyifan.oneframe.ui.player.PlayerViewModel
import com.liyifan.oneframe.ui.search.SearchRoute
import com.liyifan.oneframe.ui.search.SearchViewModel
import com.liyifan.oneframe.ui.settings.SettingsRoute
import com.liyifan.oneframe.ui.tags.TagsRoute
import com.liyifan.oneframe.ui.tags.TagsViewModel

/** 强 ease-out 曲线：进入即时响应、落位轻缓（Emil Kowalski 动画法则）。 */
private val EaseOut = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

/** 静态 App Shortcuts 使用的自定义 action 常量，与 shortcuts.xml 及 AndroidManifest.xml 保持一致。 */
object ShortcutActions {
    const val SEARCH = "com.liyifan.oneframe.action.SEARCH"
    const val IMPORT = "com.liyifan.oneframe.action.IMPORT"
}

/** 静态快捷方式到应用内路由的映射。 */
enum class AppShortcut(val action: String, val route: String) {
    SEARCH(ShortcutActions.SEARCH, Routes.SEARCH),
    IMPORT(ShortcutActions.IMPORT, Routes.IMPORT);

    companion object {
        fun fromAction(action: String?): AppShortcut? =
            entries.firstOrNull { it.action == action }
    }
}

object Routes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val IMPORT = "import"
    const val HISTORY = "history"
    const val FAVORITES = "favorites"
    const val SETTINGS = "settings"
    const val TAGS = "tags"
    const val ABOUT = "about"
    const val FOLDER = "folder/{folderId}?path={path}"
    const val PLAYER = "player/{mediaId}"
    const val KEY_IMPORT_RESULT = "import_result"
    const val ARG_FOLDER_ID = "folderId"
    const val ARG_PATH = "path"
    const val ARG_MEDIA_ID = "mediaId"

    fun folder(folderId: Long, path: String): String =
        "folder/$folderId?path=${Uri.encode(path)}"

    fun player(mediaId: Long): String = "player/$mediaId"
}

@Composable
fun AppNavHost(
    dependencies: AppDependencies,
    pendingShortcut: AppShortcut? = null,
    onShortcutHandled: () -> Unit = {},
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val application = context.applicationContext as Application

    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
        enterTransition = {
            fadeIn(tween(180, easing = EaseOut)) +
                slideInVertically(tween(220, easing = EaseOut)) { it / 24 }
        },
        exitTransition = { fadeOut(tween(140, easing = EaseOut)) },
        popEnterTransition = { fadeIn(tween(180, easing = EaseOut)) },
        popExitTransition = {
            fadeOut(tween(140, easing = EaseOut)) +
                slideOutVertically(tween(200, easing = EaseOut)) { it / 24 }
        },
    ) {
        composable(Routes.HOME) { backStackEntry ->
            val importResultMessage by backStackEntry.savedStateHandle
                .getStateFlow<String?>(Routes.KEY_IMPORT_RESULT, null)
                .collectAsStateWithLifecycle()
            HomeRoute(
                viewModel = viewModel(
                    factory = HomeViewModel.factory(dependencies.repository),
                ),
                importResultMessage = importResultMessage,
                onImportResultMessageShown = {
                    backStackEntry.savedStateHandle[Routes.KEY_IMPORT_RESULT] = null
                },
                onImportClick = { navController.navigate(Routes.IMPORT) },
                onSettingsClick = { navController.navigate(Routes.SETTINGS) },
                onSearchClick = { navController.navigate(Routes.SEARCH) },
                onHistoryClick = { navController.navigate(Routes.HISTORY) },
                onFavoritesClick = { navController.navigate(Routes.FAVORITES) },
                onFolderClick = { folderId ->
                    navController.navigate(Routes.folder(folderId, ""))
                },
                onPlayItem = { mediaId ->
                    navController.navigate(Routes.player(mediaId))
                },
                onOpenNetworkMedia = {
                    navController.navigate(Routes.player(EXTERNAL_MEDIA_ID))
                },
            )
        }

        composable(Routes.SEARCH) {
            SearchRoute(
                viewModel = viewModel(
                    factory = SearchViewModel.factory(dependencies.repository, application),
                ),
                onBack = { navController.popBackStack() },
                onPlayItem = { mediaId ->
                    navController.navigate(Routes.player(mediaId))
                },
            )
        }

        composable(Routes.HISTORY) {
            HistoryRoute(
                viewModel = viewModel(
                    factory = HistoryViewModel.factory(dependencies.repository),
                ),
                onBack = { navController.popBackStack() },
                onPlayItem = { mediaId ->
                    navController.navigate(Routes.player(mediaId))
                },
                onBrowseLibrary = {
                    if (!navController.popBackStack(Routes.HOME, inclusive = false)) {
                        navController.navigate(Routes.HOME) {
                            launchSingleTop = true
                        }
                    }
                },
            )
        }

        composable(Routes.FAVORITES) {
            FavoritesRoute(
                viewModel = viewModel(
                    factory = FavoritesViewModel.factory(dependencies.repository),
                ),
                onBack = { navController.popBackStack() },
                onPlayItem = { mediaId ->
                    navController.navigate(Routes.player(mediaId))
                },
                onBrowseLibrary = {
                    if (!navController.popBackStack(Routes.HOME, inclusive = false)) {
                        navController.navigate(Routes.HOME) {
                            launchSingleTop = true
                        }
                    }
                },
            )
        }

        composable(Routes.SETTINGS) {
            SettingsRoute(
                onBack = { navController.popBackStack() },
                onAboutClick = { navController.navigate(Routes.ABOUT) },
                onTagsClick = { navController.navigate(Routes.TAGS) },
            )
        }

        composable(Routes.TAGS) {
            TagsRoute(
                viewModel = viewModel(
                    factory = TagsViewModel.factory(dependencies.repository),
                ),
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.ABOUT) {
            AboutRoute(onBack = { navController.popBackStack() })
        }

        composable(Routes.IMPORT) {
            ImportRoute(
                viewModel = viewModel(
                    factory = ImportViewModel.factory(
                        application = application,
                        repository = dependencies.repository,
                    ),
                ),
                onBack = { navController.popBackStack() },
                onImported = { summary ->
                    navController.previousBackStackEntry?.savedStateHandle?.set(
                        Routes.KEY_IMPORT_RESULT,
                        formatImportResult(context, summary),
                    )
                    navController.popBackStack()
                },
            )
        }

        composable(
            route = Routes.FOLDER,
            arguments = listOf(
                navArgument(Routes.ARG_FOLDER_ID) { type = NavType.LongType },
                navArgument(Routes.ARG_PATH) {
                    type = NavType.StringType
                    defaultValue = ""
                },
            ),
        ) { backStackEntry ->
            val folderId = backStackEntry.arguments?.getLong(Routes.ARG_FOLDER_ID) ?: 0L
            val initialPath = backStackEntry.arguments?.getString(Routes.ARG_PATH).orEmpty()
            FolderRoute(
                viewModel = viewModel(
                    factory = FolderViewModel.factory(
                        repository = dependencies.repository,
                        folderId = folderId,
                        initialPath = initialPath,
                    ),
                ),
                onBack = { navController.popBackStack() },
                onItemClick = { mediaId ->
                    navController.navigate(Routes.player(mediaId))
                },
            )
        }

        composable(
            route = Routes.PLAYER,
            arguments = listOf(navArgument(Routes.ARG_MEDIA_ID) { type = NavType.LongType }),
        ) { backStackEntry ->
            val mediaId = backStackEntry.arguments?.getLong(Routes.ARG_MEDIA_ID) ?: 0L
            val settings by dependencies.settingsRepository.settings.collectAsStateWithLifecycle()
            PlayerRoute(
                viewModel = viewModel(
                    key = "player-$mediaId",
                    factory = PlayerViewModel.factory(
                        repository = dependencies.repository,
                        mediaId = mediaId,
                        resumeRewindMs = settings.resumeRewindSeconds * 1000L,
                    ),
                ),
                onBack = { navController.popBackStack() },
                onOpenDirectory = { folderId, path ->
                    navController.navigate(Routes.folder(folderId, path))
                },
            )
        }
    }

    LaunchedEffect(pendingShortcut) {
        if (pendingShortcut != null) {
            navController.navigate(pendingShortcut.route) {
                launchSingleTop = true
            }
            onShortcutHandled()
        }
    }
}

private fun formatImportResult(context: Context, summary: ImportSummary): String {
    val folderPart = when {
        summary.foldersImported > 0 && summary.foldersReused > 0 -> context.getString(
            R.string.import_result_folders_imported_and_reused,
            summary.foldersImported,
            summary.foldersReused,
        )
        summary.foldersImported > 0 -> context.getString(
            R.string.import_result_folders_imported,
            summary.foldersImported,
        )
        summary.foldersReused > 0 -> context.getString(R.string.import_result_folders_reused)
        else -> return context.getString(R.string.import_result_no_media)
    }
    val filePart = when {
        summary.filesImported > 0 && summary.filesSkipped > 0 -> context.getString(
            R.string.import_result_file_imported_and_skipped,
            summary.filesImported,
            summary.filesSkipped,
        )
        summary.filesImported > 0 -> context.getString(
            R.string.import_result_file_imported,
            summary.filesImported,
        )
        summary.filesSkipped > 0 -> context.getString(
            R.string.import_result_file_skipped,
            summary.filesSkipped,
        )
        else -> return folderPart
    }
    return folderPart + context.getString(R.string.import_result_separator) + filePart
}
