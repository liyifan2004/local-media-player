/*
[INPUT]: 依赖 Compose（Composable、getValue、setValue、mutableStateOf、remember）、foundation（Column/FlowRow/Row/Spacer/fillMaxWidth/height/Arrangement、ExperimentalLayoutApi）、Material3（MaterialTheme、Text）、ui.res.stringResource、ui.semantics（heading、semantics）、R.string.player_ab_* 资源、domain（AbRepeatError、AbRepeatPolicy、AbRepeatState）、ui.formatPlaybackTime、ui.theme（AppSpacing、Spacing、appColors、tabular）与同包 PlayerSheetCommon.SheetTextAction
[OUTPUT]: 导出 internal 可组合 AbRepeatSection 与文件内私有 abRepeatErrorLabel
[POS]: ui/player 播放设置弹层的 A-B 循环控制区（仅设置开启时显示）：标题带 heading 语义，显示 A/B 点时间、当前位置与设为 A 点/设为 B 点/清除循环按钮，按钮 FlowRow 的可点按钮水平/垂直间距统一取 AppSpacing.controlGap 满足 ≥8dp 规范，B 点校验失败内联 AppStatusMessage 错误提示；由 PlayerSettingsSheetContent 调用，不持有跨条目状态；全部文案取自字符串资源。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.AbRepeatError
import com.liyifan.oneframe.domain.AbRepeatPolicy
import com.liyifan.oneframe.domain.AbRepeatState
import com.liyifan.oneframe.ui.formatPlaybackTime
import com.liyifan.oneframe.ui.components.AppMessageSeverity
import com.liyifan.oneframe.ui.components.AppStatusMessage
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.tabular

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AbRepeatSection(
    state: AbRepeatState,
    currentPositionMs: Long,
    durationMs: Long,
    onSetA: () -> Unit,
    onSetB: () -> Unit,
    onClearAb: () -> Unit,
) {
    val formatter: (Long) -> String = ::formatPlaybackTime
    val knownDuration = durationMs.takeIf { it > 0L }
    var attemptedB by remember(state.aMs) { mutableStateOf(false) }
    val pendingError = if (attemptedB && state.aMs != null && state.bMs == null) {
        AbRepeatPolicy.validateB(state, currentPositionMs, knownDuration)
    } else {
        null
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.player_ab_repeat_title),
            style = MaterialTheme.typography.titleMedium,
            color = appColors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(AppSpacing.tightGap))
        Text(
            text = stringResource(R.string.player_ab_repeat_description),
            style = MaterialTheme.typography.bodySmall,
            color = appColors.textTertiary,
        )
        Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(
                    R.string.player_ab_point_a_label,
                    AbRepeatPolicy.formatPoint(state.aMs, formatter),
                ),
                style = MaterialTheme.typography.labelLarge.tabular(),
                color = if (state.aMs != null) appColors.accent else appColors.textSecondary,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = stringResource(
                    R.string.player_ab_point_b_label,
                    AbRepeatPolicy.formatPoint(state.bMs, formatter),
                ),
                style = MaterialTheme.typography.labelLarge.tabular(),
                color = if (state.bMs != null) appColors.accent else appColors.textSecondary,
            )
        }
        Spacer(Modifier.height(AppSpacing.tightGap))
        Text(
            text = stringResource(
                R.string.player_ab_current_position,
                formatPlaybackTime(currentPositionMs),
            ),
            style = MaterialTheme.typography.labelMedium.tabular(),
            color = appColors.textTertiary,
        )
        Spacer(Modifier.height(AppSpacing.tightGap))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
        ) {
            SheetTextAction(
                text = stringResource(R.string.player_ab_set_a),
                enabled = true,
                onClick = onSetA,
            )
            SheetTextAction(
                text = stringResource(R.string.player_ab_set_b),
                enabled = state.aMs != null,
                onClick = {
                    attemptedB = true
                    onSetB()
                },
            )
            SheetTextAction(
                text = stringResource(R.string.player_ab_clear),
                enabled = state.aMs != null || state.bMs != null,
                onClick = onClearAb,
            )
        }
        if (pendingError != null) {
            AppStatusMessage(
                text = abRepeatErrorLabel(pendingError),
                severity = AppMessageSeverity.ERROR,
                modifier = Modifier.padding(top = Spacing.s4),
            )
        }
    }
}

@Composable
private fun abRepeatErrorLabel(error: AbRepeatError): String = stringResource(
    when (error) {
        AbRepeatError.NO_A_POINT -> R.string.player_ab_error_no_a
        AbRepeatError.INVALID_POSITION -> R.string.player_ab_error_invalid_position
        AbRepeatError.EXCEEDS_DURATION -> R.string.player_ab_error_exceeds_duration
        AbRepeatError.TOO_CLOSE_TO_A -> R.string.player_ab_error_too_close_to_a
    },
)
