/*
[INPUT]: 依赖 Compose Material3（Scaffold、SnackbarHost、SnackbarHostState、MaterialTheme、HorizontalDivider、Text/Switch 经同包控件）、foundation LazyColumn/BoxWithConstraints/布局/selectableGroup/文本键盘、remember、rememberUpdatedState、rememberSaveableStateHolder、mutableIntStateOf、mutableStateMapOf、lifecycle-runtime-compose（collectAsStateWithLifecycle、LifecycleResumeEffect）、activity-compose PredictiveBackHandler、ui.focus（focusRequester、focusRestorer、onFocusChanged）、semantics（contentDescription、heading、paneTitle、liveRegion、semantics）、ui.platform.LocalDensity、ui.res.stringResource/pluralStringResource 与 R.string/plurals 的 settings_*、appearance_mode_* 与 settings_overview_group_* 字符串资源、android.content.Intent、android.provider.Settings、androidx.core.app.NotificationManagerCompat、BuildConfig、kotlinx.coroutines（Dispatchers、withContext、flow.collect）、ui.player（PipModeState、launchAppInitiatedExternalActivity、markAppInitiatedExternalIntent、shouldStackSpeedScopeChips）；依赖 ui.home.HomeViewModel 在应用语言切换时通知首页刷新本地化名称；依赖同包 LocalAppSettingsRepository、LocalMediaRepository、SubtitlePreviewSection、SubtitleColorSection、SubtitlePositionSection、rememberSettingsBackupControls、PendingBackupImport、BackupImportConfirmDialog、rememberThumbnailCacheControls、rememberMissingMediaControls、MissingMediaControls、MissingMediaUiState、MissingMediaSection、MissingMediaConfirmDialog、rememberSettingsResetControls、SettingsResetControls、SettingsResetSection、SettingsResetConfirmDialog、rememberLibraryStatsState、LibraryStatsUiState、LibraryStatsSection、ThumbnailCacheUiState、ThumbnailCacheSection、SettingsBackupOperation、SettingsCard、SettingsEntryRow、SettingLabel、SettingsGroupHeading、SwitchRow、doubleTapStepColumns、ThemeGrid、AppearanceModeSection、AppearanceMode、appearanceModeFor、appearanceModeTargetThemeId、appearanceModeForPreviewCard、FontScaleSection、settingsOverviewGroups、overviewGroupTitleRes、overviewSearchKeywordsRes、PlayerOrientationSection、PlayerGestureSettingsSection、LongPressInfoRow、AppLanguageSection、LanguagePreferenceSection、AboutEntryRow、TagsEntryRow、HiddenMediaEntryRow、BackupSection 与标签资源映射函数（subtitleBackgroundSummaryRes、appLanguageLabelRes）；依赖 ui.components（AppTopBar、ChoiceChip、SectionHeader、LocalThumbnailStore、rememberInitialScreenFocusRequester、initialFocusGroup、requestFocusVerified）；依赖同包 SettingsHelpSection、ui.update（LocalUpdateManager、UpdateSettingsCard、rememberUpdateUiState、updateSettingsCardHasFocusableAction）、ui.components（AppOutlinedTextField、AppFocusIconButton、AppPrimaryButton、EmptyState、requestFocusBestEffort、moveFocusOrClear）、ui.theme 与 system.AppIconManager；依赖同包 AppIconStyleApply；依赖 domain.TagSummary、AppLanguage、PlayerOrientationOption、SubtitlePosition、SubtitleTextColor、SubtitleStylePolicy
[OUTPUT]: 导出 SettingsRoute（含 onAboutClick、onTagsClick 与 onHiddenClick 回调）可组合函数、applyAppIconStyleOnIo、SettingsPage 枚举与 themeToPersistOnFollowSystemChange、shouldRestoreSettingsOverviewFocus 纯规则
[POS]: ui/settings 的设置页面入口与分组编排。通知权限状态卡文案明确播放与更新通知共用系统通知权限、未开启时播放与更新通知均不显示，「去开启通知权限」经 markAppInitiatedExternalIntent 与 launchAppInitiatedExternalActivity(suppressPause = false) 守卫打开系统通知设置并以应用详情设置回退（单向启动仅抑制自动画中画、不抑制后台暂停），双回退失败清除自动画中画抑制标记。帮助页直接渲染 SettingsHelpSection（不再包外层卡片）并把 subPageFocusRequester 接到首个可聚焦说明条目供 TV 遥控器逐项滚动；各二级页焦点目标经 onFocusChanged 记录实际焦点状态，页面恢复与二级页初始焦点经共享 requestFocusVerified 判定实际焦点、失败重试一次并记录 AppLog 与 moveFocusOrClear 兜底。输入模式经 rememberUpdatedState 读取且不作为首焦与 Resume 补焦 effect 的键，触屏首按硬件键盘不重跑首焦；从二级页返回概览时经 shouldRestoreSettingsOverviewFocus 与 overviewFocusEpoch 轮换首焦 key 重新聚焦原分区入口，首次进入概览与输入模式翻转不重复请求。选项读屏描述经 settings_option_content_description_format 中英资源模板拼装（不使用硬编码全角冒号）。SettingsRoute 汇聚设置仓库、缩略图仓库、更新管理器、标签摘要数量与 observeHiddenCount 隐藏计数、observeLibraryStats SQL 聚合统计、失效媒体清理、恢复默认设置、备份待确认导入、设置/媒体库备份忙碌态与缓存重试回调；lastOpenedPage 使用 rememberSaveable 保留返回焦点目标；二级页首次焦点按 page 经 rememberSaveable 记忆 lastFocusedSubPage，从嵌套页（隐藏媒体等）返回时不重置首项焦点且页面无焦点时回落请求当前页首项焦点；软件更新页在更新卡由禁用态恢复可聚焦时重新请求焦点；播放器屏幕方向项仅在非 TV、非多窗口且最短边属紧凑手机时显示（与播放器代理判定一致），隐藏时首焦点落于倍速生效范围；offlineMode 仅在值真正变化时由 LaunchedEffect 单点同步 UpdateManager（进入页面不重复调用避免重置节流），应用图标切换经进程级 AppIconStyleApplyCoordinator 在应用作用域串行执行（AppIconManager.apply 在 Dispatchers.IO 执行，离开页面或旋转不取消，持久化实际已应用样式并在入口核对补做/重试），协调器状态驱动加载态与 Snackbar，失败回滚到实际已应用样式，应用期间禁用图标样式选择并显示加载指示；主界面顶部为概览搜索框（AppOutlinedTextField 持久 label/placeholder「搜索设置」、清除按钮、IME Search、TV/键盘 Back 沿用共享输入框释放与回焦兜底、按钮清除后按输入模式回焦搜索框或收起键盘），输入词经 rememberSaveable 保留并经 filterSettingsOverviewGroups 按空白拆词、要求全部词命中同一入口的当前语言标题、摘要与 overviewSearchKeywordsRes 关键词（无空格中文复合词按入口词条分段覆盖）过滤 settingsOverviewGroups 各入口（空白显示全部分组，空分组隐藏，查询非空时显示复数结果数文本并声明 polite liveRegion，无结果展示中性 EmptyState「没有匹配的设置」与清除搜索按钮）；显示图标、bodyLarge 标题与 bodySmall textTertiary 当前值摘要（字幕入口按 SubtitleStylePolicy 解析字号/位置/背景并以 settings_summary_subtitles_format 与 subtitleBackgroundSummaryRes 拼装带标签摘要；高级设置入口以 settings_summary_advanced_format 带出去前缀的当前语言值、无痕与离线状态（紧凑分隔符，三字段摘要经 summaryFieldCount 恒允许两行））；主界面为按任务频率分组的分类入口概览，十个入口经 settingsOverviewGroups 分为观看/播放（外观、播放、手势与触控、字幕、屏幕与后台）、媒体库（媒体库、高级设置、软件更新）与其他（关于与数据、帮助与功能说明）三组，每组以 labelMedium textTertiary 组标题（上间距 AppSpacing.sectionGap 24dp）加分隔 12dp 的单张无描边 SettingsCard 圆角容器渲染（key = overview-group-{group}、contentType = settings-category-group），组内行间以 1dp borderSubtle HorizontalDivider 分隔；每行复用 SettingsEntryRow（s24 图标、inlineGap、s20 RTL 镜像箭头、56dp 最小高度与摘要 maxLines 规则，透传 menuRowPaddingHorizontal 与 menuRowMinHeight token）；概览与各二级页的返回由 PredictiveBackHandler(enabled = page != OVERVIEW) 在返回手势完成后调用 returnToOverview()，保留原有返回优先级；根焦点状态写入非快照 RootFocusHolder 仅由 LifecycleResumeEffect 读取，避免焦点变化触发整页重组，显示图标、bodyLarge 标题与 bodySmall textTertiary 当前值摘要（常规单行省略、字体倍率 ≥1.3× 或字段数 ≥3 经 settingsSummaryMaxLines 允许两行，复数汇总使用 plurals）；AnimatedContent 内容内入口点击经 currentPage 守卫的 navigateTo 导航，旧页面转场期间不会覆盖当前页；Scaffold 设置页面 paneTitle 并显式 contentWindowInsets = WindowInsets.safeDrawing 避让显示开孔；关闭跟随系统前经 themeToPersistOnFollowSystemChange 把当前生效主题保存为显式主题，避免系统换深浅后跳回旧主题；播放页倍速范围、手势页双击步长、字幕页字幕大小/背景、高级设置续播回退的选项组标题到 ChoiceChip 间距统一为 AppSpacing.sectionHeaderGap；倍速生效范围与双击步长以 BoxWithConstraints + Row/Column + weight(1f)/fillMaxWidth ChoiceChip 等宽分段（倍速经 shouldStackSpeedScopeChips、双击经 doubleTapStepColumns 在窄宽 <300dp 或字体倍率 ≥1.3× 时降列防止截断）；外观页顶部为主题模式三段选择（AppearanceModeSection：跟随系统/浅色/深色等宽 ChoiceChip，浅色固定 Zinc Light、深色固定 Zinc Dark 并关闭跟随，跟随系统开启 followSystemTheme 并保留基础主题），下方主题卡位于独立 SettingsCard 内并以 SettingLabel 标题与说明按可用宽度与字体倍率自适应（大字号单列）展示 Zinc 浅色/深色预览卡（仅作快捷切换入口、不绘制独立选中态，点击映射到对应浅/深三段模式；旧存储主题显示旧主题提示），其余主题留在枚举与调色板中；各二级页选项卡片统一使用无描边 SettingsCard 与 16dp 横向卡片内边距，开关组卡片使用 16dp 横向 / 4dp 纵向内边距；外观/播放/手势/字幕/屏幕与后台/媒体库/高级设置/软件更新/关于与数据/帮助与功能说明页的选项组均带 selectableGroup 与区块描述语义；概览与二级页处于 rememberSaveableStateHolder 的 SaveableStateProvider(currentPage.name) 内，按 page 保存各自 rememberLazyListState 使离开后重新进入保留滚动位置；内边距保留顶部与横向、底部经 LazyColumn contentPadding 叠加使列表可滚到系统栏后；LazyColumn 二级页卡片间使用 AppSpacing.blockGap 留白而概览分组由组标题上间距 AppSpacing.sectionGap 24dp 分层，每个 item 声明稳定 contentType；播放页的自动下一集与常驻标题两个开关合于同一 SettingsCard 并以 HorizontalDivider 分隔；高级设置页语言卡以 titleMedium textPrimary 的 SettingsGroupHeading 明确分为「界面语言 / Interface language」与「媒体轨道语言 / Media track language」两个一级分组（界面语言组由 AppLanguageSection 仅渲染一条说明与选项芯片，不重复渲染「应用语言」标题，应用语言名称仅作读屏组名；首选音轨/字幕语言位于媒体轨道语言组），切换应用语言时刷新更新通知本地化、播放与录屏通知渠道、桌面挂件并调用 HomeViewModel.notifyAppLanguageChanged() 后在 Activity 重建前生效；续播回退与长按倍速卡以 borderSubtle HorizontalDivider 分层，长按倍速直接铺陈于 SettingsCard 表面不再嵌套子卡；通知权限状态行经 FlowRow 在窄屏与大字号下自动换行避免按钮挤压状态文案；备份导出/导入结果不在页内常驻，由 ViewModel 一次性事件经 Snackbar 展示；内容区以 widthIn(max = 840dp) 居中替代根级 BoxWithConstraints；全部 Compose 文案经 stringResource 读取。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */


