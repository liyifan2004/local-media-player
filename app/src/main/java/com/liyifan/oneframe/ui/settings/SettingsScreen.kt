/*
[INPUT]: 依赖 Compose Material3（Scaffold、SnackbarHost、SnackbarHostState、MaterialTheme、HorizontalDivider、Text/Switch 经同包控件）、foundation LazyColumn/布局、remember、lifecycle-runtime-compose；依赖同包 LocalAppSettingsRepository、LocalMediaRepository、SubtitleColorSection、rememberSettingsBackupControls、rememberThumbnailCacheControls、rememberMissingMediaControls、MissingMediaControls、MissingMediaUiState、MissingMediaSection、MissingMediaConfirmDialog、rememberSettingsResetControls、SettingsResetControls、SettingsResetSection、SettingsResetConfirmDialog、rememberLibraryStatsState、LibraryStatsUiState、LibraryStatsSection、ThumbnailCacheUiState、ThumbnailCacheSection、SettingsCard、SettingLabel、SwitchRow、ThemeGrid、FontScaleSection、PlayerOrientationSection、PlayerGestureSettingsSection、LongPressInfoRow、LanguagePreferenceSection、AboutEntryRow、TagsEntryRow、BackupSection；依赖 ui.components（AppTopBar、ChoiceChip、SectionHeader、LocalThumbnailStore）、ui.update（LocalUpdateManager、UpdateSettingsCard）与 ui.theme；依赖 domain.TagSummary、PlayerOrientationOption、SubtitleTextColor
[OUTPUT]: 导出 SettingsRoute（含 onAboutClick 与 onTagsClick 回调）可组合函数
[POS]: ui/settings 的设置页面入口与分组编排。SettingsRoute 汇聚设置仓库、缩略图仓库、更新管理器、经 mediaRepository.tags.observeSummaries 观察标签数量、媒体库统计观察、失效媒体清理状态、恢复默认设置状态与备份/缓存回调，按顺序渲染外观（含主题网格、跟随系统深浅与字体大小四档）/播放与手势（含播放器屏幕方向、播放手势三个开关、触觉反馈开关与播完自动下一集开关）/字幕（含字幕大小、背景与文字颜色 SubtitleColorSection）/屏幕与后台/软件更新/媒体库（标签管理、只读媒体库统计、清理失效媒体与缩略图缓存）/关于与数据（含设置备份、媒体库备份与恢复默认设置）七个分组；恢复默认设置后 offlineMode 变化仍经既有 LaunchedEffect 同步 UpdateManager；控件实现位于 SettingsComponents.kt，播放器屏幕方向选择位于 PlayerOrientationSection.kt，字幕颜色选择位于 SubtitleColorSection.kt，播放手势与触觉反馈开关位于 PlayerGestureSettingsSection.kt，备份文件读写位于 SettingsBackupSection.kt，缩略图缓存管理位于 SettingsCacheSection.kt，媒体库统计位于 SettingsLibraryStatsSection.kt，失效媒体清理位于 SettingsMissingMediaSection.kt 与 SettingsMissingMediaFormat.kt，恢复默认设置位于 SettingsResetSection.kt。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.flowOf
import com.liyifan.oneframe.domain.AppSettings
import com.liyifan.oneframe.domain.AppThemeId
import com.liyifan.oneframe.domain.PlayerOrientationOption
import com.liyifan.oneframe.domain.SettingsCodec
import com.liyifan.oneframe.domain.SpeedApplyScope
import com.liyifan.oneframe.domain.TagSummary
import com.liyifan.oneframe.domain.SubtitleBackground
import com.liyifan.oneframe.domain.SubtitleSize
import com.liyifan.oneframe.domain.SubtitleTextColor
import com.liyifan.oneframe.ui.components.AppTopBar
import com.liyifan.oneframe.ui.components.ChoiceChip
import com.liyifan.oneframe.ui.components.LocalThumbnailStore
import com.liyifan.oneframe.ui.components.SectionHeader
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.update.LocalUpdateManager
import com.liyifan.oneframe.ui.update.UpdateSettingsCard
import com.liyifan.oneframe.update.UpdateManager

@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    onAboutClick: () -> Unit = {},
    onTagsClick: () -> Unit = {},
) {
    val repository = LocalAppSettingsRepository.current
    val mediaRepository = LocalMediaRepository.current
    val updateManager = LocalUpdateManager.current
    val thumbnailStore = LocalThumbnailStore.current
    val settings by repository.settings.collectAsStateWithLifecycle()
    val tagSummariesFlow = remember(mediaRepository) {
        mediaRepository?.tags?.observeSummaries() ?: flowOf<List<TagSummary>>(emptyList())
    }
    val tagSummaries by tagSummariesFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val tagCount = if (mediaRepository != null) tagSummaries.size else null
    LaunchedEffect(settings.offlineMode) {
        updateManager?.setOfflineMode(settings.offlineMode)
    }
    val snackbarHostState = remember { SnackbarHostState() }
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

    SettingsScreen(
        settings = settings,
        onBack = onBack,
        onThemeSelect = repository::setTheme,
        onFollowSystemThemeChange = repository::setFollowSystemTheme,
        onFontScaleSelect = repository::setFontScale,
        onSpeedScopeSelect = repository::setSpeedScope,
        onDoubleTapStepSelect = repository::setDoubleTapStepMs,
        onGestureHorizontalSeekChange = repository::setGestureHorizontalSeekEnabled,
        onGestureDoubleTapSeekChange = repository::setGestureDoubleTapSeekEnabled,
        onGestureLongPressSpeedChange = repository::setGestureLongPressSpeedEnabled,
        onHapticsEnabledChange = repository::setHapticsEnabled,
        onResumeRewindSecondsSelect = repository::setResumeRewindSeconds,
        onLongPressSpeedChange = repository::setLongPressSpeed,
        onPlayerOrientationSelect = repository::setPlayerOrientation,
        onPreferredAudioLanguageSelect = repository::setPreferredAudioLanguage,
        onPreferredSubtitleLanguageSelect = repository::setPreferredSubtitleLanguage,
        onKeepScreenOnChange = repository::setKeepScreenOnVideo,
        onBackgroundPlaybackChange = repository::setBackgroundPlayback,
        onIncognitoPlaybackChange = repository::setIncognitoPlayback,
        onAutoPipEnabledChange = repository::setAutoPipEnabled,
        onAutoPlayNextChange = repository::setAutoPlayNext,
        onSubtitleSizeSelect = repository::setSubtitleSize,
        onSubtitleBackgroundSelect = repository::setSubtitleBackground,
        onSubtitleTextColorSelect = repository::setSubtitleTextColor,
        onOfflineModeChange = { enabled ->
            repository.setOfflineMode(enabled)
            updateManager?.setOfflineMode(enabled)
        },
        updateManager = updateManager,
        onTagsClick = onTagsClick,
        tagCount = tagCount,
        onAboutClick = onAboutClick,
        backupMessage = backupControls.backupMessage,
        onExportSettings = backupControls.onExportSettings,
        onImportSettings = backupControls.onImportSettings,
        libraryBackupMessage = backupControls.libraryBackupMessage,
        libraryBackupEnabled = backupControls.libraryBackupEnabled,
        onExportLibrary = backupControls.onExportLibrary,
        onImportLibrary = backupControls.onImportLibrary,
        thumbnailCacheState = thumbnailCacheControls.state,
        onClearThumbnailCache = thumbnailCacheControls.onClear,
        libraryStatsState = libraryStatsState,
        missingMediaControls = missingMediaControls,
        resetControls = resetControls,
        snackbarHostState = snackbarHostState,
    )
}

@Composable
private fun SettingsScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onThemeSelect: (AppThemeId) -> Unit,
    onFollowSystemThemeChange: (Boolean) -> Unit,
    onFontScaleSelect: (Float) -> Unit,
    onSpeedScopeSelect: (SpeedApplyScope) -> Unit,
    onDoubleTapStepSelect: (Long) -> Unit,
    onGestureHorizontalSeekChange: (Boolean) -> Unit,
    onGestureDoubleTapSeekChange: (Boolean) -> Unit,
    onGestureLongPressSpeedChange: (Boolean) -> Unit,
    onHapticsEnabledChange: (Boolean) -> Unit,
    onResumeRewindSecondsSelect: (Int) -> Unit,
    onLongPressSpeedChange: (Float) -> Unit,
    onPlayerOrientationSelect: (PlayerOrientationOption) -> Unit,
    onPreferredAudioLanguageSelect: (String) -> Unit,
    onPreferredSubtitleLanguageSelect: (String) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onBackgroundPlaybackChange: (Boolean) -> Unit,
    onIncognitoPlaybackChange: (Boolean) -> Unit,
    onAutoPipEnabledChange: (Boolean) -> Unit,
    onAutoPlayNextChange: (Boolean) -> Unit,
    onSubtitleSizeSelect: (SubtitleSize) -> Unit,
    onSubtitleBackgroundSelect: (SubtitleBackground) -> Unit,
    onSubtitleTextColorSelect: (SubtitleTextColor) -> Unit,
    onOfflineModeChange: (Boolean) -> Unit,
    updateManager: UpdateManager?,
    onTagsClick: () -> Unit,
    tagCount: Int?,
    onAboutClick: () -> Unit,
    backupMessage: String?,
    onExportSettings: () -> Unit,
    onImportSettings: () -> Unit,
    libraryBackupMessage: String?,
    libraryBackupEnabled: Boolean,
    onExportLibrary: () -> Unit,
    onImportLibrary: () -> Unit,
    thumbnailCacheState: ThumbnailCacheUiState,
    onClearThumbnailCache: () -> Unit,
    libraryStatsState: LibraryStatsUiState?,
    missingMediaControls: MissingMediaControls?,
    resetControls: SettingsResetControls,
    snackbarHostState: SnackbarHostState,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
        containerColor = appColors.background,
        topBar = {
            AppTopBar(title = "设置", onBack = onBack)
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(
                start = AppSpacing.screenHorizontal,
                end = AppSpacing.screenHorizontal,
                top = AppSpacing.screenTop,
                bottom = AppSpacing.screenBottom,
            ),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap),
        ) {
            item(key = "appearance-header") {
                SectionHeader(title = "外观")
            }
            item(key = "theme-grid") {
                ThemeGrid(selectedTheme = settings.themeId, onThemeSelect = onThemeSelect)
            }
            item(key = "follow-system-theme") {
                SettingsCard(contentPadding = PaddingValues(horizontal = Spacing.s16, vertical = Spacing.s4)) {
                    SwitchRow(
                        title = "跟随系统深浅",
                        subtitle = "开启后按系统深浅模式切换浅色/深色配对主题，主题卡选中基础主题",
                        checked = settings.followSystemTheme,
                        onCheckedChange = onFollowSystemThemeChange,
                    )
                }
            }
            item(key = "font-scale") {
                SettingsCard {
                    FontScaleSection(
                        selectedScale = settings.fontScale,
                        onFontScaleSelect = onFontScaleSelect,
                    )
                }
            }
            item(key = "playback-header") {
                SectionHeader(
                    title = "播放与手势",
                    modifier = Modifier.padding(top = Spacing.s12),
                )
            }
            item(key = "player-orientation") {
                SettingsCard {
                    PlayerOrientationSection(
                        selectedOption = settings.playerOrientation,
                        onOrientationSelect = onPlayerOrientationSelect,
                    )
                }
            }
            item(key = "playback-card") {
                SettingsCard {
                    SettingLabel(
                        title = "倍速生效范围",
                        subtitle = if (settings.speedScope == SpeedApplyScope.CURRENT_MEDIA) {
                            "仅对当前音视频生效，切换下一个恢复 1x"
                        } else {
                            "记住上次选择的倍速，重启应用后仍沿用"
                        },
                    )
                    Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
                    Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap)) {
                        ChoiceChip(
                            text = "仅当前音视频",
                            selected = settings.speedScope == SpeedApplyScope.CURRENT_MEDIA,
                            onClick = { onSpeedScopeSelect(SpeedApplyScope.CURRENT_MEDIA) },
                            shape = MaterialTheme.shapes.small,
                            expand = true,
                            modifier = Modifier.weight(1f),
                        )
                        ChoiceChip(
                            text = "全局记住倍速",
                            selected = settings.speedScope == SpeedApplyScope.REMEMBER_GLOBALLY,
                            onClick = { onSpeedScopeSelect(SpeedApplyScope.REMEMBER_GLOBALLY) },
                            shape = MaterialTheme.shapes.small,
                            expand = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(AppSpacing.sectionGap))
                    SettingLabel(
                        title = "双击快进 / 快退步长",
                        subtitle = "播放器画面左右两侧双击跳转的时长",
                    )
                    Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
                    Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap)) {
                        SettingsCodec.DOUBLE_TAP_STEPS_MS.forEach { stepMs ->
                            ChoiceChip(
                                text = "${stepMs / 1000} 秒",
                                selected = settings.doubleTapSeekStepMs == stepMs,
                                onClick = { onDoubleTapStepSelect(stepMs) },
                                shape = MaterialTheme.shapes.small,
                                expand = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Spacer(Modifier.height(AppSpacing.sectionGap))
                    SettingLabel(
                        title = "续播回退",
                        subtitle = "继续观看时向前回退几秒，避免错过片头衔接",
                    )
                    Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
                    Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap)) {
                        SettingsCodec.RESUME_REWIND_OPTIONS.forEach { seconds ->
                            ChoiceChip(
                                text = if (seconds == 0) "关闭" else "$seconds 秒",
                                selected = settings.resumeRewindSeconds == seconds,
                                onClick = { onResumeRewindSecondsSelect(seconds) },
                                shape = MaterialTheme.shapes.small,
                                expand = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Spacer(Modifier.height(AppSpacing.sectionGap))
                    LongPressInfoRow(
                        longPressSpeed = settings.longPressSpeed,
                        onLongPressSpeedChange = onLongPressSpeedChange,
                    )
                    Spacer(Modifier.height(AppSpacing.sectionGap))
                    LanguagePreferenceSection(
                        title = "首选音轨语言",
                        subtitle = "播放时优先匹配对应语言的音轨，跟随默认则使用媒体自带标记",
                        selectedCode = settings.preferredAudioLanguage,
                        onSelect = onPreferredAudioLanguageSelect,
                    )
                    Spacer(Modifier.height(AppSpacing.sectionGap))
                    LanguagePreferenceSection(
                        title = "首选字幕语言",
                        subtitle = "播放时优先匹配对应语言的内嵌字幕，跟随默认则使用媒体自带标记",
                        selectedCode = settings.preferredSubtitleLanguage,
                        onSelect = onPreferredSubtitleLanguageSelect,
                    )
                    Spacer(Modifier.height(AppSpacing.sectionGap))
                    HorizontalDivider(color = appColors.borderSubtle)
                    SwitchRow(
                        title = "无痕播放",
                        subtitle = "开启后播放不写入播放进度与最近播放记录",
                        checked = settings.incognitoPlayback,
                        onCheckedChange = onIncognitoPlaybackChange,
                    )
                }
            }
            item(key = "player-gesture-card") {
                SettingsCard(contentPadding = PaddingValues(horizontal = Spacing.s16, vertical = Spacing.s4)) {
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
            item(key = "auto-play-next-card") {
                SettingsCard(contentPadding = PaddingValues(horizontal = Spacing.s16, vertical = Spacing.s4)) {
                    SwitchRow(
                        title = "播完自动下一集",
                        subtitle = "开启后自动播放队列下一项；关闭后播完当前条目将停在结束页",
                        checked = settings.autoPlayNext,
                        onCheckedChange = onAutoPlayNextChange,
                    )
                }
            }
            item(key = "subtitle-header") {
                SectionHeader(
                    title = "字幕",
                    modifier = Modifier.padding(top = Spacing.s12),
                )
            }
            item(key = "subtitle-card") {
                SettingsCard {
                    SettingLabel(
                        title = "字幕大小",
                        subtitle = "调整视频字幕相对播放器画面的字号",
                    )
                    Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
                    Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap)) {
                        SubtitleSize.entries.forEach { size ->
                            ChoiceChip(
                                text = size.displayLabel,
                                selected = settings.subtitleSize == size,
                                onClick = { onSubtitleSizeSelect(size) },
                                shape = MaterialTheme.shapes.small,
                                expand = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Spacer(Modifier.height(AppSpacing.sectionGap))
                    SettingLabel(
                        title = "字幕背景",
                        subtitle = "无背景 / 黑色描边 / 半透明黑底 / 实底黑底",
                    )
                    Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
                    Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap)) {
                        SubtitleBackground.entries.forEach { background ->
                            ChoiceChip(
                                text = background.displayLabel,
                                selected = settings.subtitleBackground == background,
                                onClick = { onSubtitleBackgroundSelect(background) },
                                shape = MaterialTheme.shapes.small,
                                expand = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Spacer(Modifier.height(AppSpacing.sectionGap))
                    SubtitleColorSection(
                        selectedColor = settings.subtitleTextColor,
                        onColorSelect = onSubtitleTextColorSelect,
                    )
                }
            }
            item(key = "screen-header") {
                SectionHeader(
                    title = "屏幕与后台",
                    modifier = Modifier.padding(top = Spacing.s12),
                )
            }
            item(key = "screen-card") {
                SettingsCard(contentPadding = PaddingValues(horizontal = Spacing.s16, vertical = Spacing.s4)) {
                    SwitchRow(
                        title = "视频播放时保持亮屏",
                        subtitle = "关闭后长时间观看时按系统息屏时间自动锁屏",
                        checked = settings.keepScreenOnVideo,
                        onCheckedChange = onKeepScreenOnChange,
                    )
                    HorizontalDivider(color = appColors.borderSubtle)
                    SwitchRow(
                        title = "息屏 / 切后台继续播放",
                        subtitle = "锁屏或离开应用后继续播放，通知栏可暂停与停止",
                        checked = settings.backgroundPlayback,
                        onCheckedChange = onBackgroundPlaybackChange,
                    )
                    HorizontalDivider(color = appColors.borderSubtle)
                    SwitchRow(
                        title = "离开视频时自动画中画",
                        subtitle = "播放视频时按 Home 或切到其他应用自动进入画中画",
                        checked = settings.autoPipEnabled,
                        onCheckedChange = onAutoPipEnabledChange,
                    )
                    HorizontalDivider(color = appColors.borderSubtle)
                    SwitchRow(
                        title = "仅离线模式",
                        subtitle = "开启后停止检查更新与下载，不发起任何网络请求",
                        checked = settings.offlineMode,
                        onCheckedChange = onOfflineModeChange,
                    )
                }
            }
            if (updateManager != null) {
                item(key = "update-header") {
                    SectionHeader(
                        title = "软件更新",
                        modifier = Modifier.padding(top = Spacing.s12),
                    )
                }
                item(key = "update-card") {
                    UpdateSettingsCard(updateManager)
                }
            }
            item(key = "tags-header") {
                SectionHeader(
                    title = "媒体库",
                    modifier = Modifier.padding(top = Spacing.s12),
                )
            }
            item(key = "tags-card") {
                SettingsCard(contentPadding = PaddingValues(horizontal = Spacing.s16, vertical = Spacing.s4)) {
                    TagsEntryRow(tagCount = tagCount, onClick = onTagsClick)
                }
            }
            libraryStatsState?.let { statsState ->
                item(key = "stats-card") {
                    SettingsCard {
                        LibraryStatsSection(state = statsState)
                    }
                }
            }
            missingMediaControls?.let { controls ->
                item(key = "missing-media-card") {
                    SettingsCard {
                        MissingMediaSection(
                            state = controls.state,
                            onScan = controls.onScan,
                        )
                    }
                }
            }
            item(key = "cache-card") {
                SettingsCard {
                    ThumbnailCacheSection(
                        state = thumbnailCacheState,
                        onClear = onClearThumbnailCache,
                    )
                }
            }
            item(key = "about-header") {
                SectionHeader(
                    title = "关于与数据",
                    modifier = Modifier.padding(top = Spacing.s12),
                )
            }
            item(key = "about-card") {
                SettingsCard(contentPadding = PaddingValues(horizontal = Spacing.s16, vertical = Spacing.s8)) {
                    AboutEntryRow(onClick = onAboutClick)
                    HorizontalDivider(color = appColors.borderSubtle)
                    BackupSection(
                        title = "设置备份",
                        subtitle = "导出当前设置到 JSON 文件，或从备份文件恢复；仅读写本机所选文件，不包含媒体库、播放进度与收藏",
                        exportLabel = "导出设置",
                        importLabel = "导入设置",
                        message = backupMessage,
                        enabled = true,
                        stackButtons = false,
                        onExport = onExportSettings,
                        onImport = onImportSettings,
                    )
                    HorizontalDivider(color = appColors.borderSubtle)
                    BackupSection(
                        title = "播放进度与收藏备份",
                        subtitle = "导出各媒体的播放进度、最近播放时间与收藏到 JSON 文件，或从备份恢复；按媒体 URI 匹配当前媒体库，不包含文件名与路径",
                        exportLabel = "导出播放进度与收藏",
                        importLabel = "导入播放进度与收藏",
                        message = libraryBackupMessage,
                        enabled = libraryBackupEnabled,
                        stackButtons = true,
                        onExport = onExportLibrary,
                        onImport = onImportLibrary,
                    )
                }
            }
            item(key = "reset-card") {
                SettingsCard {
                    SettingsResetSection(
                        state = resetControls.state,
                        onRequestReset = resetControls.onRequestReset,
                    )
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
            )
        }
        if (resetControls.state.confirming) {
            SettingsResetConfirmDialog(
                resetting = resetControls.state.resetting,
                onConfirm = resetControls.onConfirmReset,
                onDismiss = resetControls.onDismissDialog,
            )
        }
    }
}
