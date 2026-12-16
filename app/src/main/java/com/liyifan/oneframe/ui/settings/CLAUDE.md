module: ui/settings/
level: L2
parent: ../CLAUDE.md
members:
  SettingsLocal.kt: LocalAppSettingsRepository 与 LocalMediaRepository（默认 null，未注入时禁用媒体库备份按钮）CompositionLocal，由 MainActivity 注入
  SettingsScreen.kt: 设置页；AppTopBar、外观/播放与手势/字幕/屏幕与后台/软件更新/关于与数据分组、2 列 × 4 行八套主题卡（selectable RadioButton，68dp 真实配色迷你预览、浅色/深色标注、borderSubtle 未选描边与 accent 2dp 选中描边）、主题卡下方整行 toggleable 的「跟随系统深浅」开关（主题卡选中基础主题）、ChoiceChip 分段选项（倍速范围、双击步长、续播回退：关闭/3 秒/5 秒/10 秒、长按倍速 1.5x/2x/3x、首选音轨语言与首选字幕语言：跟随默认/中文/英语/日语）与工具卡片、「无痕播放」开关（播放与手势卡）、「字幕」卡（字幕大小：小/标准/大/超大；字幕背景：无/描边/半透明/实底，分别经 onSubtitleSizeSelect/onSubtitleBackgroundSelect 写入 AppSettingsRepository）、整行 toggleable 的亮屏/后台播放/「离开视频时自动画中画」（autoPipEnabled，副标题「播放视频时按 Home 或切到其他应用自动进入画中画」）/「仅离线模式」开关卡片，仅离线模式变化时经 LaunchedEffect 与回调同步 UpdateManager.setOfflineMode；「关于与数据」卡含「关于一格」入口行、「设置备份」（导出设置 CreateDocument 写 oneframe-settings.json / 导入设置 OpenDocument 读 ≤64KB JSON 后 applyBackup）、「播放进度与收藏备份」（导出播放进度与收藏 CreateDocument 写 oneframe-library-backup.json / 导入播放进度与收藏 OpenDocument 读 ≤512KB 后按 URI 匹配恢复，结果是已导出条数或已恢复/跳过条数）按钮及结果文案、Scaffold SnackbarHost 提示
protocol: 变更时更新此头部，然后检查 CLAUDE.md
