/*
[INPUT]: 依赖 Compose Material3、foundation、selection.toggleable、clickable、图标、SnackbarHostState、rememberLauncherForActivityResult（CreateDocument/OpenDocument）；依赖同包 LocalAppSettingsRepository、LocalMediaRepository；依赖 domain.AppSettings、AppSettingsBackup、AppThemeId、SpeedApplyScope、SettingsCodec、PlaybackSpeedPolicy、PlaybackTrackPolicy、SubtitleSize、SubtitleBackground、LibraryBackup、toPalette；依赖 ui.components（AppTopBar、AppSecondaryButton、ChoiceChip、SectionHeader）、ui.update（LocalUpdateManager、UpdateSettingsCard）与 ui.theme
[OUTPUT]: 导出 SettingsRoute（含 onAboutClick 回调）与 SettingsScreen 可组合函数
[POS]: ui/settings 的设置页面。八套主题（锌白石墨/锌夜石墨/宣纸朱砂/墨夜鎏金/松烟柿渋/月白竹青/藕粉梅子/夜莓酒红）2 列卡片切换并标注浅色/深色、跟随系统深浅开关（主题卡选中基础主题）、倍速作用范围、双击步长、续播回退（关闭/3 秒/5 秒/10 秒 ChoiceChip）、长按倍速 1.5x/2x/3x 选项与说明、首选音轨语言与首选字幕语言 ChoiceChip 分段（跟随默认/中文/英语/日语）、无痕播放开关（追加到「播放与手势」卡）、「字幕」卡（字幕大小 小/标准/大/超大与字幕背景 无/描边/半透明/实底 ChoiceChip）、视频亮屏、息屏/后台继续播放、离开视频时自动画中画与仅离线模式开关（屏幕与后台卡），全部即时写入 AppSettingsRepository 并全局生效；仅离线模式变化时同步 UpdateManager.setOfflineMode；当提供 LocalUpdateManager 时追加「软件更新」卡（当前版本、检查/下载状态、立即更新）；末尾「关于与数据」分组提供关于页入口、设置导出（CreateDocument 写 oneframe-settings.json）与导入（OpenDocument 限 64KB 读取、解析后 applyBackup）、媒体库备份导出（CreateDocument 写 oneframe-library-backup.json，仅含 URI/进度/最近播放/收藏）与导入（OpenDocument 限 512KB 读取、按 URI 匹配恢复），通过 Snackbar 与状态文案反馈结果；LocalMediaRepository 未注入时媒体库备份按钮禁用。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.domain.AppSettings
import com.liyifan.oneframe.domain.AppSettingsBackup
import com.liyifan.oneframe.domain.AppThemeId
import com.liyifan.oneframe.domain.LibraryBackup
import com.liyifan.oneframe.domain.PlaybackSpeedPolicy
import com.liyifan.oneframe.domain.PlaybackTrackPolicy
import com.liyifan.oneframe.domain.SettingsCodec
import com.liyifan.oneframe.domain.SpeedApplyScope
import com.liyifan.oneframe.domain.SubtitleBackground
import com.liyifan.oneframe.domain.SubtitleSize
import com.liyifan.oneframe.ui.components.AppSecondaryButton
import com.liyifan.oneframe.ui.components.AppTopBar
import com.liyifan.oneframe.ui.components.ChoiceChip
import com.liyifan.oneframe.ui.components.SectionHeader
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.update.LocalUpdateManager
import com.liyifan.oneframe.ui.update.UpdateSettingsCard
import com.liyifan.oneframe.update.UpdateManager
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.toPalette
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val BACKUP_FILE_NAME = "oneframe-settings.json"
private const val LIBRARY_BACKUP_FILE_NAME = "oneframe-library-backup.json"

@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    onAboutClick: () -> Unit = {},
) {
    val repository = LocalAppSettingsRepository.current
    val mediaRepository = LocalMediaRepository.current
    val updateManager = LocalUpdateManager.current
    val settings by repository.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(settings.offlineMode) {
        updateManager?.setOfflineMode(settings.offlineMode)
    }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var backupMessage by remember { mutableStateOf<String?>(null) }
    var libraryBackupMessage by remember { mutableStateOf<String?>(null) }

    val reportMessage: (String, (String) -> Unit) -> Unit = { message, applyMessage ->
        applyMessage(message)
        snackbarHostState.currentSnackbarData?.dismiss()
        scope.launch { snackbarHostState.showSnackbar(message) }
    }
    val reportBackupResult: (String) -> Unit = { message ->
        reportMessage(message) { backupMessage = it }
    }
    val reportLibraryBackupResult: (String) -> Unit = { message ->
        reportMessage(message) { libraryBackupMessage = it }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        val payload = AppSettingsBackup.encode(repository.snapshot())
                        writeBackupText(context, uri, payload)
                    }
                }
                reportBackupResult(
                    result.fold(
                        onSuccess = { "设置已导出" },
                        onFailure = { error -> "导出失败：${error.message ?: "无法写入所选文件"}" },
                    ),
                )
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        val raw = readBackupText(context, uri, AppSettingsBackup.MAX_BYTES, "64KB")
                        AppSettingsBackup.decode(raw)
                    }
                }
                result.fold(
                    onSuccess = { decoded ->
                        when (decoded) {
                            is AppSettingsBackup.DecodeResult.Success -> {
                                repository.applyBackup(decoded.settings)
                                reportBackupResult("设置已导入并生效")
                            }
                            is AppSettingsBackup.DecodeResult.Failure -> {
                                reportBackupResult(decoded.message)
                            }
                        }
                    },
                    onFailure = { error ->
                        reportBackupResult("导入失败：${error.message ?: "无法读取所选文件"}")
                    },
                )
            }
        }
    }

    val libraryExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        val target = mediaRepository
        if (uri != null && target != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        val entries = target.exportLibraryBackupEntries()
                        writeBackupText(context, uri, LibraryBackup.encode(entries))
                        entries.size
                    }
                }
                reportLibraryBackupResult(
                    result.fold(
                        onSuccess = { count -> "已导出 $count 条播放进度与收藏" },
                        onFailure = { error -> "导出失败：${error.message ?: "无法写入所选文件"}" },
                    ),
                )
            }
        }
    }

    val libraryImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        val target = mediaRepository
        if (uri != null && target != null) {
            scope.launch {
                val decoded = withContext(Dispatchers.IO) {
                    runCatching {
                        val raw = readBackupText(context, uri, LibraryBackup.MAX_BYTES, "512KB")
                        LibraryBackup.decode(raw)
                    }
                }
                decoded.fold(
                    onSuccess = { result ->
                        when (result) {
                            is LibraryBackup.DecodeResult.Success -> {
                                val imported = withContext(Dispatchers.IO) {
                                    runCatching { target.importLibraryBackup(result.entries) }
                                }
                                imported.fold(
                                    onSuccess = { stats ->
                                        reportLibraryBackupResult(
                                            "已恢复 ${stats.updated} 条，跳过 ${stats.skipped} 条",
                                        )
                                    },
                                    onFailure = { error ->
                                        reportLibraryBackupResult(
                                            "导入失败：${error.message ?: "无法写入媒体库"}",
                                        )
                                    },
                                )
                            }
                            is LibraryBackup.DecodeResult.Failure -> {
                                reportLibraryBackupResult(result.message)
                            }
                        }
                    },
                    onFailure = { error ->
                        reportLibraryBackupResult("导入失败：${error.message ?: "无法读取所选文件"}")
                    },
                )
            }
        }
    }

    SettingsScreen(
        settings = settings,
        onBack = onBack,
        onThemeSelect = repository::setTheme,
        onFollowSystemThemeChange = repository::setFollowSystemTheme,
        onSpeedScopeSelect = repository::setSpeedScope,
        onDoubleTapStepSelect = repository::setDoubleTapStepMs,
        onResumeRewindSecondsSelect = repository::setResumeRewindSeconds,
        onLongPressSpeedChange = repository::setLongPressSpeed,
        onPreferredAudioLanguageSelect = repository::setPreferredAudioLanguage,
        onPreferredSubtitleLanguageSelect = repository::setPreferredSubtitleLanguage,
        onKeepScreenOnChange = repository::setKeepScreenOnVideo,
        onBackgroundPlaybackChange = repository::setBackgroundPlayback,
        onIncognitoPlaybackChange = repository::setIncognitoPlayback,
        onAutoPipEnabledChange = repository::setAutoPipEnabled,
        onSubtitleSizeSelect = repository::setSubtitleSize,
        onSubtitleBackgroundSelect = repository::setSubtitleBackground,
        onOfflineModeChange = { enabled ->
            repository.setOfflineMode(enabled)
            updateManager?.setOfflineMode(enabled)
        },
        updateManager = updateManager,
        onAboutClick = onAboutClick,
        backupMessage = backupMessage,
        onExportSettings = { exportLauncher.launch(BACKUP_FILE_NAME) },
        onImportSettings = {
            importLauncher.launch(arrayOf("application/json", "text/plain"))
        },
        libraryBackupMessage = libraryBackupMessage,
        libraryBackupEnabled = mediaRepository != null,
        onExportLibrary = { libraryExportLauncher.launch(LIBRARY_BACKUP_FILE_NAME) },
        onImportLibrary = {
            libraryImportLauncher.launch(arrayOf("*/*"))
        },
        snackbarHostState = snackbarHostState,
    )
}

