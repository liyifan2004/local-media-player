module: test/domain/
level: L2
parent: ../../../../../../../../CLAUDE.md
members:
  AbRepeatPolicyTest.kt: A-B 循环片段规则测试：空状态与清除、A 点 0 与正位置、A 点负位置与超出已知时长、未知时长允许设置、重设 A 清空 B、B 点缺 A 拒绝、最小间隔 1 秒与早于 A 拒绝、已知时长越界与未知时长允许、替换既有 B 点、到达 B 触发与 B 前不触发、仅单点或倒序范围不激活、格式占位回退（13 个用例）
  AppVersionTest.kt: 版本标签规范化、语义版本比较、多位数字段与非法输入回退测试（7 个用例）
  PlaybackResumePolicyTest.kt: 续播起点（含向前回退、回退不低于 0、首次播放与已看完不应用回退、时长未知、负回退忽略）与进度落盘规则测试（15 个用例）
  PlaybackQueuePolicyTest.kt: 播放队列顺序规则测试：手动下一首、播放结束自动前进、OFF/ALL/ONE 循环、单条目、空队列、越界索引与中文标签（16 个用例）
  ContinueWatchingPolicyTest.kt: 首页继续观看建议规则测试（8 个用例）
  HomeLibraryPolicyTest.kt: 首页区块顺序、可见区块过滤、空态判断、最近播放排序截断与兜底、收藏目录/类型标签与按文件夹分组测试（12 个用例）
  HistoryPolicyTest.kt: 播放历史 lastPlayedAt 有效性、空状态判断、去重保留最新与倒序兜底、进度分组与进度比例夹取、五种筛选维度匹配与过滤保序、未看完边界、累计观看时长夹取与统计摘要求值测试（12 个用例）
  MediaFolderTreeTest.kt: 系统文件夹树构建、面包屑、勾选归一化与导入计划测试（8 个用例）
  RelativeFolderTreeTest.kt: 导入文件夹内部相对目录索引与计数测试（4 个用例）
  NaturalOrderTest.kt: 自然排序规则测试（3 个用例）
  PlayerControlMathTest.kt: 双击区域、手势进度、进度边缘磁吸、亮度与音量计算规则测试（5 个用例）
  PlaybackSpeedPolicyTest.kt: 倍速范围、步进、预设、预设磁吸、长按 2x 与格式化测试（6 个用例）
  VolumeGainPolicyTest.kt: 应用内音量 0–200% 映射、拖拽、关键档位磁吸与 PCM16/PCM Float 增益削波及非有限值保护测试（7 个用例）
  AudioEqualizerPolicyTest.kt: 音频均衡器纯规则测试：六种预设固定 5 段增益表与范围、5 个中心频率升序、增益格式化、默认与自定义边界夹取及上下界颠倒、归一化越界夹取与错长度/null 回退、5 段范围校验、预设解析大小写与非法回退 FLAT、中文标签、可选项不含 CUSTOM、默认常量以及 5→3/1/10 段与非法段数映射（12 个用例）
  SleepTimerPolicyTest.kt: 定时停止截止、到期判断、倒计时格式、播完停止与渐弱因子线性/越界夹取/单调性/暂停判定/常量一致性测试（9 个用例）
  SpeedScopePolicyTest.kt: 倍速作用域切换与持久化规则测试（2 个用例）
  PlaybackTrackPolicyTest.kt: 语言代码中文映射与未知回退、语言标签归一、等价与偏好匹配（空偏好不覆盖默认）、偏好标签、声道标签、音轨/字幕标签组合、排序去重与重名后缀、关闭字幕选项、设置语言偏好解析与 id 解析测试（16 个用例）
  SubtitleFilePolicyTest.kt: 外挂字幕文件规则测试：MIME 扩展名大小写映射与非法扩展名、2 字母/中文变体/别名语言推断、质量后缀与连字符词跳过、未知通用代码、无语言回退与显示标签拼接、关联键转义与多媒体区分、关联含语言/无语言 round-trip、分隔符与换行转义、非法条目与非法编码输入过滤（18 个用例）
  ScreenLayoutPolicyTest.kt: 横竖屏判断、自适应列数与音频封面尺寸测试（3 个用例）
  SettingsCodecTest.kt: 八套主题键、旧主题/未知值回落、跟随系统深浅、长按倍速选项、倍速作用域/双击步长/布尔与速度/应用内音量解析回退测试（8 个用例）
  AppSettingsBackupTest.kt: 设置备份 JSON 编解码测试：v2 全字段（含首选音轨/字幕语言、续播回退、仅离线模式、无痕播放与字幕大小/背景）与非默认设置 round-trip、八套主题与默认值 round-trip、v1 旧备份兼容导入且新字段用默认值、离线与无痕布尔解析及类型错误、字幕大小/背景存储键解析、未知值回退 STANDARD/SEMI 与字段类型错误、续播回退仅接受 0/3/5/10 与非法回退 0、语言偏好规范化与回退、未知字段与嵌套值忽略、非法/缺失版本失败、坏 JSON 失败、字段类型错误、旧主题键回退锌白石墨、缺失字段默认值、越界值夹取与不支持选项回退、Unicode 转义解析、超 64KB 拒绝（16 个用例）
  SubtitleStylePolicyTest.kt: 字幕样式纯规则测试：四档字号 fractionalTextSize、四种背景 ARGB 颜色与描边/边线色、resolve 组合、存储键解析与未知值回退 STANDARD/SEMI、默认值与中文显示标签（8 个用例）
  IncognitoPolicyTest.kt: 无痕播放纯规则测试：进度落盘与最近播放更新禁止、非无痕正常记录、位置记录需非无痕且时长为正、无痕标识显示、开启无痕时全部规则一致性（5 个用例）
  AppThemePairingTest.kt: 四组浅深配对主题与跟随系统深浅解析测试（2 个用例）
  MediaBrowsePolicyTest.kt: 观看状态边界、媒体类型过滤、仅收藏过滤、进度归一化、五种排序字段与升降序及兜底顺序测试（17 个用例）
  MediaSelectionPolicyTest.kt: 目录页多选规则测试：选择模式派生、切换选中、非媒体目标忽略、仅媒体全选、全选/取消全选切换、可见保留、部分/全选汇总与总时长夹取、批量收藏目标推导与空选择（18 个用例）
  MediaSearchPolicyTest.kt: 查询规范化、LIKE 通配符转义、标题/文件名不区分大小写匹配、未看完与类型筛选、目录标签组装、搜索历史规范化/置顶/大小写去重/条数限制/删除/转义编解码与坏数据回退测试（19 个用例）
  PipAspectPolicyTest.kt: 画中画宽高比规则测试：标准横屏约分、竖屏保留、超宽/超窄夹取至 0.418410–2.39、未知/非法尺寸回退 16:9 与全样本范围内正数分子分母（6 个用例）
  WidgetPolicyTest.kt: 桌面小组件展示规则测试：短标题与空白折叠、超长中文按 18 码点含省略号截断、空白/非法上限/emoji 代理对安全、进度百分比夹取与四舍五入、片尾 3 秒未看完边界、时钟 mm:ss 与 h:mm:ss 及负值、进度副文案与未知时长、空态文案、更新时间空值与刚刚/分钟/小时/天边界（12 个用例）
  LibraryBackupTest.kt: 媒体库备份 JSON 编解码与合并规则测试：全字段与空库 round-trip、字符串转义与 Unicode 解码、未知字段与嵌套值忽略、版本校验、坏 JSON、字段类型/整数范围错误、缺失或空 URI 与条目结构错误、缺少条目列表、超 512KB 拒绝、缺失字段默认与负进度/非正时间归一化、合并匹配与跳过统计、重复 URI 保留最近播放时间、空 URI 跳过、同时间戳保留后者与 sanitizeEntry（16 个用例）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
