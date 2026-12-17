/*
[INPUT]: 依赖 Compose Material3（AlertDialog、LinearProgressIndicator、Surface、Text、TextButton、MaterialTheme）、foundation（BorderStroke、layout、clip、RoundedCornerShape）、ui.res.stringResource、ui.semantics（LiveRegionMode、liveRegion、stateDescription、progressBarRangeInfo）、lifecycle-runtime-compose（LifecycleResumeEffect、collectAsStateWithLifecycle）、ui.components.AppButtons、update.UpdateManager/UpdateUiState/shouldShowPrompt、ui.theme、同包 localizedUpdateError 与 R.string.update_* 资源
[OUTPUT]: 导出 LocalUpdateManager、UpdateLifecycleEffect、UpdatePromptHost（按 shouldShowPrompt 决定可见性，提供「立即更新」「稍后」「忽略此版本」操作，带 liveRegion 语义）与 UpdateSettingsCard（状态文案 liveRegion、下载进度条与百分比文字、忙碌按钮 stateDescription）
[POS]: ui/update 的更新提示与设置展示组件。MainActivity 注入 LocalUpdateManager、驱动前台检查并在应用内弹出一键更新提示；设置页通过 UpdateSettingsCard 显示当前版本、检查/下载进度与手动检查/安装入口；仅离线模式开启时状态文案显示「仅离线模式已开启」，检查更新按钮禁用并改为提示文案；状态错误文案经 localizedUpdateError 优先按结构化 errorKind 映射当前语言资源并兼容旧 errorMessage；全部文案取自 strings_update 资源。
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.R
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
        onPauseOrDispose { updateManager.onHostPaused() }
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
                text = stringResource(R.string.update_new_version_ready, readyVersion),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        },
        text = {
            Text(
                text = if (state.needsInstallPermission) {
                    stringResource(R.string.update_prompt_needs_permission)
                } else {
                    stringResource(R.string.update_prompt_ready)
                },
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        },
        confirmButton = {
            val confirmStateDescription = if (state.needsInstallPermission) {
                stringResource(R.string.update_install_permission_state)
            } else {
                stringResource(R.string.update_install_version_state, readyVersion)
            }
            TextButton(
                onClick = updateManager::startInstall,
                modifier = Modifier.semantics {
                    stateDescription = confirmStateDescription
                },
            ) {
                Text(
                    text = stringResource(R.string.update_now),
                    color = appColors.accent,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            val skipStateDescription = stringResource(R.string.update_skip_version_state)
            val laterStateDescription = stringResource(R.string.update_later_state)
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = updateManager::skipCurrentVersion,
                    modifier = Modifier.semantics {
                        stateDescription = skipStateDescription
                    },
                ) {
                    Text(
                        text = stringResource(R.string.update_skip_version),
                        color = appColors.textSecondary,
                    )
                }
                TextButton(
                    onClick = updateManager::dismissPrompt,
                    modifier = Modifier.semantics { stateDescription = laterStateDescription },
                ) {
                    Text(
                        text = stringResource(R.string.update_later),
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
                text = stringResource(R.string.update_current_version, state.currentVersionName),
                style = MaterialTheme.typography.titleSmall,
                color = appColors.textPrimary,
            )
            Spacer(Modifier.height(AppSpacing.tightGap))
            Text(
                text = updateStatusText(state),
                style = MaterialTheme.typography.bodySmall,
                color = if (state.hasError && state.readyVersionName == null) {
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
                    text = stringResource(R.string.update_downloaded_percent, percent),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = appColors.textTertiary,
                )
            }
            Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
            val readyVersion = state.readyVersionName
            if (readyVersion != null) {
                AppPrimaryButton(
                    text = stringResource(R.string.update_now_to_version, readyVersion),
                    onClick = updateManager::startInstall,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else if (state.hasError && state.availableVersionName != null && !state.offlineMode) {
                val retryStateDescription = stringResource(R.string.update_retry_download)
                AppPrimaryButton(
                    text = stringResource(R.string.update_retry_download),
                    onClick = updateManager::retryDownload,
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { stateDescription = retryStateDescription },
                )
            } else if (state.waitingForWifi && !state.offlineMode) {
                val mobileStateDescription = stringResource(R.string.update_download_on_mobile)
                AppSecondaryButton(
                    text = stringResource(R.string.update_waiting_for_wifi),
                    onClick = {},
                    enabled = false,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(AppSpacing.tightGap))
                AppPrimaryButton(
                    text = stringResource(R.string.update_download_on_mobile),
                    onClick = updateManager::downloadOnCurrentNetwork,
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { stateDescription = mobileStateDescription },
                )
            } else {
                val busy = state.checking || state.downloading || state.waitingForWifi
                val buttonText = when {
                    state.offlineMode -> stringResource(R.string.update_offline_mode_on)
                    state.checking -> stringResource(R.string.update_checking)
                    state.downloading -> stringResource(R.string.update_downloading)
                    state.waitingForWifi -> stringResource(R.string.update_waiting_for_wifi)
                    else -> stringResource(R.string.update_check_for_updates)
                }
                val offlineStateDescription = stringResource(R.string.update_offline_state_description)
                val busyStateDescription = stringResource(R.string.update_busy_state_description, buttonText)
                val buttonModifier = when {
                    state.offlineMode -> Modifier
                        .fillMaxWidth()
                        .semantics { stateDescription = offlineStateDescription }
                    busy -> Modifier
                        .fillMaxWidth()
                        .semantics { stateDescription = busyStateDescription }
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

@Composable
private fun updateStatusText(state: UpdateUiState): String = when {
    state.offlineMode -> stringResource(R.string.update_status_offline)
    state.readyVersionName != null ->
        stringResource(R.string.update_status_ready, state.readyVersionName)
    state.checking -> stringResource(R.string.update_checking)
    state.downloading ->
        stringResource(R.string.update_status_downloading, state.availableVersionName.orEmpty())
    state.waitingForWifi ->
        stringResource(
            R.string.update_status_waiting_for_wifi,
            state.availableVersionName.orEmpty(),
        )
    state.hasError -> localizedUpdateError(state).orEmpty()
    state.lastCheckedAtMs != null -> stringResource(R.string.update_status_up_to_date)
    else -> stringResource(R.string.update_status_auto_check_hint)
}
