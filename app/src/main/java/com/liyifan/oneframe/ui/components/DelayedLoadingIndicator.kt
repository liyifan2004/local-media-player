/*
[INPUT]: 依赖 Compose 动画 AnimatedVisibility/fadeIn/fadeOut/tween、runtime 状态、semantics（clearAndSetSemantics、contentDescription、polite liveRegion）、ui.res.stringResource 与 R.string.components_loading、kotlinx.coroutines.delay；依赖同包 AppSpinner/AppSpinnerDefaults 与 ui.theme（MotionEasing、MotionDuration、appColors）
[OUTPUT]: 导出 DelayedLoadingIndicator 可组合函数（延迟 MotionDuration.Comfortable（180ms）后才淡入显示带「加载中」语义与单次 polite liveRegion 的 AppSpinner Large 指示器）
[POS]: ui/components 的加载态统一组件。首页、目录、导入与播放器路由的加载分支调用它；本地数据在 180ms 内返回时不显示转圈，避免转圈闪现；淡入淡出使用 EmphasizedDecelerate/EmphasizedAccelerate 曲线；指示器节点经 clearAndSetSemantics 清空 CircularProgressIndicator 自带进度语义后只保留「加载中」描述与 polite liveRegion，避免重复播报。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.unit.Dp
import com.liyifan.oneframe.R
import com.liyifan.oneframe.ui.theme.MotionDuration
import com.liyifan.oneframe.ui.theme.MotionEasing
import com.liyifan.oneframe.ui.theme.appColors
import kotlinx.coroutines.delay

@Composable
fun DelayedLoadingIndicator(
    modifier: Modifier = Modifier,
    delayMillis: Long = MotionDuration.Comfortable.toLong(),
    size: Dp = AppSpinnerDefaults.LargeSize,
) {
    var visible by remember { mutableStateOf(false) }
    val loadingDescription = stringResource(R.string.components_loading)
    LaunchedEffect(Unit) {
        delay(delayMillis)
        visible = true
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(MotionDuration.Standard, easing = MotionEasing.EmphasizedDecelerate)),
        exit = fadeOut(tween(MotionDuration.Micro, easing = MotionEasing.EmphasizedAccelerate)),
        modifier = modifier,
    ) {
        AppSpinner(
            size = size,
            strokeWidth = AppSpinnerDefaults.LargeStroke,
            color = appColors.accent,
            modifier = Modifier.clearAndSetSemantics {
                contentDescription = loadingDescription
                liveRegion = LiveRegionMode.Polite
            },
        )
    }
}
