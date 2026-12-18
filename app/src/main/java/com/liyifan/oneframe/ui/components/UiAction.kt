/*
[INPUT]: 依赖 kotlinx.coroutines（CancellationException、CoroutineScope、Job、launch）、kotlinx.coroutines.flow.MutableStateFlow 与 util.AppLog
[OUTPUT]: 导出 UiActionResult（isSuccess/isFailure、成功值 value 与失败异常 error、success/failure 工厂）、suspend runUiAction 与 CoroutineScope.launchUiAction（可选忙碌闸门、取消重抛、AppLog 失败记录、成功/失败结果映射与 finally 清理）
[POS]: ui/components 的统一异步动作执行器。收藏、搜索、目录、标签、历史、首页与隐藏媒体 ViewModel 及目录控制器把一次性写库动作交给它，统一取消重抛与异常日志，避免各页复制 try/catch 模板。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import com.liyifan.oneframe.util.AppLog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/** 异步 UI 动作结果：成功携带返回值，失败携带已记录 AppLog 的异常。 */
class UiActionResult<out T> private constructor(
    private val result: Any?,
    val error: Exception?,
) {
    val isSuccess: Boolean
        get() = error == null

    val isFailure: Boolean
        get() = error != null

    /** 成功结果值；仅在 [isSuccess] 为 true 时读取。 */
    @Suppress("UNCHECKED_CAST")
    val value: T
        get() = result as T

    companion object {
        fun <T> success(value: T): UiActionResult<T> = UiActionResult(result = value, error = null)

        fun failure(error: Exception): UiActionResult<Nothing> =
            UiActionResult(result = null, error = error)
    }
}

/**
 * 执行一个 UI 异步动作：取消异常原样重抛，其余异常记录 AppLog 后返回失败结果；
 * 调用方据 [UiActionResult.isSuccess] 与 value/error 映射业务结果与消息。
 */
suspend fun <T> runUiAction(
    tag: String,
    action: String,
    detail: () -> String? = { null },
    block: suspend () -> T,
): UiActionResult<T> = try {
    UiActionResult.success(block())
} catch (cancellation: CancellationException) {
    throw cancellation
} catch (error: Exception) {
    AppLog.failure(tag, action, error, detail())
    UiActionResult.failure(error)
}

/**
 * 在 [CoroutineScope] 启动一次性 UI 动作：可选 [busy] 状态闸门在开始前抢占、finally 复位；
 * 成功经 [onSuccess] 映射结果与消息，异常经 [runUiAction] 记录 AppLog 后经 [onFailure] 映射消息；
 * [onFinally] 在成功、失败与取消时都会执行，用于清理在途集合。
 */
fun <T> CoroutineScope.launchUiAction(
    tag: String,
    action: String,
    detail: () -> String? = { null },
    busy: MutableStateFlow<Boolean>? = null,
    onSuccess: suspend (T) -> Unit = {},
    onFailure: suspend (Exception) -> Unit = {},
    onFinally: () -> Unit = {},
    block: suspend () -> T,
): Job? {
    if (busy != null && !busy.compareAndSet(expect = false, update = true)) return null
    return launch {
        try {
            val result = runUiAction(tag, action, detail, block)
            if (result.isSuccess) {
                onSuccess(result.value)
            } else {
                result.error?.let { error -> onFailure(error) }
            }
        } finally {
            busy?.value = false
            onFinally()
        }
    }
}
