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
  icon-512.png                         应用图标 512×512
  feature-graphic-1024x500-warm.png    商店宣传图（暖纸编辑）1024×500
  feature-graphic-1024x500-ink.png     商店宣传图（深墨影院）1024×500
  phone-01-home-1080x2400.png          手机截图（首页）1080×2400
  phone-02-settings-1080x2400.png      手机截图（设置）1080×2400
```

- 命名统一小写 kebab-case；方形图标文件名写边长（如 `icon-512.png`），矩形素材文件名写像素尺寸 `<宽>x<高>`（如 `1024x500`、`1080x2400`）。
- 同一素材多套背景/风格在尺寸后缀之后追加变体名（如 `-warm`、`-ink`）；手机截图按 `phone-<序号>-<页面>-<宽>x<高>.png` 编号。
- 导出源保留在 `docs/design-assets/icons/` 与 `proposals/`；`store/` 的正式商店素材清单须与上表一致，发布前运行 `scripts/preflight.sh` 校验文件名与 PNG 像素尺寸（或按 `docs/release-checklist.md` 复核）。
