/*
[INPUT]: 依赖 data（MediaRepository、MediaItemEntity）、domain.MediaSelectionPolicy、ui.components.launchUiAction、kotlinx.coroutines（CoroutineScope、Job、MutableStateFlow、StateFlow、asStateFlow、update、launch）、R.string/R.plurals 的 folder_* 资源与同包 FolderUiState、FolderMessage、FolderUndoAction、MediaUndo、mediaUndoFor、removalMessage、removalFolderMessage
[OUTPUT]: 导出 internal 类 FolderMediaActionController（toggleFavorite、setSelectedFavorite、resetSelectedWatched、markSelectedWatched、hideMediaIds、hideSelectedMedia、undoLastHide、removeMediaIds、removeSelectedMedia、undoLastRemoval 与 pendingUndo StateFlow）
[POS]: ui/folder 的批量媒体动作委托。统一批量操作守卫（batchJob 互斥、取消重抛、失败日志与消息）、收藏去重在途集合、隐藏 id 快照与移除撤销快照；隐藏与移除前快照标签关联与外挂字幕/歌词关联，撤销时按快照恢复条目、标签关联与外挂关联。由 FolderViewModel 持有并暴露统一公开方法。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.data.MediaRepository
import com.liyifan.oneframe.domain.MediaSelectionPolicy
import com.liyifan.oneframe.ui.components.launchUiAction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal class FolderMediaActionController(
    private val repository: MediaRepository,
    private val scope: CoroutineScope,
    private val currentState: () -> FolderUiState,
    private val clearSelection: () -> Unit,
    private val postMessage: (FolderMessage) -> Unit,
) {
    private val _pendingUndo = MutableStateFlow<MediaUndo?>(null)

    /** 最近一次成功批量移除的撤销快照；仅保留最近一批，撤销成功或无移除结果时为空。 */
    val pendingUndo: StateFlow<MediaUndo?> = _pendingUndo.asStateFlow()
    private var pendingHideUndoIds: List<Long> = emptyList()
    private var batchJob: Job? = null
    private val favoriteMutationsInFlight = mutableSetOf<Long>()

    /** 切换条目收藏标记并写库；同一媒体写库进行中时忽略重复点击，失败提示重试。 */
    fun toggleFavorite(item: MediaItemEntity) {
        if (!favoriteMutationsInFlight.add(item.id)) return
        scope.launchUiAction(
            tag = "Folder",
            action = "toggleFavorite",
            detail = { "mediaId=${item.id}" },
            onFailure = {
                postMessage(FolderMessage.LocalizedInfo(R.string.folder_favorite_failed))
            },
            onFinally = { favoriteMutationsInFlight.remove(item.id) },
        ) {
            repository.setFavorite(id = item.id, favorite = !item.isFavorite)
        }
    }

    private fun selectedVisibleIds(state: FolderUiState): Set<Long> = MediaSelectionPolicy.retainSelectable(
        selectedIds = state.selectedIds,
        targets = state.items.map { it.toSelectionTarget() },
    )

    /**
     * 统一批量操作守卫：同一时间只运行一个批量任务；取消原样重抛；其他异常记录日志并发送 [failureMessage]。
     */
    private fun launchBatch(failureMessage: FolderMessage, block: suspend () -> Unit) {
        if (batchJob?.isActive == true) return
        batchJob = scope.launchUiAction(
            tag = "Folder",
            action = "batchOperation",
            onFailure = { postMessage(failureMessage) },
        ) {
            block()
        }
    }

    /**
     * 把当前可见选中项批量设为 [favorite]。
     * 成功后清空选择并发出结果消息；写库失败保留选择并提示重试。
     */
    fun setSelectedFavorite(favorite: Boolean) {
        val state = currentState()
        val visibleSelectedIds = selectedVisibleIds(state)
        if (visibleSelectedIds.isEmpty()) return
        val count = visibleSelectedIds.size
        launchBatch(FolderMessage.LocalizedInfo(R.string.folder_favorite_failed)) {
            repository.setFavoriteBatch(ids = visibleSelectedIds, favorite = favorite)
            clearSelection()
            val message = if (favorite) {
                FolderMessage.LocalizedInfo(
                    R.plurals.folder_favorite_success_format,
                    listOf(count),
                    quantity = count,
                )
            } else {
                FolderMessage.LocalizedInfo(
                    R.plurals.folder_unfavorite_success_format,
                    listOf(count),
                    quantity = count,
                )
            }
            postMessage(message)
        }
    }

    /** 把当前可见选中项批量标记为未观看：进度归零并移出历史，清空选择并提示结果。 */
    fun resetSelectedWatched() {
        val state = currentState()
        val targets = state.items.map { it.toSelectionTarget() }
        val mediaIds = MediaSelectionPolicy.selectedMediaIds(state.selectedIds, targets)
        if (mediaIds.isEmpty()) return
        launchBatch(FolderMessage.LocalizedInfo(R.string.folder_mark_unwatched_failed)) {
            val affected = repository.resetWatchedBatch(mediaIds)
            if (affected > 0) {
                clearSelection()
                postMessage(
                    FolderMessage.LocalizedInfo(
                        R.plurals.folder_mark_unwatched_success_format,
                        listOf(affected),
                        quantity = affected,
                    ),
                )
            } else {
                postMessage(FolderMessage.LocalizedInfo(R.string.folder_mark_unwatched_failed))
            }
        }
    }

    /** 把当前可见选中项批量标记为已看完：写 positionMs=durationMs 并清空选择，失败提示重试。 */
    fun markSelectedWatched() {
        val state = currentState()
        val targets = state.items.map { it.toSelectionTarget() }
        val mediaIds = MediaSelectionPolicy.selectedMediaIds(state.selectedIds, targets)
        if (mediaIds.isEmpty()) return
        val expectedKnownCount = state.items.count { it.id in mediaIds && it.durationMs > 0L }
        launchBatch(FolderMessage.LocalizedInfo(R.string.folder_mark_watched_failed)) {
            val affected = repository.setWatchedBatch(mediaIds)
            val skipped = (mediaIds.size - affected).coerceAtLeast(0)
            when {
                affected > 0 && skipped > 0 -> {
                    clearSelection()
                    postMessage(
                        FolderMessage.LocalizedInfo(
                            R.plurals.folder_mark_watched_partial_format,
                            listOf(affected, skipped),
                            quantity = affected,
                        ),
                    )
                }
                affected > 0 -> {
                    clearSelection()
                    postMessage(
                        FolderMessage.LocalizedInfo(
                            R.plurals.folder_mark_watched_success_format,
                            listOf(affected),
                            quantity = affected,
                        ),
                    )
                }
                expectedKnownCount == 0 -> postMessage(
                    FolderMessage.LocalizedInfo(R.string.folder_mark_watched_unknown_duration),
                )
                else -> postMessage(
                    FolderMessage.LocalizedInfo(R.string.folder_mark_watched_failed),
                )
            }
        }
    }

    /**
     * 把当前可见选中项批量设为隐藏（仅改 isHidden，不删库与原始文件）。
     * 成功后清空选择并发出隐藏数量消息；写库失败保留选择并提示重试。
     */
    fun hideSelectedMedia() {
        val state = currentState()
        val visibleSelectedIds = selectedVisibleIds(state)
        if (visibleSelectedIds.isEmpty()) return
        hideMediaIds(visibleSelectedIds.toList())
    }

    /** 隐藏单个媒体（不要求进入多选）；沿用隐藏撤销快照与可撤销消息。 */
    fun hideMedia(mediaId: Long) {
        hideMediaIds(listOf(mediaId))
    }

    fun hideMediaIds(ids: List<Long>) {
        if (ids.isEmpty()) return
        launchBatch(FolderMessage.LocalizedInfo(R.string.folder_hide_failed)) {
            val affected = repository.setHiddenBatch(ids = ids, hidden = true)
            if (affected > 0) {
                pendingHideUndoIds = ids
                clearSelection()
                postMessage(
                    FolderMessage.LocalizedUndoable(
                        R.plurals.folder_hide_success_format,
                        listOf(affected),
                        quantity = affected,
                        undoAction = FolderUndoAction.HIDE,
                    ),
                )
            } else {
                postMessage(FolderMessage.LocalizedInfo(R.string.folder_hide_failed))
            }
        }
    }

    /** 撤销最近一次批量隐藏：按快照恢复显示；无快照或批量操作进行中直接返回，失败保留快照并提示重试。 */
    fun undoLastHide() {
        val ids = pendingHideUndoIds
        if (ids.isEmpty()) return
        launchBatch(FolderMessage.LocalizedInfo(R.string.folder_unhide_failed)) {
            val affected = repository.setHiddenBatch(ids = ids, hidden = false)
            if (affected > 0) {
                pendingHideUndoIds = emptyList()
                postMessage(
                    FolderMessage.LocalizedInfo(
                        R.plurals.folder_unhide_success_format,
                        listOf(affected),
                        quantity = affected,
                    ),
                )
            } else {
                postMessage(FolderMessage.LocalizedInfo(R.string.folder_unhide_failed))
            }
        }
    }

    /**
     * 从媒体库批量移除当前可见选中的媒体条目。
     * 成功后清空选择，保存实体快照并发出带「撤销」可点击或普通的结果消息；移除失败保留选择并提示重试。
     */
    fun removeSelectedMedia() {
        val state = currentState()
        val targets = state.items.map { it.toSelectionTarget() }
        val mediaIds = MediaSelectionPolicy.selectedMediaIds(state.selectedIds, targets)
        if (mediaIds.isEmpty()) return
        removeMediaIds(mediaIds.toList())
    }

    /** 从媒体库移除单个媒体条目（不要求进入多选）；与批量移除共用快照撤销管线。 */
    fun removeMedia(mediaId: Long) {
        removeMediaIds(listOf(mediaId))
    }

    fun removeMediaIds(mediaIds: List<Long>) {
        if (mediaIds.isEmpty()) return
        val state = currentState()
        launchBatch(FolderMessage.LocalizedInfo(R.string.folder_removal_failed)) {
            val tagSnapshot = repository.tags.getTagIdsForMedia(mediaIds)
            val associationUris = state.allItems
                .filter { item -> item.id in mediaIds }
                .map { item -> item.uri }
                .ifEmpty {
                    state.items.filter { item -> item.id in mediaIds }.map { item -> item.uri }
                }
            val associationSnapshot = repository.snapshotMediaAssociations(associationUris)
            val result = repository.removeMediaByIds(mediaIds)
            clearSelection()
            val text = removalMessage(result)
            val undo = mediaUndoFor(result, text, tagSnapshot, associationSnapshot)
            _pendingUndo.value = undo
            postMessage(removalFolderMessage(result, undoable = undo != null))
        }
    }

    /**
     * 撤销最近一次成功的批量移除：恢复快照条目并清空快照。
     * 无可撤销快照或批量操作进行中直接返回；恢复失败保留快照并提示重试。
     */
    fun undoLastRemoval() {
        val undo = _pendingUndo.value ?: return
        launchBatch(FolderMessage.LocalizedInfo(R.string.folder_restore_failed)) {
            repository.restoreMediaItems(undo.items)
            undo.tagIdsByMedia.forEach { (mediaId, tagIds) ->
                if (tagIds.isNotEmpty()) {
                    repository.tags.setTagsForMedia(listOf(mediaId), tagIds)
                }
            }
            repository.restoreMediaAssociations(undo.associations)
            _pendingUndo.value = null
            postMessage(
                FolderMessage.LocalizedInfo(
                    R.plurals.folder_restore_success_format,
                    listOf(undo.items.size),
                    quantity = undo.items.size,
                ),
            )
        }
    }
}
