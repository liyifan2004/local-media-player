module: data/
level: L2
parent: ../CLAUDE.md
members:
  ImportedFolderEntity.kt: imported_folders 表实体，sourcePath 相对存储根且唯一
  MediaItemEntity.kt: media_items 表实体，外键关联文件夹，保存 relativePath/parentPath、元数据、positionMs/lastPlayedAt 进度与 isFavorite 收藏标记（默认 false）
  TagEntity.kt: tags 表实体，name 唯一索引保存 TagPolicy 规范化后的标签名，createdAt 记录创建时间
  MediaTagCrossRef.kt: media_tags 表多对多关联实体，mediaId 与 tagId 联合主键，两列外键均级联删除，tagId 建普通索引
  TagDao.kt: 标签摘要 LEFT JOIN media_tags 计数 Flow 观察、observeAllMediaTagPairs 全部关联对 Flow、按名/按 id 查询、IGNORE 插入标签、重命名、删除标签、按 mediaIds 查询关联对、IGNORE 批量插入关联、按 mediaIds 与 tagIds 删除关联、按 mediaIds 删除全部关联
  ImportedFolderDao.kt: 文件夹 Flow 观察、按 sourcePath 查询、IGNORE 插入，事务级联删除文件夹及其条目
  MediaItemDao.kt: 条目 Flow 观察（全库/按文件夹/播放历史/仅收藏）、按 id 单条查询与按 id 列表批量查询 getByIds、按 id 列表批量删除 deleteByIds（WHERE id IN，返回删除行数）、兄弟查询、全库快照 getAll、按标题或文件名 LIKE 模式（ESCAPE '\\'）搜索、IGNORE 批量插入、REPLACE 批量恢复 restoreAll（按快照原 id 写回，冲突替换）、进度条件更新（仅 positionMs 变化时写库）、按 id 更新收藏标记与按 id 列表批量更新收藏标记（setFavoriteBatch，WHERE id IN）、清空最近播放时间戳（lastPlayedAt 置空，保留 positionMs）、按 uri 整体写回备份条目 applyBackupEntry（positionMs/lastPlayedAt/isFavorite）；播放历史 SQL 过滤 lastPlayedAt > 0 并按 lastPlayedAt、id 倒序
  MediaLibraryDatabase.kt: Room 单例数据库 local_media_library.db（version 3，schema 导出到 app/schemas，MIGRATION_1_2 为 media_items 增加 isFavorite 列，MIGRATION_2_3 新建 tags 与 media_tags 表、唯一索引与 tagId 索引）与 MediaTypeConverter 及 tagDao()
  MediaStoreScanner.kt: 在 IO 线程查询系统 MediaStore 的 Video/Audio 集合，推导相对存储根的 directoryPath（RELATIVE_PATH 优先，旧版本从 DATA 推导）
  ThumbnailStore.kt: 通过 MediaMetadataRetriever 提取视频 1 秒关键帧与音频内嵌封面，提供 16MB 内存 LRU + cacheDir JPEG 磁盘缓存，同 URI 互斥合并、提取并发 2；remove 按 URI 批量驱逐内存与磁盘缓存，不触碰原始媒体文件
  AppSettingsRepository.kt: SharedPreferences（app_settings）持久化主题、跟随系统深浅、倍速作用域/记忆倍速、长按倍速、双击步长、续播回退秒数（resume_rewind_seconds，0/3/5/10 回退 0）、亮屏、后台播放开关、应用内音量、首选音轨/字幕语言（preferred_audio_language/preferred_subtitle_language，规范码 zh/en/ja/空串）、仅离线模式（offline_mode，setOfflineMode）、无痕播放（incognito_playback，setIncognitoPlayback）、自动画中画（auto_pip_enabled，setAutoPipEnabled）、字幕大小（subtitle_size，setSubtitleSize）、字幕背景（subtitle_background，setSubtitleBackground）与字体大小（font_scale，setFontScale 经 FontScalePolicy 解析），经 SettingsCodec 解析回退并暴露 StateFlow；snapshot 返回当前设置，applyBackup 经 SettingsCodec 清洗后整体持久化并更新 StateFlow
  SubtitleAssociationStore.kt: SharedPreferences（subtitle_associations）按媒体 URI 持久化外挂字幕关联（uri/mimeType/language/label），键与值编解码委托 SubtitleFilePolicy，get 清理损坏条目，put 非法参数返回 false，remove 忽略缺失与写入失败且不抛异常，removeAll 单次 edit 批量删除关联；MediaRepository 批量移除媒体时调用 removeAll 清理对应关联
  MediaRepository.kt: data 层唯一对外入口；observeTagSummaries 返回按名称自然序排序的 Flow<List<TagSummary>>（未注入 TagDao 时为空流）、observeMediaTagPairs 观察全部媒体标签关联对供目录标签筛选、getTagIdsForMedia 按媒体集合返回已关联 tagId 集合并对空集合早返回、createTag/renameTag 经 TagPolicy 规范化与校验并返回 TagWriteResult（区分成功/空名/超长/非法字符/重名/未找到）、deleteTag 删除标签并级联清理关联、addTagToMedia/removeTagFromMedia 对媒体 id 去重空集合早返回并按 IGNORE 插入或批量删除关联、setTagsForMedia 先清空媒体关联再批量重建；按 PlannedImportFolder 计划落库并统计 ImportSummary、兄弟条目查询、关键词搜索条目（MediaSearchPolicy 转义 LIKE 模式，空白查询不查库）、观察文件夹与条目（含播放历史与仅收藏条目）、立即/后台保存进度（DAO 条件更新跳过同位置写入）、更新收藏标记与批量更新收藏标记（setFavoriteBatch 空集合早返回、去重后单次 UPDATE）、清空最近播放记录（只清 lastPlayedAt 保留 positionMs）、删除文件夹、removeMediaByIds 按 id 去重查询完整实体后删除媒体库记录并返回 MediaRemovalResult（含 removedItems 实体快照；空集合早返回不访问数据库，仅清理被移除条目的缩略图缓存与外挂字幕关联，不删除设备原始文件）、restoreMediaItems 按快照经 restoreAll 恢复媒体库记录（空列表早返回，保留原 id 与全部字段，不恢复缩略图缓存与外挂字幕关联）、导出有进度或收藏的媒体库备份条目（不含文件名与路径，按 uri 排序）、导入备份按 uri 匹配现有条目写回并返回 MergeStats（未知 uri 跳过）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
