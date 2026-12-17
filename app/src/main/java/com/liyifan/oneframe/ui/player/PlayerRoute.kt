/*
[INPUT]: 依赖 androidx.annotation.StringRes、Compose animation、foundation.layout、runtime、ui.res.stringResource；依赖同包 PlayerViewModel、PlayerUiState、PlayerLoadError 与 PlayerScreen；依赖 ui.components.DelayedLoadingIndicator、ui.theme.appColors 与 R.string（player_media_load_failed、player_error_media_not_found、player_error_external_missing）
[OUTPUT]: 导出 PlayerRoute 可组合函数（文件内 private 密封 PlayerRouteStage 承载 Loading/Error(message)/Player(state)，internal playerLoadErrorMessageRes 映射 PlayerLoadError 到字符串资源）
[POS]: ui/player 的播放页路由入口。AppNavHost 调用它；按 PlayerUiState 派生密封路由阶段 PlayerRouteStage（Loading/Error(message)/Player(state)），AnimatedContent 只按 target 阶段渲染并使退出内容保留自身错误文案与状态快照；loadError 经字符串资源映射为当前语言文案，再回退 state.errorMessage 与 player_media_load_failed；非外部媒体缺失错误页传入 viewModel.retryLoad 重新加载，外部媒体缺失只保留返回。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import com.liyifan.oneframe.ui.theme.MotionDuration
import com.liyifan.oneframe.ui.theme.MotionEasing
import com.liyifan.oneframe.ui.theme.appColors

@Composable
fun PlayerRoute(
    viewModel: PlayerViewModel,
    onBack: () -> Unit,
    onOpenDirectory: (folderId: Long, path: String) -> Unit,
    onOpenSettings: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val state = uiState
    val fallbackErrorMessage = stringResource(R.string.player_media_load_failed)
    val loadError = state.loadError
    val loadErrorMessage = if (loadError == null) {
        null
    } else {
        stringResource(playerLoadErrorMessageRes(loadError))
    }
    val stage: PlayerRouteStage = when {
        state.isLoading -> PlayerRouteStage.Loading
        loadError != null || state.errorMessage != null || state.item == null -> PlayerRouteStage.Error(
            message = loadErrorMessage ?: state.errorMessage ?: fallbackErrorMessage,
        )
        else -> PlayerRouteStage.Player(state)
    }
    AnimatedContent(
        targetState = stage,
        transitionSpec = {
            fadeIn(tween(MotionDuration.Standard, easing = MotionEasing.Emphasized))
                .togetherWith(
                    fadeOut(tween(MotionDuration.Fast, easing = MotionEasing.Emphasized)),
                )
        },
        contentKey = { target ->
            when (target) {
                PlayerRouteStage.Loading -> "loading"
                is PlayerRouteStage.Error -> "error:${target.message}"
                is PlayerRouteStage.Player -> "player"
            }
        },
        label = "player-route-transition",
    ) { target ->
        when (target) {
            PlayerRouteStage.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(appColors.background),
                    contentAlignment = Alignment.Center,
                ) {
                    DelayedLoadingIndicator()
                }
            }

            is PlayerRouteStage.Error -> {
                PlayerErrorContent(
                    message = target.message,
                    onBack = onBack,
                    onRetry = if (loadError != PlayerLoadError.EXTERNAL_MEDIA_MISSING) {
                        { viewModel.retryLoad() }
                    } else {
                        null
                    },
                )
            }

            is PlayerRouteStage.Player -> {
                PlayerScreen(
                    state = target.state,
                    viewModel = viewModel,
                    onBack = onBack,
                    onOpenDirectory = onOpenDirectory,
                    onOpenSettings = onOpenSettings,
                )
            }
        }
    }
}

/** 播放页路由阶段：错误文案与非空条目随阶段携带，转场退出内容保留各自快照。 */
private sealed interface PlayerRouteStage {
    data object Loading : PlayerRouteStage
    data class Error(val message: String) : PlayerRouteStage
    data class Player(val state: PlayerUiState) : PlayerRouteStage
}

@StringRes
internal fun playerLoadErrorMessageRes(error: PlayerLoadError): Int = when (error) {
    PlayerLoadError.MEDIA_NOT_FOUND -> R.string.player_error_media_not_found
    PlayerLoadError.EXTERNAL_MEDIA_MISSING -> R.string.player_error_external_missing
}
