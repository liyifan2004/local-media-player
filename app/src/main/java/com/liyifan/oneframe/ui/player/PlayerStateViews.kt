/*
[INPUT]: 依赖 Compose foundation 点击/背景/布局/rememberScrollState/verticalScroll、Material3 Surface/Text、图标 Replay/SkipNext/Info、runtime LaunchedEffect/remember、ui.focus.FocusRequester/focusRequester、ui.semantics.paneTitle 与 ui.res.stringResource；依赖 ui.components.AppPrimaryButton、AppSecondaryButton、EmptyState、data.MediaItemEntity、ui.theme、R.string.player_* 资源与同包 SheetTextAction
[OUTPUT]: 导出 EndedOverlay、ErrorOverlay、PlayerErrorContent 可组合函数
[POS]: ui/player 的播放终态与错误视图（全部通过 WindowInsets.safeDrawing 避让系统栏与开孔，播完弹层可滚动）。PlayerScreen 在播完、播放报错与媒体加载失败时装配它们；统一使用圆角弹层、纵向按钮排列与共享 EmptyState，避免窄屏按钮溢出；播完/错误弹层声明 paneTitle 并在进入时把 TalkBack 焦点移到主按钮。错误弹层以「重试播放」为主按钮，存在下一项时在中层显示「播放下一个」，底部以 48dp 文本操作显示「返回媒体库」，可选第二行展示原始错误详情，弹层内容可纵向滚动以适配窄屏与大字号；文字均取自字符串资源。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppSecondaryButton
import com.liyifan.oneframe.ui.components.EmptyState
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors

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
    LaunchedEffect(Unit) {
        primaryButtonFocus.requestFocus()
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .semantics { paneTitle = paneTitleText }
            .background(Color.Black.copy(alpha = 0.7f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = Spacing.s32),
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
                    text = paneTitleText,
                    style = MaterialTheme.typography.titleLarge,
                    color = appColors.textPrimary,
                )
                Spacer(Modifier.height(AppSpacing.inlineGap))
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
    }
}

@Composable
fun ErrorOverlay(
    message: String,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onNext: (() -> Unit)? = null,
    detail: String? = null,
    modifier: Modifier = Modifier,
) {
    val primaryButtonFocus = remember { FocusRequester() }
    val problemTitle = stringResource(R.string.player_playback_problem)
    LaunchedEffect(Unit) {
        primaryButtonFocus.requestFocus()
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .semantics { paneTitle = problemTitle }
            .background(Color.Black.copy(alpha = 0.84f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = Spacing.s32, vertical = Spacing.s24),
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
                    text = problemTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = appColors.textPrimary,
                )
                Spacer(Modifier.height(AppSpacing.inlineGap))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = appColors.textSecondary,
                    textAlign = TextAlign.Center,
                )
                if (!detail.isNullOrBlank()) {
                    Spacer(Modifier.height(AppSpacing.tightGap))
                    Text(
                        text = stringResource(R.string.player_error_detail_format, detail),
                        style = MaterialTheme.typography.labelSmall,
                        color = appColors.textTertiary,
                        textAlign = TextAlign.Center,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(AppSpacing.sectionGap))
                AppPrimaryButton(
                    text = stringResource(R.string.player_retry_playback),
                    onClick = onRetry,
                    leadingIcon = AppIcons.Replay,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(primaryButtonFocus),
                )
                if (onNext != null) {
                    Spacer(Modifier.height(AppSpacing.controlGap))
                    AppSecondaryButton(
                        text = stringResource(R.string.player_play_next),
                        onClick = onNext,
                        leadingIcon = AppIcons.SkipNext,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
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
        }
    }
}

@Composable
fun PlayerErrorContent(
    message: String,
    onBack: () -> Unit,
) {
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
                AppPrimaryButton(text = stringResource(R.string.player_back_to_library), onClick = onBack)
            },
        )
    }
}
