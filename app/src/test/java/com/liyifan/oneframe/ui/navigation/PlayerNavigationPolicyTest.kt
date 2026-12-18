/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；依赖主源码 domain（DeepLinkTarget）与 ui/navigation（PlayerOpenDirectoryAction、resolvePlayerOpenDirectoryAction、PlayerTargetNavigationAction、resolvePlayerTargetNavigation、resolvePlayerNavigationPopUpTo、resolveShouldStopPlaybackForFolderDeepLink）
[OUTPUT]: 导出 PlayerNavigationPolicyTest（播放页打开目录 folderId+路径匹配复用/替换栈策略、播放器目标导航同目标保留/回退已有播放页决策、深链/外部媒体替换播放页保留 FOLDER 下层栈 popUpTo 规则、Folder 深链离开播放页前停播规则与进度落盘/停止引擎/停止前台服务结构门禁、AppNavHost 目录-播放器返回栈与 DeepLinkNavigator/ShortcutNavigator 复用结构门禁）
[POS]: test/ui/navigation 的导航栈纯规则与源码门禁测试；锁定「播放 A → 打开目录 → 播放 B → 退出」不重复目录、不复活旧播放页，同 folderId 不同子目录不复用旧目录条目，深链/外部媒体按完整返回栈（currentBackStack.value）判断保留目录下层栈与目录深链停播，以及继续观看快捷方式复用同目标播放器深链逻辑避免重建丢失队列状态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.navigation

