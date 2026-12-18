/*
[INPUT]: 依赖 Compose DisposableEffect/remember/mutableStateOf/getValue/setValue、LocalContext/LocalConfiguration、Media3 Player/C/Tracks/VideoSize/TrackSelectionOverride/TrackSelectionParameters/UnstableApi、domain（PlaybackTrackPolicy、SettingsCodec、TrackChoice、TrackDescriptor）、playback.isExternalSubtitleTrackId、util.withAppLocale、R.string.player_* 资源与 java.util.Locale
[OUTPUT]: 导出 PlayerTrackUiState、rememberPlayerTrackUiState、selectAudioChoice、selectSubtitleChoice、applyTrackLanguagePreferences、resetTrackSelection、localizedLanguageDisplayName、localizedTrackLabel 与 localizedSubtitleLabel
[POS]: ui/player 的媒体轨道状态与轨道选择副作用集合。rememberPlayerTrackUiState 监听当前媒体轨道列表、视频尺寸与字幕禁用状态，经 withAppLocale() 生成本地化音轨/字幕选项与技术信息，输出轨道描述、sourceMediaId、sourceMediaUri 与 hasTrackDescriptors；字幕轨道描述过滤外挂字幕轨避免重复展示；selectSubtitleChoice/selectAudioChoice 写入轨道覆盖，applyTrackLanguagePreferences 写入首选语言，resetTrackSelection 在切集时清除覆盖并恢复字幕默认启用。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.PlaybackTrackPolicy
import com.liyifan.oneframe.domain.SettingsCodec
import com.liyifan.oneframe.domain.TrackChoice
import com.liyifan.oneframe.domain.TrackDescriptor
import com.liyifan.oneframe.playback.isExternalSubtitleTrackId
import com.liyifan.oneframe.util.withAppLocale
import java.util.Locale

data class PlayerTrackUiState(
    val audioChoices: List<TrackChoice> = emptyList(),
    val subtitleChoices: List<TrackChoice> = emptyList(),
    val techInfo: PlayerTechInfoState = PlayerTechInfoState(),
    val audioDescriptors: List<TrackDescriptor> = emptyList(),
    val subtitleDescriptors: List<TrackDescriptor> = emptyList(),
    val sourceMediaId: Long? = null,
    val sourceMediaUri: String? = null,
) {
    val hasAudioOptions: Boolean get() = PlaybackTrackPolicy.hasAlternativeAudio(audioChoices)
    val hasSubtitleOptions: Boolean get() = PlaybackTrackPolicy.hasSubtitles(subtitleChoices)
    val hasTrackOptions: Boolean get() = hasAudioOptions || hasSubtitleOptions
    val hasTrackDescriptors: Boolean
        get() = audioDescriptors.isNotEmpty() || subtitleDescriptors.isNotEmpty()
}

private data class PlayerTrackSnapshot(
    val tracks: Tracks = Tracks.EMPTY,
    val videoSize: VideoSize? = null,
    val subtitlesDisabled: Boolean = false,
    val sourceMediaId: Long? = null,
    val sourceMediaUri: String? = null,
)

private const val TRACK_LABEL_SEPARATOR = " · "

private val LANGUAGE_NAME_RESOURCE_IDS: Map<String, Int> = mapOf(
    "zh" to R.string.player_language_zh,
    "chi" to R.string.player_language_zh,
    "zho" to R.string.player_language_zh,
    "cmn" to R.string.player_language_zh,
    "yue" to R.string.player_language_yue,
    "en" to R.string.player_language_en,
    "eng" to R.string.player_language_en,
    "ja" to R.string.player_language_ja,
    "jpn" to R.string.player_language_ja,
    "ko" to R.string.player_language_ko,
    "kor" to R.string.player_language_ko,
    "fr" to R.string.player_language_fr,
    "fra" to R.string.player_language_fr,
    "fre" to R.string.player_language_fr,
    "de" to R.string.player_language_de,
    "deu" to R.string.player_language_de,
    "ger" to R.string.player_language_de,
    "es" to R.string.player_language_es,
    "spa" to R.string.player_language_es,
    "pt" to R.string.player_language_pt,
    "por" to R.string.player_language_pt,
    "ru" to R.string.player_language_ru,
    "rus" to R.string.player_language_ru,
    "it" to R.string.player_language_it,
    "ita" to R.string.player_language_it,
    "ar" to R.string.player_language_ar,
    "ara" to R.string.player_language_ar,
    "th" to R.string.player_language_th,
    "tha" to R.string.player_language_th,
    "vi" to R.string.player_language_vi,
    "vie" to R.string.player_language_vi,
    "id" to R.string.player_language_id,
    "ind" to R.string.player_language_id,
    "ms" to R.string.player_language_ms,
    "msa" to R.string.player_language_ms,
    "may" to R.string.player_language_ms,
    "hi" to R.string.player_language_hi,
    "hin" to R.string.player_language_hi,
    "tr" to R.string.player_language_tr,
    "tur" to R.string.player_language_tr,
    "nl" to R.string.player_language_nl,
    "nld" to R.string.player_language_nl,
    "dut" to R.string.player_language_nl,
    "pl" to R.string.player_language_pl,
    "pol" to R.string.player_language_pl,
    "sv" to R.string.player_language_sv,
    "swe" to R.string.player_language_sv,
    "uk" to R.string.player_language_uk,
    "ukr" to R.string.player_language_uk,
)

/** 语言代码映射为当前语言名称；未知代码回退小写规范化原码；空、und 与 unknown 返回 null。 */
internal fun localizedLanguageDisplayName(context: Context, languageCode: String?): String? {
    val normalized = languageCode?.trim()?.lowercase(Locale.ROOT).orEmpty()
    if (normalized.isEmpty() || normalized == "und" || normalized == "unknown") return null
    val primary = normalized.substringBefore('-').substringBefore('_')
    if (primary.isEmpty()) return null
    val resourceId = LANGUAGE_NAME_RESOURCE_IDS[primary]
    return if (resourceId != null) context.getString(resourceId) else normalized
}

