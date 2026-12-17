/*
[INPUT]: 依赖 android.content.Context/SharedPreferences 与 util.AppLog
[OUTPUT]: 导出 AppPreferences（getString、putString、removeAll：统一捕获异常、记录 AppLog 并返回安全结果）
[POS]: data 层的 SharedPreferences 统一封装。LyricsAssociationStore 与 SubtitleAssociationStore 通过它读写各自命名空间文件，集中处理异常日志与 apply 写入，store 只保留键编码与业务规则校验。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import android.content.Context
import com.liyifan.oneframe.util.AppLog

internal class AppPreferences(
    context: Context,
    fileName: String,
    private val tag: String,
) {
    private val preferences = context.applicationContext
        .getSharedPreferences(fileName, Context.MODE_PRIVATE)

    /** 读取字符串键；异常时记录 failureMessage 并返回 null。 */
    fun getString(key: String, failureMessage: String): String? =
        try {
            preferences.getString(key, null)
        } catch (error: Exception) {
            AppLog.w(tag, failureMessage, error)
            null
        }

    /** 写入字符串键；异常时记录 failureMessage 并返回 false。 */
    fun putString(key: String, value: String, failureMessage: String): Boolean =
        try {
            preferences.edit().putString(key, value).apply()
            true
        } catch (error: Exception) {
            AppLog.w(tag, failureMessage, error)
            false
        }

    /** 批量删除键；空集合直接返回 true，异常时记录 failureMessage 并返回 false。 */
    fun removeAll(keys: Collection<String>, failureMessage: String): Boolean {
        if (keys.isEmpty()) return true
        return try {
            val editor = preferences.edit()
            for (key in keys) {
                editor.remove(key)
            }
            editor.apply()
            true
        } catch (error: Exception) {
            AppLog.w(tag, failureMessage, error)
            false
        }
    }
}
