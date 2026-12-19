/*
[INPUT]: 依赖 data.undo（UndoRepository、UndoResult）与同包 AppNotice、AppNoticeBus、AppNoticeTone、UndoOffer、UndoOfferSource、UndoOfferUi；依赖 R.string.notice_undo_failed
[OUTPUT]: 导出 RepositoryUndoOfferSource，把撤销仓库的记录映射为提示宿主可消费的 UndoOfferSource
[POS]: ui/notice 与 data/undo 之间唯一的接线。MainActivity 用它把 container.undoRepository 交给 AppNoticeHost；撤销失败时经 AppNoticeBus 投递一条 danger 提示，不静默吞掉失败
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.notice

import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.undo.UndoRepository
import com.liyifan.oneframe.data.undo.UndoResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** 撤销仓库适配器：把 data.undo 的记录映射为提示宿主契约。 */
class RepositoryUndoOfferSource(
    private val repository: UndoRepository,
) : UndoOfferSource {
    override val offers: Flow<UndoOffer> = repository.offers.map { UndoOfferUi(id = it.id, summary = it.summary) }

    override suspend fun pendingRecovery(): UndoOffer? = repository.pendingRecovery()?.let {
        UndoOfferUi(id = it.id, summary = it.summary)
    }

    override suspend fun undo(id: Long) {
        when (repository.undo(id)) {
            UndoResult.Restored, UndoResult.AlreadyRestored -> Unit
            UndoResult.NotFound, UndoResult.Expired, is UndoResult.Failed -> AppNoticeBus.post(
                AppNotice.resource(
                    id = "$UNDO_FAILED_NOTICE_ID_PREFIX$id",
                    resId = R.string.notice_undo_failed,
                    tone = AppNoticeTone.DANGER,
                ),
            )
        }
    }

    private companion object {
        const val UNDO_FAILED_NOTICE_ID_PREFIX = "undo-failed-"
    }
}
