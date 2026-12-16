/*
[INPUT]: 依赖 JUnit 4；依赖主源码 data.MediaTitleRenameResult、domain.MediaTitleError 与 ui.folder.titleRenameErrorMessage
[OUTPUT]: 导出 FolderTitleRenameFeedbackTest（媒体显示标题更新结果文案映射测试）
[POS]: ui/folder 的单元测试。锁定 Success 无错误、Invalid 映射标题校验文案、NotFound 与 Failure 映射可读中文提示。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import com.liyifan.oneframe.data.MediaTitleRenameResult
import com.liyifan.oneframe.domain.MediaTitleError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FolderTitleRenameFeedbackTest {
    @Test
    fun success_result_has_no_error_message() {
        assertNull(titleRenameErrorMessage(MediaTitleRenameResult.Success))
    }

    @Test
    fun invalid_result_maps_title_error_messages() {
        assertEquals(
            "标题不能为空",
            titleRenameErrorMessage(MediaTitleRenameResult.Invalid(MediaTitleError.EMPTY)),
        )
        assertEquals(
            "标题不能超过 80 个字",
            titleRenameErrorMessage(MediaTitleRenameResult.Invalid(MediaTitleError.TOO_LONG)),
        )
        assertEquals(
            "标题不能包含控制字符",
            titleRenameErrorMessage(MediaTitleRenameResult.Invalid(MediaTitleError.INVALID_CHARACTER)),
        )
    }

    @Test
    fun not_found_and_failure_map_readable_messages() {
        assertEquals("该媒体已不在媒体库中", titleRenameErrorMessage(MediaTitleRenameResult.NotFound))
        assertEquals("标题更新失败，请重试", titleRenameErrorMessage(MediaTitleRenameResult.Failure))
    }
}
