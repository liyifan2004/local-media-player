/*
[INPUT]: 依赖 JUnit 4（TestWatcher、Description）、java.io.File、javax.xml.parsers.DocumentBuilderFactory、java.util.Locale、domain（UserFacingStrings、UserFacingText、DomainStringKey、DomainPluralKey）；读取 app/src/main/res/values 下 strings*.xml 中文默认资源
[OUTPUT]: 导出 TestUserFacingStrings（按 DomainStringKey/DomainPluralKey 的 resourceName 读取中文资源并格式化）与 DomainStringsTestRule（测试前注入 UserFacingText、结束后恢复未注入状态）
[POS]: test/testing 的领域文案测试支撑。domain 与 UI 的 JVM 单测经该规则固定中文默认文案，使断言与资源真相一致，不依赖 Android 运行时。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.testing

import com.liyifan.oneframe.domain.DomainPluralKey
import com.liyifan.oneframe.domain.DomainStringKey
import com.liyifan.oneframe.domain.UserFacingStrings
import com.liyifan.oneframe.domain.UserFacingText
import java.io.File
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.w3c.dom.Element
import org.w3c.dom.Node

/** 按中文 values 资源解析领域文案的测试实现。 */
object TestUserFacingStrings : UserFacingStrings {
    private data class ResourceTables(
        val strings: Map<String, String>,
        val plurals: Map<String, Map<String, String>>,
    )

    private val tables: ResourceTables by lazy { loadTables() }

    override fun string(key: DomainStringKey, vararg args: Any): String {
        val template = tables.strings[key.resourceName]
            ?: throw AssertionError("values 缺少领域字符串资源 ${key.resourceName}（${key.name}）")
        return format(template, args)
    }

    override fun plural(key: DomainPluralKey, quantity: Int, vararg args: Any): String {
        val items = tables.plurals[key.resourceName]
            ?: throw AssertionError("values 缺少领域复数资源 ${key.resourceName}（${key.name}）")
        val template = if (quantity == 1) {
            items["one"] ?: items["other"]
        } else {
            items["other"] ?: items["one"]
        } ?: throw AssertionError("values 复数资源缺少条目 ${key.resourceName}")
        return format(template, args)
    }

    private fun format(template: String, args: Array<out Any>): String =
        if (args.isEmpty()) template else String.format(Locale.ROOT, template, *args)

    private fun loadTables(): ResourceTables {
        val resDir = resolveResDir()
        val dir = File(resDir, "values")
        val strings = LinkedHashMap<String, String>()
        val plurals = LinkedHashMap<String, Map<String, String>>()
        val files = dir.listFiles { file ->
            file.isFile && file.name.startsWith("strings") && file.name.endsWith(".xml")
        }
            ?.sortedBy { it.name }
            ?: emptyList()
        for (file in files) {
            val root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement
            val nodes = root.childNodes
            for (index in 0 until nodes.length) {
                val node = nodes.item(index)
                if (node.nodeType != Node.ELEMENT_NODE) continue
                val element = node as Element
                val name = element.getAttribute("name")
                when (element.tagName) {
                    "string" -> strings[name] = androidUnescape(element.textContent ?: "")
                    "plurals" -> {
                        val items = LinkedHashMap<String, String>()
                        val children = element.childNodes
                        for (childIndex in 0 until children.length) {
                            val child = children.item(childIndex)
                            if (child.nodeType != Node.ELEMENT_NODE) continue
                            val item = child as Element
                            if (item.tagName == "item") {
                                items[item.getAttribute("quantity")] =
                                    androidUnescape(item.textContent ?: "")
                            }
                        }
                        plurals[name] = items
                    }
                }
            }
        }
        return ResourceTables(strings = strings, plurals = plurals)
    }

    private fun resolveResDir(): File {
        val workingDir = File(System.getProperty("user.dir") ?: ".").absoluteFile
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
        } ?: throw AssertionError("找不到 strings 资源目录：${workingDir.absolutePath}")
    }

    /** 还原 Android 字符串资源转义（\\n、\\t、\\uXXXX、引号与整串包裹引号）。 */
    private fun androidUnescape(raw: String): String {
        val trimmed = if (raw.length >= 2 && raw.startsWith('"') && raw.endsWith('"')) {
            raw.substring(1, raw.length - 1)
        } else {
            raw
        }
        if ('\\' !in trimmed) return trimmed
        val builder = StringBuilder(trimmed.length)
        var index = 0
        while (index < trimmed.length) {
            val char = trimmed[index]
            if (char != '\\' || index + 1 >= trimmed.length) {
                builder.append(char)
                index++
                continue
            }
            when (val next = trimmed[index + 1]) {
                'n' -> {
                    builder.append('\n')
                    index += 2
                }
                't' -> {
                    builder.append('\t')
                    index += 2
                }
                '\'' -> {
                    builder.append('\'')
                    index += 2
                }
                '"' -> {
                    builder.append('"')
                    index += 2
                }
                '\\' -> {
                    builder.append('\\')
                    index += 2
                }
                'u' -> {
                    if (index + 6 <= trimmed.length) {
                        val code = trimmed.substring(index + 2, index + 6).toIntOrNull(16)
                        if (code != null) {
                            builder.append(code.toChar())
                            index += 6
                            continue
                        }
                    }
                    builder.append(next)
                    index += 2
                }
                else -> {
                    builder.append(next)
                    index += 2
                }
            }
        }
        return builder.toString()
    }
}

/** 测试期间注入中文领域文案，结束后恢复未注入状态。 */
class DomainStringsTestRule : TestWatcher() {
    override fun starting(description: Description) {
        UserFacingText.install(TestUserFacingStrings)
    }

    override fun finished(description: Description) {
        UserFacingText.resetForTest()
    }
}
