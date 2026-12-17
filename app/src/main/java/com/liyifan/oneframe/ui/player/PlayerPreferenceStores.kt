/*
[INPUT]: 依赖 android.content.Context/SharedPreferences、util.AppLog 与同包 PlayerBrightnessStorage/PlayerBrightnessPersistence、PlayerTrackPreferenceStorage/TrackSelectionPreference/TrackSelectionPreferenceCodec、ExternalSubtitleTransformStore/SubtitleTransformPreference/SubtitleTransformCodec
[OUTPUT]: 导出 SharedPreferencesPlayerBrightnessStorage（player_brightness_prefs）、SharedPreferencesPlayerTrackPreferenceStorage（player_track_prefs）与 SharedPreferencesExternalSubtitleTransformStore（player_subtitle_transform_prefs）
[POS]: ui/player 的持久化存储适配层。三套 SharedPreferences 读写均捕获异常并经 AppLog 记录后安全回退；轨道选择按媒体 URI 存单条记录并以 @Synchronized 合并更新；外挂字幕变换按媒体 URI 存编码与时间偏移。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.content.Context
import com.liyifan.oneframe.util.AppLog

private const val PLAYER_PREFERENCES_TAG = "PlayerPreferenceStores"

internal class SharedPreferencesPlayerBrightnessStorage(context: Context) : PlayerBrightnessStorage {
    private val preferences = context.applicationContext
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    override fun load(): Float? = runCatching {
        PlayerBrightnessPersistence.decode(preferences.getString(KEY_BRIGHTNESS, null))
    }.onFailure { error ->
        AppLog.w(PLAYER_PREFERENCES_TAG, "读取播放亮度失败", error)
    }.getOrNull()

    override fun save(value: Float) {
        val encoded = PlayerBrightnessPersistence.encode(value) ?: return
        runCatching {
            preferences.edit().putString(KEY_BRIGHTNESS, encoded).apply()
        }.onFailure { error ->
            AppLog.w(PLAYER_PREFERENCES_TAG, "保存播放亮度失败", error)
        }
    }

    override fun clear() {
        runCatching {
            preferences.edit().remove(KEY_BRIGHTNESS).apply()
        }.onFailure { error ->
            AppLog.w(PLAYER_PREFERENCES_TAG, "清除播放亮度失败", error)
        }
    }

    companion object {
        const val PREFERENCES_NAME: String = "player_brightness_prefs"
        private const val KEY_BRIGHTNESS: String = "brightness"
    }
}

internal class SharedPreferencesPlayerTrackPreferenceStorage(context: Context) :
    PlayerTrackPreferenceStorage {
    private val preferences = context.applicationContext
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    override fun load(mediaUri: String): TrackSelectionPreference? = runCatching {
        TrackSelectionPreferenceCodec.decode(preferences.getString(keyOf(mediaUri), null))
    }.onFailure { error ->
        AppLog.w(PLAYER_PREFERENCES_TAG, "读取轨道偏好失败 length=${mediaUri.length}", error)
    }.getOrNull()

    override fun save(mediaUri: String, preference: TrackSelectionPreference) {
        runCatching {
            preferences.edit()
                .putString(keyOf(mediaUri), TrackSelectionPreferenceCodec.encode(preference))
                .apply()
        }.onFailure { error ->
            AppLog.w(PLAYER_PREFERENCES_TAG, "保存轨道偏好失败 length=${mediaUri.length}", error)
        }
    }

    override fun clear(mediaUri: String) {
        runCatching {
            preferences.edit().remove(keyOf(mediaUri)).apply()
        }.onFailure { error ->
            AppLog.w(PLAYER_PREFERENCES_TAG, "清除轨道偏好失败 length=${mediaUri.length}", error)
        }
    }

    @Synchronized
    override fun update(
        mediaUri: String,
        transform: (TrackSelectionPreference) -> TrackSelectionPreference,
    ) {
        val updated = transform(load(mediaUri) ?: TrackSelectionPreference())
        save(mediaUri, updated)
    }

    private fun keyOf(mediaUri: String): String = KEY_PREFIX + mediaUri

    companion object {
        const val PREFERENCES_NAME: String = "player_track_prefs"
        private const val KEY_PREFIX: String = "tracks:"
    }
}

internal class SharedPreferencesExternalSubtitleTransformStore(context: Context) :
    ExternalSubtitleTransformStore {
    private val preferences = context.applicationContext
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    override fun load(mediaUri: String): SubtitleTransformPreference? = runCatching {
        SubtitleTransformCodec.decode(preferences.getString(keyOf(mediaUri), null))
    }.onFailure { error ->
        AppLog.w(PLAYER_PREFERENCES_TAG, "读取字幕变换偏好失败 length=${mediaUri.length}", error)
    }.getOrNull()

    override fun save(mediaUri: String, preference: SubtitleTransformPreference) {
        runCatching {
            preferences.edit()
                .putString(keyOf(mediaUri), SubtitleTransformCodec.encode(preference))
                .apply()
        }.onFailure { error ->
            AppLog.w(PLAYER_PREFERENCES_TAG, "保存字幕变换偏好失败 length=${mediaUri.length}", error)
        }
    }

    override fun clear(mediaUri: String) {
        runCatching {
            preferences.edit().remove(keyOf(mediaUri)).apply()
        }.onFailure { error ->
            AppLog.w(PLAYER_PREFERENCES_TAG, "清除字幕变换偏好失败 length=${mediaUri.length}", error)
        }
    }

    private fun keyOf(mediaUri: String): String = KEY_PREFIX + mediaUri

    companion object {
        const val PREFERENCES_NAME: String = "player_subtitle_transform_prefs"
        private const val KEY_PREFIX: String = "transform:"
    }
}