private fun localizedTrackChannelLabel(context: Context, channelCount: Int): String? = when {
    channelCount <= 0 -> null
    channelCount == 1 -> context.getString(R.string.player_channel_mono)
    channelCount == 2 -> context.getString(R.string.player_channel_stereo)
    channelCount == 6 -> context.getString(R.string.player_channel_surround_5_1)
    channelCount == 8 -> context.getString(R.string.player_channel_surround_7_1)
    else -> context.resources.getQuantityString(R.plurals.player_channel_count, channelCount, channelCount)
}

/** 按 TrackDescriptor 字段与当前语言资源生成音轨/字幕标签，中文输出与 PlaybackTrackPolicy 一致。 */
internal fun localizedTrackLabel(
    context: Context,
    descriptor: TrackDescriptor,
    isSubtitle: Boolean,
): String {
    val languageLabel = localizedLanguageDisplayName(context, descriptor.language)
    val displayName = descriptor.displayName?.trim().orEmpty()
    val parts = mutableListOf<String>()
    if (displayName.isNotEmpty()) {
        parts += displayName
        if (languageLabel != null && languageLabel != displayName) {
            parts += languageLabel
        }
    } else if (languageLabel != null) {
        parts += languageLabel
    } else {
        val formatResource = if (isSubtitle) {
            R.string.player_track_subtitle_format
        } else {
            R.string.player_track_audio_format
        }
        parts += context.getString(formatResource, descriptor.trackIndex + 1)
    }
    localizedTrackChannelLabel(context, descriptor.channelCount)?.let { parts += it }
    if (descriptor.isForced) {
        parts += context.getString(R.string.player_track_forced_flag)
    }
    if (descriptor.isDefault) {
        parts += context.getString(R.string.player_track_default_flag)
    }
    return parts.joinToString(TRACK_LABEL_SEPARATOR)
}

private fun buildLocalizedTrackChoices(
    context: Context,
    descriptors: List<TrackDescriptor>,
    isSubtitle: Boolean,
): List<TrackChoice> {
    val ordered = descriptors
        .sortedWith(compareBy({ it.groupIndex }, { it.trackIndex }))
        .distinctBy { it.id }
    val usedLabels = mutableSetOf<String>()
    return ordered.map { descriptor ->
        val baseLabel = localizedTrackLabel(context, descriptor, isSubtitle)
        val uniqueLabel = uniqueLocalizedTrackLabel(context, baseLabel, usedLabels)
        TrackChoice(
            id = descriptor.id,
            label = uniqueLabel,
            isSelected = descriptor.isSelected,
        )
    }
}

