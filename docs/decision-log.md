# 设计系统待办决策记录

以下条目经评估后决定不单独实施或由现有能力覆盖，保留决策理由以避免重复投入。

| 条目 | 决策 | 理由 |
|---|---|---|
| VIS-A24 主题导出/导入 | 由现有设置备份覆盖 | `AppSettingsBackup` JSON 已包含 `themeId` 与 `followSystemTheme`，导入设置即可恢复主题 |
| VIS-A25 自定义主题编辑器 | 不实施 | 应用提供九套经对比度/色弱/ΔL 门禁校准的主题；开放任意颜色会绕过门禁，维护成本高 |
| VIS-A26 以 OKLCH 重新派生色阶 | 不实施 | `scripts/design-token-audit.py` 已输出 OKLCH 审计报告；现有手工色板通过全部对比度与色弱门禁 |
| VIS-A27 主题收藏/最近使用 | 不实施 | 当前九套主题单页分组即可扫读，无需额外记忆机制（条目本身注明仅在主题继续增长时评估） |
| VIS-A28 按时间/日落自动切换 | 不实施 | 跟随系统深浅 + 启动主题配对已覆盖自动切换；日落方案需要定位权限，违背本地隐私原则 |
| VIS-B25 通知栏颜色 accent | 不采用 | Media3 `DefaultMediaNotificationProvider` 仅公开 `setSmallIcon`，通知大图使用媒体封面，颜色由系统媒体样式决定 |
| VIS-B26 四种 logo-generator 展示背景 | 不实施 | 商店/宣传素材统一暖纸编辑与深墨影院两套背景（见 `docs/design-assets/store/`），其余背景与无玻璃/无流体原则冲突 |
| VIS-C5 tnum 厂商 ROM 验证 | 接受现状 | `TextStyle.tabular()` 使用系统字体 `tnum` 特性；无可靠运行时探测手段，保持标准实现 |
| VIS-C8 标题平衡换行 | 接受现状 | 长标题统一单行省略，空态标题居中多行；不手动插入断行符 |
| VIS-C17 等宽数字扫描测试 | 不实施静态扫描 | 数值经 `stringResource` 拼接后进入 `Text`，静态匹配误报高；由人工评审与 `tabular()` 组件规范保证 |
| VIS-D22 封面裁切焦点 | 保持居中裁切 | 本地媒体无人物检测能力，`ContentScale.Crop` 居中为稳定兜底 |
| VIS-F13 硬编码间距门禁 | 不实施全量扫描 | `.dp` 大量用于尺寸/图标/触控目标等合法场景；颜色、图标尺寸、动画已由运行门禁约束，间距以 `Spacing/AppSpacing` 语义规范评审 |
| VIS-G11 外接键盘焦点遍历测试 | 延后 | 现有 `AppFocusIndication` 与 TV D-pad 测试覆盖焦点环与按键交互；横跨多页面的 Tab 序遍历测试收益有限 |
