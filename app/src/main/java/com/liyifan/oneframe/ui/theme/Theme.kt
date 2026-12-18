/*
[INPUT]: 依赖 android.content.Context、android.database.ContentObserver、android.os.Handler、android.os.Looper、android.provider.Settings、androidx.compose.animation.animateColor、androidx.compose.animation.core.FiniteAnimationSpec、androidx.compose.animation.core.snap、androidx.compose.animation.core.tween、androidx.compose.animation.core.updateTransition、androidx.compose.material3.MaterialTheme、androidx.compose.foundation.isSystemInDarkTheme、androidx.compose.foundation.LocalIndication、androidx.compose.runtime.CompositionLocalProvider、androidx.compose.runtime.DisposableEffect、androidx.compose.runtime.SideEffect、androidx.compose.runtime.getValue、androidx.compose.runtime.mutableStateOf、androidx.compose.runtime.remember、androidx.compose.runtime.rememberCoroutineScope、androidx.compose.runtime.setValue、androidx.compose.ui.platform.LocalContext、androidx.compose.ui.platform.LocalDensity、androidx.compose.ui.unit.Density、kotlinx.coroutines（Dispatchers、Job、launch、withContext）；依赖同包的 AppThemeId.toPalette、withHighContrast、LocalAppColors、toColorScheme、AppTypography、AppShapes、AppFocusIndication、MotionDuration、MotionEasing、computeCombinedFontScale；依赖 domain.AppThemeId；依赖 ui.components.rememberTelevisionDevice、rememberTelevisionOrKeyboardInput
[OUTPUT]: 导出 OneFrameTheme(themeId, followSystemTheme, fontScale) 可组合函数、internal isHighTextContrastEnabled(secureValue, globalValue) 与 internal shouldAnimateThemeColors(previous, target) 纯规则
[POS]: ui/theme 的唯一主题入口。MainActivity 传入设置中的 AppThemeId、followSystemTheme 与 fontScale，切换时按系统深浅解析配对主题并同时更新 LocalAppColors（同为浅色或同为深色主题间 180ms 颜色过渡，使用 MotionDuration.Comfortable 与 MotionEasing.Standard，覆盖含 inactiveTrack 在内的全部 AppColors 字段；跨越明暗切换时立即取目标值，与 MainActivity 立即切换的系统栏图标和窗口底色同步，避免浅底浅图标低对比闪烁；上一目标色经 remember 的普通持有器保存并在 SideEffect 更新，不在组合期读写快照状态，主题切换不触发主题子树二次重组）与 Material3 ColorScheme（以目标色 targetColors 记忆，避免动画每帧重建 ColorScheme）；系统高对比度文字开关首帧先取安全默认 false，组合期经协程在 Dispatchers.IO 读取 Settings.Secure/Global 的 high_text_contrast_enabled 后写回状态，ContentObserver 回调仅调度后台重读不在主线程查询，运行中即时刷新 highTextContrast 并用 withHighContrast 增强调色板；在 MaterialTheme 内容层注入 LocalIndication 为 drawPressOverlay = true 的 AppFocusIndication（实例在主题切换与输入模式切换期间保持稳定，颜色与 TV 增强经 rememberUpdatedState 动态提供，节点不重建也不丢焦点环），让 foundation clickable/combinedClickable/selectable/toggleable 获得焦点描边与 16% accent + 12% onAccent 按压覆盖层，作为全局唯一按压反馈策略；共享交互组件经 clickable(indication = focusIndication) 复用同一覆盖层且不叠加 Material3 ripple；经 LocalDensity 把系统密度与系统字体缩放乘以夹取到 0.8–1.4 的应用倍率，TV 设备额外叠加 1.2× 且叠加后总字体倍率封顶 2.0×（保留系统 200% 可读性，避免 1.3× 叠加成 2.6× 裁切布局），仅放大 sp 文字而 dp 布局不变，且不覆盖其他 CompositionLocalProvider；TV/键盘输入下向 AppFocusIndication 启用 enhancedForTv 焦点增强。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.theme

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.liyifan.oneframe.domain.AppThemeId
import com.liyifan.oneframe.ui.components.rememberTelevisionDevice
import com.liyifan.oneframe.ui.components.rememberTelevisionOrKeyboardInput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val HIGH_TEXT_CONTRAST_KEY = "high_text_contrast_enabled"

/** 高对比度文字开关纯规则：Secure 或 Global 任一为 1 即启用。 */
internal fun isHighTextContrastEnabled(secureValue: Int, globalValue: Int): Boolean =
    secureValue == 1 || globalValue == 1