private fun uniqueLocalizedTrackLabel(
    context: Context,
    baseLabel: String,
    usedLabels: MutableSet<String>,
): String {
    if (usedLabels.add(baseLabel)) return baseLabel
    var suffix = 2
    while (true) {
        val candidate = context.getString(R.string.player_track_duplicate_format, baseLabel, suffix)
        if (usedLabels.add(candidate)) return candidate
        suffix++
    }
}

private fun buildLocalizedAudioChoices(
    context: Context,
    descriptors: List<TrackDescriptor>,
): List<TrackChoice> = buildLocalizedTrackChoices(context, descriptors, isSubtitle = false)

private fun buildLocalizedSubtitleChoices(
    context: Context,
    descriptors: List<TrackDescriptor>,
    subtitlesDisabled: Boolean,
): List<TrackChoice> {
    val trackChoices = buildLocalizedTrackChoices(context, descriptors, isSubtitle = true).map { choice ->
        if (subtitlesDisabled) choice.copy(isSelected = false) else choice
    }
    val closedSelected = subtitlesDisabled || trackChoices.none { it.isSelected }
    return listOf(
        TrackChoice(
            id = null,
            label = context.getString(R.string.player_subtitles_off),
            isSelected = closedSelected,
        ),
    ) + trackChoices
}

/** 生成外挂字幕显示标签：当前语言名加文件名前缀，如「中文 · movie.srt」或「English · movie.srt」。 */
internal fun localizedSubtitleLabel(context: Context, fileName: String, language: String?): String {
    val baseName = fileName.trim()
        .substringAfterLast('/')
        .substringAfterLast('\\')
        .ifEmpty { context.getString(R.string.player_external_subtitle_fallback) }
    val languageName = localizedLanguageDisplayName(context, language) ?: return baseName
    return languageName + TRACK_LABEL_SEPARATOR + baseName
}

/** 监听当前媒体的轨道列表、视频尺寸与字幕禁用状态，转换为可读的音轨/字幕选项与技术信息。 */
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun rememberPlayerTrackUiState(player: Player, itemId: Long): PlayerTrackUiState {
    var snapshot by remember(itemId) { mutableStateOf(PlayerTrackSnapshot()) }
    DisposableEffect(player, itemId) {
        fun emit(
            tracks: Tracks? = null,
            videoSize: VideoSize? = null,
            disabled: Boolean? = null,
        ) {
            val resolvedTracks = tracks ?: player.currentTracks
            val resolvedVideoSize = videoSize ?: player.videoSize
            val resolvedDisabled = disabled
                ?: player.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)
            snapshot = PlayerTrackSnapshot(
                tracks = resolvedTracks,
                videoSize = resolvedVideoSize,
                subtitlesDisabled = resolvedDisabled,
                sourceMediaId = player.currentMediaItem?.mediaId?.toLongOrNull(),
                sourceMediaUri = player.currentMediaItem?.localConfiguration?.uri?.toString(),
            )
        }
        val listener = object : Player.Listener {
            override fun onTracksChanged(tracks: Tracks) {
                emit(tracks = tracks)
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                emit(videoSize = videoSize)
            }

            override fun onTrackSelectionParametersChanged(parameters: TrackSelectionParameters) {
                emit(disabled = parameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT))
            }
        }
        player.addListener(listener)
        emit()
        onDispose { player.removeListener(listener) }
    }
    val currentSnapshot = snapshot
    val context = LocalContext.current
    val locales = LocalConfiguration.current.locales
    return remember(currentSnapshot, context, locales) {
        val localizedContext = context.withAppLocale()
        val audioDescriptors = currentSnapshot.tracks.audioTrackDescriptors()
        val subtitleDescriptors = currentSnapshot.tracks.textTrackDescriptors()
        PlayerTrackUiState(
            audioChoices = buildLocalizedAudioChoices(localizedContext, audioDescriptors),
            subtitleChoices = buildLocalizedSubtitleChoices(
                localizedContext,
                subtitleDescriptors,
                subtitlesDisabled = currentSnapshot.subtitlesDisabled,
            ),
            techInfo = buildPlayerTechInfoState(currentSnapshot.tracks, currentSnapshot.videoSize),
            audioDescriptors = audioDescriptors,
            subtitleDescriptors = subtitleDescriptors,
            sourceMediaId = currentSnapshot.sourceMediaId,
            sourceMediaUri = currentSnapshot.sourceMediaUri,
        )
    }
}

