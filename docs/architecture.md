# 架构说明

## 分层与依赖方向

```
ui (home / importflow / folder / player / navigation / theme / components)
        │  仅依赖 MediaRepository 公开方法 与 domain 纯规则/模型
        ▼
data (MediaRepository ──► ImportedFolderDao / MediaItemDao ──► Room)
     (MediaStoreScanner ──► ContentResolver)
     (ThumbnailStore ──► MediaMetadataRetriever + LruCache + cacheDir)
        │
        ▼
domain (MediaType、MediaCandidate、NaturalOrder、PlaybackResumePolicy、
        MediaFolderTree、RelativeFolderTree、ContinueWatchingPolicy、PlayerControlMath)
```

- **domain**：纯 Kotlin 模型与规则，不依赖 Android 与 data 层，全部可单元测试。
- **data**：唯一接触数据库、系统 MediaStore 与缩略图提取的层；`MediaRepository` 与 `ThumbnailStore` 是 UI 看到的唯一数据入口。
- **ui**：每个页面一个 ViewModel + 一个 Screen；页面共享 `ui/components` 下的缩略图、自制进度条与手势识别组件；状态用 `StateFlow` 暴露，界面用 `collectAsStateWithLifecycle()` 收集。
- **依赖注入**：`AppContainer` 在 `LocalMediaPlayerApplication` 中创建一次，经 `MainActivity` 传入 `AppNavHost` 与 `CompositionLocalProvider(LocalThumbnailStore)`；ViewModel 通过 `viewModelFactory` 拿到依赖。

## 数据模型（Room version 1）

- `imported_folders`（`ImportedFolderEntity`）：`id`、`name`、`sourcePath`（相对存储根的唯一目录路径，存储根为空字符串）、`importedAt`。
- `media_items`（`MediaItemEntity`）：`folderId`（外键级联）、`uri`（唯一）、`title`、`fileName`、`mediaType`、`durationMs`、`sizeBytes`、`relativePath`（相对导入文件夹的完整路径）、`parentPath`（相对导入文件夹的父目录，根为 `""`）、`addedAt`、`positionMs`、`lastPlayedAt`。
- 路径统一为 POSIX 相对路径：无首尾斜杠；导入文件夹内的层级由 `parentPath`/`relativePath` 表达，不单独建目录表。

## 数据流

### 导入文件夹

1. 进入导入页；未授权时先展示权限说明。Android 14+ 同时声明 `READ_MEDIA_VISUAL_USER_SELECTED`，允许部分视频授权并在页面顶部提示。
2. `ImportViewModel.loadCandidates()` 调用 `MediaStoreScanner.scan()`：读取系统 `Video.Media` 与 `Audio.Media`，目录路径优先取 `RELATIVE_PATH`（API 29+），旧版本从 `DATA` 推导，产出 `MediaCandidate`。
3. `MediaFolderTree.build()` 把所有目录及祖先节点构造成 `ImportFolderTreeNode` 树，计算每个节点的直属媒体、子节点与递归媒体数；列表按 `NaturalOrder` 排序。
4. 用户在树中浏览与勾选：勾选父级会移除已选后代，子级在选择祖先时禁用；选中集合经 `MediaFolderTree.normalizeSelection()` 保持互不嵌套。
5. 点击导入：`MediaFolderTree.planImport()` 把所选节点转为 `PlannedImportFolder`，每个文件计算相对导入根的 `relativePath` 与 `parentPath`，并按自然顺序排序。
6. `MediaRepository.importFolders()` 逐个落库：按 `sourcePath` 复用或新建文件夹记录；条目使用 `uri` 唯一索引 + `OnConflictStrategy.IGNORE` 去重，返回 `ImportSummary(foldersImported, foldersReused, filesImported, filesSkipped)`。
7. 返回首页时通过上一级 `savedStateHandle` 传递提示文案。

### 首页

