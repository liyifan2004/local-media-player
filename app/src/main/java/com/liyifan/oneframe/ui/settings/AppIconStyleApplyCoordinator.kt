/*
[INPUT]: 依赖 android.content.Context/SharedPreferences、domain.AppIconStyle、system.AppIconApplyResult、kotlin.LazyThreadSafetyMode、kotlinx.coroutines（CoroutineScope、Dispatchers、SupervisorJob、launch）与 flow（MutableStateFlow、StateFlow、asStateFlow、update）、sync（Mutex、withLock）；调用同包 SettingsScreen.kt 的 applyAppIconStyleOnIo
[OUTPUT]: 导出 AppIconStyleApplyStorage 接口与 SharedPreferencesAppIconStyleApplyStorage、AppIconStyleApplyState、AppIconStyleApplyCoordinator 与进程级入口 AppIconStyleApply
[POS]: ui/settings 的应用图标样式应用协调器。以进程级 CoroutineScope 串行执行 AppIconManager.apply 并通过 Mutex 合并多次请求到最新样式，离开设置页或旋转不会取消在途切换；实际已应用样式持久化到 app_icon_apply_state 供下次核对与补做/重试，SharedPreferences 句柄经 lazy(SYNCHRONIZED) 在协调器 IO 协程首次读写时才获取，构造期不触碰磁盘解析，失败时记录 rollbackStyle 与 failureRevision 并回调回滚期望设置，避免系统图标与设置不一致。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import android.content.Context
import com.liyifan.oneframe.domain.AppIconStyle
import com.liyifan.oneframe.system.AppIconApplyResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal interface AppIconStyleApplyStorage {
    fun loadApplied(): AppIconStyle?
    fun saveApplied(style: AppIconStyle)
}

internal class SharedPreferencesAppIconStyleApplyStorage(context: Context) : AppIconStyleApplyStorage {
    private val appContext = context.applicationContext
    private val preferences by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        appContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    }

    override fun loadApplied(): AppIconStyle? {
        val raw = preferences.getString(KEY_APPLIED_STYLE, null) ?: return null
        return AppIconStyle.entries.firstOrNull { style -> style.storageKey == raw }
    }

    override fun saveApplied(style: AppIconStyle) {
        preferences.edit().putString(KEY_APPLIED_STYLE, style.storageKey).apply()
    }

    private companion object {
        const val PREFERENCES_NAME = "app_icon_apply_state"
        const val KEY_APPLIED_STYLE = "applied_style"
    }
}

internal data class AppIconStyleApplyState(
    val appliedStyle: AppIconStyle? = null,
    val applying: Boolean = false,
    val pendingStyle: AppIconStyle? = null,
    val failedStyle: AppIconStyle? = null,
    val rollbackStyle: AppIconStyle? = null,
    val failureRevision: Long = 0L,
)

internal class AppIconStyleApplyCoordinator(
    private val storage: AppIconStyleApplyStorage,
    private val applyStyle: suspend (AppIconStyle) -> AppIconApplyResult,
    private val scope: CoroutineScope,
    private val onRollback: (AppIconStyle) -> Unit = {},
) {
    private val drainMutex = Mutex()
    private val requested = MutableStateFlow<AppIconStyle?>(null)
    private var loaded = false
    private val _state = MutableStateFlow(AppIconStyleApplyState())
    val state: StateFlow<AppIconStyleApplyState> = _state.asStateFlow()

    /** 提交期望样式；在独立应用作用域串行执行，多次提交合并到最新目标，调用方取消不影响已提交任务。 */
    fun requestApply(style: AppIconStyle) {
        requested.value = style
        scope.launch { drainMutex.withLock { drainLocked() } }
    }

    private suspend fun drainLocked() {
        if (!loaded) {
            val stored = storage.loadApplied()
            loaded = true
            if (_state.value.appliedStyle == null && stored != null) {
                _state.update { it.copy(appliedStyle = stored) }
            }
        }
        while (true) {
            val target = requested.value ?: return finishApplying()
            val current = _state.value.appliedStyle
            if (target == current) return finishApplying()
            _state.update { it.copy(applying = true, pendingStyle = target) }
            val result = applyStyle(target)
            if (requested.value != target) {
                if (result is AppIconApplyResult.Success) {
                    storage.saveApplied(target)
                    _state.update { it.copy(appliedStyle = target) }
                }
                continue
            }
            when (result) {
                AppIconApplyResult.Success -> {
                    storage.saveApplied(target)
                    _state.update {
                        it.copy(
                            appliedStyle = target,
                            applying = false,
                            pendingStyle = null,
                        )
                    }
                    return
                }
                is AppIconApplyResult.Failure -> {
                    val rollback = _state.value.appliedStyle
                    _state.update {
                        it.copy(
                            applying = false,
                            pendingStyle = null,
                            failedStyle = target,
                            rollbackStyle = rollback,
                            failureRevision = it.failureRevision + 1L,
                        )
                    }
                    if (rollback != null) onRollback(rollback)
                    return
                }
            }
        }
    }

    private fun finishApplying() {
        if (_state.value.applying || _state.value.pendingStyle != null) {
            _state.update { it.copy(applying = false, pendingStyle = null) }
        }
    }
}

internal object AppIconStyleApply {
    @Volatile
    private var coordinator: AppIconStyleApplyCoordinator? = null

    fun get(
        context: Context,
        onRollback: (AppIconStyle) -> Unit,
    ): AppIconStyleApplyCoordinator =
        coordinator ?: synchronized(this) {
            coordinator ?: AppIconStyleApplyCoordinator(
                storage = SharedPreferencesAppIconStyleApplyStorage(context.applicationContext),
                applyStyle = { style -> applyAppIconStyleOnIo(context.applicationContext, style) },
                scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
                onRollback = onRollback,
            ).also { coordinator = it }
        }
}