/** 将 id = null 解析为「关闭字幕」覆盖；否则按 id 选中文本轨道。 */
@androidx.annotation.OptIn(UnstableApi::class)
fun selectSubtitleChoice(player: Player, id: String?) {
    if (id == null) {
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            .build()
        return
    }
    applyTrackOverride(player, id, C.TRACK_TYPE_TEXT)
}

@androidx.annotation.OptIn(UnstableApi::class)
fun selectAudioChoice(player: Player, id: String) {
    applyTrackOverride(player, id, C.TRACK_TYPE_AUDIO)
}

/** 写入首选音轨/字幕语言并保留既有 overrides；空偏好清空为 null（跟随默认）。 */
@androidx.annotation.OptIn(UnstableApi::class)
fun applyTrackLanguagePreferences(
    player: Player,
    preferredAudioLanguage: String?,
    preferredSubtitleLanguage: String?,
) {
    val audioLanguage = SettingsCodec.parseLanguagePreference(preferredAudioLanguage)
        .takeIf { it.isNotEmpty() }
    val subtitleLanguage = SettingsCodec.parseLanguagePreference(preferredSubtitleLanguage)
        .takeIf { it.isNotEmpty() }
    player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
        .setPreferredAudioLanguage(audioLanguage)
        .setPreferredTextLanguage(subtitleLanguage)
        .build()
}

/** 切集时清除当前会话的音轨/字幕覆盖并恢复字幕默认启用。 */
@androidx.annotation.OptIn(UnstableApi::class)
fun resetTrackSelection(player: Player) {
    player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
        .clearOverrides()
        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
        .build()
}

@androidx.annotation.OptIn(UnstableApi::class)
private fun applyTrackOverride(player: Player, id: String, trackType: Int) {
    val index = PlaybackTrackPolicy.parseTrackId(id) ?: return
    val group = player.currentTracks.groups.getOrNull(index.groupIndex) ?: return
    if (group.type != trackType || index.trackIndex !in 0 until group.length) return
    player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
        .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, index.trackIndex))
        .setTrackTypeDisabled(trackType, false)
        .build()
}

@androidx.annotation.OptIn(UnstableApi::class)
private fun Tracks.audioTrackDescriptors(): List<TrackDescriptor> = trackDescriptorsOfType(C.TRACK_TYPE_AUDIO)

@androidx.annotation.OptIn(UnstableApi::class)
private fun Tracks.textTrackDescriptors(): List<TrackDescriptor> = trackDescriptorsOfType(C.TRACK_TYPE_TEXT)

@androidx.annotation.OptIn(UnstableApi::class)
private fun Tracks.trackDescriptorsOfType(trackType: Int): List<TrackDescriptor> {
    val descriptors = mutableListOf<TrackDescriptor>()
    groups.forEachIndexed { groupIndex, group ->
        if (group.type != trackType) return@forEachIndexed
        for (trackIndex in 0 until group.length) {
            val format = group.getTrackFormat(trackIndex)
            if (trackType == C.TRACK_TYPE_TEXT && isExternalSubtitleTrackId(format.id)) continue
            descriptors += TrackDescriptor(
                groupIndex = groupIndex,
                trackIndex = trackIndex,
                language = format.language,
                displayName = format.label,
                channelCount = format.channelCount,
                isDefault = format.selectionFlags and C.SELECTION_FLAG_DEFAULT != 0,
                isForced = format.selectionFlags and C.SELECTION_FLAG_FORCED != 0,
                isSelected = group.isTrackSelected(trackIndex),
            )
        }
    }
    return descriptors
}