- `HomeViewModel` 合并 `observeFolders()` 与 `observeAllItems()`，计算每个文件夹的汇总（视频数、音频数、子文件夹数、总大小、最多 4 个封面条目 `coverItems`）、最近播放列表（按 `lastPlayedAt` 倒序最多 10 条）与继续观看卡片。
- 继续观看由 `ContinueWatchingPolicy.suggest()` 计算：
  1. 取最近播放条目（`lastPlayedAt` 最大）。
  2. 未看完（`positionMs > 0`）：主按钮继续它；同时给出同文件夹、同 `parentPath`、同类型按自然排序的下一个条目。
  3. 已看完（`positionMs == 0`）：主按钮指向同目录下一个条目。
  4. 已看完且没有下一个：回退到最近一个未看完条目；仍没有则隐藏卡片。
- 移除文件夹走确认弹窗，`ImportedFolderDao.deleteFolderWithItems()` 在事务中删除条目与文件夹记录，不触碰原文件。

### 缩略图

- `MediaThumbnail` 通过 `LocalThumbnailStore` 取得全局 `ThumbnailStore`；先用 `peek` 同步显示内存缓存，再用 `LaunchedEffect` 异步 `load(uri, mediaType)`，完成时以 320ms 透明度动画淡入，未加载/失败时显示渐变底与类型图标。
- `ThumbnailStore.load`：内存 `LruCache`（16MB）→ 磁盘 `cacheDir/thumbnails/<sha1>.jpg` → `MediaMetadataRetriever` 提取（视频取 1 秒处关键帧并缩放到 480 宽；音频取 `embeddedPicture`）。同一 URI 使用 `Mutex` 合并并发请求，提取并发上限 2，结果以 JPEG(82) 写入磁盘。
- 该层职责单一，不改动原媒体文件；缓存可被系统随时清理。

### 目录浏览与层级跳转

- 路由 `folder/{folderId}?path={encoded}` 传入文件夹 id 与初始相对路径；播放器「目录」按钮按条目的 `folderId` 与 `parentPath` 构造该路由。
- `FolderViewModel` 合并 `observeFolderById()`、`observeItemsByFolder()` 与当前路径 `StateFlow`：
  - 子文件夹：`RelativeFolderTree.childDirectories(parentPaths, currentPath)` 从所有 `parentPath` 推导全部祖先目录，列出当前目录的直接子目录及递归媒体数、子文件夹数（包含没有直属文件的中间目录）。
  - 当前目录媒体：`parentPath == currentPath`，按 `fileName` 自然排序。
- 界面顶部面包屑以导入文件夹名称为根，逐段显示当前相对路径，点击任意段跳转；顶部返回键与系统返回键逐级上移，到达根目录后再返回首页。
- 目录页支持网格 / 列表双视图切换（`rememberSaveable` 保留当前页面状态）。

### 播放、控制与续播

1. `PlayerViewModel` 按 `mediaId` 读取条目，再取同 `folderId`、`parentPath`、`mediaType` 的兄弟条目，用 `NaturalOrder` 排序为播放队列（上一个/下一个）。
2. `PlayerScreen` 持有单个 `ExoPlayer`；路由或 `playRequestId` 变化时设置 `MediaItem.fromUri(uri)` 与续播起点、恢复倍速、`prepare()` 并播放。`PlayerView` 仅作为画面渲染视图（`useController = false`，`resizeMode` 由画面比例按钮在 FIT / ZOOM / FILL 间切换）。
3. 自绘 Compose 控制层位于 `ui/player/PlayerScreen.kt` 与 `ui/components`：
   - `PlayerSeekBar`：Canvas 绘制背景轨道、缓冲轨道、渐变已播轨道、发光滑块；用 `awaitEachGesture` 支持点击定位与拖动，回调比例给播放器。
   - `PlayerGestures`（`PlayerGestureLayer`）：统一识别单击（延迟 300ms 区分双击）、双击、横向拖动、纵向拖动（按左右半屏区分）；位移比例由 `PlayerControlMath` 换算为进度/亮度/音量。
   - `PlayerScreen`：顶部玻璃栏（返回、标题/相对路径、画面比例、目录）、中心控制组（上一个、快退 10 秒、播放暂停、快进 10 秒、下一个）、底部进度条与倍速胶囊、倍速 `ModalBottomSheet`、HUD 提示、播完弹层、错误弹层。
