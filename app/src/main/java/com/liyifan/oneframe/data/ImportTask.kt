/*
[INPUT]: 依赖 kotlinx.coroutines（CancellationException、CoroutineScope、launch 与 Flow/StateFlow）、util.AppLog；依赖 domain.PlannedImportFolder、ImportSummary
[OUTPUT]: 导出 ImportTaskState（Idle / Running / Succeeded(summary, sourcePaths) / Failed(detail)）、ImportTaskTracker（状态机：tryStart/succeed/fail/consume，防重复启动并保留终态供消费）与 ImportTaskRunner（在应用级作用域执行导入并写入终态，不随调用方取消；异常写入 Failed 的同时记录 AppLog）
[POS]: data 层的后台导入任务状态与执行边界。MediaRepository 持有唯一实例并向 ImportViewModel 暴露状态；导入在应用级 externalScope 运行，离开页面不会取消，终态留在内存供下次进入的导入页读取。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import com.liyifan.oneframe.domain.ImportSummary
import com.liyifan.oneframe.domain.PlannedImportFolder
import com.liyifan.oneframe.util.AppLog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ImportTaskState {
    data object Idle : ImportTaskState

    data object Running : ImportTaskState

    data class Succeeded(
        val summary: ImportSummary,
        val sourcePaths: Set<String>,
    ) : ImportTaskState

    data class Failed(val detail: String?) : ImportTaskState
}

class ImportTaskTracker {
    private val _state = MutableStateFlow<ImportTaskState>(ImportTaskState.Idle)
    val state: StateFlow<ImportTaskState> = _state.asStateFlow()

    /** 仅当当前为空闲且无待消费终态时把状态原子切到 Running 并返回 true。 */
    fun tryStart(): Boolean {
        while (true) {
            val current = _state.value
            if (current !is ImportTaskState.Idle) return false
            if (_state.compareAndSet(current, ImportTaskState.Running)) return true
        }
    }

    fun succeed(summary: ImportSummary, sourcePaths: Set<String>) {
        _state.value = ImportTaskState.Succeeded(summary = summary, sourcePaths = sourcePaths)
    }

    fun fail(detail: String?) {
        _state.value = ImportTaskState.Failed(detail = detail)
    }

    /** 仅当当前状态仍等于 expected 时清回 Idle，避免并发消费覆盖新任务。 */
    fun consume(expected: ImportTaskState): Boolean =
        _state.compareAndSet(expected, ImportTaskState.Idle)
}

class ImportTaskRunner(
    private val scope: CoroutineScope,
    private val tracker: ImportTaskTracker,
    private val execute: suspend (List<PlannedImportFolder>) -> ImportSummary,
) {
    val state: StateFlow<ImportTaskState> = tracker.state

    /**
     * 在注入的 scope（应用级）启动批量导入；空计划或已有导入进行中返回 false。
     * 导入异常或取消时写入 Failed 终态，协程取消继续向上抛出。
     */
    fun start(plans: List<PlannedImportFolder>): Boolean {
        if (plans.isEmpty() || !tracker.tryStart()) return false
        val sourcePaths = plans.map { it.sourcePath }.toSet()
        scope.launch {
            try {
                val summary = execute(plans)
                tracker.succeed(summary = summary, sourcePaths = sourcePaths)
            } catch (cancelled: CancellationException) {
                tracker.fail(detail = null)
                throw cancelled
            } catch (error: Exception) {
                AppLog.e(
                    TAG,
                    "后台导入失败 sources=${sourcePaths.joinToString(",")}",
                    error,
                )
                tracker.fail(detail = error.message)
            }
        }
        return true
    }

    fun consume(expected: ImportTaskState): Boolean = tracker.consume(expected)

    private companion object {
        const val TAG = "ImportTaskRunner"
    }
}
