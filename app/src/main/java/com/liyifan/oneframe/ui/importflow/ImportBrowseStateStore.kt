/*
[INPUT]: 依赖 android.content.Context 与 data.AppPreferences（惰性获取偏好文件、安全编辑与异常记录）；依赖同包 ImportBrowseState、ImportBrowseStateCodec
[OUTPUT]: 导出 ImportBrowseStateStore 接口与 SharedPreferencesImportBrowseStateStore（prefs 名 import_browse_state，键 browse_state，可经内部构造注入 AppPreferences）
[POS]: ui/importflow 的浏览状态持久化边界。ImportBrowseStateStore 供 ImportViewModel 注入与单元测试替换；SharedPreferencesImportBrowseStateStore 经 AppPreferences 在首次 IO 读写时才获取偏好文件，构造期不触碰磁盘，用单键转义文本读写，load/save 异常记录 AppLog 并安全回退，不影响导入主流程。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.importflow

import android.content.Context
import com.liyifan.oneframe.data.AppPreferences

interface ImportBrowseStateStore {
    fun load(): ImportBrowseState
    fun save(state: ImportBrowseState)
}

class SharedPreferencesImportBrowseStateStore internal constructor(
    private val preferences: AppPreferences,
) : ImportBrowseStateStore {
    constructor(context: Context) : this(AppPreferences(context, PREFERENCES_NAME, TAG))

    override fun load(): ImportBrowseState = runCatching {
        ImportBrowseStateCodec.decode(preferences.readString(KEY_BROWSE_STATE, null))
    }.getOrElse { ImportBrowseState() }

    override fun save(state: ImportBrowseState) {
        runCatching {
            preferences.putString(
                KEY_BROWSE_STATE,
                ImportBrowseStateCodec.encode(state),
                "保存导入浏览状态失败",
            )
        }
    }

    companion object {
        const val PREFERENCES_NAME = "import_browse_state"
        const val KEY_BROWSE_STATE = "browse_state"
        private const val TAG = "ImportBrowseStateStore"
    }
}
