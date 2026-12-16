/*
[INPUT]: 依赖 Compose Material3（Scaffold、SnackbarHost、SnackbarHostState、MaterialTheme、HorizontalDivider、Text/Switch 经同包控件）、foundation LazyColumn/布局、remember、lifecycle-runtime-compose、ui.res.stringResource 与 R.string 的 settings_* 字符串资源；依赖 data.MediaItemEntity；依赖同包 LocalAppSettingsRepository、LocalMediaRepository、SubtitleColorSection、SubtitlePositionSection、rememberSettingsBackupControls、rememberThumbnailCacheControls、rememberMissingMediaControls、MissingMediaControls、MissingMediaUiState、MissingMediaSection、MissingMediaConfirmDialog、rememberSettingsResetControls、SettingsResetControls、SettingsResetSection、SettingsResetConfirmDialog、rememberLibraryStatsState、LibraryStatsUiState、LibraryStatsSection、ThumbnailCacheUiState、ThumbnailCacheSection、SettingsCard、SettingLabel、SwitchRow、ThemeGrid、FontScaleSection、PlayerOrientationSection、PlayerGestureSettingsSection、LongPressInfoRow、LanguagePreferenceSection、AboutEntryRow、TagsEntryRow、HiddenMediaEntryRow、BackupSection 与标签资源映射函数 subtitleSizeLabelRes/subtitlePositionLabelRes/subtitleBackgroundLabelRes；依赖 ui.components（AppTopBar、ChoiceChip、SectionHeader、LocalThumbnailStore）、ui.update（LocalUpdateManager、UpdateSettingsCard）与 ui.theme；依赖 domain.TagSummary、PlayerOrientationOption、SubtitlePosition、SubtitleTextColor
[OUTPUT]: 导出 SettingsRoute（含 onAboutClick、onTagsClick 与 onHiddenClick 回调）可组合函数
[POS]: ui/settings 的设置页面入口与分组编排。SettingsRoute 汇聚设置仓库、缩略图仓库、更新管理器、经 mediaRepository.tags.observeSummaries 观察标签数量、媒体库统计观察、失效媒体清理状态、恢复默认设置状态与备份/缓存回调，按顺序渲染外观（含主题网格、跟随系统深浅与字体大小四档）/播放与手势（含播放器屏幕方向、播放手势三个开关、触觉反馈开关与播完自动下一集开关）/字幕（含字幕大小、位置 SubtitlePositionSection、背景与文字颜色 SubtitleColorSection）/屏幕与后台/软件更新/媒体库（标签管理、只读媒体库统计、清理失效媒体与缩略图缓存）/关于与数据（含设置备份、媒体库备份与恢复默认设置）七个分组，全部 Compose 文案经 stringResource 读取；恢复默认设置后 offlineMode 变化仍经既有 LaunchedEffect 同步 UpdateManager；控件实现位于 SettingsComponents.kt，播放器屏幕方向选择位于 PlayerOrientationSection.kt，字幕位置选择位于 SubtitlePositionSection.kt，字幕颜色选择位于 SubtitleColorSection.kt，播放手势与触觉反馈开关位于 PlayerGestureSettingsSection.kt，备份文件读写位于 SettingsBackupSection.kt，缩略图缓存管理位于 SettingsCacheSection.kt，媒体库统计位于 SettingsLibraryStatsSection.kt，失效媒体清理位于 SettingsMissingMediaSection.kt 与 SettingsMissingMediaFormat.kt，恢复默认设置位于 SettingsResetSection.kt。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.flowOf
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.AppSettings
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.AppThemeId
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.domain.PlayerOrientationOption
import com.liyifan.oneframe.domain.SettingsCodec
import com.liyifan.oneframe.domain.SpeedApplyScope
import com.liyifan.oneframe.domain.TagSummary
import com.liyifan.oneframe.domain.SubtitleBackground
import com.liyifan.oneframe.domain.SubtitlePosition
import com.liyifan.oneframe.domain.SubtitleSize
import com.liyifan.oneframe.domain.SubtitleTextColor
import com.liyifan.oneframe.ui.components.AppSnackbarHost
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
    onHiddenClick: () -> Unit = {},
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
    val hiddenItemsFlow = remember(mediaRepository) {
        mediaRepository?.observeHiddenItems() ?: flowOf<List<MediaItemEntity>>(emptyList())
    }
    val hiddenItems by hiddenItemsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val hiddenCount = if (mediaRepository != null) hiddenItems.size else null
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
        onSubtitlePositionSelect = repository::setSubtitlePosition,
        onSubtitleBackgroundSelect = repository::setSubtitleBackground,
        onSubtitleTextColorSelect = repository::setSubtitleTextColor,
        onOfflineModeChange = { enabled ->
            repository.setOfflineMode(enabled)
            updateManager?.setOfflineMode(enabled)
        },
        updateManager = updateManager,
        onTagsClick = onTagsClick,
        tagCount = tagCount,
        onHiddenClick = onHiddenClick,
        hiddenCount = hiddenCount,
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
            AppTopBar(title = stringResource(R.string.settings_title), onBack = onBack)
        },
        snackbarHost = { AppSnackbarHost(hostState = snackbarHostState) },
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            val maxContentWidth = ScreenLayoutPolicy.contentMaxWidthDp(maxWidth.value)
            LazyColumn(
                modifier = Modifier
                    .fillMaxHeight()
                    .then(
                        if (maxContentWidth != null) {
                            Modifier.widthIn(max = maxContentWidth.dp)
                        } else {
                            Modifier.fillMaxSize()
                        },
                    ),
            contentPadding = PaddingValues(
                start = AppSpacing.screenHorizontal,
                end = AppSpacing.screenHorizontal,
                top = AppSpacing.screenTop,
                bottom = AppSpacing.screenBottom,
            ),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap),
        ) {
            item(key = "appearance-header") {
                SectionHeader(title = stringResource(R.string.settings_section_appearance))
            }
            item(key = "theme-grid") {
                ThemeGrid(selectedTheme = settings.themeId, onThemeSelect = onThemeSelect)
            }
            item(key = "follow-system-theme") {
                SettingsCard(contentPadding = PaddingValues(horizontal = Spacing.s16, vertical = Spacing.s4)) {
                    SwitchRow(
                        title = stringResource(R.string.settings_follow_system_title),
                        subtitle = stringResource(R.string.settings_follow_system_subtitle),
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
                    title = stringResource(R.string.settings_section_playback_gestures),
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
                        title = stringResource(R.string.settings_speed_scope_title),
                        subtitle = stringResource(
                            if (settings.speedScope == SpeedApplyScope.CURRENT_MEDIA) {
                                R.string.settings_speed_scope_current_subtitle
                            } else {
                                R.string.settings_speed_scope_global_subtitle
                            },
                        ),
                    )
                    Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
                    Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap)) {
                        ChoiceChip(
                            text = stringResource(R.string.settings_speed_scope_current),
                            selected = settings.speedScope == SpeedApplyScope.CURRENT_MEDIA,
                            onClick = { onSpeedScopeSelect(SpeedApplyScope.CURRENT_MEDIA) },
                            shape = MaterialTheme.shapes.small,
                            expand = true,
                            modifier = Modifier.weight(1f),
                        )
                        ChoiceChip(
                            text = stringResource(R.string.settings_speed_scope_global),
                            selected = settings.speedScope == SpeedApplyScope.REMEMBER_GLOBALLY,
                            onClick = { onSpeedScopeSelect(SpeedApplyScope.REMEMBER_GLOBALLY) },
                            shape = MaterialTheme.shapes.small,
                            expand = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(AppSpacing.sectionGap))
                    SettingLabel(
                        title = stringResource(R.string.settings_double_tap_title),
                        subtitle = stringResource(R.string.settings_double_tap_subtitle),
                    )
                    Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
                    Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap)) {
                        SettingsCodec.DOUBLE_TAP_STEPS_MS.forEach { stepMs ->
                            ChoiceChip(
                                text = stringResource(R.string.settings_seconds_format, (stepMs / 1000).toInt()),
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
                        title = stringResource(R.string.settings_resume_rewind_title),
                        subtitle = stringResource(R.string.settings_resume_rewind_subtitle),
                    )
                    Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
                    Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap)) {
                        SettingsCodec.RESUME_REWIND_OPTIONS.forEach { seconds ->
                            ChoiceChip(
                                text = if (seconds == 0) stringResource(R.string.settings_off) else stringResource(R.string.settings_seconds_format, seconds),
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
                        title = stringResource(R.string.settings_preferred_audio_title),
                        subtitle = stringResource(R.string.settings_preferred_audio_subtitle),
                        selectedCode = settings.preferredAudioLanguage,
                        onSelect = onPreferredAudioLanguageSelect,
                    )
                    Spacer(Modifier.height(AppSpacing.sectionGap))
                    LanguagePreferenceSection(
                        title = stringResource(R.string.settings_preferred_subtitle_title),
                        subtitle = stringResource(R.string.settings_preferred_subtitle_subtitle),
                        selectedCode = settings.preferredSubtitleLanguage,
                        onSelect = onPreferredSubtitleLanguageSelect,
                    )
                    Spacer(Modifier.height(AppSpacing.sectionGap))
                    HorizontalDivider(color = appColors.borderSubtle)
                    SwitchRow(
                        title = stringResource(R.string.settings_incognito_title),
                        subtitle = stringResource(R.string.settings_incognito_subtitle),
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
                        title = stringResource(R.string.settings_auto_play_next_title),
                        subtitle = stringResource(R.string.settings_auto_play_next_subtitle),
                        checked = settings.autoPlayNext,
                        onCheckedChange = onAutoPlayNextChange,
                    )
                }
            }
            item(key = "subtitle-header") {
                SectionHeader(
                    title = stringResource(R.string.settings_section_subtitles),
                    modifier = Modifier.padding(top = Spacing.s12),
                )
            }
            item(key = "subtitle-card") {
                SettingsCard {
                    SettingLabel(
                        title = stringResource(R.string.settings_subtitle_size_title),
                        subtitle = stringResource(R.string.settings_subtitle_size_subtitle),
                    )
                    Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
                    Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap)) {
                        SubtitleSize.entries.forEach { size ->
                            ChoiceChip(
                                text = stringResource(subtitleSizeLabelRes(size)),
                                selected = settings.subtitleSize == size,
                                onClick = { onSubtitleSizeSelect(size) },
                                shape = MaterialTheme.shapes.small,
                                expand = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Spacer(Modifier.height(AppSpacing.sectionGap))
                    SubtitlePositionSection(
                        selectedPosition = settings.subtitlePosition,
                        onPositionSelect = onSubtitlePositionSelect,
                    )
                    Spacer(Modifier.height(AppSpacing.sectionGap))
                    SettingLabel(
                        title = stringResource(R.string.settings_subtitle_background_title),
                        subtitle = stringResource(R.string.settings_subtitle_background_subtitle),
                    )
                    Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
                    Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap)) {
                        SubtitleBackground.entries.forEach { background ->
                            ChoiceChip(
                                text = stringResource(subtitleBackgroundLabelRes(background)),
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
                    title = stringResource(R.string.settings_section_screen_background),
                    modifier = Modifier.padding(top = Spacing.s12),
                )
            }
            item(key = "screen-card") {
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
                    HorizontalDivider(color = appColors.borderSubtle)
                    SwitchRow(
                        title = stringResource(R.string.settings_offline_mode_title),
                        subtitle = stringResource(R.string.settings_offline_mode_subtitle),
                        checked = settings.offlineMode,
                        onCheckedChange = onOfflineModeChange,
                    )
                }
            }
            if (updateManager != null) {
                item(key = "update-header") {
                    SectionHeader(
                        title = stringResource(R.string.settings_section_updates),
                        modifier = Modifier.padding(top = Spacing.s12),
                    )
                }
                item(key = "update-card") {
                    UpdateSettingsCard(updateManager)
                }
            }
            item(key = "tags-header") {
                SectionHeader(
                    title = stringResource(R.string.settings_section_library),
                    modifier = Modifier.padding(top = Spacing.s12),
                )
            }
            item(key = "tags-card") {
                SettingsCard(contentPadding = PaddingValues(horizontal = Spacing.s16, vertical = Spacing.s4)) {
                    Column {
                        TagsEntryRow(tagCount = tagCount, onClick = onTagsClick)
                        HorizontalDivider(color = appColors.borderSubtle)
                        HiddenMediaEntryRow(hiddenCount = hiddenCount, onClick = onHiddenClick)
                    }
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
                    title = stringResource(R.string.settings_section_about_data),
                    modifier = Modifier.padding(top = Spacing.s12),
                )
            }
            item(key = "about-card") {
                SettingsCard(contentPadding = PaddingValues(horizontal = Spacing.s16, vertical = Spacing.s8)) {
                    AboutEntryRow(onClick = onAboutClick)
                    HorizontalDivider(color = appColors.borderSubtle)
                    BackupSection(
                        title = stringResource(R.string.settings_backup_settings_title),
                        subtitle = stringResource(R.string.settings_backup_settings_subtitle),
                        exportLabel = stringResource(R.string.settings_backup_export_settings),
                        importLabel = stringResource(R.string.settings_backup_import_settings),
                        message = backupMessage,
                        enabled = true,
                        stackButtons = false,
                        onExport = onExportSettings,
                        onImport = onImportSettings,
                    )
                    HorizontalDivider(color = appColors.borderSubtle)
                    BackupSection(
                        title = stringResource(R.string.settings_backup_library_title),
                        subtitle = stringResource(R.string.settings_backup_library_subtitle),
                        exportLabel = stringResource(R.string.settings_backup_export_library),
                        importLabel = stringResource(R.string.settings_backup_import_library),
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
}
