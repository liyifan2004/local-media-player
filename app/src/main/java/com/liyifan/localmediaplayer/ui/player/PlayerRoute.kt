/*
[INPUT]: 依赖 Compose Material3 CircularProgressIndicator、foundation.layout、runtime；依赖同包 PlayerViewModel、PlayerUiState 与 PlayerScreen；依赖 ui.theme.appColors
[OUTPUT]: 导出 PlayerRoute 可组合函数
[POS]: ui/player 的播放页路由入口。AppNavHost 调用它；按 PlayerUiState 分发加载态、媒体加载失败态 PlayerErrorContent 与主体 PlayerScreen。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.localmediaplayer.ui.theme.appColors

@Composable
fun PlayerRoute(
    viewModel: PlayerViewModel,
    onBack: () -> Unit,
    onOpenDirectory: (folderId: Long, path: String) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val state = uiState
    when {
        state.isLoading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(appColors.background),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = appColors.accent)
            }
        }

        state.errorMessage != null || state.item == null -> {
            PlayerErrorContent(
                message = state.errorMessage ?: "无法加载媒体",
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
