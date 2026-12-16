/*
[INPUT]: 依赖 Compose foundation.layout、runtime、ui.res.stringResource；依赖同包 PlayerViewModel、PlayerUiState 与 PlayerScreen；依赖 ui.components.DelayedLoadingIndicator、ui.theme.appColors 与 R.string.player_media_load_failed
[OUTPUT]: 导出 PlayerRoute 可组合函数
[POS]: ui/player 的播放页路由入口。AppNavHost 调用它；按 PlayerUiState 分发加载态、媒体加载失败态 PlayerErrorContent（回退文案取自字符串资源）与主体 PlayerScreen。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.R
import com.liyifan.oneframe.ui.components.DelayedLoadingIndicator
import com.liyifan.oneframe.ui.theme.appColors

@Composable
fun PlayerRoute(
    viewModel: PlayerViewModel,
    onBack: () -> Unit,
    onOpenDirectory: (folderId: Long, path: String) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val state = uiState
    val fallbackErrorMessage = stringResource(R.string.player_media_load_failed)
    when {
        state.isLoading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(appColors.background),
                contentAlignment = Alignment.Center,
            ) {
                DelayedLoadingIndicator()
            }
        }

        state.errorMessage != null || state.item == null -> {
            PlayerErrorContent(
                message = state.errorMessage ?: fallbackErrorMessage,
                onBack = onBack,
            )
        }

        else -> {
            PlayerScreen(
                state = state,
                viewModel = viewModel,
                onBack = onBack,
                onOpenDirectory = onOpenDirectory,
            )
        }
    }
}