package com.liyifan.oneframe.ui.settings
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.calculateEndPadding

import android.content.Context
import android.content.Intent
import android.provider.Settings as AndroidSettings
import androidx.core.app.NotificationManagerCompat
import androidx.compose.material3.Text

import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppIconSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.activity.compose.PredictiveBackHandler
import kotlinx.coroutines.launch
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.selection.selectableGroup
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.collect
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.BuildConfig
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.AppIconStyle
import com.liyifan.oneframe.domain.AppLanguage
import com.liyifan.oneframe.domain.AppSettings
import com.liyifan.oneframe.domain.AppThemeId
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.domain.FontScalePolicy
import com.liyifan.oneframe.domain.PlayerOrientationOption
import com.liyifan.oneframe.domain.SettingsCodec
import com.liyifan.oneframe.domain.SpeedApplyScope
import com.liyifan.oneframe.domain.StartupThemePolicy
import com.liyifan.oneframe.domain.TagSummary
import com.liyifan.oneframe.domain.SubtitleBackground
import com.liyifan.oneframe.domain.SubtitlePosition
import com.liyifan.oneframe.domain.SubtitleSize
import com.liyifan.oneframe.domain.SubtitleStylePolicy
import com.liyifan.oneframe.domain.SubtitleTextColor
import com.liyifan.oneframe.ui.home.HomeViewModel
import com.liyifan.oneframe.ui.player.PipModeState
import com.liyifan.oneframe.ui.player.launchAppInitiatedExternalActivity
import com.liyifan.oneframe.ui.player.markAppInitiatedExternalIntent
import com.liyifan.oneframe.ui.player.shouldStackSpeedScopeChips
import com.liyifan.oneframe.ui.components.AppFocusIconButton
import com.liyifan.oneframe.ui.components.AppOutlinedTextField
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppSecondaryButton
import com.liyifan.oneframe.ui.components.AppSnackbarHost
import com.liyifan.oneframe.ui.components.AppTopBar
import com.liyifan.oneframe.ui.components.ChoiceChip
import com.liyifan.oneframe.ui.components.EmptyState
import com.liyifan.oneframe.ui.components.LocalThumbnailStore
import com.liyifan.oneframe.ui.components.SectionHeader
import com.liyifan.oneframe.ui.components.initialFocusGroup
import com.liyifan.oneframe.ui.components.moveFocusOrClear
import com.liyifan.oneframe.ui.components.rememberInitialScreenFocusRequester
import com.liyifan.oneframe.ui.components.requestFocusBestEffort
import com.liyifan.oneframe.ui.components.rememberTelevisionDevice
import com.liyifan.oneframe.ui.components.rememberTelevisionOrKeyboardInput
import com.liyifan.oneframe.ui.components.requestFocusVerified
import com.liyifan.oneframe.ui.findActivity
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.AppLayout
import com.liyifan.oneframe.ui.theme.AppSettingsLayout
import com.liyifan.oneframe.ui.theme.MotionDuration
import com.liyifan.oneframe.ui.theme.MotionEasing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.tabular
import com.liyifan.oneframe.ui.update.LocalUpdateManager
import com.liyifan.oneframe.ui.update.UpdateSettingsCard
import com.liyifan.oneframe.ui.update.rememberUpdateUiState
import com.liyifan.oneframe.ui.update.updateSettingsCardHasFocusableAction
import com.liyifan.oneframe.system.AppIconApplyResult
import com.liyifan.oneframe.system.AppIconManager
import com.liyifan.oneframe.playback.ensurePlaybackNotificationChannel
import com.liyifan.oneframe.recording.ensureRecordingNotificationChannel
import com.liyifan.oneframe.update.UpdateManager
import com.liyifan.oneframe.widget.ContinueWatchingWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    onAboutClick: () -> Unit = {},
    onTagsClick: () -> Unit = {},
    onHiddenClick: () -> Unit = {},
) {
    val repository = LocalAppSettingsRepository.current
    val mediaRepository = LocalMediaRepository.current
    val updateManager = LocalUpdateManager.current
    val thumbnailStore = LocalThumbnailStore.current
    val context = LocalContext.current
    val settings by repository.settings.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val tagSummariesFlow = remember(mediaRepository) {
        mediaRepository?.tags?.observeSummaries() ?: flowOf<List<TagSummary>>(emptyList())
    }
    val tagSummaries by tagSummariesFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val tagCount = if (mediaRepository != null) tagSummaries.size else null
    val hiddenCountFlow = remember(mediaRepository) {
        mediaRepository?.observeHiddenCount() ?: flowOf(0)
    }
    val observedHiddenCount by hiddenCountFlow.collectAsStateWithLifecycle(initialValue = 0)
    val hiddenCount = if (mediaRepository != null) observedHiddenCount else null
    var syncedOfflineMode by remember { mutableStateOf(settings.offlineMode) }
    LaunchedEffect(settings.offlineMode) {
        if (settings.offlineMode == syncedOfflineMode) return@LaunchedEffect
        syncedOfflineMode = settings.offlineMode
        updateManager?.setOfflineMode(settings.offlineMode)
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val appIconFailedMessage = stringResource(R.string.settings_app_icon_apply_failed)
    val appIconCoordinator = remember(context, repository) {
        AppIconStyleApply.get(context.applicationContext) { rollbackStyle ->
            repository.setAppIconStyle(rollbackStyle)
        }
    }
    val appIconState by appIconCoordinator.state.collectAsStateWithLifecycle()
    var lastAppliedIconStyle by remember { mutableStateOf(settings.appIconStyle) }
    var appIconApplying by remember { mutableStateOf(false) }
    var handledAppIconFailureRevision by rememberSaveable { mutableStateOf(0L) }
    LaunchedEffect(appIconState.applying) {
        if (appIconState.applying) {
            appIconApplying = true
        } else {
            appIconApplying = false
        }
    }
    LaunchedEffect(settings.appIconStyle, appIconState.appliedStyle) {
        val requested = settings.appIconStyle
        if (appIconState.appliedStyle == requested) {
            lastAppliedIconStyle = requested
        }
    }
    LaunchedEffect(appIconState.failureRevision) {
        val revision = appIconState.failureRevision
        if (revision == 0L || revision == handledAppIconFailureRevision) return@LaunchedEffect
        handledAppIconFailureRevision = revision
        appIconApplying = false
        val rollbackStyle = appIconState.rollbackStyle
        if (rollbackStyle != null) {
            lastAppliedIconStyle = rollbackStyle
            repository.setAppIconStyle(lastAppliedIconStyle)
        }
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(appIconFailedMessage)
        }
    }
    LaunchedEffect(settings.appIconStyle) {
        appIconCoordinator.requestApply(settings.appIconStyle)
    }
    val backupControls = rememberSettingsBackupControls(
        repository = repository,
        mediaRepository = mediaRepository,
        snackbarHostState = snackbarHostState,
    )
    val thumbnailCacheControls = rememberThumbnailCacheControls(
        thumbnailStore = thumbnailStore,
        snackbarHostState = snackbarHostState,
    )
    val libraryStatsState = rememberLibraryStatsState(mediaRepository = mediaRepository)
    val missingMediaControls = rememberMissingMediaControls(
        mediaRepository = mediaRepository,
        snackbarHostState = snackbarHostState,
    )
    val resetControls = rememberSettingsResetControls(
        repository = repository,
        snackbarHostState = snackbarHostState,
    )
    val notificationManager = remember(context) {
        NotificationManagerCompat.from(context.applicationContext)
    }
    var notificationsEnabled by remember(notificationManager) {
        mutableStateOf(notificationManager.areNotificationsEnabled())
    }
    LifecycleResumeEffect(notificationManager) {
        notificationsEnabled = notificationManager.areNotificationsEnabled()
        onPauseOrDispose {}
    }
    val openNotificationSettings: () -> Unit = {
        val appContext = context.applicationContext
        val intent = markAppInitiatedExternalIntent(
            Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(AndroidSettings.EXTRA_APP_PACKAGE, appContext.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
        val opened = launchAppInitiatedExternalActivity(suppressPause = false) {
            appContext.startActivity(intent)
        }
        if (!opened) {
            val fallbackIntent = markAppInitiatedExternalIntent(
                Intent(
                    AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    android.net.Uri.parse("package:${appContext.packageName}"),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            val fallbackOpened = launchAppInitiatedExternalActivity(suppressPause = false) {
                appContext.startActivity(fallbackIntent)
            }
            if (!fallbackOpened) {
                PipModeState.clearAppInitiatedActivityLaunch()
            }
        }
    }

    SettingsScreen(
        settings = settings,
        systemDark = systemDark,
        onBack = onBack,
        onThemeSelect = repository::setTheme,
        onFollowSystemThemeChange = { enabled ->
            val themeToSave = themeToPersistOnFollowSystemChange(
                currentTheme = settings.themeId,
                currentlyFollowing = settings.followSystemTheme,
                nextFollowing = enabled,
                systemDark = systemDark,
            )
            if (themeToSave != null) {
                repository.setTheme(themeToSave)
            }
            repository.setFollowSystemTheme(enabled)
        },
        onFontScaleSelect = repository::setFontScale,
        onAppIconStyleSelect = repository::setAppIconStyle,
        onDoubleTapStepSelect = repository::setDoubleTapStepMs,
        onGestureHorizontalSeekChange = repository::setGestureHorizontalSeekEnabled,
        onGestureDoubleTapSeekChange = repository::setGestureDoubleTapSeekEnabled,
        onGestureLongPressSpeedChange = repository::setGestureLongPressSpeedEnabled,
        onHapticsEnabledChange = repository::setHapticsEnabled,
        onResumeRewindSecondsSelect = repository::setResumeRewindSeconds,
        onLongPressSpeedChange = repository::setLongPressSpeed,
        onSpeedScopeSelect = repository::setSpeedScope,
        onPlayerOrientationSelect = repository::setPlayerOrientation,
        onPreferredAudioLanguageSelect = repository::setPreferredAudioLanguage,
        onPreferredSubtitleLanguageSelect = repository::setPreferredSubtitleLanguage,
        onAppLanguageSelect = repository::setAppLanguage,
        onKeepScreenOnChange = repository::setKeepScreenOnVideo,
        onBackgroundPlaybackChange = repository::setBackgroundPlayback,
        onIncognitoPlaybackChange = repository::setIncognitoPlayback,
        onAutoPipEnabledChange = repository::setAutoPipEnabled,
        onAutoPlayNextChange = repository::setAutoPlayNext,
        onPersistentPlayerChromeChange = repository::setPersistentPlayerChrome,
        onAbRepeatEnabledChange = repository::setAbRepeatEnabled,
        onSubtitleSizeSelect = repository::setSubtitleSize,
        onSubtitlePositionSelect = repository::setSubtitlePosition,
        onSubtitleBackgroundSelect = repository::setSubtitleBackground,
        onSubtitleTextColorSelect = repository::setSubtitleTextColor,
        onOfflineModeChange = { enabled ->
            repository.setOfflineMode(enabled)
        },
        updateManager = updateManager,
        onTagsClick = onTagsClick,
        tagCount = tagCount,
        onHiddenClick = onHiddenClick,
        hiddenCount = hiddenCount,
        onAboutClick = onAboutClick,
        onExportSettings = backupControls.onExportSettings,
        onImportSettings = backupControls.onImportSettings,
        libraryBackupEnabled = backupControls.libraryBackupEnabled,
        onExportLibrary = backupControls.onExportLibrary,
        onImportLibrary = backupControls.onImportLibrary,
        pendingBackupImport = backupControls.pendingImport,
        backupImportInProgress = backupControls.importInProgress,
        onConfirmPendingBackupImport = backupControls.onConfirmPendingImport,
        onDismissPendingBackupImport = backupControls.onDismissPendingImport,
        settingsBackupBusy = backupControls.settingsBusy,
        libraryBackupBusy = backupControls.libraryBusy,
        settingsBackupOperation = backupControls.settingsOperation,
        libraryBackupOperation = backupControls.libraryOperation,
        thumbnailCacheState = thumbnailCacheControls.state,
        onClearThumbnailCache = thumbnailCacheControls.onClear,
        onRetryThumbnailCache = thumbnailCacheControls.onRetry,
        libraryStatsState = libraryStatsState,
        missingMediaControls = missingMediaControls,
        resetControls = resetControls,
        notificationsEnabled = notificationsEnabled,
        onOpenNotificationSettings = openNotificationSettings,
        appIconApplying = appIconApplying,
        snackbarHostState = snackbarHostState,
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalComposeUiApi::class)
@Composable
private fun SettingsScreen(
    settings: AppSettings,
    systemDark: Boolean,
    onBack: () -> Unit,
    onThemeSelect: (AppThemeId) -> Unit,
    onFollowSystemThemeChange: (Boolean) -> Unit,
    onFontScaleSelect: (Float) -> Unit,
    onAppIconStyleSelect: (AppIconStyle) -> Unit,
    onDoubleTapStepSelect: (Long) -> Unit,
    onGestureHorizontalSeekChange: (Boolean) -> Unit,
    onGestureDoubleTapSeekChange: (Boolean) -> Unit,
    onGestureLongPressSpeedChange: (Boolean) -> Unit,
    onHapticsEnabledChange: (Boolean) -> Unit,
    onResumeRewindSecondsSelect: (Int) -> Unit,
    onLongPressSpeedChange: (Float) -> Unit,
    onSpeedScopeSelect: (SpeedApplyScope) -> Unit,
    onPlayerOrientationSelect: (PlayerOrientationOption) -> Unit,
    onPreferredAudioLanguageSelect: (String) -> Unit,
    onPreferredSubtitleLanguageSelect: (String) -> Unit,
    onAppLanguageSelect: (AppLanguage) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onBackgroundPlaybackChange: (Boolean) -> Unit,
    onIncognitoPlaybackChange: (Boolean) -> Unit,
    onAutoPipEnabledChange: (Boolean) -> Unit,
    onAutoPlayNextChange: (Boolean) -> Unit,
    onPersistentPlayerChromeChange: (Boolean) -> Unit,
    onAbRepeatEnabledChange: (Boolean) -> Unit,
    onSubtitleSizeSelect: (SubtitleSize) -> Unit,
    onSubtitlePositionSelect: (SubtitlePosition) -> Unit,
    onSubtitleBackgroundSelect: (SubtitleBackground) -> Unit,
    onSubtitleTextColorSelect: (SubtitleTextColor) -> Unit,
    onOfflineModeChange: (Boolean) -> Unit,
    updateManager: UpdateManager?,
    onTagsClick: () -> Unit,
    tagCount: Int?,
    onHiddenClick: () -> Unit,
    hiddenCount: Int?,
    onAboutClick: () -> Unit,
    onExportSettings: () -> Unit,
    onImportSettings: () -> Unit,
    libraryBackupEnabled: Boolean,
    onExportLibrary: () -> Unit,
    onImportLibrary: () -> Unit,
    pendingBackupImport: PendingBackupImport?,
    backupImportInProgress: Boolean,
    onConfirmPendingBackupImport: () -> Unit,
    onDismissPendingBackupImport: () -> Unit,
    settingsBackupBusy: Boolean,
    libraryBackupBusy: Boolean,
    settingsBackupOperation: SettingsBackupOperation?,
    libraryBackupOperation: SettingsBackupOperation?,
    thumbnailCacheState: ThumbnailCacheUiState,
    onClearThumbnailCache: () -> Unit,
    onRetryThumbnailCache: () -> Unit,
    libraryStatsState: LibraryStatsUiState?,
    missingMediaControls: MissingMediaControls?,
    resetControls: SettingsResetControls,
    notificationsEnabled: Boolean,
    onOpenNotificationSettings: () -> Unit,
    appIconApplying: Boolean,
    snackbarHostState: SnackbarHostState,
) {
    var page by rememberSaveable { mutableStateOf(SettingsPage.OVERVIEW) }
    var lastOpenedPage by rememberSaveable { mutableStateOf<SettingsPage?>(null) }
    val televisionDevice = rememberTelevisionDevice()
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    var appliedAppLanguage by remember { mutableStateOf(settings.appLanguage) }
    LaunchedEffect(settings.appLanguage) {
        if (settings.appLanguage == appliedAppLanguage) return@LaunchedEffect
        appliedAppLanguage = settings.appLanguage
        val appContext = context.applicationContext
        updateManager?.refreshLocalization()
        ensurePlaybackNotificationChannel(appContext)
        ensureRecordingNotificationChannel(appContext)
        ContinueWatchingWidgetProvider.updateAll(appContext)
        HomeViewModel.notifyAppLanguageChanged()
        activity?.recreate()
    }
    val configuration = LocalConfiguration.current
    val orientationApplicable = isPlayerOrientationApplicable(
        televisionDevice = televisionDevice,
        windowWidthDp = configuration.screenWidthDp.toFloat(),
        windowHeightDp = configuration.screenHeightDp.toFloat(),
        inMultiWindow = context.findActivity()?.isInMultiWindowMode == true,
    )
    val resetTriggerRequester = remember { FocusRequester() }
    val missingScanTriggerRequester = remember { FocusRequester() }
    val settingsImportTriggerRequester = remember { FocusRequester() }
    val libraryImportTriggerRequester = remember { FocusRequester() }
    val overviewFocusTarget = lastOpenedPage ?: SettingsPage.APPEARANCE
    var overviewFocusEpoch by rememberSaveable { mutableIntStateOf(0) }
    val overviewFocusRequester = rememberInitialScreenFocusRequester(
        isReady = page == SettingsPage.OVERVIEW,
        key = "$overviewFocusTarget:$overviewFocusEpoch",
    )
    val subPageFocusRequester = remember { FocusRequester() }
    val subPageFocusStates = remember { mutableStateMapOf<SettingsPage, Boolean>() }
    val subPageFocusEnabled = rememberTelevisionOrKeyboardInput()
    val currentSubPageFocusEnabled by rememberUpdatedState(subPageFocusEnabled)
    val updateState = rememberUpdateUiState(updateManager)
    val updateCardActionFocusable = updateState != null &&
        updateSettingsCardHasFocusableAction(updateState)
    var previousUpdateCardActionFocusable by remember { mutableStateOf(updateCardActionFocusable) }
    val rootFocusHolder = remember { RootFocusHolder() }
    val currentOverviewFocusRequester by rememberUpdatedState(overviewFocusRequester)
    val currentSubPageFocusRequester by rememberUpdatedState(subPageFocusRequester)
    val currentPage by rememberUpdatedState(page)
    val focusManager = LocalFocusManager.current
    val resumeFocusScope = rememberCoroutineScope()
    LifecycleResumeEffect(Unit) {
        if (currentSubPageFocusEnabled && !rootFocusHolder.hasFocus) {
            resumeFocusScope.launch {
                withFrameNanos { }
                if (!rootFocusHolder.hasFocus) {
                    val requester = if (currentPage == SettingsPage.OVERVIEW) {
                        currentOverviewFocusRequester
                    } else {
                        currentSubPageFocusRequester
                    }
                    requester.requestFocusVerified(
                        focusManager = focusManager,
                        hasFocus = { rootFocusHolder.hasFocus },
                        tag = "SettingsScreen",
                    )
                }
            }
        }
        onPauseOrDispose { }
    }
    var lastFocusedSubPage by rememberSaveable { mutableStateOf<SettingsPage?>(null) }
    LaunchedEffect(page, updateCardActionFocusable) {
        val recoveredUpdateCard = page == SettingsPage.UPDATES &&
            updateCardActionFocusable &&
            !previousUpdateCardActionFocusable
        previousUpdateCardActionFocusable = updateCardActionFocusable
        if (!currentSubPageFocusEnabled) return@LaunchedEffect
        if (page == SettingsPage.OVERVIEW) {
            lastFocusedSubPage = null
            return@LaunchedEffect
        }
        if (lastFocusedSubPage == page && !recoveredUpdateCard) return@LaunchedEffect
        val focused = subPageFocusRequester.requestFocusVerified(
            focusManager = focusManager,
            hasFocus = { subPageFocusStates[page] == true },
            tag = "SettingsScreen",
        )
        if (focused) lastFocusedSubPage = page
    }
    val returnToOverview: () -> Unit = {
        if (page != SettingsPage.OVERVIEW) {
            lastFocusedSubPage = null
            if (shouldRestoreSettingsOverviewFocus(
                    previousPage = page,
                    currentPage = SettingsPage.OVERVIEW,
                    inputEnabled = subPageFocusEnabled,
                )
            ) {
                overviewFocusEpoch += 1
            }
            page = SettingsPage.OVERVIEW
        }
    }
    val navigateTo: (from: SettingsPage, target: SettingsPage) -> Unit = { from, target ->
        if (page == from) {
            lastOpenedPage = target
            page = target
        }
    }
    val listStateHolder = rememberSaveableStateHolder()
    val rtlSign = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1
    PredictiveBackHandler(enabled = page != SettingsPage.OVERVIEW) { progress ->
        progress.collect { }
        returnToOverview()
    }
    val pageTitle = stringResource(
        when (page) {
            SettingsPage.OVERVIEW -> R.string.settings_title
            SettingsPage.APPEARANCE -> R.string.settings_section_appearance
            SettingsPage.PLAYBACK -> R.string.settings_section_playback
            SettingsPage.GESTURES -> R.string.settings_section_gestures
            SettingsPage.SUBTITLES -> R.string.settings_section_subtitles
            SettingsPage.SCREEN -> R.string.settings_section_screen_background
            SettingsPage.LIBRARY -> R.string.settings_section_library
            SettingsPage.ADVANCED -> R.string.settings_section_advanced
            SettingsPage.UPDATES -> R.string.settings_section_updates
            SettingsPage.ABOUT -> R.string.settings_section_about_data
            SettingsPage.HELP -> R.string.settings_section_help
        },
    )
    val onText = stringResource(R.string.settings_summary_on)
    val offText = stringResource(R.string.settings_summary_off)
    val effectiveTheme = StartupThemePolicy.resolve(
        storedThemeKey = settings.themeId.storageKey,
        followSystemTheme = settings.followSystemTheme,
        systemDark = systemDark,
    )
    val fontScaleLabel = stringResource(fontScaleLabelRes(FontScalePolicy.resolve(settings.fontScale)))
    val appearanceSummary = if (settings.followSystemTheme) {
        stringResource(R.string.settings_summary_follow_system_format, fontScaleLabel)
    } else {
        stringResource(
            R.string.settings_category_summary_format,
            stringResource(themeTitleRes(effectiveTheme)),
            fontScaleLabel,
        )
    }
    val playbackSummary = if (orientationApplicable) {
        stringResource(
            R.string.settings_category_summary_format,
            stringResource(playerOrientationLabelRes(settings.playerOrientation)),
            if (settings.autoPlayNext) onText else offText,
        )
    } else {
        stringResource(
            R.string.settings_summary_playback_auto_play_only_format,
            if (settings.autoPlayNext) onText else offText,
        )
    }
    val enabledGestureCount = listOf(
        settings.gestureHorizontalSeekEnabled,
        settings.gestureDoubleTapSeekEnabled,
        settings.gestureLongPressSpeedEnabled,
    ).count { it }
    val gesturesSummary = stringResource(
        R.string.settings_summary_gestures_format,
        enabledGestureCount,
        if (settings.hapticsEnabled) onText else offText,
    )
    val subtitleSize = SubtitleStylePolicy.parseSize(settings.subtitleSize.storageKey)
    val subtitlePosition = SubtitleStylePolicy.parsePosition(settings.subtitlePosition.storageKey)
    val subtitleBackground = SubtitleStylePolicy.parseBackground(settings.subtitleBackground.storageKey)
    val subtitlesSummary = stringResource(
        R.string.settings_summary_subtitles_format,
        stringResource(subtitleSizeLabelRes(subtitleSize)),
        stringResource(subtitlePositionLabelRes(subtitlePosition)),
        stringResource(subtitleBackgroundSummaryRes(subtitleBackground)),
    )
    val screenSummary = stringResource(
        R.string.settings_summary_screen_format,
        if (settings.backgroundPlayback) onText else offText,
        if (settings.autoPipEnabled) onText else offText,
    )
    val librarySummary = if (tagCount != null && hiddenCount != null) {
        pluralStringResource(
            R.plurals.settings_library_summary_format,
            tagCount,
            tagCount,
            hiddenCount,
        )
    } else {
        stringResource(R.string.settings_library_summary_unavailable)
    }
    val advancedSummary = stringResource(
        R.string.settings_summary_advanced_format,
        stringResource(appLanguageLabelRes(settings.appLanguage)),
        if (settings.incognitoPlayback) onText else offText,
        if (settings.offlineMode) onText else offText,
    )
    val updatesSummary = stringResource(
        if (settings.offlineMode) {
            R.string.settings_summary_updates_offline
        } else {
            R.string.settings_summary_updates_online
        },
    )
    val aboutSummary = stringResource(
        R.string.settings_summary_about_format,
        BuildConfig.VERSION_NAME,
    )
    val overviewCategoryItems = overviewCategories(
        includeUpdates = updateManager != null,
        appearanceSummary = appearanceSummary,
        playbackSummary = playbackSummary,
        gesturesSummary = gesturesSummary,
        subtitlesSummary = subtitlesSummary,
        screenSummary = screenSummary,
        librarySummary = librarySummary,
        advancedSummary = advancedSummary,
        updatesSummary = updatesSummary,
        aboutSummary = aboutSummary,
    )
    val overviewSearchEntries = remember(overviewCategoryItems) {
        overviewCategoryItems.map { category ->
            SettingsOverviewSearchEntry(
                page = category.page,
                title = category.title,
                summary = category.subtitle,
                keywords = category.keywords,
            )
        }
    }
    var overviewSearchQuery by rememberSaveable { mutableStateOf("") }
    val overviewSearchFocusRequester = remember { FocusRequester() }
    val overviewSearchFocusScope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current
    val clearOverviewSearch: () -> Unit = {
        overviewSearchQuery = ""
        if (subPageFocusEnabled) {
            overviewSearchFocusScope.launch {
                if (!overviewSearchFocusRequester.requestFocusBestEffort()) {
                    focusManager.moveFocusOrClear()
                }
            }
        } else {
            focusManager.clearFocus()
            keyboardController?.hide()
        }
    }
    val onAppearanceModeSelect: (AppearanceMode) -> Unit = { mode ->
        when (mode) {
            AppearanceMode.SYSTEM -> {
                if (!settings.followSystemTheme) {
                    onFollowSystemThemeChange(true)
                }
            }
            AppearanceMode.LIGHT, AppearanceMode.DARK -> {
                val wasFollowing = settings.followSystemTheme
                if (wasFollowing) {
                    onFollowSystemThemeChange(false)
                }
                val targetTheme = appearanceModeTargetThemeId(mode)
                if (targetTheme != null && (wasFollowing || settings.themeId != targetTheme)) {
                    onThemeSelect(targetTheme)
                }
            }
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .onFocusChanged { rootFocusHolder.hasFocus = it.hasFocus },
    ) {
        Scaffold(
            modifier = Modifier.semantics { paneTitle = pageTitle },
            containerColor = appColors.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                AppTopBar(
                    title = pageTitle,
                    onBack = {
                        if (page == SettingsPage.OVERVIEW) onBack() else returnToOverview()
                    },
                )
            },
            snackbarHost = { AppSnackbarHost(hostState = snackbarHostState) },
        ) { padding ->
            val layoutDirection = LocalLayoutDirection.current
            val bottomInset = padding.calculateBottomPadding()
            AnimatedContent(
                targetState = page,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = padding.calculateStartPadding(layoutDirection),
                        end = padding.calculateEndPadding(layoutDirection),
                        top = padding.calculateTopPadding(),
                    ),
                transitionSpec = {
                    val forward = targetState.ordinal > initialState.ordinal
                    val direction = (if (forward) 1 else -1) * rtlSign
                    (
                        fadeIn(tween(MotionDuration.Comfortable, easing = MotionEasing.Emphasized)) +
                            slideInHorizontally(
                                tween(MotionDuration.Entrance, easing = MotionEasing.Emphasized),
                            ) { width -> direction * width / 10 }
                        ).togetherWith(
                        fadeOut(tween(MotionDuration.Fast, easing = MotionEasing.Emphasized)) +
                            slideOutHorizontally(
                                tween(MotionDuration.Fast, easing = MotionEasing.Emphasized),
                            ) { width -> -direction * width / 20 },
                    )
                },
                label = "settings-page-transition",
            ) { currentPage ->
            listStateHolder.SaveableStateProvider(currentPage.name) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                val listState = rememberLazyListState()
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxHeight()
                        .widthIn(max = ScreenLayoutPolicy.WIDE_CONTENT_MAX_WIDTH_DP.dp)
                        .fillMaxWidth()
                        .focusRestorer(),
                    contentPadding = PaddingValues(
                        start = AppLayout.screenHorizontal,
                        end = AppLayout.screenHorizontal,
                        top = AppLayout.topBarDividerGap,
                        bottom = AppLayout.screenBottom + bottomInset,
                    ),
                    verticalArrangement = Arrangement.spacedBy(
                        if (currentPage == SettingsPage.OVERVIEW) Spacing.none else AppSpacing.blockGap,
                    ),
                ) {
                    when (currentPage) {
                        SettingsPage.OVERVIEW -> {
                            item(
                                key = "overview-search",
                                contentType = "settings-overview-search",
                            ) {
                                SettingsOverviewSearchField(
                                    query = overviewSearchQuery,
                                    onQueryChange = { overviewSearchQuery = it },
                                    focusRequester = overviewSearchFocusRequester,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            val categories = overviewCategoryItems.associateBy { it.page }
                            val groupSpecs = filterSettingsOverviewGroups(
                                groups = settingsOverviewGroups(includeUpdates = updateManager != null),
                                entries = overviewSearchEntries,
                                query = overviewSearchQuery,
                            )
                            if (overviewSearchQuery.isNotEmpty()) {
                                val resultCount = groupSpecs.sumOf { it.pages.size }
                                item(
                                    key = "overview-search-count",
                                    contentType = "settings-overview-search-count",
                                ) {
                                    Text(
                                        text = pluralStringResource(
                                            R.plurals.settings_search_result_count_format,
                                            resultCount,
                                            resultCount,
                                        ),
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        color = appColors.textTertiary,
                                        modifier = Modifier
                                            .padding(top = Spacing.s8)
                                            .semantics { liveRegion = LiveRegionMode.Polite },
                                    )
                                }
                            }
                            if (groupSpecs.isEmpty()) {
                                item(
                                    key = "overview-search-empty",
                                    contentType = "settings-overview-empty",
                                ) {
                                    EmptyState(
                                        icon = AppIcons.SearchOff,
                                        title = stringResource(R.string.settings_search_empty_title),
                                        description = stringResource(
                                            R.string.settings_search_empty_description,
                                            overviewSearchQuery.trim(),
                                        ),
                                        modifier = Modifier.padding(top = AppSpacing.blockGap),
                                        action = {
                                            AppPrimaryButton(
                                                text = stringResource(R.string.settings_search_clear_action),
                                                onClick = clearOverviewSearch,
                                            )
                                        },
                                    )
                                }
                            }
                            groupSpecs.forEach { groupSpec ->
                                item(
                                    key = "overview-group-${groupSpec.group.name}",
                                    contentType = "settings-category-group",
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = AppSpacing.sectionGap),
                                    ) {
                                        Text(
                                            text = stringResource(overviewGroupTitleRes(groupSpec.group)),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = appColors.textTertiary,
                                            modifier = Modifier.semantics { heading() },
                                        )
                                        Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
                                        SettingsCard(contentPadding = PaddingValues(Spacing.none)) {
                                            groupSpec.pages.forEachIndexed { index, page ->
                                                if (index > 0) {
                                                    HorizontalDivider(color = appColors.borderSubtle)
                                                }
                                                val category = categories.getValue(page)
                                                SettingsEntryRow(
                                                    icon = category.icon,
                                                    title = category.title,
                                                    subtitle = category.subtitle,
                                                    trailingCount = null,
                                                    onClick = { navigateTo(currentPage, category.page) },
                                                    horizontalPadding = AppSettingsLayout.menuRowPaddingHorizontal,
                                                    summaryFieldCount = if (category.page == SettingsPage.ADVANCED) {
                                                        SETTINGS_MULTI_FIELD_SUMMARY_MIN_FIELDS
                                                    } else {
                                                        1
                                                    },
                                                    modifier = Modifier
                                                        .heightIn(min = AppSettingsLayout.menuRowMinHeight)
                                                        .then(
                                                            if (overviewFocusTarget == category.page) {
                                                                Modifier.focusRequester(overviewFocusRequester)
                                                            } else {
                                                                Modifier
                                                            },
                                                        ),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        SettingsPage.APPEARANCE -> {
                            item(key = "appearance-mode-card", contentType = "settings-options-card") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { subPageFocusStates[currentPage] = it.hasFocus }
                                        .initialFocusGroup(subPageFocusRequester),
                                ) {
                                    SettingsCard {
                                        AppearanceModeSection(
                                            selectedMode = appearanceModeFor(
                                                themeId = settings.themeId,
                                                followSystemTheme = settings.followSystemTheme,
                                            ),
                                            onModeSelect = onAppearanceModeSelect,
                                        )
                                    }
                                }
                            }
                            item(key = "theme-grid", contentType = "settings-theme-grid") {
                                val effectiveTheme = StartupThemePolicy.resolve(
                                    storedThemeKey = settings.themeId.storageKey,
                                    followSystemTheme = settings.followSystemTheme,
                                    systemDark = systemDark,
                                )
                                SettingsCard {
                                    ThemeGrid(
                                        effectiveTheme = effectiveTheme,
                                        onThemeSelect = { chosen ->
                                            appearanceModeForPreviewCard(chosen)?.let(onAppearanceModeSelect)
                                        },
                                    )
                                }
                            }
                            item(key = "font-scale", contentType = "settings-options-card") {
                                SettingsCard {
                                    FontScaleSection(
                                        selectedScale = settings.fontScale,
                                        onFontScaleSelect = onFontScaleSelect,
                                    )
                                }
                            }
                            item(key = "app-icon", contentType = "settings-options-card") {
                                SettingsCard {
                                    AppIconStyleSection(
                                        selectedStyle = settings.appIconStyle,
                                        onSelect = onAppIconStyleSelect,
                                        applying = appIconApplying,
                                    )
                                }
                            }
                        }

                        SettingsPage.PLAYBACK -> {
                            if (orientationApplicable) {
                                item(key = "player-orientation", contentType = "settings-options-card") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .onFocusChanged { subPageFocusStates[currentPage] = it.hasFocus }
                                            .initialFocusGroup(subPageFocusRequester),
                                    ) {
                                        SettingsCard {
                                            PlayerOrientationSection(
                                                selectedOption = settings.playerOrientation,
                                                onOrientationSelect = onPlayerOrientationSelect,
                                            )
                                        }
                                    }
                                }
                            }
                            item(key = "speed-scope-card", contentType = "settings-options-card") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (!orientationApplicable) {
                                                Modifier
                                                    .onFocusChanged { subPageFocusStates[currentPage] = it.hasFocus }
                                                    .initialFocusGroup(subPageFocusRequester)
                                            } else {
                                                Modifier
                                            },
                                        ),
                                ) {
                                    SettingsCard {
                                        val speedScopeTitle = stringResource(R.string.settings_speed_scope_title)
                                        val speedScopeOptionSubtitle = stringResource(
                                            if (settings.speedScope == SpeedApplyScope.CURRENT_MEDIA) {
                                                R.string.settings_speed_scope_current_subtitle
                                            } else {
                                                R.string.settings_speed_scope_global_subtitle
                                            },
                                        )
                                        SettingLabel(
                                            title = speedScopeTitle,
                                            subtitle = speedScopeOptionSubtitle,
                                        )
                                        Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
                                        BoxWithConstraints(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .selectableGroup()
                                                .semantics { contentDescription = speedScopeTitle },
                                        ) {
                                            val stackScopeChips = shouldStackSpeedScopeChips(
                                                availableWidthDp = maxWidth.value,
                                                fontScale = LocalDensity.current.fontScale,
                                            )
                                            val options = listOf(
                                                SpeedApplyScope.CURRENT_MEDIA to R.string.settings_speed_scope_current,
                                                SpeedApplyScope.REMEMBER_GLOBALLY to R.string.settings_speed_scope_global,
                                            )
                                            if (stackScopeChips) {
                                                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.controlGap)) {
                                                    options.forEach { (scope, labelRes) ->
                                                        val optionLabel = stringResource(labelRes)
                                                        val optionDescription = stringResource(
                                                            R.string.settings_option_content_description_format,
                                                            speedScopeTitle,
                                                            optionLabel,
                                                        )
                                                        ChoiceChip(
                                                            text = optionLabel,
                                                            selected = settings.speedScope == scope,
                                                            onClick = { onSpeedScopeSelect(scope) },
                                                            shape = MaterialTheme.shapes.small,
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .semantics { contentDescription = optionDescription },
                                                        )
                                                    }
                                                }
                                            } else {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
                                                ) {
                                                    options.forEach { (scope, labelRes) ->
                                                        val optionLabel = stringResource(labelRes)
                                                        val optionDescription = stringResource(
                                                            R.string.settings_option_content_description_format,
                                                            speedScopeTitle,
                                                            optionLabel,
                                                        )
                                                        ChoiceChip(
                                                            text = optionLabel,
                                                            selected = settings.speedScope == scope,
                                                            onClick = { onSpeedScopeSelect(scope) },
                                                            shape = MaterialTheme.shapes.small,
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .semantics { contentDescription = optionDescription },
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            item(key = "playback-switches-card", contentType = "settings-switch-card") {
                                SettingsCard(contentPadding = PaddingValues(horizontal = Spacing.s16, vertical = Spacing.s4)) {
                                    SwitchRow(
                                        title = stringResource(R.string.settings_auto_play_next_title),
                                        subtitle = stringResource(R.string.settings_auto_play_next_subtitle),
                                        checked = settings.autoPlayNext,
                                        onCheckedChange = onAutoPlayNextChange,
                                    )
                                    HorizontalDivider(color = appColors.borderSubtle)
                                    SwitchRow(
                                        title = stringResource(R.string.settings_persistent_chrome_title),
                                        subtitle = stringResource(R.string.settings_persistent_chrome_subtitle),
                                        checked = settings.persistentPlayerChrome,
                                        onCheckedChange = onPersistentPlayerChromeChange,
                                    )
                                }
                            }
                        }

                        SettingsPage.GESTURES -> {
                            item(key = "gestures-card", contentType = "settings-options-card") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { subPageFocusStates[currentPage] = it.hasFocus }
                                        .initialFocusGroup(subPageFocusRequester),
                                ) {
                                SettingsCard {
                                    Column {
                                        val doubleTapTitle = stringResource(R.string.settings_double_tap_title)
                                        SettingLabel(
                                            title = doubleTapTitle,
                                            subtitle = stringResource(R.string.settings_double_tap_subtitle),
                                        )
                                        Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
                                        BoxWithConstraints(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .selectableGroup()
                                                .semantics { contentDescription = doubleTapTitle },
                                        ) {
                                            val columns = doubleTapStepColumns(
                                                availableWidthDp = maxWidth.value,
                                                fontScale = LocalDensity.current.fontScale,
                                            )
                                            val steps = SettingsCodec.DOUBLE_TAP_STEPS_MS
                                            if (columns >= steps.size) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
                                                ) {
                                                    steps.forEach { stepMs ->
                                                        ChoiceChip(
                                                            text = stringResource(R.string.settings_seconds_format, (stepMs / 1000).toInt()),
                                                            selected = settings.doubleTapSeekStepMs == stepMs,
                                                            onClick = { onDoubleTapStepSelect(stepMs) },
                                                            shape = MaterialTheme.shapes.small,
                                                            modifier = Modifier.weight(1f),
                                                        )
                                                    }
                                                }
                                            } else {
                                                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.controlGap)) {
                                                    steps.chunked(columns).forEach { rowSteps ->
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
                                                        ) {
                                                            rowSteps.forEach { stepMs ->
                                                                ChoiceChip(
                                                                    text = stringResource(R.string.settings_seconds_format, (stepMs / 1000).toInt()),
                                                                    selected = settings.doubleTapSeekStepMs == stepMs,
                                                                    onClick = { onDoubleTapStepSelect(stepMs) },
                                                                    shape = MaterialTheme.shapes.small,
                                                                    modifier = Modifier.weight(1f),
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(Spacing.s12))
                                        HorizontalDivider(color = appColors.borderSubtle)
                                        Spacer(Modifier.height(Spacing.s12))
                                        PlayerGestureSettingsSection(
                                            horizontalSeekEnabled = settings.gestureHorizontalSeekEnabled,
                                            doubleTapSeekEnabled = settings.gestureDoubleTapSeekEnabled,
                                            longPressSpeedEnabled = settings.gestureLongPressSpeedEnabled,
                                            hapticsEnabled = settings.hapticsEnabled,
                                            onHorizontalSeekChange = onGestureHorizontalSeekChange,
                                            onDoubleTapSeekChange = onGestureDoubleTapSeekChange,
                                            onLongPressSpeedChange = onGestureLongPressSpeedChange,
                                            onHapticsChange = onHapticsEnabledChange,
                                        )
                                    }
                                }
                                }
                            }
                        }

                        SettingsPage.SUBTITLES -> {
                            item(key = "subtitle-card", contentType = "settings-options-card") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { subPageFocusStates[currentPage] = it.hasFocus }
                                        .initialFocusGroup(subPageFocusRequester),
                                ) {
                                SettingsCard {
                                    SubtitlePreviewSection(
                                        size = settings.subtitleSize,
                                        position = settings.subtitlePosition,
                                        background = settings.subtitleBackground,
                                        textColor = settings.subtitleTextColor,
                                    )
                                    Spacer(Modifier.height(Spacing.s12))
                                    val subtitleSizeTitle = stringResource(R.string.settings_subtitle_size_title)
                                    SettingLabel(
                                        title = subtitleSizeTitle,
                                        subtitle = stringResource(R.string.settings_subtitle_size_subtitle),
                                    )
                                    Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
                                    FlowRow(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .selectableGroup()
                                            .semantics { contentDescription = subtitleSizeTitle },
                                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
                                        verticalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
                                    ) {
                                        SubtitleSize.entries.forEach { size ->
                                            val optionLabel = stringResource(subtitleSizeLabelRes(size))
                                            val optionDescription = stringResource(
                                                R.string.settings_option_content_description_format,
                                                subtitleSizeTitle,
                                                optionLabel,
                                            )
                                            ChoiceChip(
                                                text = optionLabel,
                                                selected = settings.subtitleSize == size,
                                                onClick = { onSubtitleSizeSelect(size) },
                                                shape = MaterialTheme.shapes.small,
                                                modifier = Modifier.semantics {
                                                    contentDescription = optionDescription
                                                },
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(Spacing.s12))
                                    SubtitlePositionSection(
                                        selectedPosition = settings.subtitlePosition,
                                        onPositionSelect = onSubtitlePositionSelect,
                                    )
                                    Spacer(Modifier.height(Spacing.s12))
                                    val subtitleBackgroundTitle = stringResource(R.string.settings_subtitle_background_title)
                                    SettingLabel(
                                        title = subtitleBackgroundTitle,
                                        subtitle = stringResource(R.string.settings_subtitle_background_subtitle),
                                    )
                                    Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
                                    FlowRow(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .selectableGroup()
                                            .semantics { contentDescription = subtitleBackgroundTitle },
                                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
                                        verticalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
                                    ) {
                                        SubtitleBackground.entries.forEach { background ->
                                            val optionLabel = stringResource(subtitleBackgroundLabelRes(background))
                                            val optionDescription = stringResource(
                                                R.string.settings_option_content_description_format,
                                                subtitleBackgroundTitle,
                                                optionLabel,
                                            )
                                            ChoiceChip(
                                                text = optionLabel,
                                                selected = settings.subtitleBackground == background,
                                                onClick = { onSubtitleBackgroundSelect(background) },
                                                shape = MaterialTheme.shapes.small,
                                                modifier = Modifier.semantics {
                                                    contentDescription = optionDescription
                                                },
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(Spacing.s12))
                                    SubtitleColorSection(
                                        selectedColor = settings.subtitleTextColor,
                                        onColorSelect = onSubtitleTextColorSelect,
                                    )
                                }
                                }
                            }
                        }

                        SettingsPage.SCREEN -> {
                            item(key = "screen-card", contentType = "settings-group-card") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { subPageFocusStates[currentPage] = it.hasFocus }
                                        .initialFocusGroup(subPageFocusRequester),
                                ) {
                                SettingsCard(contentPadding = PaddingValues(horizontal = Spacing.s16, vertical = Spacing.s4)) {
                                    SwitchRow(
                                        title = stringResource(R.string.settings_keep_screen_on_title),
                                        subtitle = stringResource(R.string.settings_keep_screen_on_subtitle),
                                        checked = settings.keepScreenOnVideo,
                                        onCheckedChange = onKeepScreenOnChange,
                                    )
                                    HorizontalDivider(color = appColors.borderSubtle)
                                    SwitchRow(
                                        title = stringResource(R.string.settings_background_playback_title),
                                        subtitle = stringResource(R.string.settings_background_playback_subtitle),
                                        checked = settings.backgroundPlayback,
                                        onCheckedChange = onBackgroundPlaybackChange,
                                    )
                                    HorizontalDivider(color = appColors.borderSubtle)
                                    SwitchRow(
                                        title = stringResource(R.string.settings_auto_pip_title),
                                        subtitle = stringResource(R.string.settings_auto_pip_subtitle),
                                        checked = settings.autoPipEnabled,
                                        onCheckedChange = onAutoPipEnabledChange,
                                    )
                                }
                                }
                            }
                            item(key = "notification-permission-card", contentType = "settings-notification-card") {
                                SettingsCard {
                                    SettingLabel(
                                        title = stringResource(R.string.settings_notification_title),
                                        subtitle = stringResource(R.string.settings_notification_subtitle),
                                    )
                                    Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
                                    ) {
                                        Text(
                                            text = stringResource(
                                                if (notificationsEnabled) {
                                                    R.string.settings_notification_enabled
                                                } else {
                                                    R.string.settings_notification_disabled
                                                },
                                            ),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (notificationsEnabled) {
                                                appColors.textSecondary
                                            } else {
                                                appColors.textTertiary
                                            },
                                            modifier = Modifier.semantics {
                                                liveRegion = LiveRegionMode.Polite
                                            },
                                        )
                                        if (!notificationsEnabled) {
                                            AppSecondaryButton(
                                                text = stringResource(R.string.settings_notification_open),
                                                onClick = onOpenNotificationSettings,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        SettingsPage.LIBRARY -> {
                            item(key = "tags-card", contentType = "settings-group-card") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { subPageFocusStates[currentPage] = it.hasFocus }
                                        .initialFocusGroup(subPageFocusRequester),
                                ) {
                                SettingsCard(contentPadding = PaddingValues(vertical = Spacing.s4)) {
                                    Column {
                                        TagsEntryRow(tagCount = tagCount, onClick = onTagsClick)
                                        HorizontalDivider(color = appColors.borderSubtle)
                                        HiddenMediaEntryRow(hiddenCount = hiddenCount, onClick = onHiddenClick)
                                    }
                                }
                                }
                            }
                            libraryStatsState?.let { statsState ->
                                item(key = "stats-card", contentType = "settings-card") {
                                    SettingsCard {
                                        LibraryStatsSection(state = statsState)
                                    }
                                }
                            }
                            missingMediaControls?.let { controls ->
                                item(key = "missing-media-card", contentType = "settings-card") {
                                    SettingsCard {
                                        MissingMediaSection(
                                            state = controls.state,
                                            onScan = controls.onScan,
                                            onOpenSettings = controls.onOpenSettings,
                                            scanButtonModifier = Modifier.focusRequester(missingScanTriggerRequester),
                                        )
                                    }
                                }
                            }
                            item(key = "cache-card", contentType = "settings-card") {
                                SettingsCard {
                                    ThumbnailCacheSection(
                                        state = thumbnailCacheState,
                                        onClear = onClearThumbnailCache,
                                        onRetry = onRetryThumbnailCache,
                                    )
                                }
                            }
                        }

                        SettingsPage.ADVANCED -> {
                            item(key = "language-card", contentType = "settings-options-card") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { subPageFocusStates[currentPage] = it.hasFocus }
                                        .initialFocusGroup(subPageFocusRequester),
                                ) {
                                SettingsCard {
                                    SettingsGroupHeading(
                                        title = stringResource(R.string.settings_language_group_interface),
                                    )
                                    Spacer(Modifier.height(AppSpacing.tightGap))
                                    AppLanguageSection(
                                        title = stringResource(R.string.settings_app_language_title),
                                        subtitle = stringResource(R.string.settings_app_language_subtitle),
                                        selectedLanguage = settings.appLanguage,
                                        onSelect = onAppLanguageSelect,
                                    )
                                    Spacer(Modifier.height(Spacing.s12))
                                    HorizontalDivider(color = appColors.borderSubtle)
                                    Spacer(Modifier.height(Spacing.s12))
                                    SettingsGroupHeading(
                                        title = stringResource(R.string.settings_language_group_media),
                                    )
                                    Spacer(Modifier.height(AppSpacing.tightGap))
                                    LanguagePreferenceSection(
                                        title = stringResource(R.string.settings_preferred_audio_title),
                                        subtitle = stringResource(R.string.settings_preferred_audio_subtitle),
                                        selectedCode = settings.preferredAudioLanguage,
                                        onSelect = onPreferredAudioLanguageSelect,
                                    )
                                    Spacer(Modifier.height(Spacing.s12))
                                    HorizontalDivider(color = appColors.borderSubtle)
                                    Spacer(Modifier.height(Spacing.s12))
                                    LanguagePreferenceSection(
                                        title = stringResource(R.string.settings_preferred_subtitle_title),
                                        subtitle = stringResource(R.string.settings_preferred_subtitle_subtitle),
                                        selectedCode = settings.preferredSubtitleLanguage,
                                        onSelect = onPreferredSubtitleLanguageSelect,
                                    )
                                }
                                }
                            }
                            item(key = "advanced-playback-card", contentType = "settings-options-card") {
                                SettingsCard {
                                    val resumeRewindTitle = stringResource(R.string.settings_resume_rewind_title)
                                    SettingLabel(
                                        title = resumeRewindTitle,
                                        subtitle = stringResource(R.string.settings_resume_rewind_subtitle),
                                    )
                                    Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
                                    FlowRow(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .selectableGroup()
                                                .semantics { contentDescription = resumeRewindTitle },
                                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
                                            verticalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
                                        ) {
                                        SettingsCodec.RESUME_REWIND_OPTIONS.forEach { seconds ->
                                            ChoiceChip(
                                                text = if (seconds == 0) stringResource(R.string.settings_off) else stringResource(R.string.settings_seconds_format, seconds),
                                                selected = settings.resumeRewindSeconds == seconds,
                                                onClick = { onResumeRewindSecondsSelect(seconds) },
                                                shape = MaterialTheme.shapes.small,
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(Spacing.s12))
                                    HorizontalDivider(color = appColors.borderSubtle)
                                    Spacer(Modifier.height(Spacing.s12))
                                    LongPressInfoRow(
                                        longPressSpeed = settings.longPressSpeed,
                                        onLongPressSpeedChange = onLongPressSpeedChange,
                                    )
                                }
                            }
                            item(key = "advanced-privacy-card", contentType = "settings-group-card") {
                                SettingsCard(contentPadding = PaddingValues(horizontal = Spacing.s16, vertical = Spacing.s4)) {
                                    SwitchRow(
                                        title = stringResource(R.string.settings_ab_repeat_title),
                                        subtitle = stringResource(R.string.settings_ab_repeat_subtitle),
                                        checked = settings.abRepeatEnabled,
                                        onCheckedChange = onAbRepeatEnabledChange,
                                    )
                                    HorizontalDivider(color = appColors.borderSubtle)
                                    SwitchRow(
                                        title = stringResource(R.string.settings_incognito_title),
                                        subtitle = stringResource(R.string.settings_incognito_subtitle),
                                        checked = settings.incognitoPlayback,
                                        onCheckedChange = onIncognitoPlaybackChange,
                                    )
                                    HorizontalDivider(color = appColors.borderSubtle)
                                    SwitchRow(
                                        title = stringResource(R.string.settings_offline_mode_title),
                                        subtitle = stringResource(R.string.settings_offline_mode_subtitle),
                                        checked = settings.offlineMode,
                                        onCheckedChange = onOfflineModeChange,
                                    )
                                }
                            }
                            item(key = "reset-card", contentType = "settings-card") {
                                SettingsCard {
                                    SettingsResetSection(
                                        state = resetControls.state,
                                        onRequestReset = resetControls.onRequestReset,
                                        triggerModifier = Modifier.focusRequester(resetTriggerRequester),
                                    )
                                }
                            }
                        }

                        SettingsPage.UPDATES -> {
                            if (updateManager != null) {
                                item(key = "update-card", contentType = "settings-card") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .onFocusChanged { subPageFocusStates[currentPage] = it.hasFocus }
                                            .initialFocusGroup(subPageFocusRequester),
                                    ) {
                                        UpdateSettingsCard(updateManager)
                                    }
                                }
                            }
                        }

                        SettingsPage.HELP -> {
                            item(key = "help-card", contentType = "settings-card") {
                                SettingsHelpSection(
                                    firstEntryModifier = Modifier
                                        .onFocusChanged {
                                            subPageFocusStates[SettingsPage.HELP] = it.hasFocus
                                        }
                                        .then(Modifier.focusRequester(subPageFocusRequester)),
                                )
                            }
                        }

                        SettingsPage.ABOUT -> {
                            item(key = "about-card", contentType = "settings-card") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { subPageFocusStates[currentPage] = it.hasFocus }
                                        .initialFocusGroup(subPageFocusRequester),
                                ) {
                                SettingsCard(contentPadding = PaddingValues(Spacing.none)) {
                                    AboutEntryRow(onClick = onAboutClick)
                                    HorizontalDivider(color = appColors.borderSubtle)
                                    BackupSection(
                                        title = stringResource(R.string.settings_backup_settings_title),
                                        subtitle = stringResource(R.string.settings_backup_settings_subtitle),
                                        exportLabel = stringResource(R.string.settings_backup_export_settings),
                                        importLabel = stringResource(R.string.settings_backup_import_settings),
                                        enabled = !settingsBackupBusy && !backupImportInProgress,
                                        stackButtons = false,
                                        onExport = onExportSettings,
                                        onImport = onImportSettings,
                                        importModifier = Modifier.focusRequester(settingsImportTriggerRequester),
                                        exportBusy = settingsBackupOperation == SettingsBackupOperation.EXPORT,
                                        importBusy = settingsBackupOperation == SettingsBackupOperation.IMPORT,
                                    )
                                    HorizontalDivider(color = appColors.borderSubtle)
                                    BackupSection(
                                        title = stringResource(R.string.settings_backup_library_title),
                                        subtitle = stringResource(R.string.settings_backup_library_subtitle),
                                        exportLabel = stringResource(R.string.settings_backup_export_library),
                                        importLabel = stringResource(R.string.settings_backup_import_library),
                                        enabled = libraryBackupEnabled &&
                                            !libraryBackupBusy &&
                                            !backupImportInProgress,
                                        stackButtons = true,
                                        onExport = onExportLibrary,
                                        onImport = onImportLibrary,
                                        importModifier = Modifier.focusRequester(libraryImportTriggerRequester),
                                        exportBusy = libraryBackupOperation == SettingsBackupOperation.EXPORT,
                                        importBusy = libraryBackupOperation == SettingsBackupOperation.IMPORT,
                                    )
                                }
                                }
                            }
                        }
                    }
                }
            }
            }
            }
            val pendingMissing = missingMediaControls?.state?.pendingMissing
            if (missingMediaControls != null && pendingMissing != null) {
                MissingMediaConfirmDialog(
                    missingCount = pendingMissing.missingIds.size,
                    unknownCount = pendingMissing.unknownCount,
                    removing = missingMediaControls.state.removing,
                    onConfirm = missingMediaControls.onConfirmRemove,
                    onDismiss = missingMediaControls.onDismissDialog,
                    returnFocusRequester = missingScanTriggerRequester,
                )
            }
            if (resetControls.state.confirming) {
                SettingsResetConfirmDialog(
                    resetting = resetControls.state.resetting,
                    onConfirm = resetControls.onConfirmReset,
                    onDismiss = resetControls.onDismissDialog,
                    returnFocusRequester = resetTriggerRequester,
                )
            }
            pendingBackupImport?.let { pending ->
                BackupImportConfirmDialog(
                    pending = pending,
                    importInProgress = backupImportInProgress,
                    onConfirm = onConfirmPendingBackupImport,
                    onDismiss = onDismissPendingBackupImport,
                    returnFocusRequester = when (pending) {
                        is PendingBackupImport.SettingsImport -> settingsImportTriggerRequester
                        is PendingBackupImport.LibraryImport -> libraryImportTriggerRequester
                    },
                )
            }
        }
    }
}

/**
 * 切换「跟随系统深浅」时需保存的主题：开启时把当前解析出的有效主题写为基础主题；
 * 关闭时把当前生效的浅/深主题冻结为显式主题，避免系统切换深浅后跳回旧主题；未跟随且不开启时返回 null。
 */
internal fun themeToPersistOnFollowSystemChange(
    currentTheme: AppThemeId,
    currentlyFollowing: Boolean,
    nextFollowing: Boolean,
    systemDark: Boolean,
): AppThemeId? = when {
    nextFollowing || currentlyFollowing ->
        StartupThemePolicy.resolve(currentTheme.storageKey, true, systemDark)
    else -> null
}

/** 从二级页返回概览且处于 TV/键盘输入时重新请求原分区入口焦点；触屏不抢焦点。 */
internal fun shouldRestoreSettingsOverviewFocus(
    previousPage: SettingsPage?,
    currentPage: SettingsPage,
    inputEnabled: Boolean,
): Boolean = inputEnabled &&
    currentPage == SettingsPage.OVERVIEW &&
    previousPage != null &&
    previousPage != SettingsPage.OVERVIEW

internal enum class SettingsPage {
    OVERVIEW,
    APPEARANCE,
    PLAYBACK,
    GESTURES,
    SUBTITLES,
    SCREEN,
    LIBRARY,
    ADVANCED,
    UPDATES,
    ABOUT,
    HELP,
}

@Composable
private fun overviewCategories(
    includeUpdates: Boolean,
    appearanceSummary: String,
    playbackSummary: String,
    gesturesSummary: String,
    subtitlesSummary: String,
    screenSummary: String,
    librarySummary: String,
    advancedSummary: String,
    updatesSummary: String,
    aboutSummary: String,
): List<SettingsOverviewCategory> {
    val categories = mutableListOf<SettingsOverviewCategory>()
    categories += SettingsOverviewCategory(
        icon = AppIcons.Settings,
        title = stringResource(R.string.settings_section_appearance),
        subtitle = appearanceSummary,
        keywords = stringResource(overviewSearchKeywordsRes(SettingsPage.APPEARANCE)),
        page = SettingsPage.APPEARANCE,
    )
    categories += SettingsOverviewCategory(
        icon = AppIcons.PlayArrow,
        title = stringResource(R.string.settings_section_playback),
        subtitle = playbackSummary,
        keywords = stringResource(overviewSearchKeywordsRes(SettingsPage.PLAYBACK)),
        page = SettingsPage.PLAYBACK,
    )
    categories += SettingsOverviewCategory(
        icon = AppIcons.FastForward,
        title = stringResource(R.string.settings_section_gestures),
        subtitle = gesturesSummary,
        keywords = stringResource(overviewSearchKeywordsRes(SettingsPage.GESTURES)),
        page = SettingsPage.GESTURES,
    )
    categories += SettingsOverviewCategory(
        icon = AppIcons.Subtitles,
        title = stringResource(R.string.settings_section_subtitles),
        subtitle = subtitlesSummary,
        keywords = stringResource(overviewSearchKeywordsRes(SettingsPage.SUBTITLES)),
        page = SettingsPage.SUBTITLES,
    )
    categories += SettingsOverviewCategory(
        icon = AppIcons.PictureInPictureAlt,
        title = stringResource(R.string.settings_section_screen_background),
        subtitle = screenSummary,
        keywords = stringResource(overviewSearchKeywordsRes(SettingsPage.SCREEN)),
        page = SettingsPage.SCREEN,
    )
    categories += SettingsOverviewCategory(
        icon = AppIcons.FolderOpen,
        title = stringResource(R.string.settings_section_library),
        subtitle = librarySummary,
        keywords = stringResource(overviewSearchKeywordsRes(SettingsPage.LIBRARY)),
        page = SettingsPage.LIBRARY,
    )
    categories += SettingsOverviewCategory(
        icon = AppIcons.Lock,
        title = stringResource(R.string.settings_section_advanced),
        subtitle = advancedSummary,
        keywords = stringResource(overviewSearchKeywordsRes(SettingsPage.ADVANCED)),
        page = SettingsPage.ADVANCED,
    )
    if (includeUpdates) {
        categories += SettingsOverviewCategory(
            icon = AppIcons.Refresh,
            title = stringResource(R.string.settings_section_updates),
            subtitle = updatesSummary,
            keywords = stringResource(overviewSearchKeywordsRes(SettingsPage.UPDATES)),
            page = SettingsPage.UPDATES,
        )
    }
    categories += SettingsOverviewCategory(
        icon = AppIcons.Info,
        title = stringResource(R.string.settings_section_about_data),
        subtitle = aboutSummary,
        keywords = stringResource(overviewSearchKeywordsRes(SettingsPage.ABOUT)),
        page = SettingsPage.ABOUT,
    )
    categories += SettingsOverviewCategory(
        icon = AppIcons.Search,
        title = stringResource(R.string.settings_section_help),
        subtitle = stringResource(R.string.settings_help_entry_subtitle),
        keywords = stringResource(overviewSearchKeywordsRes(SettingsPage.HELP)),
        page = SettingsPage.HELP,
    )
    return categories
}

private data class SettingsOverviewCategory(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val title: String,
    val subtitle: String,
    val keywords: String,
    val page: SettingsPage,
)

private class RootFocusHolder {
    var hasFocus: Boolean = false
}

@Composable
private fun SettingsOverviewSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val televisionOrKeyboardInput = rememberTelevisionOrKeyboardInput()
    val focusScope = rememberCoroutineScope()
    val requestInputFocus: () -> Unit = {
        focusScope.launch {
            if (!focusRequester.requestFocusBestEffort()) {
                focusManager.moveFocusOrClear()
            }
        }
    }
    AppOutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier
            .fillMaxWidth()
            .focusRequester(focusRequester),
        label = stringResource(R.string.settings_search_label),
        placeholder = stringResource(R.string.settings_search_placeholder),
        leadingIcon = AppIcons.Search,
        trailingIcon = {
            if (query.isNotEmpty()) {
                AppFocusIconButton(
                    onClick = {
                        onQueryChange("")
                        requestInputFocus()
                        if (!televisionOrKeyboardInput) keyboardController?.show()
                    },
                ) {
                    Icon(
                        imageVector = AppIcons.Close,
                        contentDescription = stringResource(R.string.settings_search_clear),
                        tint = appColors.textSecondary,
                        modifier = Modifier.size(AppIconSize.s20),
                    )
                }
            }
        },
        singleLine = true,
        shape = MaterialTheme.shapes.small,
        textStyle = MaterialTheme.typography.bodyMedium,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(
            onSearch = {
                keyboardController?.hide()
                if (!televisionOrKeyboardInput) {
                    focusManager.clearFocus()
                } else {
                    requestInputFocus()
                }
            },
        ),
    )
}

/** 在 IO 线程切换系统应用图标别名，供进程级应用图标协调器调用。 */
internal suspend fun applyAppIconStyleOnIo(
    context: Context,
    requested: AppIconStyle,
): AppIconApplyResult = withContext(Dispatchers.IO) {
    AppIconManager.apply(context.applicationContext, requested)
}
