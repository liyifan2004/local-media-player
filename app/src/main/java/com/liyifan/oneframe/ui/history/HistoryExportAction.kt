/*
[INPUT]: 依赖 Compose Material3（IconButton、Icon、SnackbarHostState、TextButton、Text、MaterialTheme）、图标 AppIcons.FileDownload、foundation 布局（size、heightIn）、semantics.stateDescription、runtime（Composable、LaunchedEffect、remember、rememberUpdatedState）、ui.res.stringResource、ui.focus（FocusRequester、focusRequester）与 R.string 的 history_* 字符串资源；依赖同包 HistoryEntry、HistoryPlaylistExport、rememberHistoryPlaylistExport、historyPlaylistEntries；依赖 ui.theme（appColors）；依赖 kotlinx.coroutines.channels.Channel 与 flow.receiveAsFlow；焦点控件复用 ui.components 的 AppFocusIconButton、AppTextButton
[OUTPUT]: 导出 HistoryPlaylistExportAction、rememberHistoryPlaylistExportAction 与 HistoryTopBarActions
[POS]: ui/history 的导出入口与消息协调层。rememberHistoryPlaylistExportAction 用独立 Channel 串行展示导出结果 Snackbar，不调用 dismiss 以免打断当前撤销或失败消息；HistoryRoute 把当前可见历史条目快照交给导出协调器；HistoryTopBarActions 渲染顶栏 48dp 导出图标按钮与清空文本按钮（可选 clearFocusRequester 供弹窗关闭归还焦点），导出中或可见条目为空时禁用导出并更新复数 stateDescription。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.history

import com.liyifan.oneframe.ui.components.AppTextButton
import com.liyifan.oneframe.ui.components.AppFocusIconButton
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.R
import com.liyifan.oneframe.ui.theme.appColors
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import com.liyifan.oneframe.ui.theme.AppComponentTokens

internal class HistoryPlaylistExportAction(
    val isExporting: Boolean,
    val onExportRequested: () -> Unit,
)

@Composable
internal fun rememberHistoryPlaylistExportAction(
    snackbarHostState: SnackbarHostState,
    visibleEntries: List<HistoryEntry>,
): HistoryPlaylistExportAction {
    val exportMessages = remember { Channel<String>(Channel.UNLIMITED) }
    LaunchedEffect(exportMessages) {
        exportMessages.receiveAsFlow().collect { text ->
            snackbarHostState.showSnackbar(text)
        }
    }
    val playlistExport = rememberHistoryPlaylistExport(
        onMessage = { text -> exportMessages.trySend(text) },
    )
    val sourceName = stringResource(R.string.history_export_source_name)
    val latestEntries by rememberUpdatedState(visibleEntries)
    return HistoryPlaylistExportAction(
        isExporting = playlistExport.isExporting,
        onExportRequested = {
            playlistExport.onExportRequested(sourceName, historyPlaylistEntries(latestEntries))
        },
    )
}

@Composable
internal fun HistoryTopBarActions(
    hasEntries: Boolean,
    visibleEntryCount: Int,
    isExportingPlaylist: Boolean,
    onClearRequest: () -> Unit,
    onExportPlaylist: () -> Unit,
    clearFocusRequester: FocusRequester? = null,
) {
    if (!hasEntries) return
    AppTextButton(
        onClick = onClearRequest,
        modifier = Modifier
            .heightIn(min = AppComponentTokens.TouchTarget)
            .then(
                if (clearFocusRequester != null) {
                    Modifier.focusRequester(clearFocusRequester)
                } else {
                    Modifier
                },
            ),
    ) {
        Text(
            text = stringResource(R.string.history_clear_action),
            style = MaterialTheme.typography.labelLarge,
            color = appColors.textSecondary,
        )
    }
    val exportEnabled = visibleEntryCount > 0 && !isExportingPlaylist
    val exportStateDescription = if (isExportingPlaylist) {
        stringResource(R.string.history_export_playlist_state_exporting)
    } else {
        pluralStringResource(
            R.plurals.history_export_playlist_state_description,
            visibleEntryCount,
            visibleEntryCount,
        )
    }
    AppFocusIconButton(
        onClick = onExportPlaylist,
        enabled = exportEnabled,
        modifier = Modifier
            .size(AppComponentTokens.IconButtonSize)
            .semantics { stateDescription = exportStateDescription },
    ) {
        Icon(
            imageVector = AppIcons.FileDownload,
            contentDescription = stringResource(R.string.history_export_playlist),
            tint = if (exportEnabled) appColors.textSecondary else appColors.textTertiary,
            modifier = Modifier.size(AppIconSize.s24),
        )
    }
}