@Composable
private fun SettingsScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onThemeSelect: (AppThemeId) -> Unit,
    onFollowSystemThemeChange: (Boolean) -> Unit,
    onSpeedScopeSelect: (SpeedApplyScope) -> Unit,
    onDoubleTapStepSelect: (Long) -> Unit,
    onResumeRewindSecondsSelect: (Int) -> Unit,
    onLongPressSpeedChange: (Float) -> Unit,
    onPreferredAudioLanguageSelect: (String) -> Unit,
    onPreferredSubtitleLanguageSelect: (String) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onBackgroundPlaybackChange: (Boolean) -> Unit,
    onIncognitoPlaybackChange: (Boolean) -> Unit,
    onAutoPipEnabledChange: (Boolean) -> Unit,
    onSubtitleSizeSelect: (SubtitleSize) -> Unit,
    onSubtitleBackgroundSelect: (SubtitleBackground) -> Unit,
    onOfflineModeChange: (Boolean) -> Unit,
    updateManager: UpdateManager?,
    onAboutClick: () -> Unit,
    backupMessage: String?,
    onExportSettings: () -> Unit,
    onImportSettings: () -> Unit,
    libraryBackupMessage: String?,
    libraryBackupEnabled: Boolean,
    onExportLibrary: () -> Unit,
    onImportLibrary: () -> Unit,
    snackbarHostState: SnackbarHostState,
) {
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
            item(key = "playback-header") {
                SectionHeader(
                    title = "播放与手势",
                    modifier = Modifier.padding(top = Spacing.s12),
                )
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
                        subtitle = "无背景 / 白色描边 / 半透明黑底 / 实底黑底",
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
        }
    }
}

