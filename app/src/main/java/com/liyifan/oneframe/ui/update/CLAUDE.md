module: ui/update/
level: L2
parent: ../CLAUDE.md
members:
  UpdatePrompt.kt: LocalUpdateManager、UpdateLifecycleEffect（前台恢复触发 onHostResumed）、UpdatePromptHost（下载就绪 AlertDialog：立即更新/稍后/忽略此版本，经 shouldShowPrompt 判定可见性，文本与按钮带 liveRegion/stateDescription 语义）与 UpdateSettingsCard（当前版本、liveRegion 状态文案、下载中显示 LinearProgressIndicator 与「已下载 N%」等宽数字、忙碌按钮 stateDescription、检查更新/立即更新按钮；仅离线模式时显示「仅离线模式已开启」并禁用检查更新按钮）
UpdatePrompt 等 Compose 文案经 stringResource 引用 strings_update 中英 26 key 资源。
UpdateErrorMessages.kt: 可组合错误文案映射（localizedUpdateErrorMessage 将 UpdateManager 固定中文错误与前缀映射为 update_error_* 中英资源，未知详情原样保留）。
protocol: 变更时更新此头部，然后检查 CLAUDE.md
