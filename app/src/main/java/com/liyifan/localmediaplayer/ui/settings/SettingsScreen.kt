/*
[INPUT]: 依赖 Compose Material3、图标、foundation、lifecycle-runtime-compose；依赖同包 LocalAppSettingsRepository；依赖 domain.AppSettings、AppThemeId、SpeedApplyScope、SettingsCodec、PlaybackSpeedPolicy、SpeedScopePolicy、toPalette；依赖 ui.theme.appColors
[OUTPUT]: 导出 SettingsRoute 与 SettingsScreen 可组合函数
[POS]: ui/settings 的设置页面。四套 Tailwind 官方色板深色主题切换、倍速作用范围、双击步长、视频亮屏与息屏/后台继续播放开关，全部即时写入 AppSettingsRepository 并全局生效。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.ui.settings

import com.liyifan.localmediaplayer.ui.theme.AppSpacing
import com.liyifan.localmediaplayer.ui.theme.Spacing
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.localmediaplayer.domain.AppSettings
import com.liyifan.localmediaplayer.domain.AppThemeId
import com.liyifan.localmediaplayer.domain.PlaybackSpeedPolicy
import com.liyifan.localmediaplayer.domain.SettingsCodec
import com.liyifan.localmediaplayer.domain.SpeedApplyScope
import com.liyifan.localmediaplayer.domain.SpeedScopePolicy
import com.liyifan.localmediaplayer.ui.theme.toPalette
import com.liyifan.localmediaplayer.ui.theme.appColors

@Composable
fun SettingsRoute(onBack: () -> Unit) {
    val repository = LocalAppSettingsRepository.current
    val settings by repository.settings.collectAsStateWithLifecycle()
    SettingsScreen(
        settings = settings,
        onBack = onBack,
        onThemeSelect = repository::setTheme,
        onSpeedScopeSelect = repository::setSpeedScope,
        onDoubleTapStepSelect = repository::setDoubleTapStepMs,
        onKeepScreenOnChange = repository::setKeepScreenOnVideo,
        onBackgroundPlaybackChange = repository::setBackgroundPlayback,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onThemeSelect: (AppThemeId) -> Unit,
    onSpeedScopeSelect: (SpeedApplyScope) -> Unit,
    onDoubleTapStepSelect: (Long) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onBackgroundPlaybackChange: (Boolean) -> Unit,
) {
    Scaffold(
        containerColor = appColors.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "设置",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "外观主题 · 播放行为 · 长时间使用",
                            style = MaterialTheme.typography.bodySmall,
                            color = appColors.textTertiary,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "返回",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = appColors.background,
                    titleContentColor = appColors.textPrimary,
                ),
            )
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
            verticalArrangement = Arrangement.spacedBy(AppSpacing.blockGap),
        ) {
            item(key = "theme-header") {
                SettingsSectionHeader("主题配色", "四套深色主题，均可长时间使用")
            }
            item(key = "theme-grid") {
                ThemeGrid(selectedTheme = settings.themeId, onThemeSelect = onThemeSelect)
            }
            item(key = "playback-header") {
                SettingsSectionHeader("播放与手势", "倍速、双击与长按行为")
            }
            item(key = "playback-card") {
                SettingsCard {
                    SettingLabel(
                        title = "倍速生效范围",
                        subtitle = if (settings.speedScope == SpeedApplyScope.CURRENT_MEDIA) {
                            "仅对当前音视频生效，切换下一个会恢复 1x"
                        } else {
                            "全局记住上次选择的倍速，重启应用后仍沿用"
                        },
                    )
                    Spacer(Modifier.height(Spacing.s12))
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s8)) {
                        OptionPill(
                            text = "仅当前音视频",
                            selected = settings.speedScope == SpeedApplyScope.CURRENT_MEDIA,
                            onClick = { onSpeedScopeSelect(SpeedApplyScope.CURRENT_MEDIA) },
                            modifier = Modifier.weight(1f),
                        )
                        OptionPill(
                            text = "全局记住倍速",
                            selected = settings.speedScope == SpeedApplyScope.REMEMBER_GLOBALLY,
                            onClick = { onSpeedScopeSelect(SpeedApplyScope.REMEMBER_GLOBALLY) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(Spacing.s20))
                    SettingLabel(
                        title = "双击快进 / 快退步长",
                        subtitle = "播放器画面左右两侧双击跳转的时长",
                    )
                    Spacer(Modifier.height(Spacing.s12))
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s8)) {
                        SettingsCodec.DOUBLE_TAP_STEPS_MS.forEach { stepMs ->
                            OptionPill(
                                text = "${stepMs / 1000} 秒",
                                selected = settings.doubleTapSeekStepMs == stepMs,
                                onClick = { onDoubleTapStepSelect(stepMs) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Spacer(Modifier.height(Spacing.s16))
                    InfoLine(
                        title = "长按倍速",
                        text = "长按画面临时 ${PlaybackSpeedPolicy.format(settings.longPressSpeed)} 倍速，松手恢复原速",
                    )
                }
            }
            item(key = "screen-header") {
                SettingsSectionHeader("屏幕与省电", "兼顾沉浸观看与息屏听音")
            }
            item(key = "screen-card") {
                SettingsCard {
                    SwitchRow(
                        title = "视频播放时保持亮屏",
                        subtitle = "关闭后长时间观看时可按系统息屏时间自动锁屏",
                        checked = settings.keepScreenOnVideo,
                        onCheckedChange = onKeepScreenOnChange,
                    )
                    Spacer(Modifier.height(Spacing.s8))
                    SwitchRow(
                        title = "息屏 / 切后台继续播放",
                        subtitle = "锁屏或离开应用后继续播放，通知栏可暂停与停止",
                        checked = settings.backgroundPlayback,
                        onCheckedChange = onBackgroundPlaybackChange,
                    )
                }
            }
            item(key = "footer") {
                Text(
                    text = "本地播放器 · 当前倍速策略：${if (SpeedScopePolicy.shouldPersistSelectedSpeed(settings.speedScope)) "全局记住" else "仅当前媒体"}\n设计规范见 docs/design-system.md",
                    style = MaterialTheme.typography.labelSmall,
                    color = appColors.textTertiary,
                    modifier = Modifier.padding(horizontal = Spacing.s8, vertical = Spacing.s4),
                )
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String, subtitle: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = Spacing.s4, start = Spacing.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(20.dp)
                .clip(CircleShape)
                .background(appColors.accent),
        )
        Spacer(Modifier.width(Spacing.s12))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = appColors.textPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
            )
        }
    }
}

@Composable
private fun ThemeGrid(
    selectedTheme: AppThemeId,
    onThemeSelect: (AppThemeId) -> Unit,
) {
    val themes = AppThemeId.entries
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s12)) {
        themes.chunked(2).forEach { rowThemes ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s12)) {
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
    val shape = RoundedCornerShape(20.dp)
    Surface(
        shape = shape,
        color = appColors.surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) appColors.accent else appColors.glassBorder,
        ),
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(Spacing.s12)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.surfaceElevated),
            ) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(Spacing.s12),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s4),
                ) {
                    listOf(palette.accent, palette.textSecondary, palette.textTertiary).forEach { color ->
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(color),
                        )
                    }
                }
                if (selected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(Spacing.s8)
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.92f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "当前主题",
                            tint = palette.onAccent,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(Spacing.s12))
            Text(
                text = theme.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = appColors.textPrimary,
            )
            Spacer(Modifier.height(Spacing.s4))
            Text(
                text = theme.description,
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textSecondary,
                minLines = 2,
            )
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = appColors.surface,
        border = BorderStroke(1.dp, appColors.glassBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(Spacing.s16)) {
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
            fontWeight = FontWeight.SemiBold,
            color = appColors.textPrimary,
        )
        Spacer(Modifier.height(Spacing.s4))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = appColors.textTertiary,
        )
    }
}

@Composable
private fun OptionPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    Surface(
        shape = shape,
        color = if (selected) appColors.accent else appColors.surfaceElevated,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) appColors.accent else appColors.glassBorder,
        ),
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.s8, vertical = Spacing.s12),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = appColors.onAccent,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(Spacing.s4))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) appColors.onAccent else appColors.textSecondary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun InfoLine(title: String, text: String) {
    Surface(
        color = appColors.surfaceElevated,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.s12, vertical = Spacing.s12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Speed,
                contentDescription = null,
                tint = appColors.accent,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(Spacing.s12))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = appColors.textPrimary,
                )
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    color = appColors.textSecondary,
                )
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
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = appColors.textPrimary,
            )
            Spacer(Modifier.height(Spacing.s4))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
            )
        }
        Spacer(Modifier.width(Spacing.s12))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = appColors.onAccent,
                checkedTrackColor = appColors.accent,
                uncheckedThumbColor = appColors.textTertiary,
                uncheckedTrackColor = appColors.surfaceHigh,
            ),
        )
    }
}
