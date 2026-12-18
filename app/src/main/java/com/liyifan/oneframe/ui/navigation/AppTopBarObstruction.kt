/*
[INPUT]: 依赖 Compose runtime（getValue、mutableStateOf、setValue）
[OUTPUT]: 导出 AppTopBarObstruction 单例（extraHeightDp: Float 快照状态，默认 0f）
[POS]: ui/navigation 的顶栏附加遮挡高度状态唯一来源。FolderScreen 在搜索输入框展开或多选操作栏可见时写入真实额外高度 dp，关闭时写 0；全局更新横幅组合读取该状态并叠加到目录页偏移，动态避让目录顶栏附加内容。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object AppTopBarObstruction {
    var extraHeightDp: Float by mutableStateOf(0f)
}
