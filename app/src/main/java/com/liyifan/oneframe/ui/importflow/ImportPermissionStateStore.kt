/*
[INPUT]: 依赖 android.content.Context 与 SharedPreferences、kotlinx.coroutines.CancellationException；不依赖 Compose 或运行时上下文
[OUTPUT]: 导出 ImportPermissionStateStore 接口（loadPermanentlyDenied/savePermanentlyDenied）、SharedPreferencesImportPermissionStateStore（懒访问 SharedPreferences 避免构造期读盘）与 internal loadPermanentlyDeniedSafely 安全读取纯规则
[POS]: ui/importflow 的导入权限状态持久化边界。ImportViewModel 在 ioDispatcher 调用读写，避免 ImportRoute 组合期在主线程 getSharedPreferences/getBoolean；存储键为 import_permission_state/permanently_denied。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.importflow

import android.content.Context
import kotlinx.coroutines.CancellationException

/** 导入页永久拒绝标记的持久化边界。 */
interface ImportPermissionStateStore {
    fun loadPermanentlyDenied(): Boolean

    fun savePermanentlyDenied(denied: Boolean)
}

/** 安全读取永久拒绝标记：读盘失败回退 false，取消原样重抛。 */
internal fun loadPermanentlyDeniedSafely(store: ImportPermissionStateStore): Boolean =
    try {
        store.loadPermanentlyDenied()
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (_: Exception) {
        false
    }

/** 基于 SharedPreferences 的实现；SharedPreferences 句柄按需懒获取，须在 IO 线程调用。 */
class SharedPreferencesImportPermissionStateStore(context: Context) : ImportPermissionStateStore {
    private val appContext = context.applicationContext
    private val preferences by lazy {
        appContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    }

    override fun loadPermanentlyDenied(): Boolean =
        preferences.getBoolean(KEY_PERMANENTLY_DENIED, false)

    override fun savePermanentlyDenied(denied: Boolean) {
        preferences.edit().putBoolean(KEY_PERMANENTLY_DENIED, denied).apply()
    }

    companion object {
        const val PREFERENCES_NAME = "import_permission_state"
        const val KEY_PERMANENTLY_DENIED = "permanently_denied"
    }
}
