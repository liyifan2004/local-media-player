/*
[INPUT]: 依赖 androidx.activity.ComponentActivity、enableEdgeToEdge、CompositionLocalProvider、SideEffect、androidx.compose.foundation.layout、lifecycle-runtime-compose、androidx.core.view.WindowCompat、同包的 AppContainer、ui.navigation.AppNavHost、ui.components.LocalThumbnailStore、playback.LocalPlaybackEngine、ui.settings.LocalAppSettingsRepository、ui.update（LocalUpdateManager、UpdateLifecycleEffect、UpdatePromptHost）、ui.theme（OneFrameTheme、toPalette）
[OUTPUT]: 导出 MainActivity（单 Activity 宿主）
[POS]: 应用唯一 Activity。启动后以 Compose 承载全部界面：首页、设置、导入、目录浏览、播放器。订阅设置流并注入缩略图/播放引擎/设置仓库/更新管理器 CompositionLocal，按设置主题实时换肤并同步系统栏图标明暗与窗口底色；通过 UpdateLifecycleEffect 触发前台检查与权限返回续装，UpdatePromptHost 在更新下载完成后弹出一键更新提示。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.playback.LocalPlaybackEngine
import com.liyifan.oneframe.ui.settings.LocalAppSettingsRepository
import com.liyifan.oneframe.ui.components.LocalThumbnailStore
import androidx.compose.ui.Modifier
import com.liyifan.oneframe.ui.navigation.AppNavHost
import com.liyifan.oneframe.ui.theme.OneFrameTheme
import com.liyifan.oneframe.ui.theme.toPalette
import com.liyifan.oneframe.ui.update.LocalUpdateManager
import com.liyifan.oneframe.ui.update.UpdateLifecycleEffect
import com.liyifan.oneframe.ui.update.UpdatePromptHost

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as OneFrameApplication).container
        val initialTheme = container.settingsRepository.settings.value.themeId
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
            val palette = settings.themeId.toPalette()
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
                LocalUpdateManager provides container.updateManager,
            ) {
                OneFrameTheme(themeId = settings.themeId) {
                    UpdateLifecycleEffect(container.updateManager)
                    Box(modifier = Modifier.fillMaxSize()) {
                        AppNavHost(dependencies = container)
                        UpdatePromptHost(container.updateManager)
                    }
                }
            }
        }
    }
}
