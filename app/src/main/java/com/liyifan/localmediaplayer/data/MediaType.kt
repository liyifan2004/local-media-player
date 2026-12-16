/*
[INPUT]: 不依赖任何模块，仅使用 Kotlin 标准库
[OUTPUT]: 导出 MediaType 枚举（VIDEO、AUDIO）
[POS]: data 层的基础类型，被 MediaItemEntity、MediaCandidate 与两个上层界面共享。Room 通过 MediaTypeConverter 存为字符串。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.data

enum class MediaType {
    VIDEO,
    AUDIO,
}
