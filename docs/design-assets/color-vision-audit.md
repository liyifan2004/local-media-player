# 色觉缺陷模拟审计

使用 Machado 2009 全严重度矩阵对八套主题的 `accent` / `warning` / `error` 三色做 protan（红色盲）、deutan（绿色盲）、tritan（蓝色盲）模拟，并在 `PaletteContrastTest.color_vision_deficiency_simulations_keep_semantic_colors_distinguishable` 中自动断言任意两色模拟后的 RGB 欧氏距离 ≥ 0.04。

## 结论

- 八套主题三色在全部三类模拟下均保持非零区分度（最低约 0.05，墨夜鎏金 tritan accent/warning 与夜莓酒红 tritan accent/error 较接近）。
- 语义色不单独承载信息：错误/警告提示使用 `AppStatusMessage` 的 ErrorOutline/WarningAmber 图标 + 文案，强调色仅用于主操作/选中/进度，形成颜色之外的形状与文字冗余编码。
- 后续如调整色板，`PaletteContrastTest` 会阻断任一主题跌破 0.04 的改动。

## 复核方式

```bash
./gradlew testDebugUnitTest --tests 'com.liyifan.oneframe.ui.theme.PaletteContrastTest'
```
