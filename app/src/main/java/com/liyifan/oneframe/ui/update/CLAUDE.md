module: ui/update/
level: L2
parent: ../CLAUDE.md
members:
  UpdatePrompt.kt: （两处 AppLinearProgress 下载进度条使用默认 inactiveTrack/inactiveTrackSeparator 高对比轨道与分隔带，不覆写 trackColor/progressColor）状态横幅 liveRegion 挂在阶段消息 Text（下载百分比单独文本不重复播报）；错误重试与重新下载在计费网络先弹 MobileDownloadConfirmDialog 再 requireUnmetered=false；就绪+hasError 时弹窗正文/横幅/设置卡状态优先展示错误文案（横幅操作转为安装）；需安装权限提示文案引用按钮名「去开启安装权限」/“Open install permission”； LocalUpdateManager、UpdateLifecycleEffect（前台恢复触发 onHostResumed）、UpdatePromptHost（下载就绪经 AppAlertDialog 包装：立即更新/去开启安装权限、稍后/忽略此版本，忽略确认与权限提示状态经 rememberSaveable 保留；权限未开启返回后提示仍未授权；忽略前经确认弹窗并说明可在设置取消忽略；仅正文与按钮保留必要 liveRegion/stateDescription 语义，标题不重复播报）、UpdateStatusBannerHost（发现/下载/等待 Wi-Fi/失败/就绪全局非阻塞提示条，定位在 AppTopBar 下方（appTopSafeInsets 状态栏安全区 + appTopBarHeight 顶栏高度偏移），消息与操作区上下/FlowRow 布局适配窄屏与大字体，等待 Wi-Fi 提供经确认的移动网络下载与取消自动下载，移动数据确认与关闭状态经 rememberSaveable 保留）与 UpdateSettingsCard（当前版本、状态文案仅在全局横幅不可见时声明 liveRegion（shouldAnnounceUpdateStatusInCard）避免双节点重复播报、进度条与等宽百分比、检查更新按钮保持动作名并以 stateDescription 说明忙碌态、等待 Wi-Fi 采用被动状态行加移动数据下载/取消自动下载按钮及移动数据确认弹窗、已忽略版本显示「取消忽略并重新检查」；仅离线模式禁用检查更新）；取消自动下载统一调用 UpdateManager.cancelWaitingDownload，不忽略版本且清除 wait/download 状态；isCancelledDownloadOffer 识别已取消待重新下载状态，横幅与设置卡统一显示取消文案与「重新下载」入口（retryDownload）；
UpdatePrompt 等 Compose 文案经 stringResource 引用 strings_update 中英资源（版本号统一带 v 前缀，错误文案使用用户可懂表述）。
  UpdateErrorMessages.kt: 可组合错误文案映射（仅按 UpdateErrorKind 与 detailKind 结构化枚举映射 update_error_* 中英资源；空白与未知原始详情在界面统一回退「请稍后重试」不展示技术原文；纯函数 resolveUpdateErrorDetail 与 updateErrorResourceId；localizedUpdateErrorMessage 兼容旧调用原样返回）。
protocol: 变更时更新此头部，然后检查 CLAUDE.md
