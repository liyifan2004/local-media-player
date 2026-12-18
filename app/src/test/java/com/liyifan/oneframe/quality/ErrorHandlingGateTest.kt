/*
[INPUT]: 依赖 JUnit 4 与 java.io.File；读取 app/src/main/java 下全部 Kotlin 源码
[OUTPUT]: 导出 ErrorHandlingGateTest（data/playback/update/recording/system/widget/domain/util 禁止 catch (_: Exception) 与空 catch 块；关键包内捕获 Exception/RuntimeException/Throwable 必须记录 AppLog 或重新抛出；全仓 catch (_: Exception) 总数不超过基线 35）
[POS]: test/quality 的错误处理源码门禁。守护静默吞异常不回流，为后续 ui/MainActivity 迁移保留计数基线。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.quality

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ErrorHandlingGateTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile

    private fun resolveMainJavaDir(): File {
        val candidates = buildList {
            add(File(workingDir, "src/main/java"))
            add(File(workingDir, "app/src/main/java"))
            var cursor: File? = workingDir
            while (cursor != null) {
                add(File(cursor, "src/main/java"))
                add(File(cursor, "app/src/main/java"))
                cursor = cursor.parentFile
            }
        }.distinct()
        return candidates.firstOrNull { it.isDirectory } ?: throw AssertionError(
            "找不到主源码目录。当前工作目录：${workingDir.absolutePath}",
        )
    }

    private fun kotlinSources(): List<File> = resolveMainJavaDir().walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()

    private fun relativePath(file: File): String = file.relativeTo(resolveMainJavaDir()).invariantSeparatorsPath
        .removePrefix("com/liyifan/oneframe/")

    private fun stripComments(source: String): String {
        val withoutBlock = source.replace(Regex("/\\*.*?\\*/", RegexOption.DOT_MATCHES_ALL), "")
        return withoutBlock.lineSequence()
            .map { line -> line.substringBefore("//") }
            .joinToString("\n")
    }

    private fun lineOf(source: String, offset: Int): Int = source.take(offset).count { it == '\n' } + 1

    private data class CatchBlock(val line: Int, val caughtType: String, val body: String)

    private fun catchBlocks(source: String): List<CatchBlock> {
        val header = Regex("""catch\s*\(\s*\w+\s*:\s*([A-Za-z0-9_.]+)\s*\)""")
        val result = ArrayList<CatchBlock>()
        for (match in header.findAll(source)) {
            var cursor = match.range.last + 1
            while (cursor < source.length && source[cursor].isWhitespace()) cursor++
            if (cursor >= source.length || source[cursor] != '{') continue
            val bodyStart = cursor + 1
            var depth = 1
            cursor = bodyStart
            while (cursor < source.length && depth > 0) {
                when (source[cursor]) {
                    '{' -> depth++
                    '}' -> depth--
                }
                cursor++
            }
            val body = source.substring(bodyStart, (cursor - 1).coerceAtLeast(bodyStart))
            result += CatchBlock(
                line = lineOf(source, match.range.first),
                caughtType = match.groupValues[1],
                body = body,
            )
        }
        return result
    }

    @Test
    fun governed_packages_have_no_silent_exception_catch() {
        val silentCatch = Regex("""catch\s*\(\s*_\s*:\s*Exception\s*\)""")
        val violations = kotlinSources().flatMap { file ->
            val path = relativePath(file)
            if (GOVERNED_PREFIXES.none { path.startsWith(it) }) return@flatMap emptyList()
            val content = stripComments(file.readText(Charsets.UTF_8))
            silentCatch.findAll(content).map { match ->
                "$path:${lineOf(content, match.range.first)}: catch (_: Exception) 静默吞异常"
            }.toList()
        }
        assertTrue(
            "关键包不得使用 catch (_: Exception)，请改为记录 AppLog 或安全降级：\n" +
                violations.joinToString("\n"),
            violations.isEmpty(),
        )
    }

    @Test
    fun governed_packages_have_no_empty_catch_blocks() {
        val emptyCatch = Regex("""catch\s*\([^)]*\)\s*\{\s*\}""")
        val violations = kotlinSources().flatMap { file ->
            val path = relativePath(file)
            if (GOVERNED_PREFIXES.none { path.startsWith(it) }) return@flatMap emptyList()
            val content = stripComments(file.readText(Charsets.UTF_8))
            emptyCatch.findAll(content).map { match ->
                "$path:${lineOf(content, match.range.first)}: 空 catch 块"
            }.toList()
        }
        assertTrue(
            "关键包不得存在空 catch 块：\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
    }

    @Test
    fun governed_catches_log_or_rethrow() {
        val violations = kotlinSources().flatMap { file ->
            val path = relativePath(file)
            if (GOVERNED_PREFIXES.none { path.startsWith(it) }) return@flatMap emptyList()
            if (path == "util/AppLog.kt") return@flatMap emptyList()
            val content = stripComments(file.readText(Charsets.UTF_8))
            catchBlocks(content).mapNotNull { block ->
                if (block.caughtType !in BROAD_EXCEPTION_TYPES) return@mapNotNull null
                val handled = "AppLog." in block.body || "throw " in block.body
                if (handled) {
                    null
                } else {
                    "$path:${block.line}: catch (${block.caughtType}) 未记录日志也未重新抛出"
                }
            }
        }
        assertTrue(
            "关键包捕获宽泛异常时必须记录 AppLog 或重新抛出：\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
    }

    @Test
    fun repo_silent_exception_catch_count_does_not_grow() {
        val silentCatch = Regex("""catch\s*\(\s*_\s*:\s*Exception\s*\)""")
        val count = kotlinSources().sumOf { file ->
            val content = stripComments(file.readText(Charsets.UTF_8))
            silentCatch.findAll(content).count()
        }
        assertTrue(
            "全仓 catch (_: Exception) 数量 $count 超过基线 $SILENT_CATCH_BASELINE；" +
                "请改为记录 AppLog 或安全降级",
            count <= SILENT_CATCH_BASELINE,
        )
    }

    private companion object {
        val GOVERNED_PREFIXES = listOf(
            "data/",
            "playback/",
            "update/",
            "recording/",
            "system/",
            "widget/",
            "domain/",
            "util/",
        )
        val BROAD_EXCEPTION_TYPES = setOf("Exception", "RuntimeException", "Throwable")
        const val SILENT_CATCH_BASELINE = 35
    }
}
