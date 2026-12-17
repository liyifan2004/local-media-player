/*
[INPUT]: 依赖 Compose runtime（getValue、mutableStateOf、setValue）
[OUTPUT]: 导出 CurrentAppRoute 单例（当前顶层导航路由 State 字符串，含参数路由以路由模式形式保存）
[POS]: ui/navigation 的当前路由状态唯一来源。AppNavHost 在组合应用阶段以 SideEffect 同步 currentBackStackEntry?.destination?.route；全局更新横幅/提示宿主据此按页面类型计算避让偏移，不反向依赖各页面内部布局。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object CurrentAppRoute {
    var route: String? by mutableStateOf(null)
}
