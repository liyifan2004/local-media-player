module: ui/update/
level: L2
parent: ../CLAUDE.md
members:
  UpdatePrompt.kt:（新增 UpdateStatusBannerHost 全局非阻塞提示条：发现新版本/自动下载进度/等待 Wi-Fi/失败重试/播放页就绪安装，使用 appTopSafeInsets 避让状态栏/开孔，6 秒自动收起） LocalUpdateManager、UpdateLifecycleEffect（前台恢复触发 onHostResumed）、UpdatePromptHost（下载就绪 AlertDialog：立即更新/稍后/忽略此版本，经 shouldShowPrompt 判定可见性，文本与按钮带 liveRegion/stateDescription 语义）与 UpdateSettingsCard（当前版本、liveRegion 状态文案、下载中显示 LinearProgressIndicator 与「已下载 N%」等宽数字、忙碌按钮 stateDescription、检查更新/立即更新按钮、等待 Wi-Fi 时显示「使用移动网络下载」按钮；仅离线模式时显示「仅离线模式已开启」并禁用检查更新按钮）
UpdatePrompt 等 Compose 文案经 stringResource 引用 strings_update 中英 26 key 资源。
UpdateErrorMessages.kt: 可组合错误文案映射（优先按 UpdateErrorKind 与 detailKind 映射 update_error_* 中英资源，旧中文串仅作 fallback）。
protocol: 变更时更新此头部，然后检查 CLAUDE.md
