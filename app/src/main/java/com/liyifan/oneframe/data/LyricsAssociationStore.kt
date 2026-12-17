/*
[INPUT]: 依赖 android.content.Context/SharedPreferences、java.util.Base64 与 util.AppLog
[OUTPUT]: 导出 LyricsAssociationStore（get、put、remove、removeAll）
[POS]: data 层的外挂歌词关联持久化入口。使用 SharedPreferences 的 lyrics_associations 文件，按媒体 URI 的 URL 安全 Base64 键保存单个 LRC 歌词 URI；PlayerLyricsController 选择歌词时写入、移除或自动恢复失败时删除、进入播放页时读取并校验可读性；损坏条目清理并记录 AppLog，读写失败记录日志后安全回退；非法键值忽略。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import android.content.Context
import com.liyifan.oneframe.util.AppLog
import java.util.Base64

class LyricsAssociationStore(context: Context) {
    private val preferences = context.applicationContext
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    /** 读取媒体 URI 对应的 LRC 歌词 URI；缺失、损坏或非法条目返回 null，损坏条目会被静默清理。 */
    fun get(mediaUri: String): String? {
        val key = associationKey(mediaUri) ?: return null
        val raw = try {
            preferences.getString(key, null)
        } catch (error: Exception) {
            AppLog.w(TAG, "读取歌词关联失败 length=${mediaUri.length}", error)
            return null
        }
        if (raw == null) return null
        if (!isValidLyricsUri(raw)) {
            AppLog.w(TAG, "清理损坏歌词关联 length=${mediaUri.length}")
            remove(mediaUri)
            return null
        }
        return raw
    }

    /** 写入媒体 URI 对应的 LRC 歌词 URI；参数非法或写入失败返回 false，不抛出异常。 */
    fun put(mediaUri: String, lyricsUri: String): Boolean {
        val key = associationKey(mediaUri) ?: return false
        if (!isValidLyricsUri(lyricsUri)) return false
        return try {
            preferences.edit().putString(key, lyricsUri).apply()
            true
        } catch (error: Exception) {
            AppLog.w(TAG, "保存歌词关联失败 length=${mediaUri.length}", error)
            false
        }
    }

    /** 删除媒体 URI 对应的歌词关联；缺失键、非法键或写入失败静默忽略，不抛出异常。 */
    fun remove(mediaUri: String) {
        removeAll(listOf(mediaUri))
    }

    /** 批量删除多个媒体 URI 对应的歌词关联；空集合与无效项静默跳过，写入失败不抛出异常。 */
    fun removeAll(mediaUris: Collection<String>) {
        val keys = mediaUris.mapNotNull(::associationKey)
        if (keys.isEmpty()) return
        try {
            val editor = preferences.edit()
            keys.forEach(editor::remove)
            editor.apply()
        } catch (error: Exception) {
            AppLog.w(TAG, "批量删除歌词关联失败 count=${keys.size}", error)
        }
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
