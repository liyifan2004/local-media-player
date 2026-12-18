module: test/data/
level: L2
parent: ../../../../../../../../CLAUDE.md
members:
  MissingMediaScanPolicyTest.kt: 失效媒体扫描安全策略测试（UNKNOWN 比例过半中止阈值边界）
  AppLanguageStoreTest.kt: 应用语言轻量存储源码门禁（独立极小 app_language 单键文件与进程内缓存优先、缺失回退旧 app_settings 的 app_language、写入同步缓存、仓库语言变化/applyBackup/重置同步小文件与 attach 委托读取、Application 在后台 IO 迁移旧键，3 个用例）
  ImportTaskTest.kt: 导入任务状态机与应用级执行/事务回滚测试（防重复启动与终态消费、调用方取消不影响应用作用域、失败与取消整体回滚、后台导入状态流转）
  ThumbnailCachePolicyTest.kt: 缩略图磁盘缓存淘汰纯规则测试（上限内不淘汰、超限按最旧修改时间淘汰至 85% 目标、同时间戳按名称稳定排序、默认上限常量）
  ThumbnailDecodePolicyTest.kt: 缩略图解码尺寸与 OOM 降级测试（4K/8K 缩放目标尺寸、未知源方形包围、降半降级阶梯至最小值停止、磁盘采样率边界与 ThumbnailStore/FrameCache 缩放抽帧、采样解码与 OutOfMemoryError 捕获源码门禁）
  MediaAccessPermissionPolicyTest.kt: 媒体读取权限断言纯规则测试（Android 8–14 SDK 分支、Android 14 部分视频授权 READ_MEDIA_VISUAL_USER_SELECTED 计入视频可读但不判完整授权、hasMediaTypeReadAccess 按类型映射权限、仅视频或仅音频授权允许按已授权类型扫描且不判完整授权、无任何权限拒绝扫描、调用方委托与按类型跳过未授权源码门禁）
  MediaRepositoryBatchItemsTest.kt: getItemsByIds 保序、缺失跳过、重复去重与跨 400 分块批量查询测试；收藏/隐藏/观看/移除批量 IN 操作按 400 分块并汇总受影响行数（分块记录双测）
  MediaAssociationSnapshotTest.kt: 移除前外挂字幕/歌词关联快照、空输入与缺失存储回退、按 URI 过滤、移除后清理与撤销写回、读取/写回失败记录 AppLog 且不外泄异常的纯 JVM 测试（6 个用例）
  MediaRepositoryRecentHistoryTest.kt: getRecentHistory 按 lastPlayedAt/id 倒序、排除隐藏与未播放条目、limit 截断与默认上限测试；getHistoryIncludingHidden 保留隐藏已播条目顺序测试
  MediaItemProgressTest.kt: MediaItemEntity.progressFraction() 扩展单测（正常比例、越界夹取、未播放/未知时长回退 0）
  MediaLibrarySchemaGateTest.kt: 纯 JVM 迁移/索引源码门禁（校验 schema 8.json 版本 8 与 identityHash 闭环、三个 media_items 索引建索引 SQL、不含 media_items_fts 与 FTS 触发器；校验 7.json 历史基线仍保留 FTS4 配置与 6.json/7.json 存在；校验数据库 version 8、MIGRATION_7_8 删除触发器与虚拟表、MIGRATION_6_7 历史保留、FTS 实体文件已删与 DAO 无 FTS 查询）
  MediaRepositorySearchTest.kt: MediaRepository.searchItems 搜索路径单测（单次多模式查询与多词 AND/隐藏过滤/排序、man 同时命中 Man 与 Batman、tar 命中 Star Wars 词中子串且 art 不误命中的子串语义、词元跨标题与文件名命中、LIKE 通配符转义与空格查询不查库、与 matchesQuery 语义一致）
  PlaybackStateSnapshotStoreTest.kt: 进程内播放状态快照单测（初始未观测、noteEngineObserved、record 写入并标记观测、覆盖旧快照、noteEngineObserved 保留既有快照、并发读写快照配对一致）
  SubtitleCandidateQueryTest.kt: 同目录字幕候选扫描查询参数纯 JVM 单测（真实存储根相对目录样例下 API 29 RELATIVE_PATH = `目录/` 查询与 LIKE 通配符转义、API 26–28 DATA 前缀回退、Android 11+ 与根目录/空目录/空主干不构造查询、共享平台能力判定矩阵，5 个用例）
  FrameCacheTest.kt: 帧缓存共享内核纯 JVM 单测（SHA-1 文件名与 seek 预览目录/桶文件命名、flat/recursive 收集与用量统计、clearFlat/clearRecursive 清理、trimToLimits 最旧优先字节/文件数淘汰、trimSelected 策略淘汰、最大宽度等比高度计算、bindOrRelease 绑定成功不释放与绑定失败先释放再原样抛出且释放异常不掩盖原始错误）
  FrameCacheConvergenceGateTest.kt: ENG-10 共享帧缓存源码门禁（ThumbnailStore 与 PlayerSeekPreview 不直接构造 MediaMetadataRetriever/LruCache/createScaledBitmap，共享内核保留 OOM 捕获、缩放抽帧、释放、createRetriever 绑定失败先安全释放再抛出、SHA-1/JPEG 落盘与目录/上限/质量常量）
  AppPreferencesTest.kt: SharedPreferences 统一封装纯 JVM 单测（惰性获取一次、apply 异步与 commit 同步语义、类型读写与默认回退、remove/removeAll/clear、IO 读写 helper 与异常记录 AppLog 及安全降级、歌词/字幕关联存储经注入假偏好后端可替换）
  PreferencesConvergenceGateTest.kt: ENG-11 data 层偏好存储源码门禁（AppPreferences 惰性获取/异常记录/安全编辑/可注入后端、AppSettingsRepository 与歌词/字幕关联存储统一走 AppPreferences、AppLanguageStore 保留 attach 上下文直接读取例外）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
