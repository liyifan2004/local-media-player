/*
[INPUT]: 依赖 android.content.Context 与 SharedPreferences；依赖同包 NetworkMediaEntry、NetworkMediaHistoryCodec
[OUTPUT]: 导出 NetworkMediaHistoryStore 接口与 SharedPreferencesNetworkMediaHistoryStore（prefs 名 network_media_history，键 entries）
[POS]: ui/home 的网络媒体历史持久化边界。SharedPreferencesNetworkMediaHistoryStore 用单键转义文本读写网络媒体记录，load/save 经 runCatching 异常静默回退，不影响播放主流程。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.home

import android.content.Context

interface NetworkMediaHistoryStore {
    fun load(): List<NetworkMediaEntry>
    fun save(entries: List<NetworkMediaEntry>)
}

class SharedPreferencesNetworkMediaHistoryStore(context: Context) : NetworkMediaHistoryStore {
    private val preferences = context.applicationContext
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    override fun load(): List<NetworkMediaEntry> = runCatching {
        NetworkMediaHistoryCodec.decode(preferences.getString(KEY_ENTRIES, null))
    }.getOrElse { emptyList() }

    override fun save(entries: List<NetworkMediaEntry>) {
        runCatching {
            preferences.edit()
                .putString(KEY_ENTRIES, NetworkMediaHistoryCodec.encode(entries))
                .apply()
        }
    }

    companion object {
        const val PREFERENCES_NAME = "network_media_history"
        const val KEY_ENTRIES = "entries"
    }
}
