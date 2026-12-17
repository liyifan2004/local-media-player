/*
[INPUT]: 不依赖 Android 或 Compose；依赖 domain.MediaType 与 RepeatMode
[OUTPUT]: 导出 PlayerSessionSnapshot（外部队列条目、内部队列 id、原始队列、当前索引、位置、重复模式、随机状态与上次播放状态）、ExternalSessionItem、PlayerSessionSnapshotEncoding（Full/Degraded/Skipped）与 PlayerSessionSnapshotCodec（encode/decode 长度前缀字符串编解码、encodeBounded 有界编码与当前项降级、MAX_ENCODED_BYTES=64KiB）
[POS]: ui/player 的进程恢复会话快照与纯规则编解码。PlayerViewModel 将快照经 encodeBounded 写入 SavedStateHandle 并在进程重建后恢复队列、索引、位置与暂停态；完整快照超过 64KiB 时降级为仅保留当前条目的最小快照，单条仍超限时跳过写入避免 Binder 事务过大；编解码对任意 URI/标题字符安全往返，坏数据返回 null。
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

    /** 仅保留当前条目的最小快照：超限降级后仍能恢复当前媒体、位置与播放模式。 */
    fun degradedToCurrentItem(): PlayerSessionSnapshot? {
        if (external) {
            val currentItem = externalItems.getOrNull(currentIndex) ?: return null
            return copy(
                internalIds = emptyList(),
                originalInternalIds = emptyList(),
                externalItems = listOf(currentItem),
                originalExternalItems = listOf(currentItem),
                currentIndex = 0,
            )
        }
        val currentId = internalIds.getOrNull(currentIndex) ?: return null
        return copy(
            internalIds = listOf(currentId),
            originalInternalIds = listOf(currentId),
            externalItems = emptyList(),
            originalExternalItems = emptyList(),
            currentIndex = 0,
        )
    }
}

internal sealed interface PlayerSessionSnapshotEncoding {
    data class Full(val encoded: String) : PlayerSessionSnapshotEncoding
    data class Degraded(val encoded: String) : PlayerSessionSnapshotEncoding
    data object Skipped : PlayerSessionSnapshotEncoding
}

internal object PlayerSessionSnapshotCodec {
    private const val VERSION = "v1"
    private const val MAX_QUEUE_ITEMS = 10_000
    private const val FLAG_TRUE = "1"
    private const val FLAG_FALSE = "0"

    /** SavedStateHandle 单份会话快照 UTF-8 字节上限，避免大队列/长 URI 触发 Binder 事务过大。 */
    const val MAX_ENCODED_BYTES: Int = 64 * 1024

    private class SnapshotTooLargeException : RuntimeException()

    private class BoundedWriter(private val maxBytes: Int) {
        private val builder = StringBuilder()
        private var usedBytes = 0

        fun appendField(value: String) {
            val fieldBytes = value.toByteArray(Charsets.UTF_8).size
            val prefix = value.length.toString()
            val added = prefix.length + 1 + fieldBytes
            if (usedBytes + added > maxBytes) throw SnapshotTooLargeException()
            usedBytes += added
            builder.append(prefix).append(':').append(value)
        }

        override fun toString(): String = builder.toString()
    }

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

    /**
     * 有界编码：完整快照不超过 maxBytes（UTF-8 字节）时返回 Full；
     * 超限时降级为仅包含当前条目与播放状态的最小快照并返回 Degraded；
     * 单条降级仍超限时返回 Skipped，由调用方跳过写入避免过大事务。
     */
    fun encodeBounded(
        snapshot: PlayerSessionSnapshot,
        maxBytes: Int = MAX_ENCODED_BYTES,
    ): PlayerSessionSnapshotEncoding {
        if (maxBytes <= 0) return PlayerSessionSnapshotEncoding.Skipped
        encodeWithin(snapshot, maxBytes)?.let { return PlayerSessionSnapshotEncoding.Full(it) }
        val degraded = snapshot.degradedToCurrentItem() ?: return PlayerSessionSnapshotEncoding.Skipped
        encodeWithin(degraded, maxBytes)?.let { return PlayerSessionSnapshotEncoding.Degraded(it) }
        return PlayerSessionSnapshotEncoding.Skipped
    }

    private fun encodeWithin(snapshot: PlayerSessionSnapshot, maxBytes: Int): String? = try {
        val writer = BoundedWriter(maxBytes)
        writer.appendField(VERSION)
        writer.appendField(if (snapshot.external) FLAG_TRUE else FLAG_FALSE)
        writer.appendField(snapshot.currentIndex.toString())
        writer.appendField(snapshot.positionMs.toString())
        writer.appendField(snapshot.repeatMode.name)
        writer.appendField(if (snapshot.shuffleEnabled) FLAG_TRUE else FLAG_FALSE)
        writer.appendField(if (snapshot.wasPlaying) FLAG_TRUE else FLAG_FALSE)
        writer.appendLongList(snapshot.internalIds)
        writer.appendLongList(snapshot.originalInternalIds)
        writer.appendExternalList(snapshot.externalItems)
        writer.appendExternalList(snapshot.originalExternalItems)
        writer.toString()
    } catch (_: SnapshotTooLargeException) {
        null
    }

    private fun BoundedWriter.appendLongList(values: List<Long>) {
        appendField(values.size.toString())
        values.forEach { appendField(it.toString()) }
    }

    private fun BoundedWriter.appendExternalList(items: List<ExternalSessionItem>) {
        appendField(items.size.toString())
        items.forEach { item ->
            appendField(item.id.toString())
            appendField(item.uri)
            appendField(item.title)
            appendField(item.mediaType.name)
        }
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
