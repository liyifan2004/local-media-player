/*
[INPUT]: 依赖 JUnit 4；依赖主源码 R.string.home_* 与 folder_alias_error_*、data.FolderRenameResult、domain（FolderAliasError、FolderAliasPolicy）与 ui.home.folderRenameResultMessage/HomeMessage
[OUTPUT]: 导出 HomeRenameFeedbackTest（文件夹重命名结果资源消息映射测试）
[POS]: ui/home 的单元测试。锁定 Success 无错误、Invalid 映射别名校验资源与参数、NotFound 与 Failure 映射可读资源消息。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.home

import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.FolderRenameResult
import com.liyifan.oneframe.domain.FolderAliasError
import com.liyifan.oneframe.domain.FolderAliasPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HomeRenameFeedbackTest {
    @Test
    fun success_result_has_no_error_message() {
        assertNull(folderRenameResultMessage(FolderRenameResult.Success))
    }

    @Test
    fun invalid_result_maps_alias_error_resources() {
        assertEquals(
            HomeMessage(R.string.folder_alias_error_empty),
            folderRenameResultMessage(FolderRenameResult.Invalid(FolderAliasError.EMPTY)),
        )
        assertEquals(
            HomeMessage(
                R.string.folder_alias_error_too_long,
                listOf(FolderAliasPolicy.MAX_ALIAS_CODE_POINTS),
            ),
            folderRenameResultMessage(FolderRenameResult.Invalid(FolderAliasError.TOO_LONG)),
        )
        assertEquals(
            HomeMessage(R.string.folder_alias_error_invalid),
            folderRenameResultMessage(FolderRenameResult.Invalid(FolderAliasError.INVALID_CHARACTER)),
        )
    }

    @Test
    fun not_found_and_failure_map_resource_messages() {
        assertEquals(
            HomeMessage(R.string.home_rename_folder_missing),
            folderRenameResultMessage(FolderRenameResult.NotFound),
        )
        assertEquals(
            HomeMessage(R.string.home_rename_failed),
            folderRenameResultMessage(FolderRenameResult.Failure),
        )
    }
}
