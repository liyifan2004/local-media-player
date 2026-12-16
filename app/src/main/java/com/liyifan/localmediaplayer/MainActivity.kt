/*
[INPUT]: 依赖 androidx.activity.ComponentActivity、enableEdgeToEdge、CompositionLocalProvider、同包的 AppContainer、ui.navigation.AppNavHost、ui.components.LocalThumbnailStore、ui.theme.LocalMediaPlayerTheme
[OUTPUT]: 导出 MainActivity（单 Activity 宿主）
[POS]: 应用唯一 Activity。启动后以 Compose 承载全部界面：首页、导入、目录浏览、播放器。不持有业务状态，只装配导航、缩略图仓库注入与主题。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import com.liyifan.localmediaplayer.ui.components.LocalThumbnailStore
import com.liyifan.localmediaplayer.ui.navigation.AppNavHost
import com.liyifan.localmediaplayer.ui.theme.LocalMediaPlayerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        val container = (application as LocalMediaPlayerApplication).container
        setContent {
            CompositionLocalProvider(LocalThumbnailStore provides container.thumbnailStore) {
                LocalMediaPlayerTheme {
                    AppNavHost(container = container)
                }
            }
        }
    }
}
