/*
[INPUT]: 依赖 domain.FolderAliasError
[OUTPUT]: 导出 FolderRenameResult（Success、Invalid(error)、NotFound、Failure）
[POS]: data 层文件夹重命名的结果契约。MediaRepository.renameFolder 返回该结果，HomeViewModel 映射为 Snackbar 与内联错误文案。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import com.liyifan.oneframe.domain.FolderAliasError

sealed interface FolderRenameResult {
    data object Success : FolderRenameResult

    data class Invalid(val error: FolderAliasError) : FolderRenameResult

    data object NotFound : FolderRenameResult

    data object Failure : FolderRenameResult
}
