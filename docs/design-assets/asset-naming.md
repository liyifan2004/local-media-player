# 素材规范与命名

## 占位与空态素材

- 空态/错误态/无封面统一使用 Material Rounded 图标 + 56dp 圆角容器（`EmptyState`）或 `MediaThumbnail` 的 `surfaceElevated` 占位 + 类型图标，不引入额外插画色板。
- 错误态使用 error 语义色、警告态使用 warning 语义色、空态使用 accent 语义色。

## 缩略图规范

- 视频缩略图 16:9、音频封面 1:1；列表/网格占位统一 `MediaThumbnail` 组件（`ContentScale.Crop`，默认 12dp 圆角）。
- 缓存格式 JPEG；内存 LRU 16MB + `cacheDir/thumbnails` 磁盘缓存；提取并发 2，异常回退类型图标。
- 暗色主题下缩略图保持原始色彩，外圈 1dp `borderSubtle` 描边；不额外叠加暗色滤镜。

## 商店与宣传素材命名

```
docs/design-assets/store/
  icon-512.png            应用图标 512×512
  feature-graphic-1024x500.png
  phone-01-home.png       手机截图按页面编号
  theme-light-editorial.png  主题/宣传图按背景类型命名
```

- 命名统一小写 kebab-case；尺寸写入文件名；同一素材多主题以 `theme-` 前缀区分。
- 导出源保留在 `docs/design-assets/icons/` 与 `proposals/`，正式商店素材待发布前生成。
