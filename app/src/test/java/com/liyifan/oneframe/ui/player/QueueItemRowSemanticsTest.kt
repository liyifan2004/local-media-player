/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取主源码 ui/player/QueueItemRow.kt
[OUTPUT]: 导出 QueueItemRowSemanticsTest（队列条目移除按钮位于整行 clickable 块之外成为独立语义兄弟节点、点击主体保留 weight 与最小行高、移除按钮使用 48dp IconButtonSize 与可访问名称）
[POS]: ui/player 队列行的无障碍结构门禁。以词法遮蔽后的花括号配对验证移除按钮不被嵌套进整行 clickable 的合并语义，锁定 TalkBack 可独立操作移除。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class QueueItemRowSemanticsTest {
    private val source: String by lazy {
        val workingDir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        val mainJavaDir = KotlinSourceScanner.resolveMainJavaDir(workingDir)
        val file = File(mainJavaDir, "com/liyifan/oneframe/ui/player/QueueItemRow.kt")
        assertTrue("找不到 QueueItemRow.kt", file.isFile)
        KotlinSourceScanner.maskNonCode(file.readText(Charsets.UTF_8))
    }

    @Test
    fun removeButtonIsSiblingOutsideRowClickableSemantics() {
        val clickableStart = source.indexOf(".clickable(")
        assertTrue("QueueItemRow 必须保留整行主体点击", clickableStart >= 0)
        val clickableLambdaStart = source.indexOf('{', clickableStart)
        assertTrue("clickable 必须带点击 lambda", clickableLambdaStart > clickableStart)
        val clickableLambdaEnd = matchingBraceEnd(source, clickableLambdaStart)
        assertTrue("clickable lambda 花括号不配对", clickableLambdaEnd > clickableLambdaStart)
        val removeStart = source.indexOf("AppFocusIconButton(")
        assertTrue("QueueItemRow 缺少移除按钮", removeStart >= 0)
        assertTrue(
            "移除按钮不得嵌套在整行 clickable 内，否则 TalkBack 语义被合并",
            removeStart > clickableLambdaEnd,
        )
    }

    @Test
    fun clickableBodyKeepsWeightTouchHeightAndRemoveTarget() {
        val clickableStart = source.indexOf(".clickable(")
        val clickableBodyPrefix = source.substring(0, clickableStart).substringAfterLast("Row(")
        assertTrue(
            "可点击主体必须以 weight(1f) 占满剩余宽度",
            clickableBodyPrefix.contains(".weight(1f)"),
        )
        assertTrue(
            "可点击主体必须保留最小行高",
            clickableBodyPrefix.contains("AppList.rowMinHeight"),
        )
        assertTrue(
            "移除按钮必须保持 48dp 触达尺寸",
            source.contains("AppComponentTokens.IconButtonSize"),
        )
        val removeBlock = source.substring(source.indexOf("AppFocusIconButton("))
        assertTrue("移除按钮必须提供 contentDescription", removeBlock.contains("contentDescription"))
        assertTrue("移除按钮必须提供 stateDescription", removeBlock.contains("stateDescription"))
    }

    private fun matchingBraceEnd(code: String, openIndex: Int): Int {
        var depth = 0
        for (index in openIndex until code.length) {
            when (code[index]) {
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) return index
                }
            }
        }
        return -1
    }
}
