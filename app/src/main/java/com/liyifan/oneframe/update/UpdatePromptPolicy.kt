/*
[INPUT]: 不依赖任何模块，仅使用 Kotlin 标准库
[OUTPUT]: 导出纯规则函数 shouldShowPrompt（按就绪版本、稍后版本、忽略版本与播放页暂缓判定弹窗可见性）、shouldNotifyAvailable（按最新版本与忽略版本判定是否提示新版本）
[POS]: update 包的更新提示策略纯函数集合。UpdatePromptHost 调用 shouldShowPrompt 决定是否弹窗；策略与持久化分离，便于纯 JVM 测试锁定版本忽略与稍后规则。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.update

/**
 * 判定更新提示弹窗是否可见。
 * 就绪版本为空、处于播放页暂缓、该版本被稍后或忽略时均不弹窗。
 */
fun shouldShowPrompt(
    readyVersion: String?,
    dismissedVersion: String?,
    skippedVersion: String?,
    suspended: Boolean,
): Boolean {
    if (readyVersion == null) return false
    if (suspended) return false
    if (dismissedVersion == readyVersion) return false
    if (skippedVersion == readyVersion) return false
    return true
}

/**
 * 判定发现最新版本时是否需要提示：无新版本或该版本已被忽略时不提示。
 */
fun shouldNotifyAvailable(
    latestVersion: String?,
    skippedVersion: String?,
): Boolean {
    if (latestVersion == null) return false
    return skippedVersion != latestVersion
}
