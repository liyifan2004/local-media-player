/*
[INPUT]: 依赖 androidx.activity.ComponentActivity、enableEdgeToEdge、CompositionLocalProvider、SideEffect、androidx.compose.foundation.isSystemInDarkTheme、androidx.compose.foundation.layout、lifecycle-runtime-compose、androidx.lifecycle.lifecycleScope、androidx.core.view.WindowCompat、android.content.Intent、android.content.pm.PackageManager、android.net.Uri、android.os.Build、android.os.Bundle、android.widget.Toast、android.app.PictureInPictureParams、android.util.Rational、util.AppLog、kotlinx.coroutines（CancellationException、CoroutineScope、Dispatchers、SupervisorJob、flow.MutableStateFlow、flow.first、launch、withContext）、同包的 AppContainer、domain.AutoPipPolicy、domain.ExternalFilePolicy、domain.DeepLinkPolicy、domain.DynamicShortcutEntry、ui.navigation（AppNavHost、AppShortcut、PendingExternalMedia、PendingDeepLink、DynamicShortcutUpdater）、ui.player.PipModeState、ui.player.MAX_EXTERNAL_MEDIA_ITEMS、ui.components.LocalThumbnailStore、playback.LocalPlaybackEngine、ui.settings（LocalAppSettingsRepository、LocalMediaRepository）、ui.update（LocalUpdateManager、UpdateLifecycleEffect、UpdatePromptHost）、ui.theme（OneFrameTheme、toPalette）、widget.ContinueWatchingWidgetProvider
[OUTPUT]: 导出 MainActivity（单 Activity 宿主）
[POS]: 应用唯一 Activity，不声明 android:configChanges，旋转/窗口尺寸/字体与深浅模式变化走系统标准重建。启动后以 Compose 承载全部界面：首页、搜索、播放历史、设置、关于、导入、目录浏览、播放器。订阅设置流并注入缩略图/播放引擎/设置仓库/媒体库仓库/更新管理器 CompositionLocal，按设置主题与跟随系统深浅解析的配对主题实时换肤并同步系统栏图标明暗与窗口底色，读取 settings.fontScale 经 OneFrameTheme 即时全局缩放字体（应用内设置不重启 Activity）；在 super.onCreate 前直接读取 app_settings 经 StartupThemePolicy 解析上次主题并 setTheme 对应启动窗口样式（九套背景色与状态栏图标明暗），启动时 enableEdgeToEdge 按设置与系统配置解析初始明暗，首帧 SideEffect 校正；通过 UpdateLifecycleEffect 单次触发前台检查与权限返回续装（onResume 不再重复调用），UpdatePromptHost 在更新下载完成后弹出一键更新提示；解析初始 Intent 与 onNewIntent 的静态快捷 action 写入 pendingShortcut StateFlow，交给 AppNavHost 导航并清空；ACTION_VIEW 且 scheme 为 oneframe（忽略大小写）时把原始 URI 写入 pendingDeepLink 并重置 Intent，交给 AppNavHost 解析播放器/目录深链；其余 ACTION_VIEW / ACTION_SEND / ACTION_SEND_MULTIPLE 携带的 URI（兼容 Parcelable 类型读取与 ClipData 回退），用 ExternalFilePolicy.supportedIncomingUris 按原顺序筛选全部受支持 URI 并截断至队列上限，写入 pendingExternalMedia 交给 AppNavHost 查询 displayName/MIME 并进入播放器，无有效 URI 时 Toast external_media_unsupported 并清空 Intent 避免重播；onSaveInstanceState 保存尚未消费的快捷方式/外部媒体/深链载荷与请求序号，onCreate 在 savedInstanceState 非空时恢复；重写 onPictureInPictureModeChanged 把画中画进出状态写入 PipModeState 供播放页隐藏控制层；重写 onUserLeaveHint，先校验系统支持 FEATURE_PICTURE_IN_PICTURE 且非 TV（UI_MODE_TYPE_TELEVISION、FEATURE_LEANBACK、FEATURE_TELEVISION），再在设置开启 autoPipEnabled、视频播放页活跃、正在播放且未在 PiP/未结束时按 PipModeState 最近视频宽高比自动进入画中画（runCatching 防崩溃）；onStop/onResume 在进程级 IO 作用域异步调用 ContinueWatchingWidgetProvider.updateAll 刷新桌面继续观看小组件，失败记录 AppLog；onResume 另经 lifecycleScope 在 IO 读取 repository.observeHistory().first() 映射为 DynamicShortcutEntry 交给 DynamicShortcutUpdater.update 刷新最多 3 个「继续观看」动态快捷方式（读取失败记录 AppLog 或取消时不写空列表，避免误清）。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe

import android.app.PictureInPictureParams
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.toArgb
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.liyifan.oneframe.domain.AutoPipPolicy
import com.liyifan.oneframe.domain.DeepLinkPolicy
import com.liyifan.oneframe.domain.DynamicShortcutEntry
import com.liyifan.oneframe.domain.ExternalFilePolicy
import com.liyifan.oneframe.domain.AppThemeId
import com.liyifan.oneframe.domain.SettingsCodec
import com.liyifan.oneframe.domain.StartupThemePolicy
import com.liyifan.oneframe.playback.LocalPlaybackEngine
import com.liyifan.oneframe.ui.settings.LocalAppSettingsRepository
import com.liyifan.oneframe.ui.settings.LocalMediaRepository
import com.liyifan.oneframe.ui.components.LocalThumbnailStore
import androidx.compose.ui.Modifier
import com.liyifan.oneframe.ui.navigation.AppNavHost
import com.liyifan.oneframe.ui.navigation.AppShortcut
import com.liyifan.oneframe.ui.navigation.DynamicShortcutUpdater
import com.liyifan.oneframe.ui.navigation.PendingDeepLink
import com.liyifan.oneframe.ui.navigation.PendingExternalMedia
import com.liyifan.oneframe.ui.player.MAX_EXTERNAL_MEDIA_ITEMS
import com.liyifan.oneframe.ui.player.PipModeState
import com.liyifan.oneframe.ui.theme.OneFrameTheme
import com.liyifan.oneframe.ui.theme.toPalette
import com.liyifan.oneframe.ui.update.LocalUpdateManager
import com.liyifan.oneframe.ui.update.UpdateLifecycleEffect
import com.liyifan.oneframe.ui.update.UpdatePromptHost
import com.liyifan.oneframe.ui.update.UpdateStatusBannerHost
import com.liyifan.oneframe.util.AppLog
import com.liyifan.oneframe.widget.ContinueWatchingWidgetProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private val pendingShortcut = MutableStateFlow<AppShortcut?>(null)
    private val pendingExternalMedia = MutableStateFlow<PendingExternalMedia?>(null)
    private var externalMediaRequestId = 0L
    private val pendingDeepLink = MutableStateFlow<PendingDeepLink?>(null)
    private var deepLinkRequestId = 0L

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration,
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        PipModeState.setInPip(isInPictureInPictureMode)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        AppShortcut.fromAction(intent.action)?.let { pendingShortcut.value = it }
        handleIncomingIntent(intent)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        pendingShortcut.value?.let { outState.putString(STATE_PENDING_SHORTCUT, it.name) }
        pendingExternalMedia.value?.let { pending ->
            outState.putStringArrayList(STATE_PENDING_EXTERNAL_URIS, ArrayList(pending.uris))
            outState.putString(STATE_PENDING_EXTERNAL_MIME, pending.mimeType)
            outState.putLong(STATE_PENDING_EXTERNAL_REQUEST_ID, pending.requestId)
        }
        pendingDeepLink.value?.let { pending ->
            outState.putString(STATE_PENDING_DEEP_LINK, pending.raw)
            outState.putLong(STATE_PENDING_DEEP_LINK_REQUEST_ID, pending.requestId)
        }
        outState.putLong(STATE_EXTERNAL_REQUEST_ID, externalMediaRequestId)
        outState.putLong(STATE_DEEP_LINK_REQUEST_ID, deepLinkRequestId)
        super.onSaveInstanceState(outState)
    }

    /** 配置重建或进程恢复后还原尚未消费的入口载荷与请求序号，避免深链/分享队列丢失。 */
    private fun restorePendingPayloads(savedInstanceState: Bundle) {
        externalMediaRequestId = savedInstanceState.getLong(STATE_EXTERNAL_REQUEST_ID, 0L)
        deepLinkRequestId = savedInstanceState.getLong(STATE_DEEP_LINK_REQUEST_ID, 0L)
        savedInstanceState.getString(STATE_PENDING_SHORTCUT)?.let { name ->
            AppShortcut.entries.firstOrNull { it.name == name }?.let { pendingShortcut.value = it }
        }
        val uris = savedInstanceState.getStringArrayList(STATE_PENDING_EXTERNAL_URIS)
        if (!uris.isNullOrEmpty()) {
            pendingExternalMedia.value = PendingExternalMedia(
                uris = uris,
                mimeType = savedInstanceState.getString(STATE_PENDING_EXTERNAL_MIME),
                requestId = savedInstanceState.getLong(STATE_PENDING_EXTERNAL_REQUEST_ID, 0L),
            )
        }
        savedInstanceState.getString(STATE_PENDING_DEEP_LINK)?.let { raw ->
            pendingDeepLink.value = PendingDeepLink(
                raw = raw,
                requestId = savedInstanceState.getLong(STATE_PENDING_DEEP_LINK_REQUEST_ID, 0L),
            )
        }
    }

    /** 先分流 oneframe:// 应用内深链，其余 VIEW/SEND 交给外部媒体流程；两条路径都重置 Intent 防重播。 */
    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.action == Intent.ACTION_VIEW &&
            intent.data?.scheme.equals(DeepLinkPolicy.SCHEME, ignoreCase = true)
        ) {
            val raw = intent.dataString ?: intent.data?.toString()
            setIntent(Intent(Intent.ACTION_MAIN))
            if (raw != null) {
                pendingDeepLink.value = PendingDeepLink(
                    raw = raw,
                    requestId = ++deepLinkRequestId,
                )
            }
            return
        }
        handleIncomingExternalMedia(intent)
    }

    private fun handleIncomingExternalMedia(intent: Intent?) {
        if (intent == null) return
        val action = intent.action ?: return
        if (action != Intent.ACTION_VIEW &&
            action != Intent.ACTION_SEND &&
            action != Intent.ACTION_SEND_MULTIPLE
        ) {
            return
        }
        val candidateUris: List<String> = when (action) {
            Intent.ACTION_VIEW -> listOfNotNull(
                intent.data ?: intent.clipData
                    ?.takeIf { it.itemCount > 0 }
                    ?.getItemAt(0)
                    ?.uri,
            ).map { it.toString() }

            Intent.ACTION_SEND -> extractSharedUris(intent, multiple = false).map { it.toString() }
            else -> extractSharedUris(intent, multiple = true).map { it.toString() }
        }
        val supportedUris = ExternalFilePolicy.supportedIncomingUris(candidateUris)
            .take(MAX_EXTERNAL_MEDIA_ITEMS)
        // 立即清空外部 Intent 的 action/data，避免配置重建或进程恢复时重复进入播放器。
        setIntent(Intent(Intent.ACTION_MAIN))
        if (supportedUris.isEmpty()) {
            Toast.makeText(this, R.string.external_media_unsupported, Toast.LENGTH_SHORT).show()
            return
        }
        val mimeType = intent.type?.takeIf { it.isNotBlank() }
            ?: intent.clipData?.description?.getMimeType(0)?.takeIf { it.isNotBlank() }
        pendingExternalMedia.value = PendingExternalMedia(
            uris = supportedUris,
            mimeType = mimeType,
            requestId = ++externalMediaRequestId,
        )
    }

    private fun extractSharedUris(intent: Intent, multiple: Boolean): List<Uri> {
        val direct = mutableListOf<Uri>()
        if (multiple) {
            direct += runCatching { extractParcelableUriList(intent) }.getOrDefault(emptyList<Uri>())
            if (direct.isEmpty()) {
                runCatching { extractParcelableUri(intent) }.getOrNull()?.let { direct += it }
            }
        } else {
            runCatching { extractParcelableUri(intent) }.getOrNull()?.let { direct += it }
            if (direct.isEmpty()) {
                direct += runCatching { extractParcelableUriList(intent) }.getOrDefault(emptyList<Uri>())
            }
        }
        if (direct.isNotEmpty()) return direct
        val clipData = intent.clipData ?: return emptyList()
        return buildList<Uri> {
            for (index in 0 until clipData.itemCount) {
                clipData.getItemAt(index)?.uri?.let { add(it) }
            }
        }
    }

    private fun extractParcelableUri(intent: Intent): Uri? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }

    private fun extractParcelableUriList(intent: Intent): List<Uri> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM).orEmpty()
        }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        maybeEnterAutoPip()
    }

    override fun onResume() {
        super.onResume()
        runCatching { PipModeState.setInPip(isInPictureInPictureMode) }
        refreshWidgetsAsync()
        refreshDynamicShortcuts()
    }

    override fun onDestroy() {
        runCatching { PipModeState.setInPip(false) }
        super.onDestroy()
    }

    /** 小组件刷新含 AppWidgetManager IPC，移到进程级 IO 作用域避免阻塞 onResume/onStop 主线程。 */
    private fun refreshWidgetsAsync() {
        widgetRefreshScope.launch {
            try {
                ContinueWatchingWidgetProvider.updateAll(applicationContext)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                AppLog.w(TAG, "刷新桌面继续观看小组件失败", error)
            }
        }
    }

    /** 读取播放历史刷新动态快捷方式；DB 读取失败或协程取消时不写入，避免误清已有快捷方式。 */
    private fun refreshDynamicShortcuts() {
        val container = (application as? OneFrameApplication)?.container ?: return
        lifecycleScope.launch {
            val entries: List<DynamicShortcutEntry>? = withContext(Dispatchers.IO) {
                try {
                    container.repository.observeHistory().first().map { item ->
                        DynamicShortcutEntry(
                            mediaId = item.id,
                            title = item.title,
                            fileName = item.fileName,
                            lastPlayedAtMs = item.lastPlayedAt,
                            positionMs = item.positionMs,
                            durationMs = item.durationMs,
                        )
                    }
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (error: Exception) {
                    AppLog.w(TAG, "读取播放历史刷新动态快捷方式失败", error)
                    null
                }
            }
            if (entries == null) return@launch
            DynamicShortcutUpdater.update(this@MainActivity, entries)
        }
    }

    override fun onStop() {
        super.onStop()
        refreshWidgetsAsync()
    }

    /** 自动画中画需要系统支持 PiP 且不是 TV 设备；无能力或 TV 直接跳过，避免触发失败异常。 */
    private fun supportsAutoPictureInPicture(): Boolean {
        val hasPipFeature = runCatching {
            packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
        }.getOrDefault(false)
        if (!hasPipFeature) return false
        val uiMode = resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK
        if (uiMode == Configuration.UI_MODE_TYPE_TELEVISION) return false
        val isLeanback = runCatching {
            packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
        }.getOrDefault(false)
        val isTelevision = runCatching {
            packageManager.hasSystemFeature(PackageManager.FEATURE_TELEVISION)
        }.getOrDefault(false)
        return !isLeanback && !isTelevision
    }

    private fun maybeEnterAutoPip() {
        if (!supportsAutoPictureInPicture()) return
        val container = (application as? OneFrameApplication)?.container ?: return
        val autoPipEnabled = runCatching {
            container.settingsRepository.settings.value.autoPipEnabled
        }.getOrDefault(false)
        val isPlaying = runCatching {
            container.playbackEngine.player.isPlaying
        }.getOrDefault(false)
        val shouldEnter = AutoPipPolicy.shouldEnterAutoPip(
            autoPipEnabled = autoPipEnabled,
            videoActive = PipModeState.videoActive.value,
            isPlaying = isPlaying,
            isInPip = isInPictureInPictureMode || PipModeState.isInPip.value,
            isFinishing = isFinishing,
        )
        if (!shouldEnter) return
        val ratio = PipModeState.videoAspectRatio.value
        runCatching {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(ratio.width, ratio.height))
                .build()
            enterPictureInPictureMode(params)
        }
    }

    /** 在 super.onCreate 前读取上次主题并应用对应启动窗口样式，避免冷启动首帧先闪默认浅色。 */
    private fun applyStartupTheme() {
        val prefs = runCatching {
            getSharedPreferences(SettingsCodec.PREFERENCES_NAME, MODE_PRIVATE)
        }.getOrNull()
        val storedKey = prefs?.let {
            runCatching { it.getString(SettingsCodec.KEY_THEME, null) }.getOrNull()
        }
        val followSystem = prefs?.let {
            runCatching {
                it.getBoolean(SettingsCodec.KEY_FOLLOW_SYSTEM_THEME, false)
            }.getOrDefault(false)
        } ?: false
        val systemDark = (resources.configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val resolved = StartupThemePolicy.resolve(storedKey, followSystem, systemDark)
        setTheme(resolved.startupThemeStyle())
    }

    private fun AppThemeId.startupThemeStyle(): Int = when (this) {
        AppThemeId.ZINC_LIGHT -> R.style.Theme_OneFrame_Splash_ZincLight
        AppThemeId.ZINC_DARK -> R.style.Theme_OneFrame_Splash_ZincDark
        AppThemeId.PAPER_CINNABAR -> R.style.Theme_OneFrame_Splash_PaperCinnabar
        AppThemeId.INK_GILT -> R.style.Theme_OneFrame_Splash_InkGilt
        AppThemeId.PINE_PERSIMMON -> R.style.Theme_OneFrame_Splash_PinePersimmon
        AppThemeId.MOON_BAMBOO -> R.style.Theme_OneFrame_Splash_MoonBamboo
        AppThemeId.ROSE_PLUM -> R.style.Theme_OneFrame_Splash_RosePlum
        AppThemeId.NIGHT_BERRY -> R.style.Theme_OneFrame_Splash_NightBerry
        AppThemeId.AMOLED_BLACK -> R.style.Theme_OneFrame_Splash_AmoledBlack
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        applyStartupTheme()
        installSplashScreen()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            pendingShortcut.value = AppShortcut.fromAction(intent?.action)
            handleIncomingIntent(intent)
        } else {
            restorePendingPayloads(savedInstanceState)
        }
        val container = (application as OneFrameApplication).container
        val initialSettings = container.settingsRepository.settings.value
        val initialSystemDark = (resources.configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val initialTheme = if (initialSettings.followSystemTheme) {
            initialSettings.themeId.resolveThemeId(initialSystemDark)
        } else {
            initialSettings.themeId
        }
        val initialPalette = initialTheme.toPalette()
        enableEdgeToEdge(
            statusBarStyle = if (initialPalette.isLight) {
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
            } else {
                SystemBarStyle.dark(Color.TRANSPARENT)
            },
            navigationBarStyle = if (initialPalette.isLight) {
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
            } else {
                SystemBarStyle.dark(Color.TRANSPARENT)
            },
        )
        setContent {
            val settings by container.settingsRepository.settings.collectAsStateWithLifecycle()
            val shortcut by pendingShortcut.collectAsStateWithLifecycle()
            val externalMedia by pendingExternalMedia.collectAsStateWithLifecycle()
            val deepLink by pendingDeepLink.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val effectiveThemeId = if (settings.followSystemTheme) {
                settings.themeId.resolveThemeId(systemDark)
            } else {
                settings.themeId
            }
            val palette = remember(effectiveThemeId) { effectiveThemeId.toPalette() }
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = palette.isLight
                    isAppearanceLightNavigationBars = palette.isLight
                }
                window.setBackgroundDrawable(ColorDrawable(palette.background.toArgb()))
            }
            CompositionLocalProvider(
                LocalThumbnailStore provides container.thumbnailStore,
                LocalPlaybackEngine provides container.playbackEngine,
                LocalAppSettingsRepository provides container.settingsRepository,
                LocalMediaRepository provides container.repository,
                LocalUpdateManager provides container.updateManager,
            ) {
                OneFrameTheme(
                    themeId = settings.themeId,
                    followSystemTheme = settings.followSystemTheme,
                    fontScale = settings.fontScale,
                ) {
                    UpdateLifecycleEffect(container.updateManager)
                    Box(modifier = Modifier.fillMaxSize().background(palette.background)) {
                        AppNavHost(
                            dependencies = container,
                            pendingShortcut = shortcut,
                            onShortcutHandled = { pendingShortcut.value = null },
                            pendingExternalMedia = externalMedia,
                            onExternalMediaHandled = { pendingExternalMedia.value = null },
                            pendingDeepLink = deepLink,
                            onDeepLinkHandled = { pendingDeepLink.value = null },
                        )
                        UpdateStatusBannerHost(container.updateManager)
                        UpdatePromptHost(container.updateManager)
                    }
                }
            }
        }
    }

    private companion object {
        const val TAG = "MainActivity"
        val widgetRefreshScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        const val STATE_PENDING_SHORTCUT = "main_pending_shortcut"
        const val STATE_PENDING_EXTERNAL_URIS = "main_pending_external_uris"
        const val STATE_PENDING_EXTERNAL_MIME = "main_pending_external_mime"
        const val STATE_PENDING_EXTERNAL_REQUEST_ID = "main_pending_external_request_id"
        const val STATE_PENDING_DEEP_LINK = "main_pending_deep_link"
        const val STATE_PENDING_DEEP_LINK_REQUEST_ID = "main_pending_deep_link_request_id"
        const val STATE_EXTERNAL_REQUEST_ID = "main_external_request_id"
        const val STATE_DEEP_LINK_REQUEST_ID = "main_deep_link_request_id"
    }
}
