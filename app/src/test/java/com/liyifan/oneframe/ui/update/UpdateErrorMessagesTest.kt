/*
[INPUT]: 依赖 JUnit 4；依赖主源码 ui.update.UpdateErrorDetail、resolveUpdateErrorDetail、updateErrorResourceId 与 update.UpdateErrorKind/UpdateUiState/withUpdateError
[OUTPUT]: 导出 UpdateErrorMessagesTest（结构化详情解析、空白详情回退、中文文案不再被精确匹配、资源映射独立性与中文 Locale 无关断言、安装不兼容错误中性友好文案门禁）
[POS]: ui/update 错误本地化映射的纯 JVM 单元测试。锁定错误映射只依赖 UpdateErrorKind/detailKind 与空白判定，不依赖中文错误文案，并锁定安装不兼容文案不含技术细节。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.update

import com.liyifan.oneframe.update.UpdateErrorKind
import com.liyifan.oneframe.update.UpdateUiState
import com.liyifan.oneframe.update.withUpdateError
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateErrorMessagesTest {
    @Test
    fun structured_detail_kind_takes_priority_over_text() {
        val resolved = resolveUpdateErrorDetail(
            detail = "404",
            detailKind = UpdateErrorKind.DOWNLOAD_HTTP_STATUS,
        )
        assertEquals(
            UpdateErrorDetail.Typed(UpdateErrorKind.DOWNLOAD_HTTP_STATUS, "404"),
            resolved,
        )
    }

    @Test
    fun blank_detail_falls_back_to_retry_later_without_matching_text() {
        assertEquals(UpdateErrorDetail.RetryLater, resolveUpdateErrorDetail(null, null))
        assertEquals(UpdateErrorDetail.RetryLater, resolveUpdateErrorDetail("", null))
        assertEquals(UpdateErrorDetail.RetryLater, resolveUpdateErrorDetail("   ", null))
    }

    @Test
    fun legacy_chinese_text_is_returned_raw_instead_of_reinterpreted() {
        val chinese = "更新下载地址不安全：仅支持 GitHub HTTPS 链接"
        assertEquals(UpdateErrorDetail.Raw(chinese), resolveUpdateErrorDetail(chinese, null))
        val chinesePrefix = "下载服务器返回 HTTP 500"
        assertEquals(UpdateErrorDetail.Raw(chinesePrefix), resolveUpdateErrorDetail(chinesePrefix, null))
        val retryLaterText = "请稍后重试"
        assertEquals(UpdateErrorDetail.Raw(retryLaterText), resolveUpdateErrorDetail(retryLaterText, null))
    }

    @Test
    fun unknown_detail_is_preserved_verbatim() {
        assertEquals(
            UpdateErrorDetail.Raw("java.net.UnknownHostException: example.invalid"),
            resolveUpdateErrorDetail("java.net.UnknownHostException: example.invalid", null),
        )
    }

    @Test
    fun every_error_kind_keeps_a_distinct_resource_regardless_of_locale() {
        val original = Locale.getDefault()
        try {
            val zhIds = UpdateErrorKind.entries.map { kind ->
                Locale.setDefault(Locale.SIMPLIFIED_CHINESE)
                updateErrorResourceId(kind)
            }
            val enIds = UpdateErrorKind.entries.map { kind ->
                Locale.setDefault(Locale.US)
                updateErrorResourceId(kind)
            }
            assertEquals(UpdateErrorKind.entries.size, zhIds.toSet().size)
            assertEquals(zhIds, enIds)
            assertTrue(zhIds.all { it != 0 })
        } finally {
            Locale.setDefault(original)
        }
    }

    @Test
    fun state_error_kind_is_structured_and_detail_kind_survives_copy() {
        val state = UpdateUiState(currentVersionName = "1.0.0").withUpdateError(
            kind = UpdateErrorKind.DOWNLOAD_FAILED,
            message = "下载更新失败：下载服务器返回 HTTP 500",
            detail = "500",
            detailKind = UpdateErrorKind.DOWNLOAD_HTTP_STATUS,
        )
        assertEquals(UpdateErrorKind.DOWNLOAD_FAILED, state.errorKind)
        assertEquals(UpdateErrorKind.DOWNLOAD_HTTP_STATUS, state.errorDetailKind)
        assertNotNull(state.errorDetail)
    }

    @Test
    fun install_incompatible_messages_are_friendly_without_technical_details() {
        val workingDir = java.io.File(System.getProperty("user.dir") ?: ".").absoluteFile
        val resDir = listOf(
            java.io.File(workingDir, "src/main/res"),
            java.io.File(workingDir, "app/src/main/res"),
        ).first { java.io.File(it, "values/strings_update.xml").isFile }
        val zh = java.io.File(resDir, "values/strings_update.xml").readText(Charsets.UTF_8)
        val en = java.io.File(resDir, "values-en/strings_update.xml").readText(Charsets.UTF_8)

        fun valueOf(xml: String, name: String): String =
            Regex("""<string name="$name">([^<]*)</string>""").find(xml)?.groupValues?.get(1).orEmpty()

        val zhSignature = valueOf(zh, "update_error_signature_mismatch")
        val enSignature = valueOf(en, "update_error_signature_mismatch")
        assertTrue("中文签名不匹配提示不得使用红色技术报错措辞", !zhSignature.contains("不可信"))
        assertTrue("英文签名不匹配提示不得再出现 untrusted 技术详情", !enSignature.contains("untrusted"))
        assertTrue("英文下载失败模板不得再以 Download failed 报错开头", !valueOf(en, "update_error_download_failed").contains("Download failed"))
        assertTrue("中文不兼容提示必须给出可理解出路", zhSignature.contains("GitHub"))
        assertTrue("英文不兼容提示必须给出可理解出路", enSignature.contains("GitHub"))
        assertTrue(
            "签名不匹配资源必须保留独立映射",
            updateErrorResourceId(UpdateErrorKind.SIGNATURE_MISMATCH) !=
                updateErrorResourceId(UpdateErrorKind.DOWNLOAD_APK_UNPARSEABLE),
        )
    }
}
