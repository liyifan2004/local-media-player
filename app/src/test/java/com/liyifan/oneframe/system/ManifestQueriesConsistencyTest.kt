/*
[INPUT]: 依赖 JUnit 4 与 java.io.File；读取 app/src/main/AndroidManifest.xml 的 queries 与 MainActivity intent-filter
[OUTPUT]: 导出 ManifestQueriesConsistencyTest（断言 MainActivity 的 VIEW/SEND intent-filter 声明的每个 MIME 都在 queries 中按同一动作声明，含 mkv/m3u8 扩展 MIME）
[POS]: test/system 的 Android 11+ 包可见性门禁单测。锁定外部打开与分享入口声明的 MIME 与 <queries> 保持一致，避免 resolveActivity 在 Android 11+ 误判无可用应用。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.system

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class ManifestQueriesConsistencyTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile

    private fun resolveManifest(): File {
        val candidates = buildList {
            add(File(workingDir, "app/src/main/AndroidManifest.xml"))
            add(File(workingDir, "src/main/AndroidManifest.xml"))
            var cursor: File? = workingDir
            while (cursor != null) {
                add(File(cursor, "app/src/main/AndroidManifest.xml"))
                add(File(cursor, "src/main/AndroidManifest.xml"))
                cursor = cursor.parentFile
            }
        }.distinct()
        return candidates.firstOrNull { it.isFile } ?: throw AssertionError(
            "找不到 AndroidManifest.xml。当前工作目录：${workingDir.absolutePath}",
        )
    }

    private fun stripComments(xml: String): String =
        xml.replace(Regex("<!--.*?-->", RegexOption.DOT_MATCHES_ALL), "")

    private data class IntentEntry(val actions: Set<String>, val mimeTypes: Set<String>)

    private fun parseIntents(fragment: String, blockTag: String): List<IntentEntry> {
        val blockPattern = Regex("<$blockTag\\b[^>]*>(.*?)</$blockTag>", RegexOption.DOT_MATCHES_ALL)
        val actionPattern = Regex("<action\\s+[^>]*android:name=\"([^\"]+)\"")
        val mimePattern = Regex("<data\\b[^>]*android:mimeType=\"([^\"]+)\"")
        return blockPattern.findAll(fragment).map { match ->
            val body = match.groupValues[1]
            IntentEntry(
                actions = actionPattern.findAll(body).map { it.groupValues[1] }.toSet(),
                mimeTypes = mimePattern.findAll(body).map { it.groupValues[1] }.toSet(),
            )
        }.toList()
    }

    @Test
    fun queries_cover_view_and_send_mime_types_declared_by_main_activity() {
        val manifest = stripComments(resolveManifest().readText(Charsets.UTF_8))
        val queriesMatch = Regex("<queries\\b[^>]*>(.*?)</queries>", RegexOption.DOT_MATCHES_ALL)
            .find(manifest) ?: throw AssertionError("AndroidManifest 缺少 <queries> 声明")
        val queries = parseIntents(queriesMatch.groupValues[1], "intent")
        val queriesWithoutBlock = manifest.replace(queriesMatch.value, "")
        val activityMatch = Regex(
            """<activity\b[^>]*android:name="\.MainActivity"[^>]*>(.*?)</activity>""",
            RegexOption.DOT_MATCHES_ALL,
        ).find(queriesWithoutBlock) ?: throw AssertionError("AndroidManifest 缺少 MainActivity")
        val filters = parseIntents(activityMatch.groupValues[1], "intent-filter")

        val viewQueryMimes = queries.filter { "android.intent.action.VIEW" in it.actions }.flatMap { it.mimeTypes }.toSet()
        val sendQueryMimes = queries.filter { "android.intent.action.SEND" in it.actions }.flatMap { it.mimeTypes }.toSet()

        val missing = mutableListOf<String>()
        for (filter in filters) {
            val needsView = "android.intent.action.VIEW" in filter.actions
            val needsSend = "android.intent.action.SEND" in filter.actions ||
                "android.intent.action.SEND_MULTIPLE" in filter.actions
            for (mime in filter.mimeTypes) {
                if (needsView && mime !in viewQueryMimes) {
                    missing += "VIEW $mime"
                }
                if (needsSend && mime !in sendQueryMimes) {
                    missing += "SEND $mime"
                }
            }
        }
        assertTrue(
            "<queries> 未覆盖 MainActivity 入口声明的 MIME（Android 11+ 会误报无可用应用）：$missing",
            missing.isEmpty(),
        )
    }
}
