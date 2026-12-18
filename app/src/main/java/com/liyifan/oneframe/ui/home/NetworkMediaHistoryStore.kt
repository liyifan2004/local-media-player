/*
[INPUT]: 依赖 android.content.Context、data.AppPreferences（惰性获取偏好文件、安全编辑与异常记录）；依赖 kotlinx.coroutines（Dispatchers.IO、withContext）；依赖同包 NetworkMediaEntry、NetworkMediaHistoryCodec；依赖 util.AppLog
[OUTPUT]: 导出 NetworkMediaHistoryStore 接口（load 同步读取、suspend save 在 IO 线程写盘并返回是否写入成功）与 SharedPreferencesNetworkMediaHistoryStore（prefs 名 network_media_history，键 entries，可经内部构造注入 AppPreferences）
[POS]: ui/home 的网络媒体历史持久化边界。SharedPreferencesNetworkMediaHistoryStore 经 AppPreferences 在首次读写时才获取偏好文件，组合期 remember 构造不触发磁盘 XML 解析；用单键转义文本读写网络媒体记录，load 由调用方在 IO 线程调用，失败记录 AppLog 并回退空列表，save 在 Dispatchers.IO 以 commit 返回布尔结果并记录失败日志，调用方在挂起上下文等待结果后于主线程回滚状态并提示失败。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.home

import android.content.Context
import com.liyifan.oneframe.data.AppPreferences
import com.liyifan.oneframe.util.AppLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface NetworkMediaHistoryStore {
    fun load(): List<NetworkMediaEntry>
    /** 在 IO 线程写入网络媒体记录，成功返回 true；失败返回 false 供调用方回滚状态并提示。 */
    suspend fun save(entries: List<NetworkMediaEntry>): Boolean
}

class SharedPreferencesNetworkMediaHistoryStore internal constructor(
    private val preferences: AppPreferences,
) : NetworkMediaHistoryStore {
    constructor(context: Context) : this(AppPreferences(context, PREFERENCES_NAME, TAG))

    override fun load(): List<NetworkMediaEntry> = try {
        NetworkMediaHistoryCodec.decode(
            preferences.getString(KEY_ENTRIES, "networkMediaHistory.load 失败"),
        )
    } catch (error: Exception) {
        AppLog.failure(TAG, "networkMediaHistory.load", error)
        emptyList()
    }

    override suspend fun save(entries: List<NetworkMediaEntry>): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val encoded = NetworkMediaHistoryCodec.encode(entries)
                preferences.edit("networkMediaHistory.save 失败")
                    .putString(KEY_ENTRIES, encoded)
                    .commit()
            } catch (error: Exception) {
                AppLog.failure(TAG, "networkMediaHistory.save", error)
                false
            }
        }

    companion object {
        const val PREFERENCES_NAME = "network_media_history"
        const val KEY_ENTRIES = "entries"
        private const val TAG = "Home"
    }
}
