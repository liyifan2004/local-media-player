/*
[INPUT]: 依赖 Kotlin 标准库（Float、Int 运算）与 kotlinx.coroutines.sync（Mutex、withLock）
[OUTPUT]: 导出 PlayerBrightnessStorage 接口、PlayerBrightnessPersistence（normalize、encode、decode、fromSystemSetting、MIN_LEVEL、MAX_LEVEL）与 PlayerBrightnessMutation/PlayerBrightnessWriteTask/PlayerBrightnessWriteCoordinator
[POS]: ui/player 的播放器亮度持久化纯规则与写入协调器。PlayerScreen 与 KeepScreenOnAndBrightnessEffect 经 PlayerBrightnessStorage 记住用户手动亮度，跟随系统时清除记录；系统亮度原始值经 fromSystemSetting 在纯 JVM 中换算；PlayerBrightnessWriteCoordinator 用持久化代际丢弃过期在途写入并以 Mutex 串行执行写入，保证快速拖动与跟随系统清空时最新操作最终生效，便于单测。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal interface PlayerBrightnessStorage {
    /** 返回已保存的手动亮度（0.01..1）；null 表示跟随系统。 */
    fun load(): Float?

    fun save(value: Float)

    fun clear()
}

internal sealed interface PlayerBrightnessMutation {
    data class Save(val value: Float) : PlayerBrightnessMutation

    data object Clear : PlayerBrightnessMutation
}

/** 一次亮度写入任务：携带发出时的持久化代际，仅在仍为最新代际时真正写入存储。 */
internal data class PlayerBrightnessWriteTask(
    val generation: Long,
    val mutation: PlayerBrightnessMutation,
)

/**
 * 亮度写入协调器：请求方同步入队获得代际票号，IO 执行时在互斥锁内复核代际，
 * 过期在途写入直接丢弃；若旧写入已开始执行，新写入在锁内等待后串行覆盖，最终状态始终为最新操作。
 */
internal class PlayerBrightnessWriteCoordinator(
    private val storage: PlayerBrightnessStorage?,
    private val onFailure: (Throwable) -> Unit = {},
) {
    private val mutex = Mutex()
    private var latestGeneration: Long = 0L

    @Synchronized
    fun enqueueSave(value: Float): PlayerBrightnessWriteTask {
        val generation = ++latestGeneration
        val normalized = PlayerBrightnessPersistence.normalize(value)
        val mutation = normalized?.let(PlayerBrightnessMutation::Save) ?: PlayerBrightnessMutation.Clear
        return PlayerBrightnessWriteTask(generation = generation, mutation = mutation)
    }

    @Synchronized
    fun enqueueClear(): PlayerBrightnessWriteTask {
        val generation = ++latestGeneration
        return PlayerBrightnessWriteTask(generation = generation, mutation = PlayerBrightnessMutation.Clear)
    }

    @Synchronized
    private fun isCurrent(generation: Long): Boolean = generation == latestGeneration

    suspend fun execute(task: PlayerBrightnessWriteTask) {
        mutex.withLock {
            if (!isCurrent(task.generation)) return@withLock
            runCatching {
                when (val mutation = task.mutation) {
                    is PlayerBrightnessMutation.Save -> storage?.save(mutation.value)
                    PlayerBrightnessMutation.Clear -> storage?.clear()
                }
            }.onFailure(onFailure)
        }
    }
}

internal object PlayerBrightnessPersistence {
    const val MIN_LEVEL: Float = 0.01f
    const val MAX_LEVEL: Float = 1f
    const val DEFAULT_SYSTEM_BRIGHTNESS: Float = 0.5f
    private const val STORAGE_VERSION_PREFIX = "v1:"

    /** 手动亮度夹取到 [0.01, 1]；非有限值或 <=0 表示跟随系统（null）。 */
    fun normalize(value: Float?): Float? {
        if (value == null || !value.isFinite() || value <= 0f) return null
        return value.coerceIn(MIN_LEVEL, MAX_LEVEL)
    }

    /** 编码为存储字符串；null（跟随系统）返回 null。 */
    fun encode(value: Float?): String? {
        val normalized = normalize(value) ?: return null
        return STORAGE_VERSION_PREFIX + normalized
    }

    /** 解码存储字符串；损坏、版本不符或非手动亮度返回 null。 */
    fun decode(raw: String?): Float? {
        if (raw == null || !raw.startsWith(STORAGE_VERSION_PREFIX)) return null
        val value = raw.removePrefix(STORAGE_VERSION_PREFIX).toFloatOrNull() ?: return null
        return normalize(value)
    }

    /** 系统亮度设置原始值（0..255）换算到 [0.01, 1]；缺失或非法回退 0.5。 */
    fun fromSystemSetting(raw: Int?): Float {
        if (raw == null || raw < 0) return DEFAULT_SYSTEM_BRIGHTNESS
        return (raw / 255f).coerceIn(MIN_LEVEL, MAX_LEVEL)
    }
}
