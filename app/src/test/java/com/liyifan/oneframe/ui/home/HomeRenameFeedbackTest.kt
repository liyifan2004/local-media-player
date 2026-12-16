/*
[INPUT]: 依赖 JUnit 4；依赖主源码 data.FolderRenameResult、domain.FolderAliasError 与 ui.home.folderRenameErrorMessage
[OUTPUT]: 导出 HomeRenameFeedbackTest（文件夹重命名结果文案映射测试）
[POS]: ui/home 的单元测试。锁定 Success 无错误、Invalid 映射别名校验文案、NotFound 与 Failure 映射可读中文提示。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.home

import com.liyifan.oneframe.data.FolderRenameResult
import com.liyifan.oneframe.domain.FolderAliasError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HomeRenameFeedbackTest {
    @Test
    fun success_result_has_no_error_message() {
        assertNull(folderRenameErrorMessage(FolderRenameResult.Success))
    }

    @Test
    fun invalid_result_maps_alias_error_messages() {
        assertEquals(
            "显示名称不能为空",
            folderRenameErrorMessage(FolderRenameResult.Invalid(FolderAliasError.EMPTY)),
        )
        assertEquals(
            "显示名称不能超过 40 个字",
            folderRenameErrorMessage(FolderRenameResult.Invalid(FolderAliasError.TOO_LONG)),
        )
        assertEquals(
            "显示名称不能包含控制字符或斜杠",
            folderRenameErrorMessage(FolderRenameResult.Invalid(FolderAliasError.INVALID_CHARACTER)),
        )
    }

    @Test
    fun not_found_and_failure_map_readable_messages() {
        assertEquals("该文件夹已不在媒体库中", folderRenameErrorMessage(FolderRenameResult.NotFound))
        assertEquals("重命名失败，请重试", folderRenameErrorMessage(FolderRenameResult.Failure))
    }
}
