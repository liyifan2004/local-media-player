/*
[INPUT]: 依赖 android.content.Context、android.provider.OpenableColumns、android.widget.Toast、android.net.Uri、androidx.navigation（compose 与 NavHostController）、androidx.lifecycle.viewmodel.compose、androidx.compose.runtime.LaunchedEffect、ui.platform.LocalContext、kotlinx.coroutines（CancellationException、Dispatchers、Flow.first 与 withContext）、R.string 的 import_result_*、shortcut_continue_empty、external_media_unsupported、deep_link_invalid 字符串资源；依赖 应用根包 AppDependencies 接口；依赖 ui.home、ui.search、ui.importflow、ui.folder、ui.player（EXTERNAL_MEDIA_ID、ExternalMediaHandoff、ExternalMediaItem、ExternalMediaRequest）、ui.about、ui.history、ui.favorites、ui.tags 九个界面；依赖 domain.ImportSummary、ContinueWatchingPolicy、ResumeHistoryEntry、ExternalFilePolicy、DeepLinkPolicy 与 DeepLinkTarget
[OUTPUT]: 导出 AppNavHost 可组合函数、PendingExternalMedia 外部媒体意图载荷、PendingDeepLink 深链载荷、Routes 路由常量（含 search、history、favorites、tags 与 about 路由）、ShortcutActions 快捷 action 常量（search、import、continue_watching）与 AppShortcut 快捷方式枚举（route 仅搜索/导入有值，continue_watching 走播放历史）
[POS]: ui/navigation 的导航唯一入口。MainActivity 调用它并传入 pendingShortcut、pendingExternalMedia 与 pendingDeepLink；它负责装配首页、搜索、播放历史、收藏聚合页、设置、标签管理、关于、导入文件夹、目录浏览、播放器十二屏与转场（220ms 强 ease-out 进入、140ms 退出），非播放路由统一应用 TV 过扫描安全边距（32dp 横向 / 24dp 纵向，手机为 0），播放路由保留内部边距；消费 pendingShortcut 导航到搜索/导入；continue_watching 读取 repository.observeHistory().first() 经 ContinueWatchingPolicy.latestResumable 选最近未看完媒体并导航到播放器（popUpTo 首页保留首页在栈底），无记录时回到首页并 Toast shortcut_continue_empty，处理结束回调清空；消费 pendingExternalMedia 时按顺序解析全部受支持 URI，在 IO 协程逐个查询 ContentResolver 的 displayName 与 MIME，经 ExternalFilePolicy（传入本地化回退标题）生成标题与媒体类型后整队列写入 ExternalMediaHandoff（startIndex=0），全部无效时 Toast external_media_unsupported，再以 popUpTo 首页导航到 Routes.player(EXTERNAL_MEDIA_ID) 重建播放页消费新交接，并 Toast external_media_no_progress 告知外部媒体为临时播放不保存进度，处理结束回调清空；消费 pendingDeepLink 时经 DeepLinkPolicy.parseDeepLink 解析为 Player/Folder，无效时 Toast deep_link_invalid，有效时若当前已在播放器/目录页先出栈，再以 popUpTo 首页导航到 Routes.player 或 Routes.folder（路径经 encodeFolderPath 编码），处理结束回调清空；创建各自 ViewModel（播放器工厂读取 settingsRepository 的续播回退秒数并换算为毫秒传入，标签管理工厂注入 MediaRepository），并传递首页历史/收藏/网络媒体入口（网络媒体导航到 Routes.player(EXTERNAL_MEDIA_ID) 即 player/-1）、按当前语言经 Context 资源格式化的导入结果提示、设置与搜索入口、设置到标签管理与关于页、搜索结果/历史/收藏点击播放的跳转及收藏页返回媒体库跳转。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.navigation

import android.app.Application
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.liyifan.oneframe.AppDependencies
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.ContinueWatchingPolicy
import com.liyifan.oneframe.domain.DeepLinkPolicy
import com.liyifan.oneframe.domain.DeepLinkTarget
import com.liyifan.oneframe.domain.ExternalFilePolicy
import com.liyifan.oneframe.domain.ImportSummary
import com.liyifan.oneframe.domain.ResumeHistoryEntry
import com.liyifan.oneframe.ui.about.AboutRoute
import com.liyifan.oneframe.ui.components.rememberTelevisionOverscanHorizontal
import com.liyifan.oneframe.ui.components.rememberTelevisionOverscanVertical
import com.liyifan.oneframe.ui.favorites.FavoritesRoute
import com.liyifan.oneframe.ui.favorites.FavoritesViewModel
import com.liyifan.oneframe.ui.folder.FolderRoute
import com.liyifan.oneframe.ui.folder.FolderViewModel
import com.liyifan.oneframe.ui.hidden.HiddenMediaRoute
import com.liyifan.oneframe.ui.history.HistoryRoute
import com.liyifan.oneframe.ui.history.HistoryViewModel
import com.liyifan.oneframe.ui.home.HomeRoute
import com.liyifan.oneframe.ui.home.HomeViewModel
import com.liyifan.oneframe.ui.importflow.ImportRoute
import com.liyifan.oneframe.ui.importflow.ImportViewModel
import com.liyifan.oneframe.ui.player.EXTERNAL_MEDIA_ID
import com.liyifan.oneframe.ui.player.ExternalMediaHandoff
import com.liyifan.oneframe.ui.player.ExternalMediaItem
import com.liyifan.oneframe.ui.player.ExternalMediaRequest
import com.liyifan.oneframe.ui.player.PlayerRoute
import com.liyifan.oneframe.ui.player.PlayerViewModel
import com.liyifan.oneframe.ui.search.SearchRoute
import com.liyifan.oneframe.ui.search.SearchViewModel
import com.liyifan.oneframe.ui.settings.SettingsRoute
import com.liyifan.oneframe.ui.tags.TagsRoute
import com.liyifan.oneframe.ui.tags.TagsViewModel
import kotlinx.coroutines.CancellationException
import com.liyifan.oneframe.ui.theme.MotionDuration
import com.liyifan.oneframe.ui.theme.MotionEasing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.Locale

/** 静态 App Shortcuts 使用的自定义 action 常量，与 shortcuts.xml 及 AndroidManifest.xml 保持一致。 */
object ShortcutActions {
    const val SEARCH = "com.liyifan.oneframe.action.SEARCH"
    const val IMPORT = "com.liyifan.oneframe.action.IMPORT"
    const val CONTINUE_WATCHING = "com.liyifan.oneframe.action.CONTINUE_WATCHING"
}

