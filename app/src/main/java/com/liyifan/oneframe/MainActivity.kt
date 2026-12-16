/*
[INPUT]: 依赖 androidx.activity.ComponentActivity、enableEdgeToEdge、CompositionLocalProvider、SideEffect、androidx.compose.foundation.isSystemInDarkTheme、androidx.compose.foundation.layout、lifecycle-runtime-compose、androidx.core.view.WindowCompat、android.content.Intent、android.app.PictureInPictureParams、android.util.Rational、kotlinx.coroutines.flow.MutableStateFlow、同包的 AppContainer、domain.AutoPipPolicy、ui.navigation（AppNavHost、AppShortcut）、ui.player.PipModeState、ui.components.LocalThumbnailStore、playback.LocalPlaybackEngine、ui.settings（LocalAppSettingsRepository、LocalMediaRepository）、ui.update（LocalUpdateManager、UpdateLifecycleEffect、UpdatePromptHost）、ui.theme（OneFrameTheme、toPalette）、widget.ContinueWatchingWidgetProvider
[OUTPUT]: 导出 MainActivity（单 Activity 宿主）
[POS]: 应用唯一 Activity。启动后以 Compose 承载全部界面：首页、搜索、播放历史、设置、关于、导入、目录浏览、播放器。订阅设置流并注入缩略图/播放引擎/设置仓库/媒体库仓库/更新管理器 CompositionLocal，按设置主题与跟随系统深浅解析的配对主题实时换肤并同步系统栏图标明暗与窗口底色，读取 settings.fontScale 经 OneFrameTheme 即时全局缩放字体（不重启 Activity）；启动时 enableEdgeToEdge 按设置与系统配置解析初始明暗，首帧 SideEffect 校正；通过 UpdateLifecycleEffect 触发前台检查与权限返回续装，UpdatePromptHost 在更新下载完成后弹出一键更新提示；解析初始 Intent 与 onNewIntent 的静态快捷 action 写入 pendingShortcut StateFlow，交给 AppNavHost 导航并清空；重写 onPictureInPictureModeChanged 把画中画进出状态写入 PipModeState 供播放页隐藏控制层；重写 onUserLeaveHint，当设置开启 autoPipEnabled、视频播放页活跃、正在播放且未在 PiP/未结束时按 PipModeState 最近视频宽高比自动进入画中画（runCatching 防崩溃）；onStop/onResume 调用 ContinueWatchingWidgetProvider.updateAll 刷新桌面继续观看小组件。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe

import android.app.PictureInPictureParams
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.domain.AutoPipPolicy
import com.liyifan.oneframe.playback.LocalPlaybackEngine
import com.liyifan.oneframe.ui.settings.LocalAppSettingsRepository
import com.liyifan.oneframe.ui.settings.LocalMediaRepository
import com.liyifan.oneframe.ui.components.LocalThumbnailStore
import androidx.compose.ui.Modifier
import com.liyifan.oneframe.ui.navigation.AppNavHost
import com.liyifan.oneframe.ui.navigation.AppShortcut
import com.liyifan.oneframe.ui.player.PipModeState
import com.liyifan.oneframe.ui.theme.OneFrameTheme
import com.liyifan.oneframe.ui.theme.toPalette
import com.liyifan.oneframe.ui.update.LocalUpdateManager
import com.liyifan.oneframe.ui.update.UpdateLifecycleEffect
import com.liyifan.oneframe.ui.update.UpdatePromptHost
import com.liyifan.oneframe.widget.ContinueWatchingWidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    private val pendingShortcut = MutableStateFlow<AppShortcut?>(null)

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
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        maybeEnterAutoPip()
    }

    override fun onResume() {
        super.onResume()
        runCatching { ContinueWatchingWidgetProvider.updateAll(applicationContext) }
    }

    override fun onStop() {
        super.onStop()
        runCatching { ContinueWatchingWidgetProvider.updateAll(applicationContext) }
    }

    private fun maybeEnterAutoPip() {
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            pendingShortcut.value = AppShortcut.fromAction(intent?.action)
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
                    Box(modifier = Modifier.fillMaxSize()) {
                        AppNavHost(
                            dependencies = container,
                            pendingShortcut = shortcut,
                            onShortcutHandled = { pendingShortcut.value = null },
                        )
                        UpdatePromptHost(container.updateManager)
                    }
                }
            }
        }
    }
}
