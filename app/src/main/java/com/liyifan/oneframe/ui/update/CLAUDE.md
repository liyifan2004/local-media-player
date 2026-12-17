module: ui/update/
level: L2
parent: ../CLAUDE.md
members:
  UpdatePrompt.kt: LocalUpdateManager、UpdateLifecycleEffect（前台恢复触发 onHostResumed）、UpdatePromptHost（下载就绪经 AppAlertDialog 包装：立即更新/稍后/忽略此版本，忽略前经确认 AppAlertDialog 并说明可在设置取消忽略，文本与按钮带 liveRegion/stateDescription 语义）、UpdateStatusBannerHost（发现/下载/等待 Wi-Fi/失败/就绪全局非阻塞提示条，持续展示至用户手动关闭或状态变化，关闭仅隐藏当前状态键、状态推进后重新展示，使用 appTopSafeInsets）与 UpdateSettingsCard（当前版本、liveRegion 状态文案、下载进度条与百分比、忙碌按钮 stateDescription、检查更新/立即更新按钮、等待 Wi-Fi 时「使用移动网络下载」、已忽略版本显示「取消忽略并重新检查」按钮调用 manualCheck 清除忽略并重新检查/下载；仅离线模式禁用检查更新）
UpdatePrompt 等 Compose 文案经 stringResource 引用 strings_update 中英资源（版本号统一带 v 前缀，错误文案使用用户可懂表述）。
  UpdateErrorMessages.kt: 可组合错误文案映射（仅按 UpdateErrorKind 与 detailKind 结构化枚举映射 update_error_* 中英资源；空白与未知原始详情在界面统一回退「请稍后重试」不展示技术原文；纯函数 resolveUpdateErrorDetail 与 updateErrorResourceId；localizedUpdateErrorMessage 兼容旧调用原样返回）。
protocol: 变更时更新此头部，然后检查 CLAUDE.md
