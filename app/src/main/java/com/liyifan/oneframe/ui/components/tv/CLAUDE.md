module: ui/components/tv/
level: L2
parent: ../CLAUDE.md
members:
  TvComponentPolicy.kt: TV 组件准入与焦点视觉纯规则，shouldUseTvComponents(isTelevisionDevice) 仅在真电视设备返回 true（手机、平板与外接键盘手机保持手机组件），resolveTvComponentVisualPolicy 返回取自 AppFocusDefaults 的 focusedScale 与 focusedBorderWidth 供 JVM 单测与组件共用
  TvTheme.kt: TvMaterialThemeScope 局部 tv-material 主题适配，在组件内部经 androidx.tv.material3.MaterialTheme 提供由 appColors.toColorScheme() 映射的 ColorScheme（border 取 accent、borderVariant 取 outline）与当前 M3 的 Shapes、Typography，不替换 OneFrameTheme 全局主题
  TvCard.kt: TvCard 可点击卡片基础容器，映射 tv-material Card；外层 Box mergeDescendants 声明 Role.Button、可选 onClick/onLongClick 标签、selected 与 disabled 语义，内层 Card 配置 CardDefaults.shape/colors/scale/border，focusedScale 与 3dp accent 焦点描边取自 resolveTvComponentVisualPolicy，48dp 最小高度，enabled=false 经 focusProperties 退出 D-pad 焦点遍历
  TvFolderCard.kt: TV 文件夹卡片，TvFolderCard 供首页文件夹卡（16:9 或宽屏 2.8:1 封面槽、titleMedium 两行最小高度、路径与页脚槽），TvSubfolderGridCard 供目录子文件夹网格卡（surfaceElevated 图标瓦片、titleMedium 两行最小高度、计数两行预留与 enabled 禁用态 textTertiary 且不可聚焦），两者经 TvCard 获得打开文件夹标签与 TV 焦点策略
  TvMediaCard.kt: TV 媒体网格卡，外层经 TvCard 承担 Role.Button、点击/长按标签、选中语义与 TV 焦点策略，内容复用共享 AppMediaCard 渲染 16:10 缩略图、时长角标、续播进度条、高亮标题与副标题/元信息槽，底部预留 48dp 操作行高度
  TvMediaListRow.kt: TV 媒体列表行，映射 tv-material ListItem；外层 Box mergeDescendants 声明 Role.Button、点击/长按标签与选中语义，ListItem 经 ListItemDefaults.shape/colors/scale/border 配置 shapes.small 圆角、accentContainer 焦点/选中底色（常态与禁用底色取 AppTransparent 色令牌）、3dp accent 焦点描边与 48dp 最小行高，前导槽与 112×63 缩略图入 leadingContent、副标题与元信息入 supportingContent，行尾操作置 ListItem 外侧保持独立可聚焦按钮语义，stackActions 时移至行下方右对齐
  TvButton.kt: TV 按钮，TvButton 映射 tv-material Button（accent 底、onAccent 内容色与焦点描边）与 TvOutlinedButton 映射 OutlinedButton（surfaceElevated 底、controlBorder 描边），统一 Role.Button、48dp 最小高度、shapes.small 圆角、ButtonDefaults/OutlinedButtonDefaults 焦点缩放、3dp 焦点描边与禁用态焦点排除
protocol: 变更时更新此头部，然后检查 CLAUDE.md
