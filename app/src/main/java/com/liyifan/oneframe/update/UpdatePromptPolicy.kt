/*
[INPUT]: 不依赖任何模块，仅使用 Kotlin 标准库
[OUTPUT]: 导出纯规则函数 shouldShowPrompt（按就绪版本、稍后版本、忽略版本与播放页暂缓判定弹窗可见性）、shouldNotifyAvailable（按最新版本与忽略版本判定是否提示新版本）、resolveSkippedVersionForCheck（手动检查清除忽略、后台检查尊重忽略）、UpdateGlobalBannerKind 与 resolveGlobalUpdateBanner（按更新状态决定全局顶部提示条内容类型）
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
 * 解析本次检查生效的忽略版本：
 * 手动检查时忽略不再生效（返回 null，由 UpdateManager 清除持久化忽略并继续下载/展示）；
 * 后台与前台自动检查仅当忽略版本等于最新版本时生效。
 */
fun resolveSkippedVersionForCheck(
    storedSkippedVersion: String?,
    latestVersion: String,
    manual: Boolean,
): String? = if (manual) null else storedSkippedVersion?.takeIf { it == latestVersion }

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

/** 全局更新提示条类型。 */
enum class UpdateGlobalBannerKind {
    FOUND,
    DOWNLOADING,
    WAITING_WIFI,
    ERROR,
    READY_SUSPENDED,
}

/**
 * 解析应用根层全局提示条应展示的类型：
 * 离线或版本被忽略时隐藏；就绪版本仅在播放页暂缓模态弹窗时显示安装条；其余展示发现、下载、等待 Wi-Fi 或错误。
 */
fun resolveGlobalUpdateBanner(state: UpdateUiState): UpdateGlobalBannerKind? {
    if (state.offlineMode) return null
    val readyVersion = state.readyVersionName
    if (readyVersion != null) {
        if (state.promptSuspended && !state.promptDismissed && state.skippedVersion != readyVersion) {
            return UpdateGlobalBannerKind.READY_SUSPENDED
        }
        return null
    }
    val available = state.availableVersionName ?: return null
    if (state.skippedVersion == available) return null
    return when {
        state.hasError && !state.downloading -> UpdateGlobalBannerKind.ERROR
        state.downloading -> UpdateGlobalBannerKind.DOWNLOADING
        state.waitingForWifi -> UpdateGlobalBannerKind.WAITING_WIFI
        !state.checking -> UpdateGlobalBannerKind.FOUND
        else -> null
    }
}
