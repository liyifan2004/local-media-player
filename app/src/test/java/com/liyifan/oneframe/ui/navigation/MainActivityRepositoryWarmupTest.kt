/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取 MainActivity.kt 与 AppContainer.kt
[OUTPUT]: 导出 MainActivityRepositoryWarmupTest（AppContainer 暴露 warmUpRepository/isRepositoryWarmedUp 且 repository 保持懒初始化、MainActivity 在组合前经 IO 预热并等待仓库就绪且不主线程读取 SharedPreferences，2 个用例）
[POS]: test/ui/navigation 的 MainActivity 启动预热源码门禁。防止组合期在 LocalMediaRepository 提供时于主线程首次构造 MediaRepository（Room 与 SharedPreferences 读盘），锁定 IO 预热先于 setContent 与 await 完成。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.navigation

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MainActivityRepositoryWarmupTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun rawSource(name: String): String =
        File(mainJavaDir, "com/liyifan/oneframe/$name").readText(Charsets.UTF_8)

    private fun maskedSource(name: String): String =
        KotlinSourceScanner.maskNonCode(rawSource(name))

    @Test
    fun app_container_keeps_lazy_repository_and_exposes_warmup_contract() {
        val code = maskedSource("AppContainer.kt")
        assertTrue(
            "repository 必须保持 by lazy 首次访问线程安全初始化",
            code.contains("override val repository: MediaRepository by lazy"),
        )
        assertTrue(
            "AppContainer 必须暴露后台预热入口与就绪状态",
            code.contains("fun warmUpRepository()") &&
                code.contains("internal val isRepositoryWarmedUp: Boolean"),
        )
        val lazyStart = code.indexOf("override val repository: MediaRepository by lazy")
        val warmUpStart = code.indexOf("fun warmUpRepository()", lazyStart)
        val lazyBody = code.substring(lazyStart, warmUpStart)
        assertTrue(
            "repository 懒初始化体内仍负责构建数据库与字幕/歌词关联存储依赖",
            lazyBody.contains("MediaRepository(") &&
                lazyBody.contains("database.importedFolderDao()") &&
                lazyBody.contains("subtitleAssociationStore = subtitleAssociationStore") &&
                lazyBody.contains("lyricsAssociationStore = lyricsAssociationStore") &&
                lazyBody.contains("repositoryWarmedUp = true"),
        )
        val warmUpBody = code.substring(warmUpStart, code.indexOf("internal val isRepositoryWarmedUp", warmUpStart))
        assertTrue("warmUpRepository 必须触发 repository 构造", warmUpBody.contains("repository"))
    }

    @Test
    fun main_activity_warms_repository_on_io_before_composition() {
        val raw = rawSource("MainActivity.kt")
        val code = KotlinSourceScanner.maskNonCode(raw)
        val onCreate = code.substring(code.indexOf("override fun onCreate(savedInstanceState: Bundle?)"))
        assertTrue(
            "onCreate 必须在进程级 IO 作用域启动仓库预热",
            onCreate.contains("backgroundScope.launch") &&
                onCreate.indexOf("backgroundScope.launch") < onCreate.indexOf("container.warmUpRepository()"),
        )
        val warmUpIndex = onCreate.indexOf("container.warmUpRepository()")
        val cacheBranchIndex = onCreate.indexOf("if (cachedStartup != null)")
        val setContentIndex = onCreate.indexOf("setContent {")
        assertTrue(
            "仓库预热必须先于缓存启动分支与 setContent 组合",
            warmUpIndex in 0 until cacheBranchIndex && cacheBranchIndex < setContentIndex,
        )
        assertTrue(
            "冷启动 IO 预读必须等待仓库预热完成后才应用启动内容",
            onCreate.contains("repositoryWarmUp.await()"),
        )
        val ioStart = onCreate.indexOf("withContext(Dispatchers.IO)")
        val coldAwaitIndex = onCreate.lastIndexOf("repositoryWarmUp.await()")
        val applyColdIndex = onCreate.indexOf("applyLoadedStartupContent(loaded)")
        assertTrue(
            "冷启动等待必须发生在 withContext(Dispatchers.IO) 内且早于应用启动内容",
            ioStart in 0 until coldAwaitIndex && coldAwaitIndex < applyColdIndex,
        )
        assertTrue(
            "带缓存重建仅在仓库尚未预热时异步等待预热完成",
            onCreate.contains("if (container.isRepositoryWarmedUp)") &&
                onCreate.contains("repositoryWarmUp.await()"),
        )
        assertTrue(
            "组合仍提供 container.repository，但其首次构造已由后台预热完成",
            onCreate.contains("LocalMediaRepository provides container.repository"),
        )
        assertFalse(
            "MainActivity 不得在主线程同步读取 SharedPreferences",
            raw.contains("getSharedPreferences("),
        )
    }
}
