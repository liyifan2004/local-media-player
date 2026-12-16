/*
[INPUT]: 依赖 Compose Material3（SnackbarHostState、MaterialTheme、Text）、foundation/layout、runtime（mutableStateOf、remember、rememberCoroutineScope、getValue/setValue）、ui.platform.LocalContext、ui.res.stringResource 与 R.string 的 settings_* 字符串资源、semantics（LiveRegionMode、liveRegion、semantics、stateDescription）、lifecycle-runtime-compose（LifecycleResumeEffect）；依赖 data.ThumbnailStore、ThumbnailCacheUsage；依赖 ui.components.AppSecondaryButton、ui.theme（AppSpacing、appColors）与同包 SettingLabel、formatCacheSize
[OUTPUT]: 导出 ThumbnailCacheUiState、ThumbnailCacheControls、rememberThumbnailCacheControls 与 ThumbnailCacheSection 可组合函数
[POS]: ui/settings 的缩略图缓存管理区块。rememberThumbnailCacheControls 在进入页面与屏幕恢复时读取 cacheUsage，点击清除调用 clearCache 后刷新统计并经 Snackbar 提示资源化结果文案；ThumbnailCacheSection 经 stringResource 渲染缓存占用与文件数及 48dp 清除按钮，清除中禁用按钮防止重复提交。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.ThumbnailCacheUsage
import com.liyifan.oneframe.data.ThumbnailStore
import com.liyifan.oneframe.ui.components.AppSecondaryButton
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.appColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

internal data class ThumbnailCacheUiState(
    val usage: ThumbnailCacheUsage? = null,
    val loading: Boolean = true,
    val clearing: Boolean = false,
    val readFailed: Boolean = false,
)

internal class ThumbnailCacheControls(
    val state: ThumbnailCacheUiState,
    val onClear: () -> Unit,
)

@Composable
internal fun rememberThumbnailCacheControls(
    thumbnailStore: ThumbnailStore,
    snackbarHostState: SnackbarHostState,
): ThumbnailCacheControls {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var state by remember(thumbnailStore) { mutableStateOf(ThumbnailCacheUiState()) }

    val refresh: () -> Unit = {
        scope.launch {
            try {
                val usage = thumbnailStore.cacheUsage()
                state = state.copy(usage = usage, loading = false, readFailed = false)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                state = state.copy(usage = null, loading = false, readFailed = true)
            }
        }
    }

    LifecycleResumeEffect(thumbnailStore) {
        refresh()
        onPauseOrDispose { }
    }

    val clear: () -> Unit = {
        if (!state.clearing) {
            state = state.copy(clearing = true, readFailed = false)
            scope.launch {
                val outcome = try {
                    thumbnailStore.clearCache()
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    null
                }
                val message = when {
                    outcome == null -> context.getString(R.string.settings_cache_clear_failed)
                    !outcome.isSuccess -> context.getString(R.string.settings_cache_clear_failed)
                    outcome.clearedBytes > 0L -> context.getString(
                        R.string.settings_cache_cleared_size_format,
                        formatCacheSize(outcome.clearedBytes),
                    )
                    outcome.clearedFiles > 0 -> context.getString(
                        R.string.settings_cache_cleared_files_format,
                        outcome.clearedFiles,
                    )
                    else -> context.getString(R.string.settings_cache_cleared)
                }
                val refreshedUsage = try {
                    thumbnailStore.cacheUsage()
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    null
                }
                state = state.copy(
                    usage = if (outcome == null) state.usage else refreshedUsage,
                    loading = false,
                    clearing = false,
                    readFailed = outcome != null && refreshedUsage == null,
                )
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(message)
            }
        }
    }

    return ThumbnailCacheControls(state = state, onClear = clear)
}

@Composable
internal fun ThumbnailCacheSection(
    state: ThumbnailCacheUiState,
    onClear: () -> Unit,
) {
    Column {
        SettingLabel(
            title = stringResource(R.string.settings_cache_title),
            subtitle = stringResource(R.string.settings_cache_subtitle),
        )
        Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
        Text(
            text = cacheUsageSummary(state),
            style = MaterialTheme.typography.bodyMedium,
            color = if (state.readFailed) appColors.textTertiary else appColors.textSecondary,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
        val clearingDescription = stringResource(R.string.settings_cache_clearing_description)
        AppSecondaryButton(
            text = if (state.clearing) {
                stringResource(R.string.settings_cache_clearing)
            } else {
                stringResource(R.string.settings_cache_clear)
            },
            onClick = onClear,
            enabled = !state.clearing,
            modifier = Modifier
                .fillMaxWidth()
                .semantics {
                    if (state.clearing) stateDescription = clearingDescription
                },
        )
    }
}

@Composable
private fun cacheUsageSummary(state: ThumbnailCacheUiState): String {
    val usage = state.usage
    return when {
        state.loading && usage == null -> stringResource(R.string.settings_cache_loading)
        state.readFailed -> stringResource(R.string.settings_cache_read_failed)
        usage == null -> stringResource(R.string.settings_cache_empty)
        usage.fileCount == 0 && usage.bytes == 0L -> stringResource(R.string.settings_cache_empty)
        else -> stringResource(
            R.string.settings_cache_usage_format,
            formatCacheSize(usage.bytes),
            usage.fileCount,
        )
    }
}
