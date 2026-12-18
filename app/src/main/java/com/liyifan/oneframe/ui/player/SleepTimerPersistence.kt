/*
[INPUT]: 依赖 android.content.Context、domain.SleepTimerOption 与同包 DeferredSharedPreferences；纯计算仅依赖 Kotlin 标准库
[OUTPUT]: 导出 StoredSleepTimer、SleepTimerStorage、SharedPreferencesSleepTimerStorage、NoOpSleepTimerStorage 与 internal SleepTimerPersistence（toWallDeadlineMs、remainingMsFromWallDeadline、wallDeadlineFromElapsed、elapsedDeadlineFromWall）
[POS]: ui/player 睡眠定时的持久化与时钟换算边界。PlayerSleepTimerCoordinator 写入 wall-clock 截止时间，进程重建、配置变更或设备重启后由本对象换算回 elapsedRealtime 截止时间；SharedPreferencesSleepTimerStorage 经 DeferredSharedPreferences 惰性获取 player_sleep_timer 偏好句柄，构造期不触发 getSharedPreferences 同步读盘，首次读写通常在协调器 IO 恢复路径完成；纯换算函数不依赖 Android，供 JVM 单测覆盖。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.content.Context

data class StoredSleepTimer(
    val optionKey: String?,
    val wallDeadlineMs: Long?,
    val customMinutes: Int?,
)

interface SleepTimerStorage {
    fun load(): StoredSleepTimer?
    fun save(optionKey: String?, wallDeadlineMs: Long?, customMinutes: Int?)
    fun clear()
}

object NoOpSleepTimerStorage : SleepTimerStorage {
    override fun load(): StoredSleepTimer? = null
    override fun save(optionKey: String?, wallDeadlineMs: Long?, customMinutes: Int?) = Unit
    override fun clear() = Unit
}

class SharedPreferencesSleepTimerStorage(context: Context) : SleepTimerStorage {
    private val preferences = DeferredSharedPreferences(context, PREFERENCES_NAME)

    override fun load(): StoredSleepTimer? = runCatching {
        val optionKey = preferences.getString(KEY_OPTION, null)?.takeIf { it.isNotBlank() }
        val deadline = if (preferences.contains(KEY_DEADLINE)) {
            preferences.getLong(KEY_DEADLINE, -1L).takeIf { it > 0L }
        } else {
            null
        }
        val customMinutes = if (preferences.contains(KEY_CUSTOM_MINUTES)) {
            preferences.getInt(KEY_CUSTOM_MINUTES, 0).takeIf { it > 0 }
        } else {
            null
        }
        if (optionKey == null && deadline == null) {
            null
        } else {
            StoredSleepTimer(optionKey = optionKey, wallDeadlineMs = deadline, customMinutes = customMinutes)
        }
    }.getOrNull()

    override fun save(optionKey: String?, wallDeadlineMs: Long?, customMinutes: Int?) {
        runCatching {
            val editor = preferences.edit().clear()
            if (optionKey != null) editor.putString(KEY_OPTION, optionKey)
            if (wallDeadlineMs != null) editor.putLong(KEY_DEADLINE, wallDeadlineMs)
            if (customMinutes != null) editor.putInt(KEY_CUSTOM_MINUTES, customMinutes)
            editor.apply()
        }
    }

    override fun clear() {
        runCatching { preferences.edit().clear().apply() }
    }

    companion object {
        const val PREFERENCES_NAME = "player_sleep_timer"
        const val KEY_OPTION = "option_key"
        const val KEY_DEADLINE = "wall_deadline_ms"
        const val KEY_CUSTOM_MINUTES = "custom_minutes"
    }
}

internal object SleepTimerPersistence {
    /** 将 elapsedRealtime 剩余时长换算为 wall-clock 截止时间，跨重启仍可比较。 */
    fun wallDeadlineFromElapsed(
        deadlineElapsedRealtimeMs: Long,
        nowElapsedRealtimeMs: Long,
        nowWallMs: Long,
    ): Long {
        val remaining = (deadlineElapsedRealtimeMs - nowElapsedRealtimeMs).coerceAtLeast(0L)
        return nowWallMs + remaining
    }

    /** 由 wall-clock 截止时间恢复 elapsedRealtime 截止时间；已过期返回 null。 */
    fun elapsedDeadlineFromWall(
        wallDeadlineMs: Long,
        nowElapsedRealtimeMs: Long,
        nowWallMs: Long,
    ): Long? {
        val remaining = wallDeadlineMs - nowWallMs
        if (remaining <= 0L) return null
        return nowElapsedRealtimeMs + remaining
    }

    /** 剩余毫秒数（不小于 0），供测试与恢复路径校验。 */
    fun remainingMsFromWallDeadline(wallDeadlineMs: Long, nowWallMs: Long): Long = (wallDeadlineMs - nowWallMs).coerceAtLeast(0L)
}
