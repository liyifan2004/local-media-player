module: ui/home/
level: L2
parent: ../CLAUDE.md
members:
  HomeViewModel.kt: 合并观察文件夹、全部条目与收藏条目，后台线程计算汇总/分组/最近播放/收藏/继续观看卡片；deleteFolder 与 clearRecentlyPlayed 去重、记录 AppLog 并写入失败消息；renameFolder 失败仅经回调返回弹窗、成功写 Snackbar；rescanFolder 校验媒体权限并区分权限文案；merge/expand 发资源化消息
  HomeScreen.kt: 首页入口与骨架；HomeRoute 连接清空/移除/重命名/整理确认弹窗与网络媒体弹窗，导入结果与扫描消息先消费再展示；Scaffold 带 paneTitle，加载骨架挂 loading 描述与 polite liveRegion；expanded 顶栏以带文字按钮展示「播放网络媒体」，空态提供导入与网络媒体入口；分数区块顺序、focusRestorer 网格与 TV/键盘初始焦点
  HomeNavigationRail.kt: 展开宽度 NavigationRail 快捷导航（搜索/播放历史/收藏/设置/导入；NavigationRailItem 资源化标签与主题色），HomeScreen 在 expanded 宽度挂载于网格左侧
  HomeComponents.kt: ContinueHeroCard（外层卡片不设整卡点击，仅内部主按钮/下一个/目录按钮触发）、FolderTile（重新扫描/重命名/移除菜单、扫描中与其他文件夹扫描中文案、与分组一致的「合并到「目标」」文案）、FolderGroupHeader、FolderCoverMosaic、EmptyHome（导入主按钮与播放网络媒体次按钮）
  HomeRails.kt: 最近播放轨道（「查看全部」与错误色「清空」拉开间距、focusRestorer、horizontalBleed、RecentCard）与收藏轨道（FavoriteCard 含时长/进度条与可读已看进度文本、目录与类型元信息）
  HomeDialogs.kt: AppAlertDialog 二次确认与输入弹窗：ClearRecentDialog、DeleteFolderDialog（说明收藏/标签/隐藏记录一并移除与重导入恢复观看记录，确认按钮显示移除数量）、RenameFolderDialog（error 语义关联字段、失败聚焦、IME 提交、保存中禁用）、FolderOrganizeConfirmDialog（展开/合并整理确认，默认聚焦取消）
  NetworkMediaDialog.kt: 网络媒体地址弹窗经 AppAlertDialog（NONE 保留输入焦点）；错误以 error 语义关联字段；仅无历史时自动聚焦，历史列表随弹窗正文整体滚动（无嵌套限高滚动）；历史行带 Role.Button 与播放 onClickLabel、48dp 星标收藏/删除、清空最近
  NetworkMediaHistory.kt: 网络媒体最近与书签纯规则/编解码（标题回退支持本地化 fallbackTitle）（NetworkMediaEntry、NetworkMediaHistoryPolicy 置顶去重/收藏不占 10 条最近/总计 20 条/清空最近保留收藏、NetworkMediaHistoryCodec 单行转义编解码 v1|… 上限 32KB 与坏数据回退）
  NetworkMediaHistoryStore.kt: SharedPreferencesNetworkMediaHistoryStore（network_media_history/entries，runCatching 安全读写）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
