module: ui/update/
level: L2
parent: ../CLAUDE.md
members:
  UpdatePrompt.kt: LocalUpdateManager、UpdateLifecycleEffect（前台恢复触发 onHostResumed）、UpdatePromptHost（下载就绪 AlertDialog：立即更新/稍后，promptSuspended 时暂缓，文本与按钮带 liveRegion/stateDescription 语义）与 UpdateSettingsCard（当前版本、liveRegion 状态文案、忙碌按钮 stateDescription、检查更新/立即更新按钮）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