4. 手势：单击切换控制层；双击左右两侧快退/快进 10 秒，中间播放暂停；左侧上下滑动调亮度（写当前 Window 属性，离开页面恢复）、右侧上下滑动调音量（`AudioManager.STREAM_MUSIC`）；横向滑动预览目标时间，松手 `seekTo`。
5. 沉浸式：视频且控制层隐藏（且无弹层、未播完、未出错）时用 `WindowInsetsControllerCompat` 隐藏系统栏，显示控制层或离开页面时恢复。
6. 进度落盘：
   - 轮询循环每 200ms 同步界面状态（播放状态、位置、缓冲、时长），播放中每 1 秒上报一次进度；
   - 生命周期 `ON_STOP` 上报并暂停；
   - 切换上一个/下一个前上报当前进度；
   - 离开页面释放播放器前上报。
   写入经 `MediaRepository.saveProgressInBackground()` 进入应用级协程作用域，界面销毁不会取消写入。
7. `PlayerViewModel` 在会话内维护 `latestPositions`，切换剧集时优先用内存中的最新位置计算续播起点，避免读到尚未落库的旧值。
8. `PlaybackResumePolicy`：进度 ≤ 0 或距片尾不足 3 秒视为已看完（保存 0，下次从头播）；其余情况精确续播。

## 关键决策

| 决策 | 原因 | 代价 / 后续 |
|---|---|---|
| 用 MediaStore 构建系统文件夹树 | 直接获得 `RELATIVE_PATH`，天然保留层级与目录统计，无需 SAF 反复授权 | 未入系统媒体库的文件不可见；Android 14 部分授权已兼容并提示 |
| 导入文件夹根记录 + 条目相对路径 | 还原原层级、支持面包屑与父子跳转；不存空目录 | 空文件夹不入库；后续可加「空目录占位」表 |
| 引用 Content URI，不复制文件 | 导入即时完成，不占双倍存储，大视频友好 | 原文件被移动/删除后条目播放失败（已有错误提示）；后续可加修复路径或可选复制导入 |
| 自建 ThumbnailStore 而非引入图片库 | 视频帧需要 `MediaMetadataRetriever`，自建可控缓存与并发，不增加包体 | 需自行处理缓存失效（当前按 URI 缓存）；后续可带文件时间戳校验 |
| 发布前数据库 schema 直接迭代（version 1） | 尚未对外发布，避免无意义的迁移样板 | 首个正式版本后每次改表必须递增版本并提供 Migration；schema 导出到 `app/schemas/` |
| 进度同时存于条目表 | 单文件续播读取零联表 | 后续有多播放列表时再拆 `playback_progress` 表 |
| 自绘控制层与组件化 | 统一视觉、支持倍速弹层/上下集/手势/画面比例，并为字幕与更多手势预留叠加位置 | 需要自行维护状态同步（已用 200ms 轮询 + Listener） |
| 单 Activity + Compose + Navigation 转场 | 减少 Fragment 样板；四屏导航与参数传递清晰；统一淡入上滑转场 | 无 |

## 后续演进方向

- **字幕**：读取同目录 `relativePath` 同名 `.srt/.ass/.vtt`，Media3 `SubtitleConfiguration` 注入并解析轨道选择；内嵌字幕轨道切换。
- **播放列表与连播**：新增 `playlists` 与 `playlist_items` 表；顺序/循环/随机策略做在 domain 层；自动连播开关与倒计时。
- **媒体体验**：首页排序、搜索与筛选；最近播放持久化上限与「清除历史」；缩略图失效校验。
- **导入增强**：SAF 补充导入系统媒体库之外的文件；导入进度弹层；可选「复制到应用目录」。
