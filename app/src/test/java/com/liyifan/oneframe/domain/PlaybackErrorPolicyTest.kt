/*
[INPUT]: 依赖 JUnit 4 与同主源码包 domain（PlaybackErrorCategory、PlaybackErrorClassification、PlaybackErrorPolicy）
[OUTPUT]: 导出 PlaybackErrorPolicyTest（错误码归类、文案映射、关键词兜底、优先级、未知与空值、原始详情折叠空白与 120 码点截断测试）
[POS]: domain 层的单元测试。锁定文件不可访问、格式或解码不支持、网络连接失败、网络超时、网络 HTTP 错误、IO 读取失败、未知七类错误的中文文案、Media3 errorCodeName 映射与原始详情截断规则。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import com.liyifan.oneframe.testing.DomainStringsTestRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class PlaybackErrorPolicyTest {
    @get:Rule
    val domainStringsRule = DomainStringsTestRule()

    @Test
    fun classify_fileNotFound_mapsToFileUnavailable() {
        val classification = PlaybackErrorPolicy.classifyErrorCode(
            errorCodeName = "ERROR_CODE_IO_FILE_NOT_FOUND",
            message = "File not found: content://media/1",
        )
        assertEquals(PlaybackErrorCategory.FILE_UNAVAILABLE, classification.category)
        assertEquals(PlaybackErrorPolicy.MESSAGE_FILE_UNAVAILABLE, classification.friendlyMessage)
        assertEquals("File not found: content://media/1", classification.rawDetail)
    }

    @Test
    fun classify_noPermissionAndPermissionDenied_mapToFileUnavailable() {
        assertEquals(
            PlaybackErrorCategory.FILE_UNAVAILABLE,
            PlaybackErrorPolicy.classifyErrorCode("ERROR_CODE_IO_NO_PERMISSION", null).category,
        )
        assertEquals(
            PlaybackErrorCategory.FILE_UNAVAILABLE,
            PlaybackErrorPolicy.classifyErrorCode("ERROR_CODE_PERMISSION_DENIED", null).category,
        )
    }

    @Test
    fun classify_decodingAndParsingCodes_mapToUnsupportedFormat() {
        val codes = listOf(
            "ERROR_CODE_DECODING_FORMAT_UNSUPPORTED",
            "ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES",
            "ERROR_CODE_DECODING_FAILED",
            "ERROR_CODE_DECODER_INIT_FAILED",
            "ERROR_CODE_DECODER_QUERY_FAILED",
            "ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED",
            "ERROR_CODE_PARSING_CONTAINER_MALFORMED",
            "ERROR_CODE_AUDIO_TRACK_INIT_FAILED",
            "ERROR_CODE_NOT_SUPPORTED",
        )
        codes.forEach { code ->
            val classification = PlaybackErrorPolicy.classifyErrorCode(code, null)
            assertEquals(code, PlaybackErrorCategory.UNSUPPORTED_FORMAT, classification.category)
            assertEquals(
                PlaybackErrorPolicy.MESSAGE_UNSUPPORTED_FORMAT,
                classification.friendlyMessage,
            )
        }
    }

    @Test
    fun classify_networkCodes_splitIntoConnectionTimeoutAndHttpCategories() {
        listOf(
            "ERROR_CODE_IO_NETWORK_CONNECTION_FAILED",
            "ERROR_CODE_DISCONNECTED",
        ).forEach { code ->
            val classification = PlaybackErrorPolicy.classifyErrorCode(code, null)
            assertEquals(code, PlaybackErrorCategory.NETWORK_CONNECTION_FAILED, classification.category)
            assertEquals(PlaybackErrorPolicy.MESSAGE_NETWORK_CONNECTION_FAILED, classification.friendlyMessage)
        }
        listOf(
            "ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT",
            "ERROR_CODE_TIMEOUT",
        ).forEach { code ->
            val classification = PlaybackErrorPolicy.classifyErrorCode(code, null)
            assertEquals(code, PlaybackErrorCategory.NETWORK_TIMEOUT, classification.category)
            assertEquals(PlaybackErrorPolicy.MESSAGE_NETWORK_TIMEOUT, classification.friendlyMessage)
        }
        listOf(
            "ERROR_CODE_IO_BAD_HTTP_STATUS",
            "ERROR_CODE_IO_INVALID_HTTP_CONTENT_TYPE",
            "ERROR_CODE_IO_CLEARTEXT_NOT_PERMITTED",
        ).forEach { code ->
            val classification = PlaybackErrorPolicy.classifyErrorCode(code, null)
            assertEquals(code, PlaybackErrorCategory.NETWORK_HTTP_ERROR, classification.category)
            assertEquals(PlaybackErrorPolicy.MESSAGE_NETWORK_HTTP_ERROR, classification.friendlyMessage)
        }
    }

    @Test
    fun classify_genericIoCodes_mapToReadFailed() {
        listOf(
            "ERROR_CODE_IO_UNSPECIFIED",
            "ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE",
        ).forEach { code ->
            val classification = PlaybackErrorPolicy.classifyErrorCode(code, null)
            assertEquals(code, PlaybackErrorCategory.READ_FAILED, classification.category)
            assertEquals(PlaybackErrorPolicy.MESSAGE_READ_FAILED, classification.friendlyMessage)
        }
    }

    @Test
    fun classify_codeNameIsCaseInsensitiveAndTrimmed() {
        val classification = PlaybackErrorPolicy.classifyErrorCode(
            "  error_code_io_file_not_found  ",
            null,
        )
        assertEquals(PlaybackErrorCategory.FILE_UNAVAILABLE, classification.category)
    }

    @Test
    fun classify_unknownCodeName_fallsBackToUnknownMessage() {
        val classification = PlaybackErrorPolicy.classifyErrorCode(
            errorCodeName = "ERROR_CODE_SOMETHING_NEW",
            message = "unexpected failure",
        )
        assertEquals(PlaybackErrorCategory.UNKNOWN, classification.category)
        assertEquals(PlaybackErrorPolicy.MESSAGE_UNKNOWN, classification.friendlyMessage)
        assertEquals("unexpected failure", classification.rawDetail)
    }

    @Test
    fun classify_nullOrBlankCodeAndMessage_mapsToUnknown() {
        val blank = PlaybackErrorPolicy.classifyErrorCode("   ", "   \n ")
        assertEquals(PlaybackErrorCategory.UNKNOWN, blank.category)
        assertEquals(PlaybackErrorPolicy.MESSAGE_UNKNOWN, blank.friendlyMessage)
        assertNull(blank.rawDetail)

        val nulls = PlaybackErrorPolicy.classifyErrorCode(null, null)
        assertEquals(PlaybackErrorCategory.UNKNOWN, nulls.category)
        assertEquals(PlaybackErrorPolicy.MESSAGE_UNKNOWN, nulls.friendlyMessage)
        assertNull(nulls.rawDetail)
    }

    @Test
    fun classify_missingCode_usesMessageKeywords() {
        assertEquals(
            PlaybackErrorCategory.FILE_UNAVAILABLE,
            PlaybackErrorPolicy.classifyErrorCode(null, "No such file or directory").category,
        )
        assertEquals(
            PlaybackErrorCategory.UNSUPPORTED_FORMAT,
            PlaybackErrorPolicy.classifyErrorCode(null, "Decoder init failed").category,
        )
        assertEquals(
            PlaybackErrorCategory.NETWORK_TIMEOUT,
            PlaybackErrorPolicy.classifyErrorCode(null, "java.io.IOException: timeout").category,
        )
        assertEquals(
            PlaybackErrorCategory.NETWORK_CONNECTION_FAILED,
            PlaybackErrorPolicy.classifyErrorCode(null, "Network connection failed").category,
        )
        assertEquals(
            PlaybackErrorCategory.NETWORK_HTTP_ERROR,
            PlaybackErrorPolicy.classifyErrorCode(null, "HTTP 503 Service Unavailable").category,
        )
        assertEquals(
            PlaybackErrorCategory.READ_FAILED,
            PlaybackErrorPolicy.classifyErrorCode(null, "java.io.IOException: read error").category,
        )
        assertEquals(
            PlaybackErrorCategory.FILE_UNAVAILABLE,
            PlaybackErrorPolicy.classifyErrorCode("", "文件不存在").category,
        )
    }

    @Test
    fun classify_knownCodeTakesPrecedenceOverConflictingMessage() {
        val classification = PlaybackErrorPolicy.classifyErrorCode(
            errorCodeName = "ERROR_CODE_IO_FILE_NOT_FOUND",
            message = "decoder timeout",
        )
        assertEquals(PlaybackErrorCategory.FILE_UNAVAILABLE, classification.category)
    }

    @Test
    fun classify_unknownCodeWithRecognizableMessage_usesMessage() {
        val classification = PlaybackErrorPolicy.classifyErrorCode(
            errorCodeName = "ERROR_CODE_UNSPECIFIED",
            message = "unsupported codec",
        )
        assertEquals(PlaybackErrorCategory.UNSUPPORTED_FORMAT, classification.category)
    }

    @Test
    fun friendlyErrorMessage_overloadsMatchClassification() {
        assertEquals(
            PlaybackErrorPolicy.MESSAGE_FILE_UNAVAILABLE,
            PlaybackErrorPolicy.friendlyErrorMessage("ERROR_CODE_IO_FILE_NOT_FOUND", null),
        )
        assertEquals(
            PlaybackErrorPolicy.MESSAGE_NETWORK_TIMEOUT,
            PlaybackErrorPolicy.friendlyErrorMessage("network timeout"),
        )
        assertEquals(
            PlaybackErrorPolicy.MESSAGE_NETWORK_CONNECTION_FAILED,
            PlaybackErrorPolicy.friendlyErrorMessage("connection refused"),
        )
        assertEquals(
            PlaybackErrorPolicy.MESSAGE_NETWORK_HTTP_ERROR,
            PlaybackErrorPolicy.friendlyErrorMessage("HTTP 404"),
        )
        assertEquals(
            PlaybackErrorPolicy.MESSAGE_UNKNOWN,
            PlaybackErrorPolicy.friendlyErrorMessage(null as String?),
        )
    }

    @Test
    fun truncateRawDetail_collapsesWhitespaceAndTrims() {
        assertEquals(
            "Source error at 0",
            PlaybackErrorPolicy.truncateRawDetail("  Source\nerror\t at   0  "),
        )
        assertNull(PlaybackErrorPolicy.truncateRawDetail(" \n\t "))
        assertNull(PlaybackErrorPolicy.truncateRawDetail(null))
    }

    @Test
    fun truncateRawDetail_keepsShortOrExactLengthDetail() {
        val exact = "a".repeat(PlaybackErrorPolicy.MAX_RAW_DETAIL_CODE_POINTS)
        assertEquals(exact, PlaybackErrorPolicy.truncateRawDetail(exact))
    }

    @Test
    fun truncateRawDetail_truncatesLongDetailTo120CodePointsWithEllipsis() {
        val longMessage = "x".repeat(200)
        val detail = PlaybackErrorPolicy.truncateRawDetail(longMessage)
        assertEquals(PlaybackErrorPolicy.MAX_RAW_DETAIL_CODE_POINTS, detail!!.codePointCount(0, detail.length))
        assertEquals("x".repeat(119) + "…", detail)
    }

    @Test
    fun truncateRawDetail_truncationIsSurrogatePairSafe() {
        val emoji = "😀"
        val longMessage = emoji.repeat(150)
        val detail = PlaybackErrorPolicy.truncateRawDetail(longMessage)
        assertEquals(120, detail!!.codePointCount(0, detail.length))
        assertEquals(emoji.repeat(119) + "…", detail)
    }

    @Test
    fun classify_errorFromRealMedia3CodesCoversExampleSet() {
        assertEquals(
            "无法访问媒体文件，可能已被移动或删除",
            PlaybackErrorPolicy.classifyErrorCode("ERROR_CODE_IO_FILE_NOT_FOUND", null).friendlyMessage,
        )
        assertEquals(
            "当前设备无法解码此媒体格式",
            PlaybackErrorPolicy.classifyErrorCode(
                "ERROR_CODE_DECODING_FORMAT_UNSUPPORTED",
                null,
            ).friendlyMessage,
        )
        assertEquals(
            "当前设备无法解码此媒体格式",
            PlaybackErrorPolicy.classifyErrorCode("ERROR_CODE_DECODER_INIT_FAILED", null).friendlyMessage,
        )
        assertEquals(
            "网络连接超时，请检查网络后重试",
            PlaybackErrorPolicy.classifyErrorCode(
                "ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT",
                null,
            ).friendlyMessage,
        )
        assertEquals(
            "网络连接失败，请检查网络后重试",
            PlaybackErrorPolicy.classifyErrorCode(
                "ERROR_CODE_IO_NETWORK_CONNECTION_FAILED",
                null,
            ).friendlyMessage,
        )
        assertEquals(
            "网络媒体加载失败，服务器返回错误",
            PlaybackErrorPolicy.classifyErrorCode(
                "ERROR_CODE_IO_BAD_HTTP_STATUS",
                null,
            ).friendlyMessage,
        )
        assertEquals(
            "无法播放此媒体，请重试",
            PlaybackErrorPolicy.classifyErrorCode("ERROR_CODE_UNSPECIFIED", null).friendlyMessage,
        )
    }

    @Test
    fun local_media_network_code_is_classified_as_read_failure() {
        val local = PlaybackErrorPolicy.classifyErrorCode(
            errorCodeName = "ERROR_CODE_IO_NETWORK_CONNECTION_FAILED",
            message = "Unable to connect to content://media/external/video/media/1",
            isRemoteMedia = false,
        )
        assertEquals(PlaybackErrorCategory.READ_FAILED, local.category)
        val remote = PlaybackErrorPolicy.classifyErrorCode(
            errorCodeName = "ERROR_CODE_IO_NETWORK_CONNECTION_FAILED",
            message = "Unable to connect to https://example.com/video.mp4",
            isRemoteMedia = true,
        )
        assertEquals(PlaybackErrorCategory.NETWORK_CONNECTION_FAILED, remote.category)
    }
}
