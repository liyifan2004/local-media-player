/*
[INPUT]: 依赖 Compose foundation 点击/背景/布局/rememberScrollState/verticalScroll、Material3 Surface/Text、图标 Replay/SkipNext/Info、runtime LaunchedEffect/remember/mutableStateOf/getValue/setValue、ui.focus.FocusRequester/focusRequester、ui.semantics.paneTitle 与 ui.res.stringResource；依赖 ui.components（AppPrimaryButton、AppSecondaryButton、EmptyState、rememberTelevisionOrKeyboardInput）、data.MediaItemEntity、domain.PlaybackErrorCategory、ui.theme、R.string.player_* 资源与同包 SheetTextAction
[OUTPUT]: 导出 EndedOverlay、ErrorOverlay、PlayerErrorContent 可组合函数
[POS]: ui/player 的播放终态与错误视图（全部通过 WindowInsets.safeDrawing 避让系统栏与开孔，播完弹层可滚动）。PlayerScreen 在播完、播放报错与媒体加载失败时装配它们；共用私有遮罩骨架 PlayerOverlayScaffold（paneTitle、拦截点击、安全区、圆角 Surface 与可滚动 Column），主按钮焦点在主操作或状态变化时重新请求。错误弹层按错误类别调整恢复路径：不可访问与格式不支持以「播放下一个」（存在下一项时）或「返回媒体库」为主操作、重试降为次操作；其他错误仍以「重试播放」为主操作；原始错误详情默认折叠，经「查看技术详情」展开；媒体加载失败页在 TV/键盘输入下自动聚焦「返回媒体库」。文字均取自字符串资源。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.PlaybackErrorCategory
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppSecondaryButton
import com.liyifan.oneframe.ui.components.EmptyState
import com.liyifan.oneframe.ui.components.rememberTelevisionOrKeyboardInput
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors

@Composable
private fun PlayerOverlayScaffold(
    title: String,
    focusRequester: FocusRequester,
    focusKey: Any?,
    scrimAlpha: Float,
    horizontalPadding: Dp,
    verticalPadding: Dp,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    LaunchedEffect(focusKey) {
        runCatching { focusRequester.requestFocus() }
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .semantics { paneTitle = title }
            .background(Color.Black.copy(alpha = scrimAlpha))
            .pointerInput(Unit) { detectTapGestures(onTap = {}) }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = appColors.surfaceElevated,
            modifier = Modifier.widthIn(max = 360.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(Spacing.s24),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = appColors.textPrimary,
                )
                Spacer(Modifier.height(AppSpacing.inlineGap))
                content()
            }
        }
    }
}

@Composable
fun EndedOverlay(
    item: MediaItemEntity,
    hasNext: Boolean,
    onReplay: () -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primaryButtonFocus = remember { FocusRequester() }
    val paneTitleText = stringResource(R.string.player_playback_ended)
    PlayerOverlayScaffold(
        title = paneTitleText,
        focusRequester = primaryButtonFocus,
        focusKey = item.id to hasNext,
        scrimAlpha = 0.7f,
        horizontalPadding = Spacing.s32,
        verticalPadding = 0.dp,
        modifier = modifier,
    ) {
        Text(
            text = item.title,
            style = MaterialTheme.typography.bodyMedium,
            color = appColors.textSecondary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(AppSpacing.sectionGap))
        if (hasNext) {
            AppPrimaryButton(
                text = stringResource(R.string.player_play_next),
                onClick = onNext,
                leadingIcon = AppIcons.SkipNext,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(primaryButtonFocus),
            )
            Spacer(Modifier.height(AppSpacing.controlGap))
        } else {
            AppPrimaryButton(
                text = stringResource(R.string.player_back_to_library),
                onClick = onBack,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(primaryButtonFocus),
            )
            Spacer(Modifier.height(AppSpacing.controlGap))
        }
        AppSecondaryButton(
            text = stringResource(R.string.player_replay),
            onClick = onReplay,
            leadingIcon = AppIcons.Replay,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun ErrorOverlay(
    message: String,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onNext: (() -> Unit)? = null,
    detail: String? = null,
    category: PlaybackErrorCategory? = null,
    modifier: Modifier = Modifier,
) {
    val primaryButtonFocus = remember { FocusRequester() }
    val problemTitle = stringResource(R.string.player_playback_problem)
    val retryable = category != PlaybackErrorCategory.FILE_UNAVAILABLE &&
        category != PlaybackErrorCategory.UNSUPPORTED_FORMAT
    var detailExpanded by remember(message) { mutableStateOf(false) }
    val primaryText: String
    val primaryIcon: ImageVector?
    val onPrimary: () -> Unit
    if (!retryable && onNext != null) {
        primaryText = stringResource(R.string.player_play_next)
        primaryIcon = AppIcons.SkipNext
        onPrimary = onNext
    } else if (!retryable) {
        primaryText = stringResource(R.string.player_back_to_library)
        primaryIcon = null
        onPrimary = onBack
    } else {
        primaryText = stringResource(R.string.player_retry_playback)
        primaryIcon = AppIcons.Replay
        onPrimary = onRetry
    }
    PlayerOverlayScaffold(
        title = problemTitle,
        focusRequester = primaryButtonFocus,
        focusKey = message to category,
        scrimAlpha = 0.84f,
        horizontalPadding = Spacing.s32,
        verticalPadding = Spacing.s24,
        modifier = modifier,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = appColors.textSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(AppSpacing.sectionGap))
        AppPrimaryButton(
            text = primaryText,
            onClick = onPrimary,
            leadingIcon = primaryIcon,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(primaryButtonFocus),
        )
        if (!retryable) {
            Spacer(Modifier.height(AppSpacing.controlGap))
            AppSecondaryButton(
                text = stringResource(R.string.player_retry_playback),
                onClick = onRetry,
                leadingIcon = AppIcons.Replay,
                modifier = Modifier.fillMaxWidth(),
            )
        } else if (onNext != null) {
            Spacer(Modifier.height(AppSpacing.controlGap))
            AppSecondaryButton(
                text = stringResource(R.string.player_play_next),
                onClick = onNext,
                leadingIcon = AppIcons.SkipNext,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        val shouldShowBackText = retryable || onNext != null
        if (shouldShowBackText) {
            Spacer(Modifier.height(AppSpacing.controlGap))
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                SheetTextAction(
                    text = stringResource(R.string.player_back_to_library),
                    enabled = true,
                    onClick = onBack,
                )
            }
        }
        if (!detail.isNullOrBlank()) {
            Spacer(Modifier.height(AppSpacing.tightGap))
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                SheetTextAction(
                    text = stringResource(
                        if (detailExpanded) {
                            R.string.player_error_hide_detail
                        } else {
                            R.string.player_error_show_detail
                        },
                    ),
                    enabled = true,
                    onClick = { detailExpanded = !detailExpanded },
                )
            }
            if (detailExpanded) {
                Spacer(Modifier.height(AppSpacing.tightGap))
                Text(
                    text = stringResource(R.string.player_error_detail_format, detail),
                    style = MaterialTheme.typography.labelSmall,
                    color = appColors.textTertiary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
fun PlayerErrorContent(
    message: String,
    onBack: () -> Unit,
) {
    val primaryButtonFocus = remember { FocusRequester() }
    val keyboardOrTelevisionInput = rememberTelevisionOrKeyboardInput()
    LaunchedEffect(keyboardOrTelevisionInput, message) {
        if (keyboardOrTelevisionInput) {
            runCatching { primaryButtonFocus.requestFocus() }
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(appColors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center,
    ) {
        EmptyState(
            icon = AppIcons.Info,
            title = stringResource(R.string.player_media_load_failed),
            description = message,
            iconTint = appColors.error,
            iconContainer = appColors.error.copy(alpha = 0.12f),
            modifier = Modifier.widthIn(max = 420.dp),
            action = {
                AppPrimaryButton(
                    text = stringResource(R.string.player_back_to_library),
                    onClick = onBack,
                    modifier = Modifier.focusRequester(primaryButtonFocus),
                )
            },
        )
    }
}
