/*
[INPUT]: 不依赖 Android 或 Compose；依赖 domain.MediaType 与 RepeatMode
[OUTPUT]: 导出 PlayerSessionSnapshot（外部队列条目、内部队列 id、原始队列、当前索引、位置、重复模式、随机状态与上次播放状态）、ExternalSessionItem 与 PlayerSessionSnapshotCodec（encode/decode 长度前缀字符串编解码）
[POS]: ui/player 的进程恢复会话快照与纯规则编解码。PlayerViewModel 将快照写入 SavedStateHandle 并在进程重建后恢复队列、索引、位置与暂停态；编解码对任意 URI/标题字符安全往返，坏数据返回 null。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.domain.RepeatMode

internal data class ExternalSessionItem(
    val id: Long,
    val uri: String,
    val title: String,
    val mediaType: MediaType,
)

internal data class PlayerSessionSnapshot(
    val external: Boolean,
    val internalIds: List<Long> = emptyList(),
    val externalItems: List<ExternalSessionItem> = emptyList(),
    val originalInternalIds: List<Long> = emptyList(),
    val originalExternalItems: List<ExternalSessionItem> = emptyList(),
    val currentIndex: Int,
    val positionMs: Long,
    val repeatMode: RepeatMode,
    val shuffleEnabled: Boolean,
    val wasPlaying: Boolean,
) {
    val queueSize: Int
        get() = if (external) externalItems.size else internalIds.size
}

internal object PlayerSessionSnapshotCodec {
    private const val VERSION = "v1"
    private const val MAX_QUEUE_ITEMS = 10_000
    private const val FLAG_TRUE = "1"
    private const val FLAG_FALSE = "0"

    fun encode(snapshot: PlayerSessionSnapshot): String = buildString {
        appendField(VERSION)
        appendField(if (snapshot.external) FLAG_TRUE else FLAG_FALSE)
        appendField(snapshot.currentIndex.toString())
        appendField(snapshot.positionMs.toString())
        appendField(snapshot.repeatMode.name)
        appendField(if (snapshot.shuffleEnabled) FLAG_TRUE else FLAG_FALSE)
        appendField(if (snapshot.wasPlaying) FLAG_TRUE else FLAG_FALSE)
        appendLongList(snapshot.internalIds)
        appendLongList(snapshot.originalInternalIds)
        appendExternalList(snapshot.externalItems)
        appendExternalList(snapshot.originalExternalItems)
    }

    fun decode(encoded: String): PlayerSessionSnapshot? {
        val reader = FieldReader(encoded)
        if (reader.nextField() != VERSION) return null
        val external = reader.nextFlag() ?: return null
        val currentIndex = reader.nextInt() ?: return null
        val positionMs = reader.nextLong() ?: return null
        val repeatMode = reader.nextField()?.let { name ->
            RepeatMode.entries.firstOrNull { it.name == name }
        } ?: return null
        val shuffleEnabled = reader.nextFlag() ?: return null
        val wasPlaying = reader.nextFlag() ?: return null
        val internalIds = reader.nextLongList() ?: return null
        val originalInternalIds = reader.nextLongList() ?: return null
        val externalItems = reader.nextExternalList() ?: return null
        val originalExternalItems = reader.nextExternalList() ?: return null
        if (!reader.atEnd()) return null
        if (positionMs < 0L) return null
        if (external) {
            if (internalIds.isNotEmpty() || originalInternalIds.isNotEmpty()) return null
            if (externalItems.isEmpty()) return null
            if (currentIndex !in externalItems.indices) return null
        } else {
            if (externalItems.isNotEmpty() || originalExternalItems.isNotEmpty()) return null
            if (internalIds.isEmpty()) return null
            if (currentIndex !in internalIds.indices) return null
        }
        return PlayerSessionSnapshot(
            external = external,
            internalIds = internalIds,
            externalItems = externalItems,
            originalInternalIds = originalInternalIds,
            originalExternalItems = originalExternalItems,
            currentIndex = currentIndex,
            positionMs = positionMs,
            repeatMode = repeatMode,
            shuffleEnabled = shuffleEnabled,
            wasPlaying = wasPlaying,
        )
    }

    private fun StringBuilder.appendField(value: String) {
        append(value.length)
        append(':')
        append(value)
    }

    private fun StringBuilder.appendLongList(values: List<Long>) {
        appendField(values.size.toString())
        values.forEach { appendField(it.toString()) }
    }

    private fun StringBuilder.appendExternalList(items: List<ExternalSessionItem>) {
        appendField(items.size.toString())
        items.forEach { item ->
            appendField(item.id.toString())
            appendField(item.uri)
            appendField(item.title)
            appendField(item.mediaType.name)
        }
    }

    private class FieldReader(private val raw: String) {
        private var cursor = 0

        fun atEnd(): Boolean = cursor == raw.length

        fun nextField(): String? {
            val separatorIndex = raw.indexOf(':', cursor)
            if (separatorIndex <= cursor) return null
            val length = raw.substring(cursor, separatorIndex).toIntOrNull() ?: return null
            if (length < 0) return null
            val start = separatorIndex + 1
            val end = start + length
            if (end > raw.length) return null
            cursor = end
            return raw.substring(start, end)
        }

        fun nextInt(): Int? = nextField()?.toIntOrNull()

        fun nextLong(): Long? = nextField()?.toLongOrNull()

        fun nextFlag(): Boolean? = when (nextField()) {
            FLAG_TRUE -> true
            FLAG_FALSE -> false
            else -> null
        }

        fun nextLongList(): List<Long>? {
            val count = nextInt() ?: return null
            if (count < 0 || count > MAX_QUEUE_ITEMS) return null
            val result = ArrayList<Long>(count)
            repeat(count) { result += nextLong() ?: return null }
            return result
        }

        fun nextExternalList(): List<ExternalSessionItem>? {
            val count = nextInt() ?: return null
            if (count < 0 || count > MAX_QUEUE_ITEMS) return null
            val result = ArrayList<ExternalSessionItem>(count)
            repeat(count) {
                val id = nextLong() ?: return null
                val uri = nextField() ?: return null
                val title = nextField() ?: return null
                val typeName = nextField() ?: return null
                val mediaType = MediaType.entries.firstOrNull { it.name == typeName } ?: return null
                result += ExternalSessionItem(id = id, uri = uri, title = title, mediaType = mediaType)
            }
            return result
        }
    }
}
