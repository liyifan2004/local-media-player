/*
[INPUT]: 依赖 android.content.Context/SharedPreferences；依赖 domain.SubtitleFilePolicy（associationKey、encodeAssociation、decodeAssociation）与 domain.SubtitleAssociation
[OUTPUT]: 导出 SubtitleAssociationStore（get、put、remove）
[POS]: data 层的外挂字幕关联持久化入口。使用 SharedPreferences 的 subtitle_associations 文件，按媒体 URI 的转义键保存单个外挂字幕关联；PlayerScreen 添加字幕时写入，移除或自动恢复发现文件不可读时删除，进入播放页时读取并在 IO 线程校验可读性。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import android.content.Context
import com.liyifan.oneframe.domain.SubtitleAssociation
import com.liyifan.oneframe.domain.SubtitleFilePolicy

class SubtitleAssociationStore(context: Context) {
    private val preferences = context.applicationContext
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    /** 读取媒体 URI 对应的外挂字幕关联；缺失、损坏或非法条目返回 null，损坏条目会被静默清理。 */
    fun get(mediaUri: String): SubtitleAssociation? {
        val key = SubtitleFilePolicy.associationKey(mediaUri) ?: return null
        val raw = runCatching { preferences.getString(key, null) }.getOrNull() ?: return null
        val decoded = SubtitleFilePolicy.decodeAssociation(raw)
        if (decoded == null) {
            remove(mediaUri)
        }
        return decoded
    }

    /** 写入媒体 URI 对应的外挂字幕关联；参数非法或写入失败返回 false，不抛出异常。 */
    fun put(mediaUri: String, association: SubtitleAssociation): Boolean {
        val key = SubtitleFilePolicy.associationKey(mediaUri) ?: return false
        val encoded = SubtitleFilePolicy.encodeAssociation(
            uri = association.uri,
            mimeType = association.mimeType,
            language = association.language,
            label = association.label,
        ) ?: return false
        return runCatching {
            preferences.edit().putString(key, encoded).apply()
            true
        }.getOrDefault(false)
    }

    /** 删除媒体 URI 对应的外挂字幕关联；缺失键或写入失败静默忽略，不抛出异常。 */
    fun remove(mediaUri: String) {
        val key = SubtitleFilePolicy.associationKey(mediaUri) ?: return
        runCatching {
            preferences.edit().remove(key).apply()
        }
    }

    private companion object {
        const val PREFERENCES_NAME = "subtitle_associations"
    }
}
