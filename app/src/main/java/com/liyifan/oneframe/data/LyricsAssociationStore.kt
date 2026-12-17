/*
[INPUT]: 依赖 android.content.Context、java.util.Base64、util.AppLog 与同包 AppPreferences
[OUTPUT]: 导出 LyricsAssociationAccess 接口（get、put、removeAll）与实现它的 LyricsAssociationStore（get、put、remove、removeAll）
[POS]: data 层的外挂歌词关联持久化入口。使用 AppPreferences 封装的 lyrics_associations 文件，按媒体 URI 的 URL 安全 Base64 键保存单个 LRC 歌词 URI；PlayerLyricsController 选择歌词时写入、移除或自动恢复失败时删除、进入播放页时读取并校验可读性；MediaRepository 经 LyricsAssociationAccess 读取快照、撤销时写回并在批量移除媒体条目时清理；损坏条目清理并记录 AppLog，读写失败经 AppPreferences 记录日志后安全回退；非法键值忽略。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import android.content.Context
import com.liyifan.oneframe.util.AppLog
import java.util.Base64

/** 外挂歌词关联读写边界，供 MediaRepository 注入与纯 JVM 测试替换。 */
interface LyricsAssociationAccess {
    fun get(mediaUri: String): String?
    fun put(mediaUri: String, lyricsUri: String): Boolean
    fun removeAll(mediaUris: Collection<String>)
}

class LyricsAssociationStore(context: Context) : LyricsAssociationAccess {
    private val preferences = AppPreferences(context, PREFERENCES_NAME, TAG)

    /** 读取媒体 URI 对应的 LRC 歌词 URI；缺失、损坏或非法条目返回 null，损坏条目会被静默清理。 */
    override fun get(mediaUri: String): String? {
        val key = associationKey(mediaUri) ?: return null
        val raw = preferences.getString(key, "读取歌词关联失败 length=${mediaUri.length}") ?: return null
        if (!isValidLyricsUri(raw)) {
            AppLog.w(TAG, "清理损坏歌词关联 length=${mediaUri.length}")
            remove(mediaUri)
            return null
        }
        return raw
    }

    /** 写入媒体 URI 对应的 LRC 歌词 URI；参数非法或写入失败返回 false，不抛出异常。 */
    override fun put(mediaUri: String, lyricsUri: String): Boolean {
        val key = associationKey(mediaUri) ?: return false
        if (!isValidLyricsUri(lyricsUri)) return false
        return preferences.putString(key, lyricsUri, "保存歌词关联失败 length=${mediaUri.length}")
    }

    /** 删除媒体 URI 对应的歌词关联；缺失键、非法键或写入失败静默忽略，不抛出异常。 */
    fun remove(mediaUri: String) {
        removeAll(listOf(mediaUri))
    }

    /** 批量删除多个媒体 URI 对应的歌词关联；空集合与无效项静默跳过，写入失败不抛出异常。 */
    override fun removeAll(mediaUris: Collection<String>) {
        val keys = mediaUris.mapNotNull(::associationKey)
        if (keys.isEmpty()) return
        preferences.removeAll(keys, "批量删除歌词关联失败 count=${keys.size}")
    }

    private fun associationKey(mediaUri: String): String? {
        if (!isValidText(mediaUri)) return null
        return try {
            KEY_PREFIX + Base64.getUrlEncoder().withoutPadding()
                .encodeToString(mediaUri.toByteArray(Charsets.UTF_8))
        } catch (error: Exception) {
            AppLog.w(TAG, "生成歌词关联键失败 length=${mediaUri.length}", error)
            null
        }
    }

    private fun isValidLyricsUri(uri: String): Boolean =
        isValidText(uri) && uri.none { it == '\n' || it == '\r' || it == '\u0000' }

    private fun isValidText(value: String): Boolean =
        value.isNotBlank() && value.length <= MAX_VALUE_LENGTH

    private companion object {
        const val TAG = "LyricsAssociationStore"
        const val PREFERENCES_NAME = "lyrics_associations"
        const val KEY_PREFIX = "lyrics:"
        const val MAX_VALUE_LENGTH = 8192
    }
}
