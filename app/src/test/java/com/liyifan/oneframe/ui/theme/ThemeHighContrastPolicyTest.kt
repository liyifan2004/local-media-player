/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；依赖主源码 ui.theme.isHighTextContrastEnabled；读取 ui/theme/Theme.kt
[OUTPUT]: 导出 ThemeHighContrastPolicyTest（Secure/Global 高对比开关纯规则、Theme 首帧安全默认与后台线程读取及 ContentObserver 不主线程查询源码门禁，2 个用例）
[POS]: test/ui/theme 的高对比度主题读取测试。防止冷启动与切换高对比时在组合期或 ContentObserver 回调主线程查 Settings 造成卡顿。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.theme

import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ThemeHighContrastPolicyTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }
    private val themeSource: String by lazy {
        val file = File(mainJavaDir, "com/liyifan/oneframe/ui/theme/Theme.kt")
        assertTrue("找不到 Theme.kt", file.isFile)
        KotlinSourceScanner.maskNonCode(file.readText(Charsets.UTF_8))
    }

    @Test
    fun highContrastFlagRequiresSecureOrGlobalEnabled() {
        assertTrue(isHighTextContrastEnabled(secureValue = 1, globalValue = 0))
        assertTrue(isHighTextContrastEnabled(secureValue = 0, globalValue = 1))
        assertTrue(isHighTextContrastEnabled(secureValue = 1, globalValue = 1))
        assertFalse(isHighTextContrastEnabled(secureValue = 0, globalValue = 0))
        assertFalse(isHighTextContrastEnabled(secureValue = 2, globalValue = -1))
    }

    @Test
    fun themeReadsHighContrastOffMainThreadWithSafeDefault() {
        assertTrue(
            "首帧高对比状态必须默认为 false 安全值",
            themeSource.contains("var enabled by remember(context) { mutableStateOf(false) }"),
        )
        assertFalse(
            "组合期不得同步读取 Settings 高对比开关",
            themeSource.contains("mutableStateOf(readHighTextContrast"),
        )
        assertTrue(
            "Settings 读取必须经 Dispatchers.IO 执行后写回状态",
            themeSource.contains("withContext(Dispatchers.IO)") &&
                themeSource.contains("readHighTextContrast(context)"),
        )
        assertTrue(
            "读取结果必须经纯规则汇总 Secure/Global",
            themeSource.contains("isHighTextContrastEnabled(secure, global)"),
        )
        val directReadInObserver = Regex(
            """override fun onChange\(selfChange: Boolean\)\s*\{[^}]*readHighTextContrast""",
            RegexOption.DOT_MATCHES_ALL,
        )
        assertFalse(
            "ContentObserver 回调不得在主线程直接读取 Settings",
            directReadInObserver.containsMatchIn(themeSource),
        )
        assertTrue(
            "ContentObserver 回调应调度后台刷新",
            themeSource.contains("refreshJob = scope.launch") &&
                themeSource.contains("scheduleRefresh()"),
        )
    }
}