/** 主题色过渡纯规则：同为浅色或同为深色主题时动画过渡，跨越明暗切换时立即 snap。 */
internal fun shouldAnimateThemeColors(previous: AppColors, target: AppColors): Boolean =
    previous.isLight == target.isLight

/** 上一目标色非快照持有器：仅在 SideEffect 写入，避免写快照状态在组合后回写触发主题子树二次重组。 */
private class PreviousTargetColorsHolder(initial: AppColors) {
    var value: AppColors = initial
}

private fun readHighTextContrast(context: Context): Boolean {
    val resolver = context.contentResolver
    val secure = runCatching {
        Settings.Secure.getInt(resolver, HIGH_TEXT_CONTRAST_KEY, 0)
    }.getOrDefault(0)
    val global = runCatching {
        Settings.Global.getInt(resolver, HIGH_TEXT_CONTRAST_KEY, 0)
    }.getOrDefault(0)
    return isHighTextContrastEnabled(secure, global)
}

@Composable
private fun rememberHighTextContrast(): Boolean {
    val context = LocalContext.current.applicationContext
    var enabled by remember(context) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    DisposableEffect(context) {
        val resolver = context.contentResolver
        var refreshJob: Job? = null
        fun scheduleRefresh() {
            refreshJob?.cancel()
            refreshJob = scope.launch {
                val value = withContext(Dispatchers.IO) {
                    readHighTextContrast(context)
                }
                enabled = value
            }
        }
        scheduleRefresh()
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                scheduleRefresh()
            }
        }
        runCatching { resolver.registerContentObserver(Settings.Secure.getUriFor(HIGH_TEXT_CONTRAST_KEY), false, observer) }
        runCatching { resolver.registerContentObserver(Settings.Global.getUriFor(HIGH_TEXT_CONTRAST_KEY), false, observer) }
        onDispose {
            refreshJob?.cancel()
            runCatching { resolver.unregisterContentObserver(observer) }
        }
    }
    return enabled
}

