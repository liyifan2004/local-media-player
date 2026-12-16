## 变更说明

<!-- 简述改动内容与原因；关联 Issue 请写 Closes #xxx -->

## 验证

- [ ] `./gradlew testDebugUnitTest` 通过
- [ ] `./gradlew lintDebug assembleDebug compileDebugAndroidTestKotlin` 通过
- [ ] 涉及 UI 改动时在模拟器/真机核对截图与交互

## 设计评审清单（`docs/design-system.md` §9.1）

- [ ] 对比度：文字/语义色 ≥4.5:1，控件边框/图标/开关边界 ≥3:1，媒体遮罩强调色对黑底 ≥4.5:1
- [ ] 触控目标 ≥48dp（芯片 ≥44dp），图标按钮有可访问名称，装饰图标 `contentDescription = null`
- [ ] 描边与圆角遵循 `borderSubtle` / `controlBorder` 与 `AppShapes`
- [ ] 时间/数值使用 `.tabular()` 等宽数字
- [ ] 字号缩放（1.3×/1.5×/2.0×）、横竖屏、小屏 320dp 下无截断与横向溢出
- [ ] 主题切换与八套主题下视觉一致；涉及主题/关键屏时附 `./scripts/theme-audit.sh --compare` 结果
