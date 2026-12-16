/*
[INPUT]: 不依赖任何模块，仅使用 Kotlin 标准库
[OUTPUT]: 导出 ReleaseInfo（GitHub Release 更新信息）与 UpdateUiState（更新检查、下载进度与就绪提示状态）
[POS]: update 包的数据模型。GitHubReleaseSource 产出 ReleaseInfo；UpdateManager 暴露 UpdateUiState 给提示弹窗与设置页，downloadProgress 表示 0..1 下载进度（未知总长为 null），skippedVersion 记录被忽略版本，promptSuspended 标记播放页期间暂缓弹窗，offlineMode 标记仅离线模式已开启。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.update

data class ReleaseInfo(
    val versionName: String,
    val tagName: String,
    val apkUrl: String,
    val releaseNotes: String,
    val releaseUrl: String,
)

data class UpdateUiState(
    val currentVersionName: String,
    val checking: Boolean = false,
    val availableVersionName: String? = null,
    val downloading: Boolean = false,
    val waitingForWifi: Boolean = false,
    val readyVersionName: String? = null,
    val readyApkPath: String? = null,
    val promptDismissed: Boolean = false,
    val promptSuspended: Boolean = false,
    val needsInstallPermission: Boolean = false,
    val errorMessage: String? = null,
    val lastCheckedAtMs: Long? = null,
    val downloadProgress: Float? = null,
    val skippedVersion: String? = null,
    val offlineMode: Boolean = false,
)
