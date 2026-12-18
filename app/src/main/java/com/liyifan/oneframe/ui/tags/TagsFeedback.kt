/*
[INPUT]: 依赖 Compose runtime、ui.res.stringResource 与 R.string 的 tags_* 字符串资源；依赖 data.TagWriteResult；依赖 domain（TagMergeError、TagNameError、TagPolicy）
[OUTPUT]: 导出 TagsError、TagsMessage（含 Deleted(tagName, deleteId)/DeleteUndone/DeleteUndoFailed 与 Merged/MergeUndone/MergeUndoFailed）、TagsError 映射扩展（TagNameError.toTagsError、TagWriteResult.toTagsError、TagMergeError.toTagsError）与可组合文案映射 tagsErrorMessage、tagsMessageText
[POS]: ui/tags 的标签错误与一次性消息模型层（含删除撤销与合并撤销成功/失败消息）。TagsViewModel 用枚举保存校验、写库与合并错误；重命名/创建错误仅经回调展示内联错误，TagsScreen 与编辑/合并弹窗在 Composable 中按当前语言渲染内联错误与 Snackbar 文案。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.tags

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.TagWriteResult
import com.liyifan.oneframe.domain.TagMergeError
import com.liyifan.oneframe.domain.TagNameError
import com.liyifan.oneframe.domain.TagPolicy

/** 标签页错误枚举；UI 经 tagsErrorMessage 按当前语言渲染文案。 */
enum class TagsError {
    NAME_EMPTY,
    NAME_TOO_LONG,
    NAME_INVALID,
    DUPLICATE_NAME,
    NOT_FOUND,
    CREATE_FAILED,
    RENAME_FAILED,
    DELETE_FAILED,
    MERGE_FAILED,
    MERGE_SAME_TAG,
    MERGE_SOURCE_MISSING,
    MERGE_TARGET_MISSING,
}

/** 标签页单次 Snackbar 消息；Deleted/Merged 携带撤销标识，改名与创建错误只走弹窗/输入框内联回调。 */
sealed interface TagsMessage {
    data class Deleted(val tagName: String, val deleteId: Long) : TagsMessage

    data object NotFound : TagsMessage

    data object DeleteFailed : TagsMessage

    data class DeleteUndone(val tagName: String) : TagsMessage

    data object DeleteUndoFailed : TagsMessage

    data class Merged(val targetName: String, val mergeId: Long) : TagsMessage

    data class MergeUndone(val sourceName: String) : TagsMessage

    data object MergeUndoFailed : TagsMessage
}

internal fun TagNameError.toTagsError(): TagsError = when (this) {
    TagNameError.EMPTY -> TagsError.NAME_EMPTY
    TagNameError.TOO_LONG -> TagsError.NAME_TOO_LONG
    TagNameError.INVALID_CHARACTER -> TagsError.NAME_INVALID
}

internal fun TagWriteResult.toTagsError(): TagsError? = when (this) {
    is TagWriteResult.Success -> null
    TagWriteResult.EmptyName -> TagsError.NAME_EMPTY
    TagWriteResult.TooLong -> TagsError.NAME_TOO_LONG
    TagWriteResult.InvalidCharacter -> TagsError.NAME_INVALID
    TagWriteResult.DuplicateName -> TagsError.DUPLICATE_NAME
    TagWriteResult.NotFound -> TagsError.NOT_FOUND
}

internal fun TagMergeError.toTagsError(): TagsError = when (this) {
    TagMergeError.SAME_TAG -> TagsError.MERGE_SAME_TAG
    TagMergeError.SOURCE_NOT_FOUND -> TagsError.MERGE_SOURCE_MISSING
    TagMergeError.TARGET_NOT_FOUND -> TagsError.MERGE_TARGET_MISSING
}

@Composable
internal fun tagsErrorMessage(error: TagsError): String = when (error) {
    TagsError.NAME_EMPTY -> stringResource(R.string.tags_error_name_empty)
    TagsError.NAME_TOO_LONG -> stringResource(
        R.string.tags_error_name_too_long,
        TagPolicy.MAX_NAME_CODE_POINTS,
    )
    TagsError.NAME_INVALID -> stringResource(R.string.tags_error_name_invalid)
    TagsError.DUPLICATE_NAME -> stringResource(R.string.tags_error_duplicate)
    TagsError.NOT_FOUND -> stringResource(R.string.tags_error_not_found)
    TagsError.CREATE_FAILED -> stringResource(R.string.tags_error_create_failed)
    TagsError.RENAME_FAILED -> stringResource(R.string.tags_error_rename_failed)
    TagsError.DELETE_FAILED -> stringResource(R.string.tags_error_delete_failed)
    TagsError.MERGE_FAILED -> stringResource(R.string.tags_error_merge_failed)
    TagsError.MERGE_SAME_TAG -> stringResource(R.string.tags_error_merge_same)
    TagsError.MERGE_SOURCE_MISSING -> stringResource(R.string.tags_error_merge_source_missing)
    TagsError.MERGE_TARGET_MISSING -> stringResource(R.string.tags_error_merge_target_missing)
}

@Composable
internal fun tagsMessageText(message: TagsMessage): String = when (message) {
    is TagsMessage.Deleted -> stringResource(R.string.tags_message_deleted)
    TagsMessage.NotFound -> stringResource(R.string.tags_error_not_found)
    TagsMessage.DeleteFailed -> stringResource(R.string.tags_error_delete_failed)
    is TagsMessage.DeleteUndone -> stringResource(
        R.string.tags_message_delete_undone_format,
        message.tagName,
    )
    TagsMessage.DeleteUndoFailed -> stringResource(R.string.tags_message_delete_undo_failed)
    is TagsMessage.Merged -> stringResource(R.string.tags_message_merged_format, message.targetName)
    is TagsMessage.MergeUndone -> stringResource(
        R.string.tags_message_merge_undone_format,
        message.sourceName,
    )
    TagsMessage.MergeUndoFailed -> stringResource(R.string.tags_message_merge_undo_failed)
}