/** 静态快捷方式到应用内路由的映射；continue_watching 的目标由播放历史动态决定，route 为 null。 */
enum class AppShortcut(val action: String, val route: String?) {
    SEARCH(ShortcutActions.SEARCH, Routes.SEARCH),
    IMPORT(ShortcutActions.IMPORT, Routes.IMPORT),
    CONTINUE_WATCHING(ShortcutActions.CONTINUE_WATCHING, null);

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
    const val HIDDEN = "hidden"
    const val ABOUT = "about"
    const val FOLDER = "folder/{folderId}?path={path}"
    const val PLAYER = "player/{mediaId}"
    const val KEY_IMPORT_RESULT = "import_result"
    const val ARG_FOLDER_ID = "folderId"
    const val ARG_PATH = "path"
    const val ARG_MEDIA_ID = "mediaId"

    fun folder(folderId: Long, path: String): String =
        "folder/$folderId?path=${DeepLinkPolicy.encodeFolderPath(path)}"

    fun player(mediaId: Long): String = "player/$mediaId"
}

/**
 * MainActivity 从 ACTION_VIEW / ACTION_SEND / ACTION_SEND_MULTIPLE 解析出的一次性外部媒体请求。
 * uris 按 Intent 原顺序保存全部受支持 URI；requestId 让重复分享同一 URI 也触发新的消费。
 */
data class PendingExternalMedia(
    val uris: List<String>,
    val mimeType: String?,
    val requestId: Long,
)

/** MainActivity 从 ACTION_VIEW 的 oneframe:// URI 提取的一次性深链请求；requestId 让重复链接也重新消费。 */
data class PendingDeepLink(
    val raw: String,
    val requestId: Long,
)

