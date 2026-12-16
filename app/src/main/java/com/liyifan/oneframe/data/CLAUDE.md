module: data/
level: L2
parent: ../CLAUDE.md
members:
  ImportedFolderEntity.kt: imported_folders 表实体，sourcePath 相对存储根且唯一
  MediaItemEntity.kt: media_items 表实体，外键关联文件夹，保存 relativePath/parentPath、元数据与 positionMs/lastPlayedAt 进度
  ImportedFolderDao.kt: 文件夹 Flow 观察、按 sourcePath 查询、IGNORE 插入，事务级联删除文件夹及其条目
  MediaItemDao.kt: 条目 Flow 观察（全库/按文件夹）、按 id/兄弟查询、按标题或文件名 LIKE 模式（ESCAPE '\\'）搜索、IGNORE 批量插入、进度条件更新（仅 positionMs 变化时写库）
  MediaLibraryDatabase.kt: Room 单例数据库 local_media_library.db（version 1，schema 导出到 app/schemas）与 MediaTypeConverter
  MediaStoreScanner.kt: 在 IO 线程查询系统 MediaStore 的 Video/Audio 集合，推导相对存储根的 directoryPath（RELATIVE_PATH 优先，旧版本从 DATA 推导）
  ThumbnailStore.kt: 通过 MediaMetadataRetriever 提取视频 1 秒关键帧与音频内嵌封面，提供 16MB 内存 LRU + cacheDir JPEG 磁盘缓存，同 URI 互斥合并、提取并发 2
  AppSettingsRepository.kt: SharedPreferences（app_settings）持久化主题、跟随系统深浅、倍速作用域/记忆倍速、长按倍速、双击步长、亮屏、后台播放开关与应用内音量，经 SettingsCodec 解析回退并暴露 StateFlow；snapshot 返回当前设置，applyBackup 经 SettingsCodec 清洗后整体持久化并更新 StateFlow
  MediaRepository.kt: data 层唯一对外入口；按 PlannedImportFolder 计划落库并统计 ImportSummary、兄弟条目查询、关键词搜索条目（MediaSearchPolicy 转义 LIKE 模式，空白查询不查库）、观察文件夹与条目、立即/后台保存进度（DAO 条件更新跳过同位置写入）、删除文件夹
protocol: 变更时更新此头部，然后检查 CLAUDE.md