@Composable
private fun AboutEntryRow(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = Spacing.s12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "关于一格",
                style = MaterialTheme.typography.titleSmall,
                color = appColors.textPrimary,
            )
            Spacer(Modifier.height(AppSpacing.tightGap))
            Text(
                text = "版本信息、隐私说明与开源许可",
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
            )
        }
        Spacer(Modifier.width(AppSpacing.sectionHeaderGap))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = appColors.textTertiary,
        )
    }
}

@Composable
private fun BackupSection(
    title: String,
    subtitle: String,
    exportLabel: String,
    importLabel: String,
    message: String?,
    enabled: Boolean,
    stackButtons: Boolean,
    onExport: () -> Unit,
    onImport: () -> Unit,
) {
    Column(modifier = Modifier.padding(top = Spacing.s12, bottom = Spacing.s8)) {
        SettingLabel(title = title, subtitle = subtitle)
        Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
        if (stackButtons) {
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.controlGap)) {
                AppSecondaryButton(
                    text = exportLabel,
                    onClick = onExport,
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth(),
                )
                AppSecondaryButton(
                    text = importLabel,
                    onClick = onImport,
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap)) {
                AppSecondaryButton(
                    text = exportLabel,
                    onClick = onExport,
                    enabled = enabled,
                    modifier = Modifier.weight(1f),
                )
                AppSecondaryButton(
                    text = importLabel,
                    onClick = onImport,
                    enabled = enabled,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (message != null) {
            Spacer(Modifier.height(Spacing.s8))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textSecondary,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

private fun writeBackupText(context: Context, uri: Uri, text: String) {
    val stream = context.contentResolver.openOutputStream(uri)
        ?: throw IllegalStateException("无法打开所选文件")
    stream.use { output ->
        output.write(text.toByteArray(Charsets.UTF_8))
    }
}

private fun readBackupText(context: Context, uri: Uri, maxBytes: Int, limitLabel: String): String {
    val stream = context.contentResolver.openInputStream(uri)
        ?: throw IllegalStateException("无法打开所选文件")
    val bytes = stream.use { input ->
        val buffer = ByteArray(8 * 1024)
        val output = ByteArrayOutputStream()
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            if (total > maxBytes) throw IllegalArgumentException("备份文件超过 $limitLabel 上限")
            output.write(buffer, 0, read)
        }
        output.toByteArray()
    }
    return bytes.toString(Charsets.UTF_8)
}

@Composable
private fun ThemeGrid(
    selectedTheme: AppThemeId,
    onThemeSelect: (AppThemeId) -> Unit,
) {
    val themes = AppThemeId.entries
    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap)) {
        themes.chunked(2).forEach { rowThemes ->
            Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.cardGap)) {
                rowThemes.forEach { theme ->
                    ThemeCard(
                        theme = theme,
                        selected = theme == selectedTheme,
                        onClick = { onThemeSelect(theme) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (rowThemes.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ThemeCard(
    theme: AppThemeId,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = theme.toPalette()
    val shape = MaterialTheme.shapes.medium
    Surface(
        shape = shape,
        color = appColors.surface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) appColors.accent else appColors.borderSubtle,
        ),
        modifier = modifier
            .clip(shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(Spacing.s12)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(palette.background)
                    .border(1.dp, palette.borderSubtle, MaterialTheme.shapes.extraSmall),
            ) {
                ThemeMiniPreview(palette = palette)
                if (selected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(Spacing.s8)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(appColors.accent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "当前主题",
                            tint = appColors.onAccent,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = theme.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = appColors.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = if (palette.isLight) "浅色" else "深色",
                    style = MaterialTheme.typography.labelSmall,
                    color = appColors.textTertiary,
                )
            }
            Spacer(Modifier.height(AppSpacing.tightGap))
            Text(
                text = theme.description,
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
                minLines = 2,
            )
        }
    }
}

@Composable
private fun ThemeMiniPreview(palette: com.liyifan.oneframe.ui.theme.AppColors) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.s12, vertical = Spacing.s12),
        verticalArrangement = Arrangement.spacedBy(Spacing.s8),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(30.dp)
                    .height(20.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(palette.surfaceElevated),
            )
            Spacer(Modifier.width(Spacing.s8))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.s4),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.72f)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(palette.textPrimary.copy(alpha = 0.9f)),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.48f)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(palette.textSecondary.copy(alpha = 0.8f)),
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(26.dp)
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(palette.accent),
            )
            Spacer(Modifier.width(Spacing.s4))
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(palette.surfaceHigh),
            )
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .width(44.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(palette.surfaceHigh),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.6f)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(palette.accent),
                )
            }
        }
    }
}