@Composable
fun AppNavHost(
    dependencies: AppDependencies,
    pendingShortcut: AppShortcut? = null,
    onShortcutHandled: () -> Unit = {},
    pendingExternalMedia: PendingExternalMedia? = null,
    onExternalMediaHandled: () -> Unit = {},
    pendingDeepLink: PendingDeepLink? = null,
    onDeepLinkHandled: () -> Unit = {},
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val application = context.applicationContext as Application
    val rtlSign = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val isPlayerRoute = currentBackStackEntry?.destination?.route == Routes.PLAYER
    val tvOverscanHorizontal = rememberTelevisionOverscanHorizontal()
    val tvOverscanVertical = rememberTelevisionOverscanVertical()

    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (isPlayerRoute) {
                    Modifier
                } else {
                    Modifier.padding(horizontal = tvOverscanHorizontal, vertical = tvOverscanVertical)
                },
            ),
        enterTransition = {
            fadeIn(tween(MotionDuration.Comfortable, easing = MotionEasing.Emphasized)) +
                slideInHorizontally(tween(MotionDuration.Entrance, easing = MotionEasing.Emphasized)) { rtlSign * it / 12 }
        },
        exitTransition = {
            fadeOut(tween(MotionDuration.Standard, easing = MotionEasing.Emphasized)) +
                slideOutHorizontally(tween(MotionDuration.Fast, easing = MotionEasing.Emphasized)) { -rtlSign * it / 24 }
        },
        popEnterTransition = {
            fadeIn(tween(MotionDuration.Comfortable, easing = MotionEasing.Emphasized)) +
                slideInHorizontally(tween(MotionDuration.Entrance, easing = MotionEasing.Emphasized)) { -rtlSign * it / 12 }
        },
        popExitTransition = {
            fadeOut(tween(MotionDuration.Standard, easing = MotionEasing.Emphasized)) +
                slideOutHorizontally(tween(MotionDuration.Fast, easing = MotionEasing.Emphasized)) { rtlSign * it / 24 }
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
                onFolderClick = { folderId, path ->
                    navController.navigate(Routes.folder(folderId, path))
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
                onHiddenClick = { navController.navigate(Routes.HIDDEN) },
            )
        }

        composable(Routes.HIDDEN) {
            HiddenMediaRoute(onBack = { navController.popBackStack() })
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
            enterTransition = {
                fadeIn(tween(MotionDuration.Comfortable, easing = MotionEasing.Emphasized)) +
                    scaleIn(
                        tween(MotionDuration.Entrance, easing = MotionEasing.Emphasized),
                        initialScale = 0.92f,
                    )
            },
            exitTransition = {
                fadeOut(tween(MotionDuration.Fast, easing = MotionEasing.Emphasized)) +
                    scaleOut(
                        tween(MotionDuration.Fast, easing = MotionEasing.Emphasized),
                        targetScale = 0.96f,
                    )
            },
            popEnterTransition = {
                fadeIn(tween(MotionDuration.Comfortable, easing = MotionEasing.Emphasized)) +
                    scaleIn(
                        tween(MotionDuration.Entrance, easing = MotionEasing.Emphasized),
                        initialScale = 0.96f,
                    )
            },
            popExitTransition = {
                fadeOut(tween(MotionDuration.Fast, easing = MotionEasing.Emphasized)) +
                    scaleOut(
                        tween(MotionDuration.Entrance, easing = MotionEasing.Emphasized),
                        targetScale = 0.92f,
                    )
            },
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
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
            )
        }
    }

    LaunchedEffect(pendingShortcut) {
        val shortcut = pendingShortcut ?: return@LaunchedEffect
        if (shortcut == AppShortcut.CONTINUE_WATCHING) {
            openContinueWatchingShortcut(
                dependencies = dependencies,
                navController = navController,
                context = context,
            )
        } else {
            shortcut.route?.let { route ->
                navController.navigate(route) {
                    launchSingleTop = true
                }
            }
        }
        onShortcutHandled()
    }

    LaunchedEffect(pendingExternalMedia) {
        val pending = pendingExternalMedia ?: return@LaunchedEffect
        openIncomingExternalMedia(
            pending = pending,
            context = context,
            navController = navController,
        )
        onExternalMediaHandled()
    }

    LaunchedEffect(pendingDeepLink) {
        val pending = pendingDeepLink ?: return@LaunchedEffect
        openDeepLink(
            pending = pending,
            context = context,
            navController = navController,
        )
        onDeepLinkHandled()
    }
}

