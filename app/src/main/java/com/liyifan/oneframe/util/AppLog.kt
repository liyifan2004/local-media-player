/*
[INPUT]: 依赖 android.util.Log、BuildConfig.DEBUG 与 Kotlin 标准库
[OUTPUT]: 导出 AppLog（d/i/w/e 分级日志、failure 异常辅助方法、isDebugEnabled 开关、installWriterForTest 测试注入）与 AppLogLevel、AppLogWriter
[POS]: util 包的统一日志门面。data/playback/update/recording/system/widget 捕获异常后经它记录操作名、关键 id 与原始异常；domain 保持纯 Kotlin 不引用此门面。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.util

import android.util.Log
import com.liyifan.oneframe.BuildConfig

enum class AppLogLevel {
    DEBUG,
    INFO,
    WARN,
    ERROR,
}

fun interface AppLogWriter {
    fun write(level: AppLogLevel, tag: String, message: String, throwable: Throwable?)
}

object AppLog {
    private const val TAG_PREFIX = "OneFrame/"

    /** DEBUG 构建才输出 DEBUG 级别日志；WARN/ERROR 始终输出便于线上定位。 */
    @Volatile
    var isDebugEnabled: Boolean = BuildConfig.DEBUG

    @Volatile
    private var writer: AppLogWriter? = null

    fun d(tag: String, message: String) {
        if (!isDebugEnabled) return
        write(AppLogLevel.DEBUG, tag, message, null)
    }

    fun i(tag: String, message: String) {
        write(AppLogLevel.INFO, tag, message, null)
    }

    fun w(tag: String, message: String, throwable: Throwable? = null) {
        write(AppLogLevel.WARN, tag, message, throwable)
    }

    fun e(tag: String, message: String, throwable: Throwable? = null) {
        write(AppLogLevel.ERROR, tag, message, throwable)
    }

    /** 统一记录被捕获异常的操作名、关键上下文与原始异常，降级路径仍可诊断。 */
    fun failure(tag: String, operation: String, error: Throwable, context: String? = null) {
        val suffix = if (context.isNullOrBlank()) "" else " [$context]"
        w(tag, "$operation 失败$suffix", error)
    }

    /** 测试注入日志输出；传 null 恢复默认 android.util.Log。 */
    fun installWriterForTest(testWriter: AppLogWriter?) {
        writer = testWriter
    }

    // 日志自身失败无法再记录日志，此处吞没异常是唯一安全选择。
    @Suppress("SwallowedException")
    private fun write(level: AppLogLevel, tag: String, message: String, throwable: Throwable?) {
        val activeWriter = writer
        if (activeWriter != null) {
            try {
                activeWriter.write(level, tag, message, throwable)
            } catch (error: Exception) {
                return
            }
            return
        }
        val fullTag = TAG_PREFIX + tag
        try {
            when (level) {
                AppLogLevel.DEBUG -> Log.d(fullTag, message)
                AppLogLevel.INFO -> Log.i(fullTag, message)
                AppLogLevel.WARN -> Log.w(fullTag, message, throwable)
                AppLogLevel.ERROR -> Log.e(fullTag, message, throwable)
            }
        } catch (error: RuntimeException) {
            // android.util.Log 在 JVM 单测桩或日志管线故障时可能抛 RuntimeException；日志失败不得让业务崩溃。
            return
        }
    }
}
