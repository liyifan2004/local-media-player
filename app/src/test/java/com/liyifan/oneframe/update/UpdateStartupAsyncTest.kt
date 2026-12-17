/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取主源码 update/UpdateManager.kt、update/UpdateInstallCoordinator.kt、data/ThumbnailStore.kt 与 MainActivity.kt
[OUTPUT]: 导出 UpdateStartupAsyncTest（UpdateManager 构造期无同步初始状态加载与网络回调注册、安装协调器延迟解析更新目录、ThumbnailStore 不在构造期创建目录、MainActivity 保留最小启动主题读取）
[POS]: test/update 的冷启动主线程同步 I/O 源码门禁。经词法遮蔽与原始源码断言，防止初始状态加载/目录创建/网络回调注册回归到冷启动首帧主线程。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.update

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateStartupAsyncTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun rawSource(relativePath: String): String {
        val file = File(mainJavaDir, "com/liyifan/oneframe/$relativePath")
        assertTrue("找不到源码文件 $relativePath", file.isFile)
        return KotlinSourceScanner.stripComments(file.readText(Charsets.UTF_8))
    }

    private fun codeSource(relativePath: String): String =
        KotlinSourceScanner.maskNonCode(rawSource(relativePath))

    @Test
    fun updateManagerDefersStateLoadAndNetworkRegistrationToIo() {
        val code = codeSource("update/UpdateManager.kt")
        assertFalse(
            "UpdateManager 不得在构造期同步调用 loadInitialState",
            code.contains("MutableStateFlow(loadInitialState())"),
        )
        assertTrue(
            "UpdateManager 初始状态必须是仅含版本号的轻量状态",
            code.contains("MutableStateFlow(UpdateUiState(currentVersionName = BuildConfig.VERSION_NAME))"),
        )
        assertTrue(
            "UpdateManager 必须通过 by lazy 延迟读取 SharedPreferences",
            code.contains("private val preferences by lazy") &&
                code.contains("private val settingsPreferences by lazy"),
        )
        assertTrue(
            "UpdateManager 必须在 IO 作用域启动初始化协程",
            code.contains("scope.launch { initializeOnIo() }"),
        )
        assertTrue(
            "检查与宿主恢复必须等待异步初始化完成",
            code.contains("initialization.await()"),
        )
        assertTrue(
            "网络回调注册必须位于 IO 初始化流程而不是构造期",
            code.contains("private fun registerNetworkCallback()") &&
                code.contains("registerNetworkCallback()"),
        )
        assertFalse(
            "UpdateManager 不得在构造期持有 ConnectivityManager 字段",
            code.contains("private val connectivityManager ="),
        )
    }

    @Test
    fun installCoordinatorDefersUpdatesDirectoryResolution() {
        val code = codeSource("update/UpdateInstallCoordinator.kt")
        assertFalse(
            "安装协调器不得在构造期解析 File 类型 updatesDirectory",
            code.contains("private val updatesDirectory: File"),
        )
        assertTrue(
            "安装协调器必须经 provider 延迟解析更新目录",
            code.contains("updatesDirectoryProvider: () -> File") &&
                code.contains("updatesDirectory()"),
        )
    }

    @Test
    fun thumbnailStoreCreatesDirectoryOnlyInsideIoLoad() {
        val raw = rawSource("data/ThumbnailStore.kt")
        assertFalse(
            "ThumbnailStore 构造期不得执行 mkdirs",
            raw.contains("apply { mkdirs() }"),
        )
        assertTrue(
            "ThumbnailStore 必须延迟解析 thumbnails 目录",
            raw.contains("private val thumbnailDirectory: File by lazy"),
        )
        assertTrue(
            "ThumbnailStore 必须在写入缓存前于 IO 内创建目录",
            raw.contains("thumbnailDirectory.mkdirs()"),
        )
    }

    @Test
    fun mainActivityKeepsOnlyMinimalSyncStartupThemeRead() {
        val raw = rawSource("MainActivity.kt")
        val startupThemeCall = raw.indexOf("applyStartupTheme()")
        val superOnCreate = raw.indexOf("super.onCreate(savedInstanceState)")
        assertTrue(
            "MainActivity 必须在 super.onCreate 前应用启动主题",
            startupThemeCall >= 0 && superOnCreate > startupThemeCall,
        )
        assertEquals(
            "MainActivity 只允许 applyStartupTheme 同步读取一次 SharedPreferences",
            1,
            Regex("getSharedPreferences\\(").findAll(raw).count(),
        )
    }
}
