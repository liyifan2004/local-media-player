module: ui/home/
level: L2
parent: ../CLAUDE.md
members:
  HomeViewModel.kt: 观察文件夹、全部条目与收藏条目并在后台计算汇总/分组/最近播放/收藏/继续观看卡片；deleteFolder/clearRecentlyPlayed 去重、记录 AppLog 并写失败消息；renameFolder 失败仅回调、成功写消息；rescanFolder 校验权限后在 IO 扫描并支持 cancelRescan；merge/expand 发资源化消息
  HomeScreen.kt: 首页入口与骨架；HomeRoute 连接弹窗/网络媒体/结果消息（导入结果带 sourcePaths 时 Snackbar 提供「打开」动作直达目录），HomeScreen 经 snackbarHost 槽位、TV 列数（280dp 最小瓦片）、grid contentType、paneTitle 与加载骨架 liveRegion 渲染
  HomeNavigationRail.kt: 展开宽度顶层导航栏（镜像底部导航：媒体库当前页选中/搜索/播放历史/收藏/设置，不含一次性导入动作；选中/未选配色统一）
  HomeComponents.kt: ContinueHeroCard（无装饰圆点、无双层缩略图描边）、FolderTile（重新扫描/取消扫描、重命名/移除、其他文件夹扫描中原因文案、合并到目标提示仅调整分组）、FolderCoverMosaic、FolderGroupHeader、EmptyHome；内联图标、AppSpinner、复数计数与无 · 元信息
  HomeRails.kt: 最近播放与收藏轨道（Role.Button 与 onClickLabel、focusRestorer、contentType、无描边缩略图、收藏卡可读已播放进度、复数计数）
  HomeDialogs.kt: AppAlertDialog 二次确认与输入弹窗：ClearRecentDialog、DeleteFolderDialog（说明影响与重新导入恢复）、RenameFolderDialog（error 语义关联、失败聚焦、IME 提交、保存中禁用）、FolderOrganizeConfirmDialog
  NetworkMediaDialog.kt: 网络媒体 ModalBottomSheet（IME 避让 + 整体滚动、无嵌套限高列表），错误 error 语义关联、无历史时下一帧重试聚焦、历史行带 Role.Button/播放标签与编辑链接标题弹窗、收藏/删除/清空最近确认、10/20 条上限说明与超限内联/Toast 提示
  NetworkMediaHistory.kt: 网络媒体最近与收藏纯规则/编解码（标题回退本地化、updateEntry 编辑并保留收藏与时间、置顶去重、收藏不占 10 条最近、总计 20 条、清空最近保留收藏、单行转义编解码与坏数据回退）
  NetworkMediaHistoryStore.kt: SharedPreferencesNetworkMediaHistoryStore（network_media_history/entries，runCatching 安全读写）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
