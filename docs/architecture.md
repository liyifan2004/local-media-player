# 架构说明

## 分层与依赖方向

```
ui (library / importflow / player / navigation / theme)
        │  只依赖 MediaRepository 的公开方法
        ▼
data (MediaRepository ──► MediaItemDao ──► Room)   MediaStoreScanner ──► ContentResolver
        │
        ▼
domain (PlaybackResumePolicy)  ← ui/player 调用
```

- **domain**：纯 Kotlin 规则，无 Android 依赖，可直接单元测试。
- **data**：唯一接触数据库与系统 MediaStore 的层；`MediaRepository` 是 UI 看到的唯一数据入口。
- **ui**：每个页面一个 ViewModel + 一个 Screen；状态用 `StateFlow` 暴露，界面用 `collectAsStateWithLifecycle()` 收集。
- **依赖注入**：`AppContainer` 在 `LocalMediaPlayerApplication` 中创建一次，经 `MainActivity` 传入 `AppNavHost`；ViewModel 通过 `viewModelFactory` 拿到依赖。

## 数据流

### 导入

1. 用户进入导入页；未授权时先展示权限说明，点击申请 `READ_MEDIA_VIDEO` + `READ_MEDIA_AUDIO`（Android 12 及以下为 `READ_EXTERNAL_STORAGE`）。
2. 授权后 `ImportViewModel.loadCandidates()` 调用 `MediaStoreScanner.scan()`，读取系统 `Video.Media` 与 `Audio.Media`，归并为 `MediaCandidate`，按 `folderKey` 分组。
3. 用户在文件夹卡片上勾选整夹或单文件，`ImportViewModel` 维护 `selectedUris`。
4. 点击导入：`MediaRepository.importCandidates()` 转为 `MediaItemEntity` 批量写入 `media_items`，`uri` 唯一索引 + `OnConflictStrategy.IGNORE` 去重。返回 `ImportResult(importedCount, skippedCount)`。
5. 返回媒体库时通过上一级 `savedStateHandle` 传递提示文案。

### 媒体库

- `LibraryViewModel.uiState` 直接映射 `MediaItemDao.observeAll()` 的 Flow；数据库变化自动刷新。
- 条目显示类型、来源文件夹、总时长；`positionMs > 0` 时显示进度条和「已看到 mm:ss / 总时长」。
- 移除条目只删数据库记录，不删除原文件。

### 播放与续播

1. `PlayerViewModel` 根据路由参数 `mediaId` 读取条目一次；失败进入 `Error` 状态。
2. `PlayerScreen` 创建 `ExoPlayer`，用 `PlaybackResumePolicy.startPositionMs(positionMs, durationMs)` 作为 `setMediaItem` 的起始位置。
3. 进度落盘时机：
   - 播放中每 1 秒上报一次当前进度；
   - 生命周期 `ON_STOP`（切后台）时上报并暂停；
   - 离开页面释放播放器前上报。
   写入经 `MediaRepository.saveProgressInBackground()` 进入应用级协程作用域，界面销毁不会取消写入。
4. `PlaybackResumePolicy` 规则：进度 ≤ 0 或距片尾不足 3 秒时，下次从头播放；其余情况精确续播。

## 关键决策

| 决策 | 原因 | 代价 / 后续 |
|---|---|---|
| 用 MediaStore 而不是 SAF | 天然按文件夹分组、无需逐次授权；应用内勾选体验可控 | 未入系统媒体库的文件不可见；Android 14 部分授权（Selected Photos Access）需要后续适配 |
| 引用 Content URI，不复制文件 | 导入即时完成，不占双倍存储，大视频友好 | 原文件被移动/删除后条目会播放失败（已提供错误提示）；后续可加「修复路径」或可选复制导入 |
| Room 保存条目与进度 | Flow 驱动 UI 自动刷新；后续播放列表、收藏、历史可直接扩展表 | 需要维护版本迁移；当前 version 1，schema 已导出到 `app/schemas/` |
| 进度同时存于条目表 | 单文件续播读取零联表 | 后续有多播放列表时再拆 `playback_progress` 表 |
| 单 Activity + Compose + Navigation | 减少 Fragment 样板；三屏导航清晰 | 无 |

## 后续演进方向

- **播放列表**：新增 `playlists` 与 `playlist_items` 表；`PlayerViewModel` 升级为持有 `PlaybackQueue`，顺序/循环/随机策略做在 domain 层。
- **播放器增强**：在 PlayerScreen 上层叠加 Compose 自绘控制层（替代默认 PlayerView 控制器），接入倍速、手势亮度/音量/进度、字幕轨道选择。
- **媒体库体验**：排序、搜索、按类型筛选；缩略图生成与缓存。
- **导入体验**：Android 14 部分授权适配；SAF 补充导入系统媒体库之外的文件；批量导入进度提示。
