module: domain/
level: L2
parent: ../CLAUDE.md
members:
  AppVersion.kt: 版本标签规范化（去 v/V 前缀）与语义版本数值比较（isNewer），供 update 包识别 GitHub Release 新版本
  MediaType.kt: 媒体类型枚举 VIDEO / AUDIO，由 Room 的 MediaTypeConverter 存为字符串
  MediaCandidate.kt: MediaStore 扫描结果纯值对象 MediaCandidate 与导入汇总 ImportSummary
  NaturalOrder.kt: 文件名/目录名自然排序比较器（数字段按数值、大小写不敏感），被导入树、目录浏览、续播与播放队列共用
  MediaBrowsePolicy.kt: 目录浏览排序与筛选纯规则（MediaSortField / SortDirection / PlaybackFilter / MediaTypeFilter / MediaSortKey；观看状态按片尾 3 秒阈值判定、媒体类型过滤、仅收藏过滤 matchesFavorite、五种字段比较与方向、文件名与 id 兜底），供 FolderViewModel 使用
  MediaSelectionPolicy.kt: 目录页多选批量操作纯规则（MediaSelectionTarget、MediaSelectionSummary；isSelectionMode、toggle 忽略非媒体目标、selectAll 仅选媒体、toggleSelectAll 全选/取消全选切换、retainSelectable 仅保留可见可选、summary 选中数/全选/部分选择/总时长、desiredFavorite 全部已收藏则取消否则收藏），供 FolderViewModel 与 FolderScreen 使用
  MediaSearchPolicy.kt: 搜索纯规则（MediaSearchFilter 全部/视频/音频/未看完；normalizeQuery 去首尾空白、escapeLikePattern 转义 %/_/\\、buildLikePattern 生成前后通配模式、matchesQuery 标题/文件名不区分大小写匹配、matchesFilter 按类型与未看完进度筛选、buildLocationLabel 组装文件夹与相对目录标签；搜索历史规则 normalizeHistoryQuery 空白返回 null、updateHistory 置顶/大小写不敏感去重/截断默认 10 条、removeHistory 忽略大小写删除、encodeHistory/decodeHistory 转义文本单行编解码），供 SearchViewModel 与 MediaRepository 使用
  PlaybackResumePolicy.kt: 续播起点（startPositionMs 可传 rewindMs 向前回退且不低于 0，仅对已保存进度且未到片尾生效）与片尾 3 秒归零规则，以及播放中进度落盘 5 秒节流判定 shouldPersist
  PlaybackQueuePolicy.kt: 播放队列顺序纯规则（RepeatMode OFF/ALL/ONE 与中文标签 labelZh；resolveNextIndex 区分用户手动下一首与播放结束自动前进的越界/循环语义、resolvePreviousIndex 队首回绕与越界返回 null）
  MediaFolderTree.kt: 系统文件夹树 ImportFolderTreeNode 构建、查找、面包屑、勾选归一化与导入计划 PlannedImportFolder 生成
  RelativeFolderTree.kt: 导入文件夹内部相对目录索引，按 parentPaths 计算当前目录直接子文件夹、递归媒体数与子文件夹数
  ContinueWatchingPolicy.kt: 首页继续观看建议规则（最近未看完继续 / 已看完给出下一个 / 看完最后一集回退到最近未看完）
  HomeLibraryPolicy.kt: 首页纯规则（HomePlayedKey / HomeFavoriteKey / FavoriteFolderGroup / HomeSection；区块唯一顺序 sectionOrder、区块可见性与 visibleSections、空态 isHomeEmpty、最近播放过滤倒序截断 recentlyPlayedIds、收藏目录/类型标签 favoriteLocationLabel / favoriteTypeLabel / favoriteMetaLabel、按文件夹分组 groupFavoritesByFolder）
  HistoryPolicy.kt: 播放历史纯规则（HistoryKey / HistoryProgressKind / HistoryFilter / HistoryRecord / HistoryStats；isHistoryEntry 过滤 lastPlayedAt 必须为正、isEmpty 空状态判断、orderIds 按 id 去重保留最大时间戳并按 lastPlayedAt 与 id 倒序、progressKind 分组进行中/已看完/已播放、progressFraction 进度比例夹取、matchesFilter 与 filter 按全部/视频/音频/收藏/未看完筛选（未看完复用 MediaSearchPolicy.isUnfinished）、watchedDurationMs 累计观看时长（已看完计全长、观看中计进度并夹取到全长）、stats 汇总总条数/已看完/观看中/收藏/累计观看时长）
  PlayerControlMath.kt: 双击区域判定 DoubleTapAction、横向滑动 seek 目标、进度两端磁吸 snapSeekFraction、亮度与旧版音量档位换算与边界夹取
  PlaybackSpeedPolicy.kt: 倍速 0.25x–4x 夹取、0.05x 微调、10 档预设、预设磁吸 snapToPreset、长按 2x 临时倍速与格式化
  VolumeGainPolicy.kt: 应用内音量 0–200% 映射（播放器音量/软件增益拆分）、拖拽换算、关键档位磁吸 snapToKeyLevel、百分比与 PCM16/PCM Float 增益削波
  AudioEqualizerPolicy.kt: 音频均衡器纯规则（EqualizerPreset 六种预设 FLAT/ROCK/POP/CLASSICAL/BASS_BOOST/CUSTOM 与中文标签；5 段中心频率 60/230/910/3600/14000 Hz；-15..+15 dB 增益范围与夹取 clampBandLevel；预设固定段增益表 valuesFor（FLAT 全 0、ROCK 4/2/-1/2/3、POP -1/2/4/2/-1、CLASSICAL 4/2/-2/2/4、BASS_BOOST 6/4/1/0/0）；parsePreset 忽略大小写解析与非法回退 FLAT；normalizeValues 错长度回退预设表并逐段夹取；isValidBandValues 校验 5 段与范围；formatGain 输出 +4 dB/0 dB/-2 dB；mapValuesToBandCount 按比例映射到设备实际段数），供 PlaybackEngine 与 PlayerSheets 使用
  AbRepeatPolicy.kt: A-B 循环片段纯规则（AbRepeatState / AbRepeatError；start/clear 空状态、validateA/setA 设置 A 点并重置 B 点、validateB/setB 校验已设 A 点与 B 点不早于 A 且间隔至少 MIN_GAP_MS=1000ms 并受已知时长上限约束、未知/非正时长允许按当前位置设置、isActive 判定双点有效且 B>A、shouldLoop 在 positionMs>=bMs 触发、formatPoint 与 displayRange 格式化），供 PlayerScreen 与 QueueSheetContent 使用
  SleepTimerPolicy.kt: 定时停止选项、截止时间、剩余时间、到期判断、倒计时格式化、播完当前停止与到期前渐弱规则（FADE_DURATION_MS/FADE_STEPS/FADE_STEP_INTERVAL_MS、fadeVolumeFactor 线性 1→0 夹取、shouldPauseAfterFade）
  SpeedScopePolicy.kt: 新媒体初始倍速与是否持久化（仅当前音视频 / 全局记住倍速）
  ScreenLayoutPolicy.kt: 横竖屏判断、自适应网格列数与横屏音频封面尺寸
  PlaybackTrackPolicy.kt: 内嵌音轨/字幕纯规则（TrackDescriptor/TrackChoice/TrackIndex；groupIndex:trackIndex id 生成与解析、normalizeLanguageTag 归一 zh-Hans/chi/zho/eng/jpn 等别名、languageCodesEquivalent 与 matchesLanguagePreference 偏好匹配（空偏好返回 true）、preferredLanguageLabel 偏好中文标签、语言代码中文映射与未知回退、声道标签、音轨/字幕标签组合、排序去重与重名后缀、关闭字幕选项与多轨判断）
  SubtitleFilePolicy.kt: 外挂字幕文件规则（扩展名到 MIME 映射 srt/vtt/webvtt/ssa/ass/ttml/xml、文件名语言标签推断与规范化为 zh-Hans/zh-Hant/zh/en/ja/ko 或小写 2–3 字母代码、跳过 forced/sdh 等后缀词、displayLabel 生成「中文 · 文件名」标签）与 SubtitleAssociation 关联单行编解码（associationKey 转义媒体 URI 生成存储键、encodeAssociation/decodeAssociation 以 v1 管道分隔并转义反斜杠/竖线/换行/回车，拒绝非法版本、字段数、转义、不支持 MIME 与空白必填字段）
  AppSettings.kt: AppThemeId 八套主题描述与明暗配对解析（默认 ZINC_LIGHT，旧主题键回落默认，darkCounterpart/lightCounterpart/resolveThemeId）、AppSettings 默认模型（含 followSystemTheme、longPressSpeed、appVolumeLevel、preferredAudioLanguage/preferredSubtitleLanguage 默认空串、resumeRewindSeconds 默认 0、offlineMode/incognitoPlayback 默认 false、subtitleSize 默认 STANDARD、subtitleBackground 默认 SEMI）与 SettingsCodec 解析回退（follow_system_theme 与 offline/incognito 默认关闭、长按倍速仅接受 1.5/2/3x、parseLanguagePreference 仅接受 zh/en/ja 规范码其余回落空串、RESUME_REWIND_OPTIONS 0/3/5/10 秒与 parseResumeRewindSeconds 非法回退 0、parseSubtitleSize/parseSubtitleBackground 委托 SubtitleStylePolicy、app_settings 存储键常量 PREFERENCES_NAME/KEY_OFFLINE_MODE/KEY_INCOGNITO_PLAYBACK/KEY_SUBTITLE_SIZE/KEY_SUBTITLE_BACKGROUND）
  AppSettingsBackup.kt: 纯 Kotlin 设置备份 JSON 编解码；encode 生成 version=2 紧凑 JSON（themeId/followSystemTheme/speedScope/rememberedSpeed/doubleTapSeekStepMs/keepScreenOnVideo/backgroundPlayback/longPressSpeed/appVolumeLevel/preferredAudioLanguage/preferredSubtitleLanguage/resumeRewindSeconds/offlineMode/incognitoPlayback/subtitleSize/subtitleBackground），decode 兼容 version=1 与 2、用内置解析器忽略未知字段、校验版本与字段类型、经 SettingsCodec 夹取/回退默认（旧备份缺失 offlineMode/incognitoPlayback 回落 false，缺失字幕字段回落 STANDARD/SEMI），上限 64KB，不依赖 Android org.json
  SubtitleStylePolicy.kt: 字幕样式纯规则（不依赖 Android）；SubtitleSize 四档 SMALL/STANDARD/LARGE/XLARGE 对应 fractionalTextSize 0.75/1.0/1.25/1.5 与中文标签小/标准/大/超大；SubtitleBackground 四种 NONE/OUTLINE/SEMI/SOLID 对应透明/透明+黑描边/半透明黑 0x99000000/实底黑 0xFF000000 与 SubtitleEdgeType；SubtitleCaptionStyle 与 ResolvedSubtitleStyle；SubtitleStylePolicy 提供默认值 DEFAULT_SIZE=STANDARD/DEFAULT_BACKGROUND=SEMI、fractionalTextSize、captionStyle、resolve、parseSize/parseBackground 及 displayLabel，未知存储键回落默认
  IncognitoPolicy.kt: 无痕播放纯规则（shouldPersistProgress、shouldRecordPosition、shouldUpdateRecentPlayed、shouldShowIndicator），供 PlayerScreen 与 PlayerViewModel 在无痕播放开启时跳过进度写入与最近播放更新并显示标识
  PipAspectPolicy.kt: 画中画宽高比纯规则（PipAspectRatio；未知/非法尺寸回退 16:9，超宽 >2.39 夹取 239:100，超窄 <0.418410 夹取 100:239，其余约分保留，覆盖竖屏视频）
  WidgetPolicy.kt: 桌面小组件展示纯规则；displayTitle 折叠空白并按码点截断标题（默认总长 18 含省略号，空白回退未命名媒体）、progressPercent 夹取 0–100、isResumable 判断正进度且距片尾超过 3 秒、formatClock 与 progressLabel 生成「已看 42% · 剩余 12:34」（未知时长回退时长未知）、formatUpdatedLabel 生成刚刚/分钟/小时/天前播放相对文案、emptyTitle/emptySubtitle 空态文案，不依赖 Android
  LibraryBackup.kt: 纯 Kotlin 媒体库备份 JSON 编解码与合并规则；LibraryBackupEntry 仅含 uri/positionMs/lastPlayedAt/isFavorite，encode 生成 version=1 的 {"version":1,"items":[...]}（不含文件名与路径），decode 用内置解析器忽略未知字段、校验版本与字段类型/整数范围、上限 512KB、负进度归零与非正 lastPlayedAt 归 null，mergeIntoExisting 按 URI 匹配现有条目、重复 URI 保留最近播放时间、跳过未知/空 URI 并返回 MergeStats（updated/skipped），不依赖 Android org.json
protocol: 变更时更新此头部，然后检查 CLAUDE.md
