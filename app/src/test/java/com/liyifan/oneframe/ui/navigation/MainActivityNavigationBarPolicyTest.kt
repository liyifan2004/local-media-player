/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；依赖主源码 com.liyifan.oneframe（shouldUseDarkScrimForLightNavigationBar、API_26_LIGHT_NAVIGATION_BAR_SCRIM）；读取 MainActivity.kt
[OUTPUT]: 导出 MainActivityNavigationBarPolicyTest（API 26 浅色主题导航栏深色半透明 scrim 兼容策略纯规则、scrim 透明度与 RGB 断言、MainActivity 分别应用状态栏/导航栏样式结构门禁，2 个用例）
[POS]: test/ui/navigation 的 MainActivity 系统栏兼容测试。锁定浅色主题在 API 26 透明导航栏无法显示深色图标时改用 60% 黑 scrim 配白图标，API 27+ 保持透明浅色。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.navigation

import com.liyifan.oneframe.API_26_LIGHT_NAVIGATION_BAR_SCRIM
import com.liyifan.oneframe.shouldUseDarkScrimForLightNavigationBar
import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MainActivityNavigationBarPolicyTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }
    private val mainActivitySource: String by lazy {
        val file = File(mainJavaDir, "com/liyifan/oneframe/MainActivity.kt")
        assertTrue("找不到 MainActivity.kt", file.isFile)
        KotlinSourceScanner.maskNonCode(file.readText(Charsets.UTF_8))
    }

    @Test
    fun lightThemeUsesDarkScrimOnlyOnApi26() {
        assertTrue(shouldUseDarkScrimForLightNavigationBar(isLightTheme = true, sdkInt = 26))
        assertTrue(shouldUseDarkScrimForLightNavigationBar(isLightTheme = true, sdkInt = 25))
        assertFalse(shouldUseDarkScrimForLightNavigationBar(isLightTheme = true, sdkInt = 27))
        assertFalse(shouldUseDarkScrimForLightNavigationBar(isLightTheme = true, sdkInt = 35))
        assertFalse(shouldUseDarkScrimForLightNavigationBar(isLightTheme = false, sdkInt = 26))
        assertFalse(shouldUseDarkScrimForLightNavigationBar(isLightTheme = false, sdkInt = 33))

        assertEquals(0x99, (API_26_LIGHT_NAVIGATION_BAR_SCRIM ushr 24) and 0xFF)
        assertEquals("scrim 必须为纯黑", 0, API_26_LIGHT_NAVIGATION_BAR_SCRIM and 0xFFFFFF)
        assertTrue(
            "60% 黑 scrim 在纯白底上足以让白色导航图标达到 3:1",
            ((API_26_LIGHT_NAVIGATION_BAR_SCRIM ushr 24) and 0xFF) >= 0x80,
        )
    }

    @Test
    fun mainActivityAppliesCompatNavigationBarStyleSeparatelyFromStatusBar() {
        assertTrue(
            "MainActivity 必须按浅色主题与 SDK 版本决定导航栏兼容样式",
            mainActivitySource.contains("shouldUseDarkScrimForLightNavigationBar(isLight, Build.VERSION.SDK_INT)"),
        )
        assertTrue(
            "API 26 浅色主题导航栏必须使用深色 scrim 样式",
            mainActivitySource.contains("SystemBarStyle.dark(API_26_LIGHT_NAVIGATION_BAR_SCRIM)"),
        )
        assertTrue(
            "状态栏与导航栏样式必须分别传入 enableEdgeToEdge",
            mainActivitySource.contains("val statusBarStyle =") &&
                mainActivitySource.contains("val navigationBarStyle =") &&
                mainActivitySource.contains(
                    "enableEdgeToEdge(statusBarStyle = statusBarStyle, navigationBarStyle = navigationBarStyle)",
                ),
        )
    }
}