@Composable
private fun animatedColors(
    target: AppColors,
    animate: Boolean = true,
): AppColors {
    val transition = updateTransition(targetState = target, label = "theme-colors")
    val spec: FiniteAnimationSpec<androidx.compose.ui.graphics.Color> = if (animate) {
        tween(durationMillis = MotionDuration.Comfortable, easing = MotionEasing.Standard)
    } else {
        snap()
    }
    val background by transition.animateColor(transitionSpec = { spec }) { it.background }
    val surface by transition.animateColor(transitionSpec = { spec }) { it.surface }
    val surfaceElevated by transition.animateColor(transitionSpec = { spec }) { it.surfaceElevated }
    val surfaceHigh by transition.animateColor(transitionSpec = { spec }) { it.surfaceHigh }
    val outline by transition.animateColor(transitionSpec = { spec }) { it.outline }
    val borderSubtle by transition.animateColor(transitionSpec = { spec }) { it.borderSubtle }
    val inactiveTrack by transition.animateColor(transitionSpec = { spec }) { it.inactiveTrack }
    val audioProgressTrack by transition.animateColor(transitionSpec = { spec }) { it.audioProgressTrack }
    val audioProgressBuffered by transition.animateColor(transitionSpec = { spec }) { it.audioProgressBuffered }
    val audioProgressFill by transition.animateColor(transitionSpec = { spec }) { it.audioProgressFill }
    val accent by transition.animateColor(transitionSpec = { spec }) { it.accent }
    val onAccent by transition.animateColor(transitionSpec = { spec }) { it.onAccent }
    val accentContainer by transition.animateColor(transitionSpec = { spec }) { it.accentContainer }
    val onAccentContainer by transition.animateColor(transitionSpec = { spec }) { it.onAccentContainer }
    val warning by transition.animateColor(transitionSpec = { spec }) { it.warning }
    val error by transition.animateColor(transitionSpec = { spec }) { it.error }
    val textPrimary by transition.animateColor(transitionSpec = { spec }) { it.textPrimary }
    val textSecondary by transition.animateColor(transitionSpec = { spec }) { it.textSecondary }
    val textTertiary by transition.animateColor(transitionSpec = { spec }) { it.textTertiary }
    return AppColors(
        isLight = target.isLight,
        background = background,
        surface = surface,
        surfaceElevated = surfaceElevated,
        surfaceHigh = surfaceHigh,
        outline = outline,
        borderSubtle = borderSubtle,
        inactiveTrack = inactiveTrack,
        audioProgressTrack = audioProgressTrack,
        audioProgressBuffered = audioProgressBuffered,
        audioProgressFill = audioProgressFill,
        accent = accent,
        onAccent = onAccent,
        accentContainer = accentContainer,
        onAccentContainer = onAccentContainer,
        warning = warning,
        error = error,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        textTertiary = textTertiary,
    )
}

@Composable
fun OneFrameTheme(
    themeId: AppThemeId = AppThemeId.ZINC_LIGHT,
    followSystemTheme: Boolean = false,
    fontScale: Float = 1f,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val effectiveThemeId = if (followSystemTheme) {
        themeId.resolveThemeId(systemDark)
    } else {
        themeId
    }
    val highTextContrast = rememberHighTextContrast()
    val targetColors = remember(effectiveThemeId, highTextContrast) {
        effectiveThemeId.toPalette().withHighContrast(highTextContrast)
    }
    val previousTargetColors = remember { PreviousTargetColorsHolder(targetColors) }
    val animateColors = shouldAnimateThemeColors(previousTargetColors.value, targetColors)
    SideEffect { previousTargetColors.value = targetColors }
    val colors = animatedColors(targetColors, animate = animateColors)
    val baseDensity = LocalDensity.current
    val television = rememberTelevisionDevice()
    val televisionOrKeyboard = rememberTelevisionOrKeyboardInput()
    val combinedFontScale = remember(baseDensity.fontScale, fontScale, television) {
        computeCombinedFontScale(
            systemFontScale = baseDensity.fontScale,
            themeFontScale = fontScale,
            television = television,
        )
    }
    val scaledDensity = remember(baseDensity.density, combinedFontScale) {
        Density(
            density = baseDensity.density,
            fontScale = combinedFontScale,
        )
    }
    val currentAccent by rememberUpdatedState(targetColors.accent)
    val currentOnAccent by rememberUpdatedState(targetColors.onAccent)
    val currentTelevisionOrKeyboard by rememberUpdatedState(televisionOrKeyboard)
    val focusIndication = remember {
        AppFocusIndication(
            accentColor = { currentAccent },
            onAccentColor = { currentOnAccent },
            drawPressOverlay = true,
            enhancedForTv = { currentTelevisionOrKeyboard },
        )
    }
    CompositionLocalProvider(
        LocalAppColors provides colors,
        LocalDensity provides scaledDensity,
    ) {
        MaterialTheme(
            colorScheme = remember(targetColors) { targetColors.toColorScheme() },
            typography = AppTypography,
            shapes = AppShapes,
        ) {
            CompositionLocalProvider(LocalIndication provides focusIndication) {
                content()
            }
        }
    }
}
