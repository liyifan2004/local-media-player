/*
[INPUT]: 依赖 Compose runtime 与 ui.res.stringResource 与 R.string 的 folder_*、tags_* 字符串资源；依赖 domain（FolderAliasPolicy、MediaTitlePolicy、TagPolicy、FolderAliasError）；依赖同包 FolderTitleError、FolderTagError
[OUTPUT]: 导出可组合错误文案映射 folderAliasErrorMessage、folderTitleErrorMessage、folderTagErrorMessage（含 FolderTagError.ASSOCIATE_FAILED 映射到 folder_tag_create_associate_failed）
[POS]: ui/folder 的输入校验错误资源映射层。RenameMediaDialog、FolderTagDialog 与首页重命名弹窗按错误枚举调用对应函数，把校验与结果错误按当前语言渲染为文案。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.FolderAliasError
import com.liyifan.oneframe.domain.FolderAliasPolicy
import com.liyifan.oneframe.domain.MediaTitlePolicy
import com.liyifan.oneframe.domain.TagPolicy

@Composable
internal fun folderAliasErrorMessage(error: FolderAliasError): String = when (error) {
    FolderAliasError.EMPTY -> stringResource(R.string.folder_alias_error_empty)
    FolderAliasError.TOO_LONG -> stringResource(
        R.string.folder_alias_error_too_long,
        FolderAliasPolicy.MAX_ALIAS_CODE_POINTS,
    )
    FolderAliasError.INVALID_CHARACTER -> stringResource(R.string.folder_alias_error_invalid)
}

@Composable
internal fun folderTitleErrorMessage(error: FolderTitleError): String = when (error) {
    FolderTitleError.EMPTY -> stringResource(R.string.folder_rename_title_error_empty)
    FolderTitleError.TOO_LONG -> stringResource(
        R.string.folder_rename_title_error_too_long,
        MediaTitlePolicy.MAX_TITLE_CODE_POINTS,
    )
    FolderTitleError.INVALID_CHARACTER ->
        stringResource(R.string.folder_rename_title_error_invalid)
    FolderTitleError.MEDIA_MISSING ->
        stringResource(R.string.folder_rename_title_error_media_missing)
    FolderTitleError.RENAME_FAILED ->
        stringResource(R.string.folder_rename_title_error_failed)
}

@Composable
internal fun folderTagErrorMessage(error: FolderTagError): String = when (error) {
    FolderTagError.NAME_EMPTY -> stringResource(R.string.tags_error_name_empty)
    FolderTagError.NAME_TOO_LONG -> stringResource(
        R.string.tags_error_name_too_long,
        TagPolicy.MAX_NAME_CODE_POINTS,
    )
    FolderTagError.NAME_INVALID -> stringResource(R.string.tags_error_name_invalid)
    FolderTagError.DUPLICATE_NAME -> stringResource(R.string.tags_error_duplicate)
    FolderTagError.NOT_FOUND -> stringResource(R.string.tags_error_not_found)
    FolderTagError.CREATE_FAILED -> stringResource(R.string.tags_error_create_failed)
    FolderTagError.UPDATE_FAILED -> stringResource(R.string.folder_tag_update_failed)
    FolderTagError.ASSOCIATE_FAILED -> stringResource(R.string.folder_tag_create_associate_failed)
}
