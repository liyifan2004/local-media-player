/*
[INPUT]: 依赖 androidx.compose.runtime.staticCompositionLocalOf；依赖 data.AppSettingsRepository
[OUTPUT]: 导出 LocalAppSettingsRepository（CompositionLocal）
[POS]: ui/settings 的依赖注入点。MainActivity 注入 AppContainer.settingsRepository；设置页与播放器通过它读取设置并写回。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.ui.settings

import androidx.compose.runtime.staticCompositionLocalOf
import com.liyifan.localmediaplayer.data.AppSettingsRepository

val LocalAppSettingsRepository = staticCompositionLocalOf<AppSettingsRepository> {
    error("LocalAppSettingsRepository 未提供：请在 MainActivity 注入 AppContainer.settingsRepository")
}
