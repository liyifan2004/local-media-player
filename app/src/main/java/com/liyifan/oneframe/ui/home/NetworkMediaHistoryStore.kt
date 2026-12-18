/*
[INPUT]: 依赖 android.content.Context 与 SharedPreferences；依赖 kotlinx.coroutines（Dispatchers.IO、withContext）；依赖同包 NetworkMediaEntry、NetworkMediaHistoryCodec；依赖 util.AppLog
[OUTPUT]: 导出 NetworkMediaHistoryStore 接口（load 同步读取、suspend save 在 IO 线程写盘并返回是否写入成功）与 SharedPreferencesNetworkMediaHistoryStore（prefs 名 network_media_history，键 entries）
[POS]: ui/home 的网络媒体历史持久化边界。SharedPreferencesNetworkMediaHistoryStore 的 SharedPreferences 句柄经 by lazy 在首次读写时才获取，组合期 remember 构造不触发磁盘 XML 解析；用单键转义文本读写网络媒体记录，load 由调用方在 IO 线程调用，失败记录 AppLog 并回退空列表，save 在 Dispatchers.IO 以 commit 返回布尔结果并记录失败日志，调用方在挂起上下文等待结果后于主线程回滚状态并提示失败。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.home

import android.content.Context
import com.liyifan.oneframe.util.AppLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface NetworkMediaHistoryStore {
    fun load(): List<NetworkMediaEntry>
    /** 在 IO 线程写入网络媒体记录，成功返回 true；失败返回 false 供调用方回滚状态并提示。 */
    suspend fun save(entries: List<NetworkMediaEntry>): Boolean
}

class SharedPreferencesNetworkMediaHistoryStore(context: Context) : NetworkMediaHistoryStore {
    private val appContext = context.applicationContext
    private val preferences by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        appContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    }

    override fun load(): List<NetworkMediaEntry> = try {
        NetworkMediaHistoryCodec.decode(preferences.getString(KEY_ENTRIES, null))
    } catch (error: Exception) {
        AppLog.failure("Home", "networkMediaHistory.load", error)
        emptyList()
    }

    override suspend fun save(entries: List<NetworkMediaEntry>): Boolean =
        withContext(Dispatchers.IO) {
            try {
                preferences.edit()
                    .putString(KEY_ENTRIES, NetworkMediaHistoryCodec.encode(entries))
                    .commit()
            } catch (error: Exception) {
                AppLog.failure("Home", "networkMediaHistory.save", error)
                false
            }
        }

    companion object {
        const val PREFERENCES_NAME = "network_media_history"
        const val KEY_ENTRIES = "entries"
    }
}
