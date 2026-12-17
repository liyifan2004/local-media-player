/*
[INPUT]: 依赖 JUnit 4；依赖标准库 javax.xml.parsers.DocumentBuilderFactory 与 java.io.File；读取 app/src/main/res 下 values 与 values-en 的全部 XML 字符串资源
[OUTPUT]: 导出 StringResourceParityTest（中英字符串键集一致性、重复键、printf 占位符序列一致性、非空、XML 良构、禁止大写 \\U 转义与英文导入分隔符转义门禁）
[POS]: test/i18n 唯一边界测试。机器验证 res/values 与 res/values-en 的翻译完整性与格式化占位符契约，不依赖 Android 运行时。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.i18n

import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.w3c.dom.Element
import org.w3c.dom.Node
import org.xml.sax.ErrorHandler
import org.xml.sax.SAXParseException
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class StringResourceParityTest {

    private data class StringEntry(
        val name: String,
        val value: String,
        val formatted: Boolean,
        val sourceFile: String,
    )

    private data class PluralsEntry(
        val name: String,
        val items: Map<String, String>,
        val sourceFile: String,
    )

    private data class LocaleResources(
        val localeDir: String,
        val stringEntries: List<StringEntry>,
        val pluralsEntries: List<PluralsEntry>,
        val xmlFiles: List<File>,
    )

    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile

    private fun resolveResDir(): File {
        val candidates = buildList {
            add(File(workingDir, "src/main/res"))
            add(File(workingDir, "app/src/main/res"))
            var cursor: File? = workingDir
            while (cursor != null) {
                add(File(cursor, "src/main/res"))
                add(File(cursor, "app/src/main/res"))
                cursor = cursor.parentFile
            }
        }.distinct()
        return candidates.firstOrNull { candidate ->
            File(candidate, "values").isDirectory && File(candidate, "values-en").isDirectory
        } ?: throw AssertionError(
            "找不到同时含 values 与 values-en 的资源目录。当前工作目录：${workingDir.absolutePath}；" +
                "已尝试：${candidates.joinToString(", ") { it.path }}",
        )
    }

    private fun parseXml(file: File): Element {
        val factory = DocumentBuilderFactory.newInstance()
        runCatching { factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
        runCatching { factory.setFeature("http://xml.org/sax/features/external-general-entities", false) }
        runCatching { factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
        return try {
            val builder = factory.newDocumentBuilder()
            builder.setErrorHandler(object : ErrorHandler {
                override fun warning(exception: SAXParseException) {
                    // 忽略警告，只拦截解析错误
                }

                override fun error(exception: SAXParseException) {
                    throw exception
                }

                override fun fatalError(exception: SAXParseException) {
                    throw exception
                }
            })
            val root = builder.parse(file).documentElement
            if (root == null || root.tagName != "resources") {
                throw AssertionError("XML 根节点不是 <resources>：${file.absolutePath}")
            }
            root
        } catch (error: AssertionError) {
            throw error
        } catch (error: Exception) {
            throw AssertionError("XML 解析失败：${file.absolutePath}：${error.message}", error)
        }
    }

    private fun loadLocale(resDir: File, localeDirName: String): LocaleResources {
        val dir = File(resDir, localeDirName)
        assertTrue("资源目录不存在：${dir.absolutePath}", dir.isDirectory)
        val xmlFiles = dir.listFiles { file -> file.isFile && file.name.endsWith(".xml") }
            ?.sortedBy { it.name }
            ?: emptyList()
        assertTrue("资源目录中没有 XML 文件：${dir.absolutePath}", xmlFiles.isNotEmpty())

        val strings = mutableListOf<StringEntry>()
        val plurals = mutableListOf<PluralsEntry>()
        for (file in xmlFiles) {
            collectResources(parseXml(file), file.name, strings, plurals)
        }
        return LocaleResources(localeDirName, strings, plurals, xmlFiles)
    }

    private fun collectResources(
        root: Element,
        fileName: String,
        strings: MutableList<StringEntry>,
        plurals: MutableList<PluralsEntry>,
    ) {
        val nodes = root.childNodes
        for (index in 0 until nodes.length) {
            val node = nodes.item(index)
            if (node.nodeType != Node.ELEMENT_NODE) continue
            val element = node as Element
            when (element.tagName) {
                "string" -> {
                    val name = element.getAttribute("name")
                    if (name.isBlank()) throw AssertionError("$fileName 存在缺少 name 属性的 <string>")
                    val formatted = !element.getAttribute("formatted").equals("false", ignoreCase = true)
                    strings += StringEntry(name, element.textContent ?: "", formatted, fileName)
                }

                "plurals" -> {
                    val name = element.getAttribute("name")
                    if (name.isBlank()) throw AssertionError("$fileName 存在缺少 name 属性的 <plurals>")
                    val items = linkedMapOf<String, String>()
                    val children = element.childNodes
                    for (childIndex in 0 until children.length) {
                        val child = children.item(childIndex)
                        if (child.nodeType != Node.ELEMENT_NODE) continue
                        val item = child as Element
                        if (item.tagName != "item") continue
                        val quantity = item.getAttribute("quantity")
                        if (quantity.isBlank()) {
                            throw AssertionError("$fileName 的 <plurals name=\"$name\"> 存在缺少 quantity 的 <item>")
                        }
                        items[quantity] = item.textContent ?: ""
                    }
                    plurals += PluralsEntry(name, items, fileName)
                }
            }
        }
    }

    private fun findDuplicateProblems(entries: List<Pair<String, String>>, locale: String): List<String> {
        return entries.groupBy({ it.first }, { it.second })
            .filterValues { files -> files.size > 1 }
            .map { (key, files) ->
                "$locale 重复键 $key（出现 ${files.size} 次：${files.joinToString(", ")}）"
            }
            .sorted()
    }

    private fun addKeySetProblems(
        kind: String,
        zhKeys: List<String>,
        enKeys: List<String>,
        problems: MutableList<String>,
    ) {
        val zhSet = zhKeys.toSet()
        val enSet = enKeys.toSet()
        val missingInEnglish = zhSet - enSet
        val extraInEnglish = enSet - zhSet
        if (missingInEnglish.isNotEmpty()) {
            problems += "values 存在而 values-en 缺失的 $kind 键（${missingInEnglish.size} 个）：" +
                missingInEnglish.sorted().joinToString(", ")
        }
        if (extraInEnglish.isNotEmpty()) {
            problems += "values-en 存在而 values 没有的 $kind 键（${extraInEnglish.size} 个）：" +
                extraInEnglish.sorted().joinToString(", ")
        }
    }

    private fun placeholdersOf(text: String): List<String> {
        val masked = text.replace("%%", "")
        return PRINTF_PLACEHOLDER.findAll(masked).map { match -> match.value }.toList().sorted()
    }

    @Test
    fun resource_directories_are_discoverable_and_contain_resources() {
        val resDir = resolveResDir()
        val zh = loadLocale(resDir, "values")
        val en = loadLocale(resDir, "values-en")
        assertTrue(
            "values 未解析到任何字符串资源（${zh.xmlFiles.size} 个文件）",
            zh.stringEntries.isNotEmpty(),
        )
        assertTrue(
            "values-en 未解析到任何字符串资源（${en.xmlFiles.size} 个文件）",
            en.stringEntries.isNotEmpty(),
        )
    }

    @Test
    fun no_duplicate_resource_keys_within_each_locale() {
        val resDir = resolveResDir()
        val problems = mutableListOf<String>()
        for (locale in listOf("values", "values-en")) {
            val resources = loadLocale(resDir, locale)
            problems += findDuplicateProblems(
                resources.stringEntries.map { entry -> "string:${entry.name}" to entry.sourceFile },
                locale,
            )
            problems += findDuplicateProblems(
                resources.pluralsEntries.map { entry -> "plurals:${entry.name}" to entry.sourceFile },
                locale,
            )
        }
        if (problems.isNotEmpty()) {
            fail("存在重复资源键：\n" + problems.joinToString("\n"))
        }
    }

    @Test
    fun values_and_values_en_have_identical_keys() {
        val resDir = resolveResDir()
        val zh = loadLocale(resDir, "values")
        val en = loadLocale(resDir, "values-en")
        val problems = mutableListOf<String>()
        addKeySetProblems("string", zh.stringEntries.map { it.name }, en.stringEntries.map { it.name }, problems)
        addKeySetProblems("plurals", zh.pluralsEntries.map { it.name }, en.pluralsEntries.map { it.name }, problems)
        if (problems.isNotEmpty()) {
            fail("中英字符串键集不一致：\n" + problems.joinToString("\n"))
        }
    }

    @Test
    fun printf_placeholders_match_between_locales() {
        val resDir = resolveResDir()
        val zh = loadLocale(resDir, "values")
        val en = loadLocale(resDir, "values-en")
        val enStringsByName = en.stringEntries.associateBy { it.name }
        val enPluralsByName = en.pluralsEntries.associateBy { it.name }
        val problems = mutableListOf<String>()

        for (entry in zh.stringEntries) {
            val enEntry = enStringsByName[entry.name] ?: continue
            if (!entry.formatted || !enEntry.formatted) continue
            val zhPlaceholders = placeholdersOf(entry.value)
            val enPlaceholders = placeholdersOf(enEntry.value)
            if (zhPlaceholders != enPlaceholders) {
                problems += "${entry.name}（${entry.sourceFile} / ${enEntry.sourceFile}）：" +
                    "values=$zhPlaceholders，values-en=$enPlaceholders"
            }
        }

        for (entry in zh.pluralsEntries) {
            val enEntry = enPluralsByName[entry.name] ?: continue
            val quantities = (entry.items.keys + enEntry.items.keys).sorted()
            for (quantity in quantities) {
                val zhValue = entry.items[quantity]
                val enValue = enEntry.items[quantity]
                if (zhValue == null) {
                    problems += "${entry.name}（${entry.sourceFile} / ${enEntry.sourceFile}）：" +
                        "values 缺少 quantity=$quantity"
                    continue
                }
                if (enValue == null) {
                    problems += "${entry.name}（${entry.sourceFile} / ${enEntry.sourceFile}）：" +
                        "values-en 缺少 quantity=$quantity"
                    continue
                }
                val zhPlaceholders = placeholdersOf(zhValue)
                val enPlaceholders = placeholdersOf(enValue)
                if (zhPlaceholders != enPlaceholders) {
                    problems += "${entry.name}[$quantity]（${entry.sourceFile} / ${enEntry.sourceFile}）：" +
                        "values=$zhPlaceholders，values-en=$enPlaceholders"
                }
            }
        }

        if (problems.isNotEmpty()) {
            fail("中英占位符不一致：\n" + problems.joinToString("\n"))
        }
    }

    @Test
    fun translations_are_non_empty() {
        val resDir = resolveResDir()
        val problems = mutableListOf<String>()
        for (locale in listOf("values", "values-en")) {
            val resources = loadLocale(resDir, locale)
            for (entry in resources.stringEntries) {
                if (entry.value.isBlank()) {
                    problems += "$locale 空字符串：${entry.name}（${entry.sourceFile}）"
                }
            }
            for (entry in resources.pluralsEntries) {
                for ((quantity, value) in entry.items) {
                    if (value.isBlank()) {
                        problems += "$locale 空复数条目：${entry.name}[$quantity]（${entry.sourceFile}）"
                    }
                }
            }
        }
        if (problems.isNotEmpty()) {
            fail("存在空翻译：\n" + problems.joinToString("\n"))
        }
    }

    @Test
    fun resources_never_use_uppercase_unicode_escape() {
        val resDir = resolveResDir()
        val badEscape = Regex("""\\U[0-9A-Fa-f]{4}""")
        val problems = resDir.listFiles { file -> file.isDirectory && file.name.startsWith("values") }
            ?.sortedBy { it.name }
            .orEmpty()
            .flatMap { dir ->
                dir.listFiles { file -> file.isFile && file.name.endsWith(".xml") }
                    ?.sortedBy { it.name }
                    .orEmpty()
                    .map { file -> dir.name to file }
            }
            .flatMap { (locale, file) ->
                file.readLines(Charsets.UTF_8).mapIndexedNotNull { index, line ->
                    if (badEscape.containsMatchIn(line)) {
                        "$locale/${file.name}:${index + 1}: ${line.trim()}"
                    } else {
                        null
                    }
                }
            }
        assertTrue(
            "资源中出现无效的大写 \\U 转义（Android 仅支持 \\uXXXX）：\n" + problems.joinToString("\n"),
            problems.isEmpty(),
        )
    }

    @Test
    fun english_import_result_separator_uses_valid_escape() {
        val en = loadLocale(resolveResDir(), "values-en").stringEntries
            .first { entry -> entry.name == "import_result_separator" }
        assertTrue(
            "英文 import_result_separator 必须是句点加有效空格转义，实际=${en.value}",
            en.value == ".\\u0020" || en.value == ". ",
        )
        assertTrue(
            "英文 import_result_separator 不得包含大写 \\U 坏转义",
            !en.value.contains("\\U"),
        )
    }

    @Test
    fun core_strings_exist_in_both_locales() {
        val resDir = resolveResDir()
        val zh = loadLocale(resDir, "values").stringEntries.associateBy { it.name }
        val en = loadLocale(resDir, "values-en").stringEntries.associateBy { it.name }
        for (key in listOf("app_name", "about_title")) {
            val zhEntry = zh[key]
            val enEntry = en[key]
            assertTrue("values 缺少核心字符串 $key 或内容为空", zhEntry != null && zhEntry.value.isNotBlank())
            assertTrue("values-en 缺少核心字符串 $key 或内容为空", enEntry != null && enEntry.value.isNotBlank())
        }
    }

    @Test
    fun all_values_xml_files_are_well_formed() {
        val resDir = resolveResDir()
        val problems = mutableListOf<String>()
        for (locale in listOf("values", "values-en")) {
            val dir = File(resDir, locale)
            assertTrue("资源目录不存在：${dir.absolutePath}", dir.isDirectory)
            val files = dir.listFiles { file -> file.isFile && file.name.endsWith(".xml") }
                ?.sortedBy { it.name }
                ?: emptyList()
            assertTrue("资源目录中没有 XML 文件：${dir.absolutePath}", files.isNotEmpty())
            for (file in files) {
                try {
                    parseXml(file)
                } catch (error: AssertionError) {
                    problems += error.message ?: file.absolutePath
                }
            }
        }
        if (problems.isNotEmpty()) {
            fail("XML 不良构：\n" + problems.joinToString("\n"))
        }
    }

    private companion object {
        val PRINTF_PLACEHOLDER = Regex("""%(?:\d+\$)?[-#+ 0,(<]*\d*(?:\.\d+)?[a-zA-Z]""")
    }
}
