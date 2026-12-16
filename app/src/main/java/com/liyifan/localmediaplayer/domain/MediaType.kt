/*
[INPUT]: 不依赖任何模块，仅使用 Kotlin 标准库
[OUTPUT]: 导出 MediaType 枚举（VIDEO、AUDIO）
[POS]: domain 层的基础值类型，被扫描候选、导入计划、Room 实体与全部界面共享；Room 通过 MediaTypeConverter 存为字符串。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.domain

enum class MediaType {
    VIDEO,
    AUDIO,
}
