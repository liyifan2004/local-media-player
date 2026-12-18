module: test/ui/history/
level: L2
parent: ../CLAUDE.md
members:
  HistoryRemovalUndoTest.kt: 播放历史移除撤销快照与共享提示模型映射测试（按媒体 id 记录多条、定向消费/清空、移除与恢复提示文案、HistoryMessage 映射 AppUndoSnackbarMessage 与 undoMediaId 回传，6 个用例）
  HistoryEntryActionsTest.kt: 历史进度快捷操作纯规则测试：片尾阈值与归零已播完、菜单启用禁用、进度分组与状态描述、统计摘要、操作结果文案（7 个用例）
  HistoryDateLabelTest.kt: 历史日期结构化标签与中英文格式测试（今天/昨天/月日/跨年/闰年/未知/午夜边界/时区差异与资源一致性，7 个用例）
  HistoryTagFilterTest.kt: 历史标签筛选纯规则测试：null 不筛选/空集全不匹配、保序、叠加筛选、无关联对与标签删除回落（7 个用例）
  HistoryPlaylistExportTest.kt: 历史 M3U 导出纯函数测试（展示顺序映射、标题回退、URI 过滤、空列表、MIME/M3U 输出与资源一致性，7 个用例）
  HistoryViewModelTest.kt: 历史 ViewModel 单测（注入 computationDispatcher 并断言派生链经其调度）：初始 Loading 与统计、历史/文件夹流失败转 Error 与 retryLoad 重订阅、retryLoad 重启标签摘要与标签关联流、类型/收藏/未看完/标签筛选及删除回落、收藏成功与失败消息及标记看完结果消息、重置进度移出历史、移除撤销与恢复失败保留快照、多隐藏按媒体 id 定向撤销、隐藏条目与撤销恢复显示、清空历史重置筛选与撤销快照、SavedStateHandle 筛选与标签持久化恢复，13 个用例
  HistoryRowLayoutPolicyTest.kt: 历史页迁移共享 MediaListRow/MediaRowStackPolicy、保留历史菜单/进度/星标插槽，以及进度条与等宽进度文案合入单个 HistoryProgressBlock 且不再叠加缩略图进度条的源码门禁（3 个用例）
  HistoryUxRegressionTest.kt: 历史头部移入 LazyColumn、标记为已播完与重置进度均经确认弹窗并归还焦点（HistoryMediaItemRow.kt）、清空弹窗范围/数量与 watched 语义文案、收藏星标与反馈、复用共享撤销 Snackbar 组件且无私有展示循环、错误态采用 EmptyState 默认中性样式、空态唯一救援按钮统一 AppPrimaryButton、筛选行 FlowRow 换行及中英资源键源码门禁（5 个用例）
||||||| parent of 10f05d8 (fix(folder,search,tags,favorites,history): 第二十轮验收修复)
  HistoryUxRegressionTest.kt: 历史头部移入 LazyColumn、标记为已播完与重置进度均经确认弹窗并归还焦点（HistoryMediaItemRow.kt）、清空弹窗范围/数量与 watched 语义文案、收藏星标与反馈、错误态采用 EmptyState 默认中性样式、空态唯一救援按钮统一 AppPrimaryButton、筛选行 FlowRow 换行及中英资源键源码门禁（4 个用例）
  HistoryMinuteRefreshTest.kt: 整分钟刷新纯规则测试（下一整分钟等待与最低 1 秒等待边界、仅分钟桶变化触发刷新）与 HistoryScreen 生命周期感知定时器、entries 变化不重置 nowMs 源码门禁（3 个用例）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