import com.liyifan.oneframe.domain.DeepLinkTarget
import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerNavigationPolicyTest {
    private val navigationSource: (String) -> String = { fileName ->
        val workingDir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        val mainJavaDir = KotlinSourceScanner.resolveMainJavaDir(workingDir)
        val file = File(mainJavaDir, "com/liyifan/oneframe/ui/navigation/$fileName")
        assertTrue("找不到 $fileName", file.isFile)
        KotlinSourceScanner.maskNonCode(file.readText(Charsets.UTF_8))
    }
    private val appNavHostSource: String by lazy { navigationSource("AppNavHost.kt") }

    @Test
    fun openDirectoryPopsBackToMatchingFolderOrReplacesPlayer() {
        assertEquals(
            PlayerOpenDirectoryAction.POP_TO_EXISTING_FOLDER,
            resolvePlayerOpenDirectoryAction(existingFolderId = 7L, targetFolderId = 7L),
        )
        assertEquals(
            PlayerOpenDirectoryAction.REPLACE_PLAYER_WITH_FOLDER,
            resolvePlayerOpenDirectoryAction(existingFolderId = null, targetFolderId = 7L),
        )
        assertEquals(
            PlayerOpenDirectoryAction.REPLACE_PLAYER_WITH_FOLDER,
            resolvePlayerOpenDirectoryAction(existingFolderId = 3L, targetFolderId = 7L),
        )
        assertEquals(
            PlayerOpenDirectoryAction.POP_TO_EXISTING_FOLDER,
            resolvePlayerOpenDirectoryAction(
                existingFolderId = 7L,
                targetFolderId = 7L,
                existingPath = "Season/Extras",
                targetPath = "/Season/Extras/",
            ),
        )
        assertEquals(
            PlayerOpenDirectoryAction.REPLACE_PLAYER_WITH_FOLDER,
            resolvePlayerOpenDirectoryAction(
                existingFolderId = 7L,
                targetFolderId = 7L,
                existingPath = "Season",
                targetPath = "Season/Extras",
            ),
        )
        assertEquals(
            PlayerOpenDirectoryAction.REPLACE_PLAYER_WITH_FOLDER,
            resolvePlayerOpenDirectoryAction(
                existingFolderId = 7L,
                targetFolderId = 7L,
                existingPath = "Season",
                targetPath = "",
            ),
        )
    }

    @Test
    fun playerOpenDirectoryReusesExistingFolderOrReplacesPlayerEntry() {
        assertTrue(
            "播放页打开目录必须委托 openFolderFromPlayer",
            appNavHostSource.contains("openFolderFromPlayer(navController, folderId, path)"),
        )
        assertTrue(
            "命中已有目录时必须 popBackStack 复用目录条目，避免重复入栈",
            appNavHostSource.contains("navController.popBackStack(Routes.FOLDER, inclusive = false)"),
        )
        assertTrue(
            "必须读取上一目录条目 savedStateHandle 的当前路径参与匹配",
            appNavHostSource.contains("previous.savedStateHandle") &&
                appNavHostSource.contains("FOLDER_STATE_CURRENT_PATH") &&
                appNavHostSource.contains("existingPath != null") &&
                appNavHostSource.contains("existingPath = existingPath") &&
                appNavHostSource.contains("targetPath = path"),
        )
        assertTrue(
            "同 folderId 不同子目录或不同文件夹时必须连同旧目录与播放页替换，避免重复目录条目",
            appNavHostSource.contains("popUpTo(Routes.FOLDER) { inclusive = true }"),
        )
        assertTrue(
            "无已有目录时必须以 popUpTo PLAYER inclusive 用目录替换当前播放页",
            appNavHostSource.contains("popUpTo(Routes.PLAYER) { inclusive = true }"),
        )
        assertTrue(
            "播放页打开目录只允许经统一助手导航目录",
            appNavHostSource.contains("navController.navigate(Routes.folder(folderId, path)) {"),
        )
    }

    @Test
    fun folderPlayKeepsFolderEntryForBackNavigation() {
        assertTrue(
            "目录进入播放页必须委托 openPlayerFromFolder",
            appNavHostSource.contains("openPlayerFromFolder(navController, mediaId)"),
        )
        assertTrue(
            "目录进入播放页保留目录条目，退出播放页后先回到目录",
            appNavHostSource.contains("popUpTo(Routes.FOLDER) { inclusive = false }"),
        )
    }

    @Test
    fun playerTargetNavigationKeepsSameTargetAndPopsToExistingPlayer() {
        assertEquals(
            PlayerTargetNavigationAction.IGNORE,
            resolvePlayerTargetNavigation(
                currentRoute = Routes.PLAYER,
                currentRouteMediaId = 10L,
                currentEngineMediaId = 20L,
                targetMediaId = 10L,
            ),
        )
        assertEquals(
            PlayerTargetNavigationAction.IGNORE,
            resolvePlayerTargetNavigation(
                currentRoute = Routes.PLAYER,
                currentRouteMediaId = 10L,
                currentEngineMediaId = 20L,
                targetMediaId = 20L,
            ),
        )
        assertEquals(
            PlayerTargetNavigationAction.REPLACE_CURRENT_PLAYER,
            resolvePlayerTargetNavigation(
                currentRoute = Routes.PLAYER,
                currentRouteMediaId = 10L,
                currentEngineMediaId = 20L,
                targetMediaId = 30L,
            ),
        )
        assertEquals(
            PlayerTargetNavigationAction.POP_TO_EXISTING_PLAYER,
            resolvePlayerTargetNavigation(
                currentRoute = Routes.HOME,
                currentRouteMediaId = null,
                currentEngineMediaId = 20L,
                targetMediaId = 20L,
            ),
        )
        assertEquals(
            PlayerTargetNavigationAction.NAVIGATE_NEW,
            resolvePlayerTargetNavigation(
                currentRoute = Routes.HOME,
                currentRouteMediaId = null,
                currentEngineMediaId = 20L,
                targetMediaId = 30L,
            ),
        )
        assertEquals(
            PlayerTargetNavigationAction.NAVIGATE_NEW,
            resolvePlayerTargetNavigation(
                currentRoute = null,
                currentRouteMediaId = null,
                currentEngineMediaId = null,
                targetMediaId = 30L,
            ),
        )
    }

    @Test
    fun playerNavigationPreservesFolderEntryInBackStack() {
        assertEquals(
            "返回栈含目录时必须保留目录下层栈",
            Routes.FOLDER,
            resolvePlayerNavigationPopUpTo(listOf(Routes.HOME, Routes.FOLDER, Routes.PLAYER)),
        )
        assertEquals(
            "仅目录与播放页时保留目录",
            Routes.FOLDER,
            resolvePlayerNavigationPopUpTo(listOf(Routes.FOLDER, Routes.PLAYER)),
        )
        assertEquals(
            "返回栈无目录时回退首页",
            Routes.HOME,
            resolvePlayerNavigationPopUpTo(listOf(Routes.HOME, Routes.PLAYER)),
        )
        assertEquals(
            "搜索页等中间页仍 popUpTo 首页",
            Routes.HOME,
            resolvePlayerNavigationPopUpTo(listOf(Routes.HOME, Routes.SEARCH, Routes.PLAYER)),
        )
        val navigation = navigationSource("DeepLinkNavigator.kt")
        assertTrue(
            "播放器目标导航必须经 resolvePlayerNavigationPopUpTo 决定 popUpTo 目标，不得再硬编码 popUpTo(HOME) 清空目录",
            navigation.contains("resolvePlayerNavigationPopUpTo(") &&
                navigation.contains("popUpTo(resolvePlayerNavigationPopUpTo(backStackRoutes))") &&
                !Regex("""navController\.navigate\(Routes\.player\([^)]*\)\)\s*\{\s*popUpTo\(Routes\.HOME\)""")
                    .containsMatchIn(navigation),
        )
        assertTrue(
            "播放器导航必须读取完整返回栈（currentBackStack.value）而非只看 previous/current 两条",
            navigation.contains("navController.currentBackStack.value") &&
                navigation.contains("val backStackRoutes = resolveBackStackRoutes(navController)") &&
                !navigation.contains("navController.previousBackStackEntry?.destination?.route"),
        )
        assertTrue(
            "替换当前播放页必须 popBackStack 后经保留目录的导航助手重建播放页",
            navigation.contains("PlayerTargetNavigationAction.REPLACE_CURRENT_PLAYER -> navController.popBackStack()") &&
                navigation.contains("navigateToPlayerPreservingFolder(navController, targetMediaId)"),
        )
        val externalResolver = navigationSource("ExternalMediaResolver.kt")
        assertTrue(
            "外部媒体替换播放页必须经 navigateToPlayerPreservingFolder 保留目录下层栈",
            externalResolver.contains("navigateToPlayerPreservingFolder(navController, EXTERNAL_MEDIA_ID)") &&
                !externalResolver.contains("popUpTo(Routes.HOME)"),
        )
    }

    @Test
    fun folderDeepLinkStopsOrphanPlaybackBeforeLeavingPlayer() {
        val folderTarget = DeepLinkTarget.Folder(folderId = 5L)
        assertTrue(
            "返回栈任意位置存在播放页时 Folder 深链必须先停播",
            resolveShouldStopPlaybackForFolderDeepLink(listOf(Routes.HOME, Routes.PLAYER), folderTarget),
        )
        assertTrue(
            "目录与播放页同时在栈内时同样先停播",
            resolveShouldStopPlaybackForFolderDeepLink(listOf(Routes.HOME, Routes.FOLDER, Routes.PLAYER), folderTarget),
        )
        assertFalse(
            "返回栈不含播放页进入目录深链不得触发停播",
            resolveShouldStopPlaybackForFolderDeepLink(listOf(Routes.HOME, Routes.FOLDER), folderTarget),
        )
        assertFalse(resolveShouldStopPlaybackForFolderDeepLink(listOf(Routes.HOME), folderTarget))
        assertFalse(resolveShouldStopPlaybackForFolderDeepLink(emptyList(), folderTarget))
        assertFalse(
            "非目录目标不得触发目录深链停播",
            resolveShouldStopPlaybackForFolderDeepLink(listOf(Routes.PLAYER), DeepLinkTarget.Player(1L)),
        )
        assertFalse(
            "PlayerSession 目标不得触发目录深链停播",
            resolveShouldStopPlaybackForFolderDeepLink(listOf(Routes.PLAYER), DeepLinkTarget.PlayerSession),
        )

        val navigation = navigationSource("DeepLinkNavigator.kt")
        val folderBranchStart = navigation.indexOf("is DeepLinkTarget.Folder ->")
        val folderBranchEnd = navigation.indexOf("DeepLinkTarget.PlayerSession ->", folderBranchStart)
        assertTrue("应找到 Folder 深链分支", folderBranchStart >= 0 && folderBranchEnd > folderBranchStart)
        val folderBranch = navigation.substring(folderBranchStart, folderBranchEnd)
        assertTrue(
            "Folder 深链离开播放页前必须按完整返回栈停播规则调用停播回调再导航",
            navigation.contains("resolveShouldStopPlaybackForFolderDeepLink(backStackRoutes, target)") &&
                navigation.contains("shouldStopPlaybackWhenLeavingPlayer(PlayerLeaveReason.OPEN_DIRECTORY)") &&
                navigation.contains("val backStackRoutes = resolveBackStackRoutes(navController)") &&
                folderBranch.indexOf("stopPlaybackBeforeFolder?.invoke()") in
                0 until folderBranch.indexOf("navController.navigate(Routes.folder("),
        )
        assertTrue(
            "AppNavHost 必须把真实停播实现作为 stopPlaybackBeforeFolder 传入 openDeepLink",
            appNavHostSource.contains("stopPlaybackBeforeFolder = {") &&
                appNavHostSource.contains("stopPlaybackForFolderDeepLink("),
        )
        val stopHelperStart = appNavHostSource.indexOf("internal fun stopPlaybackForFolderDeepLink(")
        assertTrue("AppNavHost 必须提供 stopPlaybackForFolderDeepLink", stopHelperStart >= 0)
        val stopHelper = appNavHostSource.substring(stopHelperStart)
        assertTrue(
            "停播实现必须按 shouldPersistImmediately 落盘进度并清理睡眠定时会话",
            stopHelper.contains("PlaybackResumePolicy.shouldPersistImmediately(") &&
                stopHelper.contains("PlaybackResumePolicy.persistablePositionMs(") &&
                stopHelper.contains("saveProgressInBackground(") &&
                stopHelper.contains("PlaybackSessionHolder.clearSleepTimerSession()"),
        )
        assertTrue(
            "停播实现必须停止引擎与前台播放服务",
            stopHelper.contains("engine.stopAndClear()") &&
                stopHelper.contains("PlaybackService.stop(context)"),
        )
    }

    @Test
    fun continueWatchingShortcutReusesDeepLinkPlayerNavigation() {
        val navigation = navigationSource("DeepLinkNavigator.kt")
        val shortcut = navigationSource("ShortcutNavigator.kt")
        assertTrue(
            "DeepLinkNavigator 必须暴露统一播放器目标导航并保留已有播放页 popBackStack 复用",
            navigation.contains("internal fun navigateToPlayerTarget(") &&
                navigation.contains("navController.popBackStack(Routes.PLAYER, inclusive = false)") &&
                navigation.contains("resolvePlayerTargetNavigation("),
        )
        assertTrue(
            "继续观看快捷方式必须复用 navigateToPlayerTarget 并传入引擎当前媒体 id",
            shortcut.contains("navigateToPlayerTarget(") &&
                shortcut.contains("resolveObservedEngineMediaId(navController, dependencies)"),
        )
        assertFalse(
            "继续观看快捷方式不得绕过同目标策略直接 navigate 播放器",
            shortcut.contains("navController.navigate(Routes.player(targetId))"),
        )
        assertTrue(
            "引擎当前媒体 id 读取助手必须在导航包内可复用",
            appNavHostSource.contains("internal fun resolveObservedEngineMediaId("),
        )
    }
}
