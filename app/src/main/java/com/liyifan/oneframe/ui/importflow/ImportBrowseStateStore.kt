/*
[INPUT]: 依赖 android.content.Context 与 SharedPreferences；依赖同包 ImportBrowseState、ImportBrowseStateCodec
[OUTPUT]: 导出 ImportBrowseStateStore 接口与 SharedPreferencesImportBrowseStateStore（prefs 名 import_browse_state，键 browse_state，SharedPreferences 句柄按需 lazy 获取）
[POS]: ui/importflow 的浏览状态持久化边界。ImportBrowseStateStore 供 ImportViewModel 注入与单元测试替换；SharedPreferencesImportBrowseStateStore 构造期不触碰磁盘，首次 IO 读写时才获取 SharedPreferences 实例，用单键转义文本读写，load/save 异常均静默回退，不影响导入主流程。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.importflow

import android.content.Context

interface ImportBrowseStateStore {
    fun load(): ImportBrowseState
    fun save(state: ImportBrowseState)
}

class SharedPreferencesImportBrowseStateStore(context: Context) : ImportBrowseStateStore {
    private val appContext = context.applicationContext
    private val preferences by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        appContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    }

    override fun load(): ImportBrowseState = runCatching {
        ImportBrowseStateCodec.decode(preferences.getString(KEY_BROWSE_STATE, null))
    }.getOrElse { ImportBrowseState() }

    override fun save(state: ImportBrowseState) {
        runCatching {
            preferences.edit()
                .putString(KEY_BROWSE_STATE, ImportBrowseStateCodec.encode(state))
                .apply()
        }
    }

    companion object {
        const val PREFERENCES_NAME = "import_browse_state"
        const val KEY_BROWSE_STATE = "browse_state"
    }
}
