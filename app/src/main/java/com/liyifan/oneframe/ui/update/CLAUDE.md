module: ui/update/
level: L2
parent: ../CLAUDE.md
members:
  UpdatePrompt.kt: LocalUpdateManager、UpdateLifecycleEffect（前台恢复触发 onHostResumed）、UpdatePromptHost（下载就绪经 AppAlertDialog 包装：立即更新/去开启安装权限、稍后/忽略此版本；权限未开启返回后提示仍未授权；忽略前经确认 AppAlertDialog 并说明可在设置取消忽略，文本与按钮带 liveRegion/stateDescription 语义）、UpdateStatusBannerHost（发现/下载/等待 Wi-Fi/失败/就绪全局非阻塞提示条，持续展示至用户手动关闭或状态变化，等待 Wi-Fi 提供经确认的移动网络下载与取消自动下载，取消时 UpdateScheduler.cancelDownload 并 skipCurrentVersion，使用 appTopSafeInsets 与单一确认弹窗）与 UpdateSettingsCard（AppCardContainer 容器、当前版本、liveRegion 状态文案、AppLinearProgress 进度条与等宽百分比、检查更新按钮保持动作名并以 stateDescription 说明忙碌态、等待 Wi-Fi 采用被动状态行加移动数据下载/取消自动下载按钮及移动数据确认弹窗、已忽略版本显示「取消忽略并重新检查」；仅离线模式禁用检查更新）
UpdatePrompt 等 Compose 文案经 stringResource 引用 strings_update 中英资源（版本号统一带 v 前缀，错误文案使用用户可懂表述）。
  UpdateErrorMessages.kt: 可组合错误文案映射（仅按 UpdateErrorKind 与 detailKind 结构化枚举映射 update_error_* 中英资源；空白与未知原始详情在界面统一回退「请稍后重试」不展示技术原文；纯函数 resolveUpdateErrorDetail 与 updateErrorResourceId；localizedUpdateErrorMessage 兼容旧调用原样返回）。
protocol: 变更时更新此头部，然后检查 CLAUDE.md
