module: ui/home/
level: L2
parent: ../CLAUDE.md
members:
  HomeViewModel.kt: 观察文件夹、全部条目与收藏条目并在后台计算汇总/分组/最近播放/收藏/继续观看卡片，流异常转 Error 状态支持 retryLoad 重订阅；deleteFolder 去重、成功写含显示名成功消息、失败写失败消息并记录 AppLog；clearRecentlyPlayed 快照历史支持 undoClearRecentlyPlayed 撤销并输出可撤销成功消息；renameFolder 失败仅回调、成功写消息；rescanFolder 校验权限后在 IO 扫描并支持 cancelRescan；merge/expand 发复数资源消息（expand 含本地化文件夹显示名）；构造注入本地化根名与未命名回退名
  HomeScreen.kt: 首页入口与骨架；HomeRoute 连接弹窗/网络媒体（关闭经 rememberFocusReturnOnDismiss 归还触发按钮焦点）/结果消息，弹窗待处理对象按文件夹 id/路径经 rememberSaveable 保存；HomeScreen 以 BoxWithConstraints 读取窗口宽度与横竖屏（≥600dp 使用 NavigationRail 并隐藏底部栏，Rail 在 Loading/Error/Ready 三态均与内容并列，列数按扣除 Rail 后的实际内容宽度计算），顶栏与溢出菜单共享 HomeHeaderAction 定义（宽屏常驻导入文件夹与网络媒体入口），首次就绪才请求初始焦点（Hero 主播放按钮直达、返回不覆盖焦点记忆），更多操作菜单关闭后焦点归还触发按钮、支持 Loading/Error/Ready 三态与重试、grid contentType、paneTitle、单一加载骨架 liveRegion 与列表 contentPadding 消费 Scaffold 内边距，并含空态/错误态预览
  HomeNavigationRail.kt: 中等及以上宽度（≥600dp）顶层导航栏，支持外部 modifier 控制上下安全区（镜像底部导航：媒体库当前页选中/搜索/播放历史/收藏/设置，不含一次性导入动作；选中/未选配色统一）
  HomeComponents.kt: ContinueHeroCard（主按钮接收 primaryActionModifier、无装饰圆点、无双层缩略图描边、顶部标签与百分比各占 weight(1f) 两行省略、目录按钮固定 48dp、进度行单行省略、标题两行、按钮 FlowRow 换行并以 heightIn 适配两行文案、isLandscape 由调用方传入、叠加文字/轨道色复用 MediaOverlayTokens）、FolderTile（本地化根名/未命名回退、带文件夹名的操作描述、重新扫描/取消扫描、重命名/移除、其他文件夹扫描中原因文案、合并到目标提示仅调整分组、更多菜单关闭后焦点归还触发按钮、标题两行）、FolderCoverMosaic、FolderGroupHeader（复数分组标题并带 heading 语义）、EmptyHome；内联图标、AppSpinner、复数计数与无 · 元信息
  HomeRails.kt: 最近播放与收藏轨道（Role.Button 与 onClickLabel、focusRestorer、items 列表重载与 contentType、无描边缩略图、MediaOverlayTokens.ProgressTrack 轨道、AppIconSize 图标、收藏卡已播放位置文本（总时长仅保留角标）、复数计数）
  HomeDialogs.kt: AppAlertDialog 二次确认与输入弹窗：ClearRecentDialog、DeleteFolderDialog（说明影响与重新导入恢复，数量文案复数资源）、RenameFolderDialog（AppOutlinedTextField、error 语义关联、失败聚焦、IME 提交、保存中禁用、恢复默认名称、滚动 + imePadding）、FolderOrganizeConfirmDialog
  NetworkMediaDialog.kt: 网络媒体 ModalBottomSheet（拖拽条 appColors.controlBorder、编辑目标与清空确认经 rememberSaveable 保存 URL 恢复、编辑错误文案经 rememberSaveable 保留、标题/历史标题 heading 语义、IME 避让 + 整体滚动、无嵌套限高列表；主输入框与编辑弹窗统一 AppOutlinedTextField，TV/键盘始终聚焦输入框、触屏仅无历史时聚焦，编辑弹窗打开聚焦首输入框且失败回焦链接输入框、滚动 + imePadding），错误 error 语义关联、历史行带 Role.Button/播放标签与编辑链接标题弹窗、收藏/删除/清空最近确认、10/20 条上限说明与超限内联/Toast 提示
  NetworkMediaHistory.kt: 网络媒体最近与收藏纯规则/编解码（标题回退本地化、updateEntry 编辑并保留收藏与时间、置顶去重、收藏不占 10 条最近、总计 20 条、清空最近保留收藏、单行转义编解码与坏数据回退）
  NetworkMediaHistoryStore.kt: SharedPreferencesNetworkMediaHistoryStore（network_media_history/entries，runCatching 安全读写）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
