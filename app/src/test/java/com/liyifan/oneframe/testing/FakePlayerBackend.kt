/*
[INPUT]: 依赖 Media3 Player/MediaItem/Player.Commands 与 java.lang.reflect.Proxy；依赖 util.UnstableApi 的 OptIn 注解
[OUTPUT]: 导出 internal FakePlayerBackend（基于 Proxy 的内存 Player 替身：记录被调用的方法名、维护 listener 列表、可配置 availableCommands（缺省为 null，避免在纯 JVM 触发 Player.Commands 对 Android SparseBooleanArray 的静态初始化）/currentMediaItem/durationMs，未识别方法按返回类型给零值为 void 返回 Unit）
[POS]: test/testing 的 JVM 播放器替身，供 QueueAwarePlaybackPlayer 转发、PlayerBackgroundPlaybackController 结束事件与 PlaybackSessionHolder 释放门禁用例避免 Android/ExoPlayer 运行时。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.testing

import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import java.lang.reflect.Proxy
import java.util.concurrent.CopyOnWriteArrayList

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
internal class FakePlayerBackend(
    private val baseCommands: Player.Commands? = null,
) {
    val invocations = CopyOnWriteArrayList<String>()
    val listeners = CopyOnWriteArrayList<Player.Listener>()
    var currentMediaItem: MediaItem? = null
    var durationMs: Long = 0L
    var onInvocation: (String) -> Unit = {}

    val player: Player = Proxy.newProxyInstance(
        Player::class.java.classLoader,
        arrayOf(Player::class.java),
    ) { proxy, method, args ->
        val name = method.name
        invocations += name
        onInvocation(name)
        when (name) {
            "getAvailableCommands" -> baseCommands
            "getCurrentMediaItem" -> currentMediaItem
            "getDuration" -> durationMs
            "addListener" -> {
                val listener = args?.getOrNull(0) as? Player.Listener
                if (listener != null) listeners += listener
                Unit
            }

            "removeListener" -> {
                val listener = args?.getOrNull(0) as? Player.Listener
                if (listener != null) listeners -= listener
                Unit
            }

            "equals" -> proxy === args?.getOrNull(0)
            "hashCode" -> System.identityHashCode(proxy)
            "toString" -> "FakePlayerBackend"
            else -> defaultValue(method.returnType)
        }
    } as Player

    private fun defaultValue(type: Class<*>): Any? = when (type) {
        Boolean::class.javaPrimitiveType -> false
        Int::class.javaPrimitiveType -> 0
        Long::class.javaPrimitiveType -> 0L
        Float::class.javaPrimitiveType -> 0f
        Double::class.javaPrimitiveType -> 0.0
        Short::class.javaPrimitiveType -> 0.toShort()
        Byte::class.javaPrimitiveType -> 0.toByte()
        Char::class.javaPrimitiveType -> '\u0000'
        else -> null
    }
}
