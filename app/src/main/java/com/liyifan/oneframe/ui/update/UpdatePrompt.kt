/*
[INPUT]: 依赖 Compose Material3（AlertDialog、LinearProgressIndicator、Surface、Text、TextButton、MaterialTheme）、foundation（BorderStroke、layout、clip、RoundedCornerShape）、ui.semantics（LiveRegionMode、liveRegion、stateDescription、progressBarRangeInfo）、lifecycle-runtime-compose（LifecycleResumeEffect、collectAsStateWithLifecycle）、ui.components.AppButtons、update.UpdateManager/UpdateUiState/shouldShowPrompt 与 ui.theme
[OUTPUT]: 导出 LocalUpdateManager、UpdateLifecycleEffect、UpdatePromptHost（按 shouldShowPrompt 决定可见性，提供「立即更新」「稍后」「忽略此版本」操作，带 liveRegion 语义）与 UpdateSettingsCard（状态文案 liveRegion、下载进度条与百分比文字、忙碌按钮 stateDescription）
[POS]: ui/update 的更新提示与设置展示组件。MainActivity 注入 LocalUpdateManager、驱动前台检查并在应用内弹出一键更新提示；设置页通过 UpdateSettingsCard 显示当前版本、检查/下载进度与手动检查/安装入口；仅离线模式开启时状态文案显示「仅离线模式已开启」，检查更新按钮禁用并改为提示文案。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.update

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppSecondaryButton
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.update.UpdateManager
import com.liyifan.oneframe.update.UpdateUiState
import com.liyifan.oneframe.update.shouldShowPrompt
import kotlin.math.roundToInt

val LocalUpdateManager = staticCompositionLocalOf<UpdateManager?> { null }

@Composable
fun UpdateLifecycleEffect(updateManager: UpdateManager) {
    LifecycleResumeEffect(updateManager) {
        updateManager.onHostResumed()
        onPauseOrDispose { }
    }
}

@Composable
fun UpdatePromptHost(updateManager: UpdateManager) {
    val state by updateManager.state.collectAsStateWithLifecycle()
    val readyVersion = state.readyVersionName ?: return
    val dismissedVersion = if (state.promptDismissed) readyVersion else null
    if (!shouldShowPrompt(
            readyVersion = readyVersion,
            dismissedVersion = dismissedVersion,
            skippedVersion = state.skippedVersion,
            suspended = state.promptSuspended,
        )
    ) {
        return
    }
    AlertDialog(
        onDismissRequest = updateManager::dismissPrompt,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        title = {
            Text(
                text = "新版本 $readyVersion 已就绪",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        },
        text = {
            Text(
                text = if (state.needsInstallPermission) {
                    "新版本已下载完成。首次更新需要允许本应用安装应用，点击「立即更新」前往开启后会自动继续安装。"
                } else {
                    "新版本已下载完成，点击「立即更新」即可安装。"
                },
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        },
        confirmButton = {
            TextButton(
                onClick = updateManager::startInstall,
                modifier = Modifier.semantics {
                    stateDescription = if (state.needsInstallPermission) {
                        "前往开启安装权限后自动继续安装"
                    } else {
                        "安装新版本 v$readyVersion"
                    }
                },
            ) {
                Text(
                    text = "立即更新",
                    color = appColors.accent,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = updateManager::skipCurrentVersion,
                    modifier = Modifier.semantics {
                        stateDescription = "忽略此版本，不再自动提示，可在设置中手动更新"
                    },
                ) {
                    Text(
                        text = "忽略此版本",
                        color = appColors.textSecondary,
                    )
                }
                TextButton(
                    onClick = updateManager::dismissPrompt,
                    modifier = Modifier.semantics { stateDescription = "稍后在设置中更新" },
                ) {
                    Text(
                        text = "稍后",
                        color = appColors.textSecondary,
                    )
                }
            }
        },
    )
}

@Composable
fun UpdateSettingsCard(updateManager: UpdateManager?) {
    if (updateManager == null) return
    val state by updateManager.state.collectAsStateWithLifecycle()
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = appColors.surface,
        border = BorderStroke(1.dp, appColors.borderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(AppSpacing.cardPadding)) {
            Text(
                text = "当前版本 v${state.currentVersionName}",
                style = MaterialTheme.typography.titleSmall,
                color = appColors.textPrimary,
            )
            Spacer(Modifier.height(AppSpacing.tightGap))
            Text(
                text = updateStatusText(state),
                style = MaterialTheme.typography.bodySmall,
                color = if (state.errorMessage != null && state.readyVersionName == null) {
                    appColors.error
                } else {
                    appColors.textTertiary
                },
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            val downloadProgress = state.downloadProgress
            if (state.downloading && downloadProgress != null) {
                val clampedProgress = downloadProgress.coerceIn(0f, 1f)
                val percent = (clampedProgress * 100f).roundToInt().coerceIn(0, 100)
                Spacer(Modifier.height(AppSpacing.tightGap))
                LinearProgressIndicator(
                    progress = { clampedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .semantics {
                            progressBarRangeInfo = ProgressBarRangeInfo(clampedProgress, 0f..1f)
                        },
                    color = appColors.accent,
                    trackColor = appColors.surfaceHigh,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "已下载 $percent%",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = appColors.textTertiary,
                )
            }
            Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
            val readyVersion = state.readyVersionName
            if (readyVersion != null) {
                AppPrimaryButton(
                    text = "立即更新到 v$readyVersion",
                    onClick = updateManager::startInstall,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                val busy = state.checking || state.downloading || state.waitingForWifi
                val buttonText = when {
                    state.offlineMode -> "仅离线模式已开启"
                    state.checking -> "正在检查更新…"
                    state.downloading -> "正在下载更新…"
                    state.waitingForWifi -> "等待 Wi-Fi 自动下载…"
                    else -> "检查更新"
                }
                val buttonModifier = when {
                    state.offlineMode -> Modifier
                        .fillMaxWidth()
                        .semantics { stateDescription = "仅离线模式已开启，已停止检查更新与下载" }
                    busy -> Modifier
                        .fillMaxWidth()
                        .semantics { stateDescription = "$buttonText，请稍候" }
                    else -> Modifier.fillMaxWidth()
                }
                AppSecondaryButton(
                    text = buttonText,
                    onClick = updateManager::manualCheck,
                    enabled = !busy && !state.offlineMode,
                    modifier = buttonModifier,
                )
            }
        }
    }
}

private fun updateStatusText(state: UpdateUiState): String = when {
    state.offlineMode -> "仅离线模式已开启，不检查更新与下载"
    state.readyVersionName != null ->
        "新版本 v${state.readyVersionName} 已下载，可立即更新"
    state.checking -> "正在检查更新…"
    state.downloading -> "正在下载新版本 v${state.availableVersionName.orEmpty()}…"
    state.waitingForWifi ->
        "发现新版本 v${state.availableVersionName.orEmpty()}，连接 Wi-Fi 后将自动下载"
    state.errorMessage != null -> state.errorMessage
    state.lastCheckedAtMs != null -> "已是最新版本"
    else -> "将在启动时及联网后自动检查更新"
}
