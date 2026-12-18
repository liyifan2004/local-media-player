/*
[INPUT]: 依赖 Compose runtime（Composable/LaunchedEffect/Stable/getValue/mutableStateOf/rememberSaveable/setValue）、data.MediaItemEntity 与同包 PlayerMediaRemovalState、PlayerScreenState、isExternalMediaId
[OUTPUT]: 导出 internal PlayerErrorMessageState 状态持有者与 rememberPlayerErrorMessageState 组合函数
[POS]: ui/player 的播放错误遮罩状态层：从 ViewModel 媒体移除状态派生当前媒体在途移除与失败标记，持有移除确认弹窗可见性并在错误类别清空时复位，由 PlayerScreenLayout 组合并交给错误遮罩宿主。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.liyifan.oneframe.data.MediaItemEntity

@Stable
internal class PlayerErrorMessageState(
    val isInternalMedia: Boolean,
    val removingCurrentMedia: Boolean,
    val removeCurrentMediaFailed: Boolean,
    val showRemoveCurrentMediaDialog: Boolean,
    val onShowRemoveCurrentMediaDialogChange: (Boolean) -> Unit,
)

@Composable
internal fun rememberPlayerErrorMessageState(
    item: MediaItemEntity,
    mediaRemovalState: PlayerMediaRemovalState,
    ui: PlayerScreenState,
): PlayerErrorMessageState {
    var showRemoveCurrentMediaDialog by rememberSaveable(item.id, item.uri) {
        mutableStateOf(false)
    }
    // 在途移除与失败结果由 ViewModel 持有：旋转重建后继续显示进行中且不会重复发起请求。
    val removingCurrentMedia = mediaRemovalState.removingMediaId == item.id
    val removeCurrentMediaFailed = mediaRemovalState.failedMediaId == item.id && !removingCurrentMedia
    val isInternalMedia = item.id > 0L && !isExternalMediaId(item.id)
    LaunchedEffect(ui.playbackErrorCategory) {
        if (ui.playbackErrorCategory == null) {
            showRemoveCurrentMediaDialog = false
        }
    }
    return PlayerErrorMessageState(
        isInternalMedia = isInternalMedia,
        removingCurrentMedia = removingCurrentMedia,
        removeCurrentMediaFailed = removeCurrentMediaFailed,
        showRemoveCurrentMediaDialog = showRemoveCurrentMediaDialog,
        onShowRemoveCurrentMediaDialogChange = { showRemoveCurrentMediaDialog = it },
    )
}
