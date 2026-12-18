module: test/ui/importflow/
level: L2
parent: ../CLAUDE.md
members:
  ImportScrollPolicyTest.kt: 导入滚动恢复纯规则与源码门禁（仅 currentPath 变化时滚到首项、rememberSaveable 保留上次路径，2 个用例）
  ImportScreenSemanticsTest.kt: 导入页文件夹行无障碍状态描述映射测试（未选中/已选中/已包含在上级文件夹中 3 个用例）、AppTextButton 内联文字按钮不覆盖 label 字号字重继承共享 labelLarge 源码门禁（1 个用例）、系统返回优先关闭搜索的 importBackAction 纯规则与 PredictiveBackHandler/共享首焦 helper/搜索框焦点 helper 源码门禁（1 个用例）、权限快照编解码与 rememberSaveable 恢复（2 个用例）、PermissionContent safeDrawing/可滚动空态不重复叠加 IME padding/空态唯一救援动作统一 AppPrimaryButton（扫描失败、扫描取消、非受限无媒体与搜索无结果，单按钮紧凑，受限空态主次多动作才用 AppSecondaryButton 全宽等宽）/受限空态补授权入口/扫描失败错误条对称 16dp 栅格/首次扫描取消按钮承接 TV 初始焦点并切到内容首项/扫描进度阶段与已读取数量展示及 ViewModel 回调接线与中英资源/受限横幅 FlowRow 布局/当前文件夹卡 Emphasized 动效与形状焦点环/底部栏计数等宽数字/文件夹行选中背景 Emphasized 缓动/导入跳过单复数文案/瞬时扫描与导入失败及权限永久拒绝中性状态提示（无 error 红色）与选择变化静默清除旧 ImportFailed/文件夹主点击行共享 MutableInteractionSource + appFocusRing 焦点环源码门禁（合计 20 个用例）
  ImportSelectedFoldersTest.kt: 已选文件夹相对根路径展示纯规则（本地化分隔符由调用方传入）与清单弹窗两行省略、移除读屏描述与 import_folder_path_separator 资源接线源码门禁（2 个用例）
  ImportBrowseStateCodecTest.kt: 导入浏览状态编解码测试：round-trip、根路径与勾选、特殊字符转义、坏数据回退、500 条/64KB 截断与去重（10 个用例）
  ImportBrowseRestorePolicyTest.kt: 导入浏览状态恢复纯规则测试：路径缺失回落根、部分失效丢弃、父子归一化、根目录选择与 restoreWithReport 失效计数（8 个用例）
  ImportViewModelTest.kt: 导入状态模型单测：当前节点解析、搜索激活、嵌套选中归一化计数、选中媒体数与预计占用大小、空树/失效路径回退、错误模型、强制重扫启动决策与导入完成终态归约、权限申请前后快照判定（受限访问一律重扫，仅非受限且快照不变才 NO_CHANGE，拒绝/永久拒绝）、永久拒绝安全读取失败回退、权限状态经 ViewModel IO 加载而非组合期读盘及 RESCAN 强制重扫接线源码门禁（10 个用例；ImportViewModel 依赖 Application/MediaStoreScanner 无法在纯 JVM 实例化；扫描进度纯规则由 domain.MediaScanProgressPolicyTest 覆盖）
  ImportTaskSelectionTest.kt: 后台导入结果相关纯逻辑测试（导入成功后仅移除已导入来源路径并保留新选择、路径归一化、ImportNotice 结果模型）
  ImportFolderStatusTest.kt: 预归一化已导入路径的精确/祖先/相似前缀/根导入判定测试（2 个用例）
  ImportRound18GateTest.kt: 第十八轮导入页验收门禁：搜索自动聚焦纯规则与一次性 rememberSaveable 标记源码门禁、媒体权限请求（结果型默认 suppressPause）与系统设置单向跳转（suppressPause=false）经 markAppInitiatedExternalIntent 与 launchAppInitiatedExternalActivity 守卫门禁、PredictiveBackHandler 返回优先级门禁、浏览状态存储 lazy 获取 SharedPreferences 并在 IO 首次读取门禁（5 个用例）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
