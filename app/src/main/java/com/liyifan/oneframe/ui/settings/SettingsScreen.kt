/*
[INPUT]: 依赖 Compose Material3、foundation、selection.toggleable、图标；依赖同包 LocalAppSettingsRepository；依赖 domain.AppSettings、AppThemeId、SpeedApplyScope、SettingsCodec、PlaybackSpeedPolicy、toPalette；依赖 ui.components（AppTopBar、ChoiceChip、SectionHeader）、ui.update（LocalUpdateManager、UpdateSettingsCard）与 ui.theme
[OUTPUT]: 导出 SettingsRoute 与 SettingsScreen 可组合函数
[POS]: ui/settings 的设置页面。八套主题（锌白石墨/锌夜石墨/宣纸朱砂/墨夜鎏金/松烟柿渋/月白竹青/藕粉梅子/夜莓酒红）2 列卡片切换并标注浅色/深色、跟随系统深浅开关（主题卡选中基础主题）、倍速作用范围、双击步长、长按倍速 1.5x/2x/3x 选项与说明、视频亮屏与息屏/后台继续播放开关，全部即时写入 AppSettingsRepository 并全局生效；当提供 LocalUpdateManager 时追加「软件更新」卡（当前版本、检查/下载状态、立即更新）。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.domain.AppSettings
import com.liyifan.oneframe.domain.AppThemeId
import com.liyifan.oneframe.domain.PlaybackSpeedPolicy
import com.liyifan.oneframe.domain.SettingsCodec
import com.liyifan.oneframe.domain.SpeedApplyScope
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

@Composable
fun SettingsRoute(onBack: () -> Unit) {
    val repository = LocalAppSettingsRepository.current
    val settings by repository.settings.collectAsStateWithLifecycle()
    SettingsScreen(
        settings = settings,
        onBack = onBack,
        onThemeSelect = repository::setTheme,
        onFollowSystemThemeChange = repository::setFollowSystemTheme,
        onSpeedScopeSelect = repository::setSpeedScope,
        onDoubleTapStepSelect = repository::setDoubleTapStepMs,
        onLongPressSpeedChange = repository::setLongPressSpeed,
        onKeepScreenOnChange = repository::setKeepScreenOnVideo,
        onBackgroundPlaybackChange = repository::setBackgroundPlayback,
        updateManager = LocalUpdateManager.current,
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
    onLongPressSpeedChange: (Float) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onBackgroundPlaybackChange: (Boolean) -> Unit,
    updateManager: UpdateManager?,
) {
    Scaffold(
        containerColor = appColors.background,
        topBar = {
            AppTopBar(title = "设置", onBack = onBack)
        },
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
                    LongPressInfoRow(
                        longPressSpeed = settings.longPressSpeed,
                        onLongPressSpeedChange = onLongPressSpeedChange,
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
        }
    }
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
