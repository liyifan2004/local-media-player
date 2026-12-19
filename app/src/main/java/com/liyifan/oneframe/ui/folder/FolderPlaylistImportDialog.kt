/*
[INPUT]: 依赖 Compose foundation（Column、Spacer、height、heightIn、verticalScroll、rememberScrollState）、Material3（MaterialTheme、Text）、ui.components（AppAlertDialog、AlertDialogInitialFocus、AppTextButton）、platform.LocalDensity、domain.ScreenLayoutPolicy、semantics（liveRegion、paneTitle、stateDescription、semantics）、ui.res.pluralStringResource/stringResource 与 R.string/R.plurals 的 folder_* 字符串资源；依赖 ui.theme（AppLayout、appColors、Spacing）；依赖同包 PendingPlaylistImport；焦点控件复用 ui.components 的 AppTextButton
[OUTPUT]: 导出 internal 可组合 PlaylistImportConfirmDialog（播放列表导入确认弹窗）与 unmatchedPreviewTitles 纯规则
[POS]: ui/folder 的播放列表导入确认弹窗层。FolderRoute 在 pendingImport 非空时挂载，按复数资源逐行展示匹配/未匹配/重复跳过数量摘要，各行在合并语义的单一 polite liveRegion 容器中渲染而不使用硬编码换行拼接，显示文件名兜底匹配数量与最多 5 条未匹配条目标题（每条允许两行省略，长文件名与大字号可辨）便于核对，并保留顺序播放说明；正文限制最大高度并可垂直滚动，超大字号（≥1.5×）时未匹配标题折叠为前 2 条并把其余计入「还有 N 条」；「开始播放」回调确认，「取消」或返回键关闭且不写入播放队列；数量与状态描述使用复数资源，标题不重复 liveRegion（仅摘要正文播报）；弹窗经 AppAlertDialog（默认聚焦确认）。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.ui.components.AlertDialogInitialFocus
import com.liyifan.oneframe.ui.components.AppAlertDialog
import com.liyifan.oneframe.ui.components.AppTextButton
import com.liyifan.oneframe.ui.theme.AppLayout
import com.liyifan.oneframe.ui.theme.AppSize
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors

/** 超大字号下折叠未匹配标题预览，保留前 2 条并把其余计入「还有 N 条」。 */
internal fun unmatchedPreviewTitles(unmatchedTitles: List<String>, largeFont: Boolean): List<String> = if (largeFont) unmatchedTitles.take(2) else unmatchedTitles

@Composable
internal fun PlaylistImportConfirmDialog(
    pending: PendingPlaylistImport,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    returnFocusRequester: FocusRequester? = null,
) {
    val title = if (pending.unmatchedCount > 0) {
        stringResource(R.string.folder_playlist_import_partial_title)
    } else {
        stringResource(R.string.folder_playlist_import_title)
    }
    val paneTitleText = stringResource(R.string.folder_playlist_import_confirm_pane_title)
    val matchedLine = pluralStringResource(
        R.plurals.folder_playlist_import_matched_count,
        pending.matchedCount,
        pending.matchedCount,
    )
    val unmatchedLine = if (pending.unmatchedCount > 0) {
        pluralStringResource(
            R.plurals.folder_playlist_import_unmatched_suffix,
            pending.unmatchedCount,
            pending.unmatchedCount,
        )
    } else {
        null
    }
    val duplicateLine = if (pending.duplicateCount > 0) {
        pluralStringResource(
            R.plurals.folder_playlist_import_duplicate_skipped,
            pending.duplicateCount,
            pending.duplicateCount,
        )
    } else {
        null
    }
    val fallbackLine = if (pending.fileNameMatchedCount > 0) {
        pluralStringResource(
            R.plurals.folder_playlist_import_fallback_note_format,
            pending.fileNameMatchedCount,
            pending.fileNameMatchedCount,
        )
    } else {
        null
    }
    val summaryLines = listOfNotNull(
        matchedLine,
        fallbackLine,
        unmatchedLine,
        duplicateLine,
    )
    val unmatchedListTitle = if (pending.unmatchedTitles.isNotEmpty()) {
        stringResource(R.string.folder_playlist_import_unmatched_list_title)
    } else {
        null
    }
    val largeFont = LocalDensity.current.fontScale >= ScreenLayoutPolicy.THEME_GRID_LARGE_FONT_SCALE
    val previewUnmatchedTitles = unmatchedPreviewTitles(pending.unmatchedTitles, largeFont)
    val unmatchedMoreCount = (pending.unmatchedCount - previewUnmatchedTitles.size)
        .coerceAtLeast(0)
    val unmatchedMoreLine = if (unmatchedMoreCount > 0) {
        pluralStringResource(
            R.plurals.folder_playlist_import_unmatched_more_format,
            unmatchedMoreCount,
            unmatchedMoreCount,
        )
    } else {
        null
    }
    val confirmNote = stringResource(R.string.folder_playlist_import_confirm_note)
    val confirmStateDescription = pluralStringResource(
        R.plurals.folder_playlist_import_start_state_description,
        pending.matchedCount,
        pending.matchedCount,
    )
    val confirmText = stringResource(R.string.folder_playlist_import_start)
    val dismissStateDescription = stringResource(R.string.folder_playlist_import_dismiss_state_description)
    val cancelText = stringResource(R.string.folder_cancel)
    AppAlertDialog(
        onDismissRequest = onDismiss,
        initialFocus = AlertDialogInitialFocus.CONFIRM,
        returnFocusRequester = returnFocusRequester,
        modifier = Modifier.semantics { paneTitle = paneTitleText },
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = AppLayout.dialogMaxHeight)
                    .verticalScroll(rememberScrollState()),
            ) {
                Column(
                    modifier = Modifier.semantics(mergeDescendants = true) {
                        liveRegion = LiveRegionMode.Polite
                    },
                ) {
                    summaryLines.forEach { line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                if (unmatchedListTitle != null) {
                    Spacer(Modifier.height(Spacing.s8))
                    Text(
                        text = unmatchedListTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = appColors.textSecondary,
                    )
                    previewUnmatchedTitles.forEach { unmatchedTitle ->
                        Text(
                            text = unmatchedTitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = appColors.textTertiary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (unmatchedMoreLine != null) {
                        Text(
                            text = unmatchedMoreLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = appColors.textTertiary,
                        )
                    }
                }
                Spacer(Modifier.height(Spacing.s8))
                Text(
                    text = confirmNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = appColors.textTertiary,
                )
            }
        },
        confirmButton = {
            AppTextButton(
                onClick = onConfirm,
                modifier = Modifier
                    .heightIn(min = AppSize.TouchTarget)
                    .semantics {
                        stateDescription = confirmStateDescription
                    },
            ) {
                Text(confirmText, color = appColors.accent)
            }
        },
        dismissButton = {
            AppTextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = AppSize.TouchTarget)
                    .semantics { stateDescription = dismissStateDescription },
            ) {
                Text(cancelText, color = appColors.textSecondary)
            }
        },
    )
}
