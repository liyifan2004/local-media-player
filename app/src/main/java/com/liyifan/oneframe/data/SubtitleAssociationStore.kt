/*
[INPUT]: 依赖 android.content.Context、util.AppLog；依赖 domain.SubtitleFilePolicy（associationKey、encodeAssociation、decodeAssociation）、domain.SubtitleAssociation 与同包 AppPreferences
[OUTPUT]: 导出 SubtitleAssociationAccess 接口（get、put、removeAll）与实现它的 SubtitleAssociationStore（get、put、remove、removeAll）
[POS]: data 层的外挂字幕关联持久化入口。使用 AppPreferences 封装的 subtitle_associations 文件，按媒体 URI 的转义键保存单个外挂字幕关联；PlayerScreen 添加字幕时写入，移除或自动恢复发现文件不可读时删除，进入播放页时读取并在 IO 线程校验可读性；MediaRepository 经 SubtitleAssociationAccess 读取快照、撤销时写回并在批量移除媒体条目时调用 removeAll 清理对应关联；损坏条目清理与读写失败均记录 AppLog 后安全回退。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import android.content.Context
import com.liyifan.oneframe.domain.SubtitleAssociation
import com.liyifan.oneframe.domain.SubtitleFilePolicy
import com.liyifan.oneframe.util.AppLog

/** 外挂字幕关联读写边界，供 MediaRepository 注入与纯 JVM 测试替换。 */
interface SubtitleAssociationAccess {
    fun get(mediaUri: String): SubtitleAssociation?
    fun put(mediaUri: String, association: SubtitleAssociation): Boolean
    fun removeAll(mediaUris: Collection<String>)
}

class SubtitleAssociationStore(context: Context) : SubtitleAssociationAccess {
    private val preferences = AppPreferences(context, PREFERENCES_NAME, TAG)

    /** 读取媒体 URI 对应的外挂字幕关联；缺失、损坏或非法条目返回 null，损坏条目会被静默清理。 */
    override fun get(mediaUri: String): SubtitleAssociation? {
        val key = SubtitleFilePolicy.associationKey(mediaUri) ?: return null
        val raw = preferences.getString(key, "读取字幕关联失败 length=${mediaUri.length}") ?: return null
        val decoded = SubtitleFilePolicy.decodeAssociation(raw)
        if (decoded == null) {
            AppLog.w(TAG, "清理损坏字幕关联 length=${mediaUri.length}")
            remove(mediaUri)
        }
        return decoded
    }

    /** 写入媒体 URI 对应的外挂字幕关联；参数非法或写入失败返回 false，不抛出异常。 */
    override fun put(mediaUri: String, association: SubtitleAssociation): Boolean {
        val key = SubtitleFilePolicy.associationKey(mediaUri) ?: return false
        val encoded = SubtitleFilePolicy.encodeAssociation(
            uri = association.uri,
            mimeType = association.mimeType,
            language = association.language,
            label = association.label,
        ) ?: return false
        return preferences.putString(key, encoded, "保存字幕关联失败 length=${mediaUri.length}")
    }

    /** 删除媒体 URI 对应的外挂字幕关联；缺失键或写入失败静默忽略，不抛出异常。 */
    fun remove(mediaUri: String) = removeAll(listOf(mediaUri))

    /** 批量删除多个媒体 URI 的外挂字幕关联；空键或写入失败静默忽略，不抛出异常。 */
    override fun removeAll(mediaUris: Collection<String>) {
        val keys = mediaUris.asSequence()
            .mapNotNull { SubtitleFilePolicy.associationKey(it) }
            .distinct()
            .toList()
        if (keys.isEmpty()) return
        preferences.removeAll(keys, "批量删除字幕关联失败 count=${keys.size}")
    }

    private companion object {
        const val TAG = "SubtitleAssociationStore"
        const val PREFERENCES_NAME = "subtitle_associations"
    }
}
