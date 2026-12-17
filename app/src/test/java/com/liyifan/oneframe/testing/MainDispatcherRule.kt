/*
[INPUT]: 依赖 JUnit 4 TestWatcher、kotlinx-coroutines-test Dispatchers/StandardTestDispatcher/TestDispatcher 与 kotlinx.coroutines.ExperimentalCoroutinesApi
[OUTPUT]: 导出 MainDispatcherRule（每个 JVM 单测前替换 Dispatchers.Main 为可推进的测试调度器，测试后恢复）
[POS]: test/testing 的共享协程测试基础设施，供 ViewModel 与协程单测控制 viewModelScope 调度。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.testing

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    val testDispatcher: TestDispatcher = StandardTestDispatcher(),
) : TestWatcher() {
    override fun starting(description: Description) {
        Dispatchers.setMain(testDispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}
