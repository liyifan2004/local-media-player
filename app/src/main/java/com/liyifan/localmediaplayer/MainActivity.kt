/*
[INPUT]: 依赖 androidx.activity.ComponentActivity、enableEdgeToEdge、CompositionLocalProvider、androidx.compose.foundation.layout、lifecycle-runtime-compose、同包的 AppContainer、ui.navigation.AppNavHost、ui.components.LocalThumbnailStore、playback.LocalPlaybackEngine、ui.settings.LocalAppSettingsRepository、ui.update（LocalUpdateManager、UpdateLifecycleEffect、UpdatePromptHost）、ui.theme.LocalMediaPlayerTheme
[OUTPUT]: 导出 MainActivity（单 Activity 宿主）
[POS]: 应用唯一 Activity。启动后以 Compose 承载全部界面：首页、设置、导入、目录浏览、播放器。订阅设置流并注入缩略图/播放引擎/设置仓库/更新管理器 CompositionLocal，按设置主题实时换肤；通过 UpdateLifecycleEffect 触发前台检查与权限返回续装，UpdatePromptHost 在更新下载完成后弹出一键更新提示。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.localmediaplayer.playback.LocalPlaybackEngine
import com.liyifan.localmediaplayer.ui.settings.LocalAppSettingsRepository
import com.liyifan.localmediaplayer.ui.components.LocalThumbnailStore
import androidx.compose.ui.Modifier
import com.liyifan.localmediaplayer.ui.navigation.AppNavHost
import com.liyifan.localmediaplayer.ui.theme.LocalMediaPlayerTheme
import com.liyifan.localmediaplayer.ui.update.LocalUpdateManager
import com.liyifan.localmediaplayer.ui.update.UpdateLifecycleEffect
import com.liyifan.localmediaplayer.ui.update.UpdatePromptHost

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        val container = (application as LocalMediaPlayerApplication).container
        setContent {
            val settings by container.settingsRepository.settings.collectAsStateWithLifecycle()
            CompositionLocalProvider(
                LocalThumbnailStore provides container.thumbnailStore,
                LocalPlaybackEngine provides container.playbackEngine,
                LocalAppSettingsRepository provides container.settingsRepository,
                LocalUpdateManager provides container.updateManager,
            ) {
                LocalMediaPlayerTheme(themeId = settings.themeId) {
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