/** 解析应用内深链并导航：Player 直达播放器，Folder 带可选相对路径直达目录页；无效链接 Toast 提示。 */
private fun openDeepLink(
    pending: PendingDeepLink,
    context: Context,
    navController: NavHostController,
) {
    val target = DeepLinkPolicy.parseDeepLink(pending.raw)
    if (target == null) {
        Toast.makeText(context, R.string.deep_link_invalid, Toast.LENGTH_SHORT).show()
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

/** 解析外部媒体意图：后台按顺序查询每个 URI 的 displayName 与 MIME，整队列写入一次性交接后重建播放页消费。 */
private suspend fun openIncomingExternalMedia(
    pending: PendingExternalMedia,
    context: Context,
    navController: NavHostController,
) {
    val supportedUris = ExternalFilePolicy.supportedIncomingUris(pending.uris)
    if (supportedUris.isEmpty()) {
        Toast.makeText(context, R.string.external_media_unsupported, Toast.LENGTH_SHORT).show()
        return
    }
    val items = withContext(Dispatchers.IO) {
        supportedUris.mapNotNull { uriString ->
            runCatching { resolveExternalMediaItem(context, pending.mimeType, uriString) }.getOrNull()
        }
    }
    if (items.isEmpty()) {
        Toast.makeText(context, R.string.external_media_unsupported, Toast.LENGTH_SHORT).show()
        return
    }
    ExternalMediaHandoff.set(
        ExternalMediaRequest(
            items = items,
            startIndex = 0,
        ),
    )
    // 当前已在播放页时先出栈，再 popUpTo 首页导航，确保新建 ViewModel 消费本次交接。
    if (navController.currentDestination?.route == Routes.PLAYER) {
        navController.popBackStack()
    }
    navController.navigate(Routes.player(EXTERNAL_MEDIA_ID)) {
        popUpTo(Routes.HOME) { inclusive = false }
    }
    Toast.makeText(context, R.string.external_media_no_progress, Toast.LENGTH_LONG).show()
}

private fun resolveExternalMediaItem(
    context: Context,
    pendingMimeType: String?,
    uriString: String,
): ExternalMediaItem {
    val uri = Uri.parse(uriString)
    val displayName = queryDisplayName(context, uri)
    val resolverMime = queryMimeType(context, uri)
    val mimeType = resolverMime?.takeIf { it.isNotBlank() && !isGenericMimeType(it) }
        ?: pendingMimeType?.takeIf { it.isNotBlank() }
        ?: resolverMime
    val mediaType = ExternalFilePolicy.mediaTypeFromMime(
        mimeType = mimeType,
        fallbackTitle = displayName,
        uri = uriString,
    )
    val title = ExternalFilePolicy.displayTitleFromUri(
        uriString = uriString,
        displayName = displayName,
        fallbackType = mediaType,
        fallbackTitle = context.getString(R.string.media_fallback_untitled),
        sharedFallbackTitle = context.getString(R.string.media_fallback_shared),
    )
    return ExternalMediaItem(
        uri = uriString,
        title = title,
        mediaType = mediaType,
    )
}

private fun queryDisplayName(context: Context, uri: Uri): String? = runCatching {
    context.contentResolver.query(
        uri,
        arrayOf(OpenableColumns.DISPLAY_NAME),
        null,
        null,
        null,
    )?.use { cursor ->
        if (!cursor.moveToFirst()) return@use null
        val columnIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (columnIndex >= 0) cursor.getString(columnIndex) else null
    }
}.getOrNull()

private fun queryMimeType(context: Context, uri: Uri): String? = runCatching {
    context.contentResolver.getType(uri)
}.getOrNull()

private fun isGenericMimeType(mimeType: String): Boolean {
    val normalized = mimeType
        .substringBefore(';')
        .trim()
        .lowercase(Locale.ROOT)
    return normalized.isEmpty() ||
        normalized == "application/octet-stream" ||
        normalized == "*/*"
}

/** 读取播放历史并打开最近未看完媒体；无记录时回到首页并提示，读取失败按无记录处理。 */
private suspend fun openContinueWatchingShortcut(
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
    if (!navController.popBackStack(Routes.HOME, inclusive = false)) {
        navController.navigate(Routes.HOME) {
            launchSingleTop = true
        }
    }
    Toast.makeText(context, R.string.shortcut_continue_empty, Toast.LENGTH_SHORT).show()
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
