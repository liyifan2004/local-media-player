/*
[INPUT]: 依赖同包的 AppSettings、AppThemeId、SpeedApplyScope、SettingsCodec、PlaybackSpeedPolicy、VolumeGainPolicy、PlayerOrientationPolicy；仅使用 Kotlin 标准库（不依赖 Android org.json）
[OUTPUT]: 导出 AppSettingsBackup（VERSION=2、兼容解码 v1/v2、MAX_BYTES=64KB、encode 生成含 autoPlayNext、subtitleTextColor、subtitlePosition 与 hapticsEnabled 的紧凑 JSON、decode 返回 DecodeResult.Success/Failure，Failure 携带 BackupDecodeError 结构化错误类型与可选 fieldName/position）、BackupDecodeError 枚举（EMPTY、FILE_TOO_LARGE、INVALID_JSON、INVALID_JSON_ROOT、UNSUPPORTED_VERSION、FIELD_TYPE_ERROR、FIELD_VALUE_INVALID、MISSING_ITEMS、ENTRY_NOT_OBJECT、ENTRY_MISSING_URI、ENTRY_EMPTY_URI、ENTRY_STRUCTURE_INVALID、UNKNOWN）
[POS]: domain 层的设置备份纯编解码规则。设置页导出读取 AppSettingsRepository.snapshot 后调用 encode；导入读取文件文本后调用 decode，校验版本为 1 或 2 与字段类型，再经 SettingsCodec 夹取/回退默认，未知字段忽略；v2 包含 preferredAudioLanguage、preferredSubtitleLanguage、resumeRewindSeconds、offlineMode、incognitoPlayback、autoPipEnabled、布尔 autoPlayNext、subtitleSize、subtitlePosition（low/standard/high）、subtitleBackground、subtitleTextColor、数值 fontScale、布尔 gestureHorizontalSeekEnabled、布尔 gestureDoubleTapSeekEnabled、布尔 gestureLongPressSpeedEnabled、布尔 equalizerEnabled、字符串 equalizerPreset（小写枚举名）、字符串 equalizerBands（逗号分隔 5 整数）、字符串 playerOrientation（auto/landscape/portrait）与布尔 hapticsEnabled，旧备份缺失字段回落默认（自动画中画关闭、播完自动下一集开启、播放手势三个开关开启、触觉反馈开启、字幕大小 STANDARD、位置 STANDARD、背景 SEMI、文字颜色 WHITE、字体倍率 1.0f、均衡器关闭/FLAT/全 0、屏幕方向 AUTO），fontScale 非法数值、字幕位置非法字符串回退 STANDARD、均衡器非法值与屏幕方向非法值回退默认，字段类型不符触发类型失败。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

enum class BackupDecodeError {
    EMPTY,
    FILE_TOO_LARGE,
    INVALID_JSON,
    INVALID_JSON_ROOT,
    UNSUPPORTED_VERSION,
    FIELD_TYPE_ERROR,
    FIELD_VALUE_INVALID,
    MISSING_ITEMS,
    ENTRY_NOT_OBJECT,
    ENTRY_MISSING_URI,
    ENTRY_EMPTY_URI,
    ENTRY_STRUCTURE_INVALID,
    UNKNOWN,
}

object AppSettingsBackup {
    const val VERSION: Int = 2
    private const val LEGACY_VERSION: Int = 1
    const val MAX_BYTES: Int = 64 * 1024

    sealed interface DecodeResult {
        data class Success(val settings: AppSettings) : DecodeResult
        data class Failure(
            val message: String,
            val errorKind: BackupDecodeError = BackupDecodeError.UNKNOWN,
            val fieldName: String? = null,
            val position: Int? = null,
        ) : DecodeResult
    }

    fun encode(settings: AppSettings): String = buildString {
        append('{')
        append("\"version\":").append(VERSION)
        append(",\"themeId\":").append(quote(settings.themeId.storageKey))
        append(",\"followSystemTheme\":").append(settings.followSystemTheme)
        append(",\"speedScope\":").append(quote(speedScopeKey(settings.speedScope)))
        append(",\"rememberedSpeed\":").append(formatFloat(settings.rememberedSpeed, 1f))
        append(",\"doubleTapSeekStepMs\":").append(settings.doubleTapSeekStepMs)
        append(",\"gestureHorizontalSeekEnabled\":").append(settings.gestureHorizontalSeekEnabled)
        append(",\"gestureDoubleTapSeekEnabled\":").append(settings.gestureDoubleTapSeekEnabled)
        append(",\"gestureLongPressSpeedEnabled\":").append(settings.gestureLongPressSpeedEnabled)
        append(",\"keepScreenOnVideo\":").append(settings.keepScreenOnVideo)
        append(",\"backgroundPlayback\":").append(settings.backgroundPlayback)
        append(",\"longPressSpeed\":").append(formatFloat(settings.longPressSpeed, PlaybackSpeedPolicy.LONG_PRESS_SPEED))
        append(",\"appVolumeLevel\":").append(formatFloat(settings.appVolumeLevel, VolumeGainPolicy.DEFAULT_LEVEL))
        append(",\"preferredAudioLanguage\":").append(quote(settings.preferredAudioLanguage))
        append(",\"preferredSubtitleLanguage\":").append(quote(settings.preferredSubtitleLanguage))
        append(",\"resumeRewindSeconds\":").append(settings.resumeRewindSeconds)
        append(",\"offlineMode\":").append(settings.offlineMode)
        append(",\"incognitoPlayback\":").append(settings.incognitoPlayback)
        append(",\"autoPipEnabled\":").append(settings.autoPipEnabled)
        append(",\"autoPlayNext\":").append(settings.autoPlayNext)
        append(",\"persistentPlayerChrome\":").append(settings.persistentPlayerChrome)
        append(",\"abRepeatEnabled\":").append(settings.abRepeatEnabled)
        append(",\"appIconStyle\":").append(quote(AppIconStylePolicy.storageKey(settings.appIconStyle)))
        append(",\"subtitleSize\":").append(quote(settings.subtitleSize.storageKey))
        append(",\"subtitlePosition\":").append(quote(settings.subtitlePosition.storageKey))
        append(",\"subtitleBackground\":").append(quote(settings.subtitleBackground.storageKey))
        append(",\"subtitleTextColor\":").append(quote(settings.subtitleTextColor.storageKey))
        append(",\"fontScale\":").append(
            formatFloat(SettingsCodec.parseFontScale(settings.fontScale), FontScalePolicy.DEFAULT_SCALE),
        )
        append(",\"equalizerEnabled\":").append(settings.equalizerEnabled)
        append(",\"equalizerPreset\":").append(
            quote(SettingsCodec.encodeEqualizerPresetKey(settings.equalizerPreset)),
        )
        append(",\"equalizerBands\":").append(
            quote(SettingsCodec.encodeEqualizerBandValues(settings.equalizerBandValues)),
        )
        append(",\"playerOrientation\":").append(
            quote(SettingsCodec.encodePlayerOrientationKey(settings.playerOrientation)),
        )
        append(",\"hapticsEnabled\":").append(settings.hapticsEnabled)
        append('}')
    }

    fun decode(raw: String): DecodeResult {
        if (raw.isBlank()) {
            return DecodeResult.Failure("备份文件为空", BackupDecodeError.EMPTY)
        }
        if (raw.length > MAX_BYTES) {
            return DecodeResult.Failure("备份文件超过 64KB 上限", BackupDecodeError.FILE_TOO_LARGE)
        }
        val root = try {
            FlatJsonParser(raw).parseObject()
        } catch (error: JsonFormatException) {
            return DecodeResult.Failure("备份文件不是有效的 JSON", BackupDecodeError.INVALID_JSON)
        }
        return try {
            decodeFields(root)
        } catch (error: FieldTypeException) {
            DecodeResult.Failure(
                message = "备份字段类型错误：${error.field}",
                errorKind = BackupDecodeError.FIELD_TYPE_ERROR,
                fieldName = error.field,
            )
        }
    }

    private fun decodeFields(root: Map<String, JsonValue>): DecodeResult {
        val version = (root["version"] as? JsonNumber)?.value
        val supportedVersion = version == LEGACY_VERSION.toDouble() || version == VERSION.toDouble()
        if (!supportedVersion) {
            return DecodeResult.Failure(
                "不支持的备份版本，请使用 v1–v$VERSION 导出的设置文件",
                BackupDecodeError.UNSUPPORTED_VERSION,
            )
        }
        val defaults = AppSettings()
        val themeId = SettingsCodec.parseThemeId(root.optionalString("themeId"))
        val followSystemTheme = SettingsCodec.parseFollowSystemTheme(
            root.optionalBoolean("followSystemTheme"),
        )
        val speedScope = SettingsCodec.parseSpeedScope(root.optionalString("speedScope"))
        val rememberedSpeed = root.optionalNumber("rememberedSpeed")?.let { value ->
            SettingsCodec.sanitizeSpeed(value.toFloat())
        } ?: defaults.rememberedSpeed
        val doubleTapSeekStepMs = root.optionalNumber("doubleTapSeekStepMs").let { value ->
            val wholeMs = if (value != null && value.isFinite() && value == kotlin.math.floor(value)) {
                value.toLong()
            } else {
                null
            }
            SettingsCodec.parseDoubleTapStep(wholeMs)
        }
        val gestureHorizontalSeekEnabled = SettingsCodec.parseGestureHorizontalSeekEnabled(
            root.optionalBoolean("gestureHorizontalSeekEnabled"),
        )
        val gestureDoubleTapSeekEnabled = SettingsCodec.parseGestureDoubleTapSeekEnabled(
            root.optionalBoolean("gestureDoubleTapSeekEnabled"),
        )
        val gestureLongPressSpeedEnabled = SettingsCodec.parseGestureLongPressSpeedEnabled(
            root.optionalBoolean("gestureLongPressSpeedEnabled"),
        )
        val hapticsEnabled = SettingsCodec.parseHapticsEnabled(
            root.optionalBoolean("hapticsEnabled"),
        )
        val keepScreenOnVideo = SettingsCodec.parseBoolean(
            root.optionalBoolean("keepScreenOnVideo"),
            default = defaults.keepScreenOnVideo,
        )
        val backgroundPlayback = SettingsCodec.parseBoolean(
            root.optionalBoolean("backgroundPlayback"),
            default = defaults.backgroundPlayback,
        )
        val longPressSpeed = SettingsCodec.parseLongPressSpeed(
            root.optionalNumber("longPressSpeed")?.toFloat(),
        )
        val appVolumeLevel = SettingsCodec.parseAppVolumeLevel(
            root.optionalNumber("appVolumeLevel")?.toFloat(),
        )
        val preferredAudioLanguage = SettingsCodec.parseLanguagePreference(
            root.optionalString("preferredAudioLanguage"),
        )
        val preferredSubtitleLanguage = SettingsCodec.parseLanguagePreference(
            root.optionalString("preferredSubtitleLanguage"),
        )
        val resumeRewindSeconds = root.optionalNumber("resumeRewindSeconds").let { value ->
            val wholeSeconds = if (
                value != null &&
                value.isFinite() &&
                value == kotlin.math.floor(value) &&
                value >= Int.MIN_VALUE.toDouble() &&
                value <= Int.MAX_VALUE.toDouble()
            ) {
                value.toInt()
            } else {
                null
            }
            SettingsCodec.parseResumeRewindSeconds(wholeSeconds)
        }
        val offlineMode = SettingsCodec.parseOfflineMode(root.optionalBoolean("offlineMode"))
        val incognitoPlayback = SettingsCodec.parseIncognitoPlayback(
            root.optionalBoolean("incognitoPlayback"),
        )
        val autoPipEnabled = SettingsCodec.parseAutoPipEnabled(
            root.optionalBoolean("autoPipEnabled"),
        )
        val autoPlayNext = SettingsCodec.parseAutoPlayNext(
            root.optionalBoolean("autoPlayNext"),
        )
        val persistentPlayerChrome = SettingsCodec.parsePersistentPlayerChrome(
            root.optionalBoolean("persistentPlayerChrome"),
        )
        val abRepeatEnabled = SettingsCodec.parseAbRepeatEnabled(
            root.optionalBoolean("abRepeatEnabled"),
        )
        val appIconStyle = SettingsCodec.parseAppIconStyle(
            root.optionalString("appIconStyle"),
        )
        val subtitleSize = SettingsCodec.parseSubtitleSize(
            root.optionalString("subtitleSize"),
        )
        val subtitlePosition = SettingsCodec.parseSubtitlePosition(
            root.optionalString("subtitlePosition"),
        )
        val subtitleBackground = SettingsCodec.parseSubtitleBackground(
            root.optionalString("subtitleBackground"),
        )
        val subtitleTextColor = SettingsCodec.parseSubtitleTextColor(
            root.optionalString("subtitleTextColor"),
        )
        val fontScale = SettingsCodec.parseFontScale(
            root.optionalNumber("fontScale")?.toFloat(),
        )
        val equalizerEnabled = SettingsCodec.parseEqualizerEnabled(
            root.optionalBoolean("equalizerEnabled"),
        )
        val equalizerPreset = SettingsCodec.parseEqualizerPresetKey(
            root.optionalString("equalizerPreset"),
        )
        val equalizerBandValues = SettingsCodec.parseEqualizerBandValues(
            root.optionalString("equalizerBands"),
        )
        val playerOrientation = SettingsCodec.parsePlayerOrientationKey(
            root.optionalString("playerOrientation"),
        )
        return DecodeResult.Success(
            AppSettings(
                themeId = themeId,
                followSystemTheme = followSystemTheme,
                speedScope = speedScope,
                rememberedSpeed = rememberedSpeed,
                doubleTapSeekStepMs = doubleTapSeekStepMs,
                gestureHorizontalSeekEnabled = gestureHorizontalSeekEnabled,
                gestureDoubleTapSeekEnabled = gestureDoubleTapSeekEnabled,
                gestureLongPressSpeedEnabled = gestureLongPressSpeedEnabled,
                hapticsEnabled = hapticsEnabled,
                keepScreenOnVideo = keepScreenOnVideo,
                backgroundPlayback = backgroundPlayback,
                longPressSpeed = longPressSpeed,
                appVolumeLevel = appVolumeLevel,
                preferredAudioLanguage = preferredAudioLanguage,
                preferredSubtitleLanguage = preferredSubtitleLanguage,
                resumeRewindSeconds = resumeRewindSeconds,
                offlineMode = offlineMode,
                incognitoPlayback = incognitoPlayback,
                autoPipEnabled = autoPipEnabled,
                autoPlayNext = autoPlayNext,
                persistentPlayerChrome = persistentPlayerChrome,
                abRepeatEnabled = abRepeatEnabled,
                appIconStyle = appIconStyle,
                subtitleSize = subtitleSize,
                subtitlePosition = subtitlePosition,
                subtitleBackground = subtitleBackground,
                subtitleTextColor = subtitleTextColor,
                fontScale = fontScale,
                equalizerEnabled = equalizerEnabled,
                equalizerPreset = equalizerPreset,
                equalizerBandValues = equalizerBandValues,
                playerOrientation = playerOrientation,
            ),
        )
    }

    private fun speedScopeKey(speedScope: SpeedApplyScope): String = when (speedScope) {
        SpeedApplyScope.CURRENT_MEDIA -> "current_media"
        SpeedApplyScope.REMEMBER_GLOBALLY -> "remember_globally"
    }

    private fun formatFloat(value: Float, fallback: Float): String {
        if (!value.isFinite()) return fallback.toString()
        return value.toString()
    }

    private fun quote(value: String): String = buildString {
        append('"')
        value.forEach { char ->
            when (char) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (char < ' ') {
                    append("\\u").append(char.code.toString(16).padStart(4, '0'))
                } else {
                    append(char)
                }
            }
        }
        append('"')
    }

    private fun Map<String, JsonValue>.optionalString(key: String): String? =
        when (val value = this[key]) {
            null -> null
            is JsonString -> value.value
            else -> throw FieldTypeException(key)
        }

    private fun Map<String, JsonValue>.optionalBoolean(key: String): Boolean? =
        when (val value = this[key]) {
            null -> null
            is JsonBoolean -> value.value
            else -> throw FieldTypeException(key)
        }

    private fun Map<String, JsonValue>.optionalNumber(key: String): Double? =
        when (val value = this[key]) {
            null -> null
            is JsonNumber -> value.value
            else -> throw FieldTypeException(key)
        }
}

private sealed interface JsonValue

private data class JsonString(val value: String) : JsonValue

private data class JsonNumber(val value: Double) : JsonValue

private data class JsonBoolean(val value: Boolean) : JsonValue

private data object JsonNull : JsonValue

private data class JsonObjectValue(val entries: Map<String, JsonValue>) : JsonValue

private data class JsonArrayValue(val items: List<JsonValue>) : JsonValue

private class JsonFormatException : Exception()

private class FieldTypeException(val field: String) : Exception()

private class FlatJsonParser(private val text: String) {
    private var index = 0

    fun parseObject(): Map<String, JsonValue> {
        skipWhitespace()
        val entries = readObject(depth = 0)
        skipWhitespace()
        if (index != text.length) throw JsonFormatException()
        return entries
    }

    private fun readObject(depth: Int): Map<String, JsonValue> {
        if (depth > MAX_DEPTH) throw JsonFormatException()
        expect('{')
        val entries = LinkedHashMap<String, JsonValue>()
        skipWhitespace()
        if (peek() == '}') {
            index++
            return entries
        }
        while (true) {
            skipWhitespace()
            val key = readString()
            skipWhitespace()
            expect(':')
            skipWhitespace()
            entries[key] = readValue(depth + 1)
            skipWhitespace()
            when (val next = next()) {
                ',' -> continue
                '}' -> return entries
                else -> throw JsonFormatException()
            }
        }
    }

    private fun readArray(depth: Int): JsonValue {
        if (depth > MAX_DEPTH) throw JsonFormatException()
        val items = ArrayList<JsonValue>()
        expect('[')
        skipWhitespace()
        if (peek() == ']') {
            index++
            return JsonArrayValue(items)
        }
        while (true) {
            skipWhitespace()
            items += readValue(depth + 1)
            skipWhitespace()
            when (next()) {
                ',' -> continue
                ']' -> return JsonArrayValue(items)
                else -> throw JsonFormatException()
            }
        }
    }

    private fun readValue(depth: Int): JsonValue {
        if (index >= text.length) throw JsonFormatException()
        return when (text[index]) {
            '{' -> JsonObjectValue(readObject(depth))
            '[' -> readArray(depth)
            '"' -> JsonString(readString())
            't' -> {
                expectLiteral("true")
                JsonBoolean(true)
            }
            'f' -> {
                expectLiteral("false")
                JsonBoolean(false)
            }
            'n' -> {
                expectLiteral("null")
                JsonNull
            }
            else -> readNumber()
        }
    }

    private fun readString(): String {
        expect('"')
        val builder = StringBuilder()
        while (index < text.length) {
            val char = text[index++]
            when {
                char == '"' -> return builder.toString()
                char == '\\' -> {
                    if (index >= text.length) throw JsonFormatException()
                    when (val escaped = text[index++]) {
                        '"' -> builder.append('"')
                        '\\' -> builder.append('\\')
                        '/' -> builder.append('/')
                        'b' -> builder.append('\b')
                        'f' -> builder.append('\u000C')
                        'n' -> builder.append('\n')
                        'r' -> builder.append('\r')
                        't' -> builder.append('\t')
                        'u' -> {
                            if (index + 4 > text.length) throw JsonFormatException()
                            val hex = text.substring(index, index + 4)
                            val code = hex.toIntOrNull(16) ?: throw JsonFormatException()
                            builder.append(code.toChar())
                            index += 4
                        }
                        else -> throw JsonFormatException()
                    }
                }
                char < ' ' -> throw JsonFormatException()
                else -> builder.append(char)
            }
        }
        throw JsonFormatException()
    }

    private fun readNumber(): JsonNumber {
        val start = index
        if (peek() == '-') index++
        if (index >= text.length) throw JsonFormatException()
        if (text[index] == '0') {
            index++
        } else if (text[index] in '1'..'9') {
            while (index < text.length && text[index] in '0'..'9') index++
        } else {
            throw JsonFormatException()
        }
        if (index < text.length && text[index] == '.') {
            index++
            val fractionStart = index
            while (index < text.length && text[index] in '0'..'9') index++
            if (index == fractionStart) throw JsonFormatException()
        }
        if (index < text.length && (text[index] == 'e' || text[index] == 'E')) {
            index++
            if (index < text.length && (text[index] == '+' || text[index] == '-')) index++
            val exponentStart = index
            while (index < text.length && text[index] in '0'..'9') index++
            if (index == exponentStart) throw JsonFormatException()
        }
        val raw = text.substring(start, index)
        val parsed = raw.toDoubleOrNull() ?: throw JsonFormatException()
        return JsonNumber(parsed)
    }

    private fun expectLiteral(literal: String) {
        if (!text.startsWith(literal, index)) throw JsonFormatException()
        index += literal.length
    }

    private fun expect(expected: Char) {
        if (index >= text.length || text[index] != expected) throw JsonFormatException()
        index++
    }

    private fun peek(): Char? = if (index < text.length) text[index] else null

    private fun next(): Char {
        if (index >= text.length) throw JsonFormatException()
        return text[index++]
    }

    private fun skipWhitespace() {
        while (index < text.length && text[index].let { it == ' ' || it == '\n' || it == '\r' || it == '\t' }) {
            index++
        }
    }

    private companion object {
        const val MAX_DEPTH = 16
    }
}
