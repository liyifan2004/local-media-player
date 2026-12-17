# 品牌专项规范（一格 OneFrame）

本规范约束字标、图标、品牌色与应用内品牌标记的使用，与 `docs/design-system.md` 配套。

## 1. 字标

| 字标 | 字体与字重 | 字距 | 最小尺寸 | 安全间距 |
|---|---|---|---|---|
| 中文「一格」 | 系统无衬线 / SemiBold | 0.02em | 20dp 高 | ≥0.5× 字高 |
| 英文「OneFrame」 | 系统无衬线 / SemiBold | -0.02em | 14dp 高 | ≥0.5× 字高 |

- 不混用其它字重，不拉伸、不加描边、不加投影。
- 中英文并列时以垂直居中排布，间距 0.5× 字高；小尺寸仅保留中文「一格」。

## 2. 品牌色

| 名称 | 色值 | 角色与主题映射 |
|---|---|---|
| 墨白 | `#18181B` / `#FAFAFA` | 中性主色与纸白，对应锌白石墨 / 锌夜石墨 |
| 朱砂 | `#AD3622` | 暖纸强调，对应宣纸朱砂 |
| 松烟 | `#2F6B53` / `#DF7444` | 月白竹青与松烟柿渋的青绿/柿渋强调 |
| 鎏金 | `#D8A25B` | 墨夜鎏金影院强调 |
| 莓果玫瑰 | `#E08A9C` | 夜莓酒红强调 |

- 品牌色只作为主题 accent 来源，不新增蓝色系。
- 应用内以 `appColors.accent` / `onAccent` / `accentContainer` 语义 token 引用，禁止直接写色值（`DesignSystemGateTest` 门禁）。

## 3. 图标

- 母版为 `icons/*.svg`；应用图标使用自适应三层并提供三种用户可选样式（设置 → 外观 → 应用图标）：浅色原版（白底黑线 #FAFAFA）、深色反色（黑底白线 #09090B）、黑框白芯（外围涂黑 #000000、文件夹内部保持白色、中央播放三角填充纯黑）；对应资源为 `drawable-nodpi/ic_launcher_foreground[_inverted|_black_frame].png`、`color/ic_launcher_background[_inverted|_black_frame]` 与 `ic_launcher_monochrome[_black_frame].png`，通过三个 activity-alias 动态切换。
- 安全区：前景核心图形保持在 108dp 画布中心 66dp 直径圆内；当前圆角方形外接半径约 27.9dp < 33dp。
- 禁止拉伸、改色、旋转、加描边与阴影；需要着色时使用单色层 `ic_launcher_monochrome` 并以主题 token 着色。
- 应用内品牌标记固定为 72dp `accentContainer` 圆底 + 44dp 主题着色单色图标（`AboutScreen` 品牌卡）。
- 最小展示尺寸：独立图标 ≥24dp；小于 24dp 时仅使用图形主体，不叠加文字；不单独绘制 16dp 简化稿，统一以 24dp 为最小安全尺寸。
- 图标层级纪律：界面统一 Lucide（ISC）图标集（`AppIcons`，由 `AccessibilityGateTest` 守护唯一来源），同级不混用实心与线框；收藏星标仅在已收藏/未收藏两种状态间使用 Star/StarBorder，属于状态切换而非层级混用。

## 4. 背景与展示

- 浅色场景使用暖纸/编辑式背景（纸白、灰粉、月白），深色场景使用墨色影院背景（暖墨、锌夜、夜莓）。
- 展示图与商店素材沿用 `docs/design-system.md` 的圆角、发丝描边与无渐变原则；禁止玻璃拟态与蓝紫渐变。
- 空态、占位缩略图与关于页品牌标记使用主题语义色，不引入额外插画色板。

## 5. 落地位置

- 主题色与对比度门禁：`ui/theme/Color.kt`、`PaletteContrastTest`。
- 单色图标与自适应图标：`res/drawable/ic_launcher_*.xml`、`res/mipmap-anydpi-v26/`、`res/mipmap-anydpi-v33/`。
- 应用内品牌卡：`ui/about/AboutScreen.kt`。
- 图标母版与提案：`docs/design-assets/icons/`、`docs/design-assets/proposals/`。