@Composable
private fun SettingsCard(
    contentPadding: PaddingValues = PaddingValues(Spacing.s16),
    content: @Composable () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = appColors.surface,
        border = BorderStroke(1.dp, appColors.borderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(contentPadding)) {
            content()
        }
    }
}

@Composable
private fun SettingLabel(title: String, subtitle: String) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = appColors.textPrimary,
        )
        Spacer(Modifier.height(AppSpacing.tightGap))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = appColors.textTertiary,
        )
    }
}

@Composable
private fun LongPressInfoRow(
    longPressSpeed: Float,
    onLongPressSpeedChange: (Float) -> Unit,
) {
    Surface(
        color = appColors.surfaceElevated,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, appColors.borderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = Spacing.s12, vertical = Spacing.s12)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.FastForward,
                    contentDescription = null,
                    tint = appColors.accent,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(AppSpacing.inlineGap))
                Column {
                    Text(
                        text = "长按画面临时倍速",
                        style = MaterialTheme.typography.labelLarge,
                        color = appColors.textPrimary,
                    )
                    Spacer(Modifier.height(AppSpacing.tightGap))
                    Text(
                        text = "长按画面以 ${PlaybackSpeedPolicy.format(longPressSpeed)} 倍速播放，松手恢复原速",
                        style = MaterialTheme.typography.bodySmall,
                        color = appColors.textSecondary,
                    )
                }
            }
            Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
            Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap)) {
                SettingsCodec.LONG_PRESS_SPEED_OPTIONS.forEach { speed ->
                    ChoiceChip(
                        text = PlaybackSpeedPolicy.format(speed),
                        selected = longPressSpeed == speed,
                        onClick = { onLongPressSpeedChange(speed) },
                        shape = MaterialTheme.shapes.small,
                        expand = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun LanguagePreferenceSection(
    title: String,
    subtitle: String,
    selectedCode: String,
    onSelect: (String) -> Unit,
) {
    SettingLabel(title = title, subtitle = subtitle)
    Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
    Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap)) {
        SettingsCodec.PREFERRED_LANGUAGE_CODES.forEach { code ->
            ChoiceChip(
                text = PlaybackTrackPolicy.preferredLanguageLabel(code),
                selected = selectedCode == code,
                onClick = { onSelect(code) },
                shape = MaterialTheme.shapes.small,
                expand = true,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .padding(vertical = Spacing.s12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = appColors.textPrimary,
            )
            Spacer(Modifier.height(AppSpacing.tightGap))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
            )
        }
        Spacer(Modifier.width(AppSpacing.sectionHeaderGap))
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = appColors.onAccent,
                checkedTrackColor = appColors.accent,
                checkedBorderColor = appColors.accent,
                uncheckedThumbColor = appColors.textTertiary,
                uncheckedTrackColor = appColors.surfaceHigh,
                uncheckedBorderColor = appColors.outline,
            ),
        )
    }
}
