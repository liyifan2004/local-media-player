/*
[INPUT]: 依赖 Compose runtime.Composable、ui.res.stringResource、R.string.player_*、data.MediaItemEntity 与同包 resolvePlayerMediaTitle
[OUTPUT]: 导出 internal PlayerScreenChromeLabels 文案持有者与 rememberPlayerScreenChromeLabels 组合函数
[POS]: ui/player 的播放页常驻文案层：读取定时结束当前项、唤出控制层与根节点 paneTitle 的本地化文案，供 PlayerScreenLayout 的根语义、控制层与底栏插槽复用。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity

internal class PlayerScreenChromeLabels(
    val timerEndOfCurrentLabel: String,
    val showControlsLabel: String,
    val paneTitleText: String,
)

@Composable
internal fun rememberPlayerScreenChromeLabels(item: MediaItemEntity): PlayerScreenChromeLabels {
    val timerEndOfCurrentLabel = stringResource(R.string.player_timer_end_of_current_short)
    val showControlsLabel = stringResource(R.string.player_show_controls)
    val untitledMediaLabel = stringResource(R.string.player_untitled_media)
    val paneTitleText = stringResource(
        R.string.player_now_playing_format,
        resolvePlayerMediaTitle(item.title, item.fileName, untitledMediaLabel),
    )
    return PlayerScreenChromeLabels(
        timerEndOfCurrentLabel = timerEndOfCurrentLabel,
        showControlsLabel = showControlsLabel,
        paneTitleText = paneTitleText,
    )
}
