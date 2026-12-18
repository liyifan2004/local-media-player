/*
[INPUT]: 依赖 android.content.Context/SharedPreferences、kotlinx.coroutines（Dispatchers、withContext）、util.AppLog 与同包 PlayerBrightnessStorage/PlayerBrightnessPersistence、PlayerTrackPreferenceStorage/TrackSelectionPreference/TrackSelectionPreferenceCodec、ExternalSubtitleTransformStore/SubtitleTransformPreference/SubtitleTransformCodec
[OUTPUT]: 导出 DeferredSharedPreferences（惰性获取 SharedPreferences 的读写代理，提供 getString/getBoolean/getLong/getInt/contains/edit）、PlayerPreferenceStoreWarmUp（warmUp 经 Dispatchers.IO 预热三套偏好文件）、SharedPreferencesPlayerBrightnessStorage（player_brightness_prefs）、SharedPreferencesPlayerTrackPreferenceStorage（player_track_prefs）与 SharedPreferencesExternalSubtitleTransformStore（player_subtitle_transform_prefs）
[POS]: ui/player 的持久化存储适配层。三套播放器偏好与睡眠定时存储经 DeferredSharedPreferences 在首次实际读写时才获取实例，构造期不触碰磁盘；读写均捕获异常并经 AppLog 记录后安全回退；轨道选择按媒体 URI 存单条记录并以 @Synchronized 合并更新；外挂字幕变换按媒体 URI 存编码与时间偏移。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.content.Context
import android.content.SharedPreferences
import com.liyifan.oneframe.util.AppLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val PLAYER_PREFERENCES_TAG = "PlayerPreferenceStores"
private const val WARM_UP_KEY = "warm_up_probe"

/** 惰性获取 SharedPreferences 的读写代理：构造不触发 getSharedPreferences，首次读写时才创建实例。 */
internal class DeferredSharedPreferences(
    context: Context,
    private val fileName: String,
) {
    private val appContext: Context = context.applicationContext ?: context
    private val delegate: SharedPreferences by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        appContext.getSharedPreferences(fileName, Context.MODE_PRIVATE)
    }

    fun warmUp() {
        delegate.getString(WARM_UP_KEY, null)
    }

    fun getString(key: String, defaultValue: String?): String? =
        delegate.getString(key, defaultValue)

    fun getBoolean(key: String, defaultValue: Boolean): Boolean =
        delegate.getBoolean(key, defaultValue)

    fun getLong(key: String, defaultValue: Long): Long =
        delegate.getLong(key, defaultValue)

    fun getInt(key: String, defaultValue: Int): Int =
        delegate.getInt(key, defaultValue)

    fun contains(key: String): Boolean = delegate.contains(key)

    fun edit(): SharedPreferences.Editor = delegate.edit()
}

/** 在 IO 线程预热播放器三套偏好文件，使首次 XML 加载不落在主线程读写路径上。 */
internal object PlayerPreferenceStoreWarmUp {
    private val fileNames: List<String> = listOf(
        SharedPreferencesPlayerBrightnessStorage.PREFERENCES_NAME,
        SharedPreferencesPlayerTrackPreferenceStorage.PREFERENCES_NAME,
        SharedPreferencesExternalSubtitleTransformStore.PREFERENCES_NAME,
    )

    suspend fun warmUp(context: Context) {
        val appContext = context.applicationContext ?: context
        withContext(Dispatchers.IO) {
            fileNames.forEach { fileName ->
                runCatching {
                    DeferredSharedPreferences(appContext, fileName).warmUp()
                }.onFailure { error ->
                    AppLog.w(PLAYER_PREFERENCES_TAG, "预热播放器偏好失败 name=$fileName", error)
                }
            }
        }
    }
}

internal class SharedPreferencesPlayerBrightnessStorage(context: Context) : PlayerBrightnessStorage {
    private val preferences = DeferredSharedPreferences(context, PREFERENCES_NAME)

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
    private val preferences = DeferredSharedPreferences(context, PREFERENCES_NAME)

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
    private val preferences = DeferredSharedPreferences(context, PREFERENCES_NAME)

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
