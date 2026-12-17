/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取 ui/update/UpdatePrompt.kt、update/UpdateManager.kt 与 strings_update 中英资源
[OUTPUT]: 导出 UpdateRound13GateTest（断网重试先判定网络连接且不弹移动数据确认、无网络重试写入网络错误不放任 0% 下载态、就绪横幅缺安装权限切换「去开启安装权限」文案，2 个用例）
[POS]: test/ui/update 的第十三轮更新体验门禁。锁定断网重试错误反馈与更新横幅安装权限文案一致。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.update

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateRound13GateTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun rawSource(path: String): String =
        KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
            .readText(Charsets.UTF_8)

    private fun codeOf(path: String): String = KotlinSourceScanner.maskNonCode(rawSource(path))

    private fun resource(relativePath: String): String {
        val candidates = listOf(
            File(workingDir, "src/main/res/$relativePath"),
            File(workingDir, "app/src/main/res/$relativePath"),
        )
        return candidates.first { it.isFile }.readText(Charsets.UTF_8)
    }

    @Test
    fun retry_requests_check_network_connection_before_mobile_confirmation() {
        val prompt = codeOf("ui/update/UpdatePrompt.kt")
        val retryCalls = Regex("""resolveUpdateRetryNetworkAction\s*\(""").findAll(prompt).count()
        assertTrue("横幅与设置卡的重试入口都必须按网络连接判定", retryCalls >= 2)
        assertTrue(
            "重试入口必须读取 hasNetworkConnection 与 isOnUnmeteredNetwork",
            prompt.contains("hasNetworkConnection = updateManager.hasNetworkConnection()") &&
                prompt.contains("onUnmeteredNetwork = updateManager.isOnUnmeteredNetwork()"),
        )
        assertTrue(
            "无网络分支必须调用 retryDownload 写入网络不可用错误",
            prompt.contains("UpdateRetryNetworkAction.NETWORK_UNAVAILABLE -> updateManager.retryDownload()"),
        )
        val manager = codeOf("update/UpdateManager.kt")
        assertTrue(
            "UpdateManager 必须提供基于默认网络互联网能力的存在性判断",
            manager.contains("fun hasNetworkConnection(): Boolean") &&
                manager.contains("NetworkCapabilities.NET_CAPABILITY_INTERNET"),
        )
        assertTrue(
            "重试与移动网络立即下载前必须拦截无网络并清除下载进度",
            Regex("""if \(!hasNetworkConnection\(\)\) \{\s*reportNetworkUnavailableForRetry\(\)""")
                .findAll(manager).count() >= 2 &&
                manager.contains("withUpdateError(") &&
                manager.contains("UpdateErrorKind.NETWORK_UNAVAILABLE") &&
                manager.contains("downloading = false, downloadProgress = null, waitingForWifi = false"),
        )
    }

    @Test
    fun ready_banner_switches_to_install_permission_label_and_explanation() {
        val prompt = rawSource("ui/update/UpdatePrompt.kt")
        assertTrue(
            "更新横幅必须按就绪版本安装权限切换文案并展示说明",
            prompt.contains("val readyNeedsPermission = readyUpdateNeedsInstallPermission(state)") &&
                prompt.contains("R.string.update_banner_ready_permission") &&
                prompt.contains("if (readyNeedsPermission)") &&
                prompt.contains("R.string.update_open_install_permission"),
        )
        listOf("values/strings_update.xml", "values-en/strings_update.xml").forEach { path ->
            val xml = resource(path)
            assertTrue("$path 缺少横幅安装权限说明资源", xml.contains("\"update_banner_ready_permission\""))
            assertTrue("$path 缺少安装权限按钮资源", xml.contains("\"update_open_install_permission\""))
        }
        val zh = resource("values/strings_update.xml")
        val en = resource("values-en/strings_update.xml")
        assertTrue("中文横幅说明需解释首次更新授权", zh.contains("首次更新需允许本应用安装应用"))
        assertTrue("英文横幅说明需解释首次更新授权", en.contains("first update requires allowing this app to install apps"))
    }
}
