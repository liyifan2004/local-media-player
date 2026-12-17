/*
[INPUT]: 依赖 Compose Material3 TopAppBar、TopAppBarDefaults、HorizontalDivider、Icon、MaterialTheme、AppIcons.ArrowBack、foundation.focusable、foundation.interaction.MutableInteractionSource、runtime（Composable、remember）、ui.platform.LocalDensity、semantics（heading、paneTitle、semantics）、ui.res.stringResource 与 R.string.components_back、ui.unit.sp；依赖同包 AppFocusIconButton、appFocusRing 与 rememberTelevisionDevice；依赖 domain.FontScaleOption 与 ui.theme（AppComponentTokens、Spacing、appColors、MotionDuration、MotionEasing）
[OUTPUT]: 导出 AppTopBar 统一顶栏可组合函数（可选返回按钮、标题与副标题、右侧操作区，底部 1dp 发丝分隔线；标题带 heading 语义、根容器带 paneTitle；TV/非触屏设备隐藏屏幕返回按钮并把标题区设为可聚焦且合并语义的兜底焦点节点；返回按钮默认内容描述取字符串资源；字体倍率 ≥ FontScaleOption.XLARGE.scale（1.3×）时标题与副标题允许两行并按行高动态扩展 expandedHeight 避免截断）
[POS]: ui/components 的顶部导航统一组件。首页、设置、导入、目录页共用它，经 appTopSafeInsets 始终避让状态栏、横向系统栏与屏幕开孔（即使系统栏显隐切换或转场期间），过扫描安全边距由 AppNavHost 统一提供；标题切换进入用 EmphasizedDecelerate、退出用 EmphasizedAccelerate 曲线；大字体会按标题/副标题行高计算 expandedHeight 并允许 maxLines=2 换行（fontScale ≥ FontScaleOption.XLARGE.scale 即 1.3× 触发，常规字号保持单行 64dp 高度）；TV/非触屏设备不渲染虚拟返回按钮，标题容器经 appFocusRing + focusable(mergeDescendants) 成为可聚焦兜底节点，确保页面对顶栏焦点组 requestFocus 时即使 actions 为空也不会静默落空；返回按钮统一复用 AppFocusIconButton（AppComponentTokens.IconButtonCornerRadius 焦点环），与其他图标操作保持同一焦点视觉。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.liyifan.oneframe.domain.FontScaleOption
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.R
import com.liyifan.oneframe.ui.theme.MotionDuration
import com.liyifan.oneframe.ui.theme.MotionEasing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    backContentDescription: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val backDescription = backContentDescription ?: stringResource(R.string.components_back)
    val televisionDevice = rememberTelevisionDevice()
    val density = LocalDensity.current
    val wrapText = shouldWrapAppTopBarText(density.fontScale)
    val titleLines = if (wrapText) MAX_TITLE_LINES else 1
    val subtitleLines = when {
        subtitle == null -> 0
        wrapText -> MAX_SUBTITLE_LINES
        else -> 1
    }
    val titleStyle = MaterialTheme.typography.titleLarge
    val subtitleStyle = MaterialTheme.typography.bodySmall
    val titleInteractionSource = remember { MutableInteractionSource() }
    val titleFocusModifier = if (televisionDevice) {
        Modifier
            .appFocusRing(
                interactionSource = titleInteractionSource,
                cornerRadius = AppComponentTokens.ShapeCornerRadiusSmall,
            )
            .focusable(interactionSource = titleInteractionSource)
            .semantics(mergeDescendants = true) { }
    } else {
        Modifier
    }
    val expandedHeight = if (!wrapText) {
        TopAppBarDefaults.TopAppBarExpandedHeight
    } else {
        val textHeightDp = with(density) {
            (
                titleStyle.lineHeight.value * titleLines +
                    subtitleStyle.lineHeight.value * subtitleLines
                ).sp.toDp()
        }
        (textHeightDp + VERTICAL_TEXT_PADDING).coerceAtLeast(
            TopAppBarDefaults.TopAppBarExpandedHeight,
        )
    }
    Column(
        modifier = modifier.semantics { paneTitle = title },
    ) {
        TopAppBar(
            expandedHeight = expandedHeight,
            windowInsets = appTopSafeInsets(),
            title = {
                Column(modifier = titleFocusModifier) {
                    AnimatedContent(
                        targetState = title,
                        transitionSpec = {
                            fadeIn(tween(MotionDuration.Standard, easing = MotionEasing.EmphasizedDecelerate))
                                .togetherWith(
                                    fadeOut(tween(MotionDuration.Fast, easing = MotionEasing.EmphasizedAccelerate)),
                                )
                        },
                        label = "app-top-bar-title",
                    ) { animatedTitle ->
                        Text(
                            text = animatedTitle,
                            style = titleStyle,
                            color = appColors.textPrimary,
                            maxLines = titleLines,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.semantics { heading() },
                        )
                    }
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            style = subtitleStyle,
                            color = appColors.textTertiary,
                            maxLines = if (subtitleLines > 0) subtitleLines else 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            },
            navigationIcon = {
                if (onBack != null && !televisionDevice) {
                    AppFocusIconButton(
                        onClick = onBack,
                        focusCornerRadius = AppComponentTokens.IconButtonCornerRadius,
                    ) {
                        Icon(
                            imageVector = AppIcons.ArrowBack,
                            contentDescription = backDescription,
                            tint = appColors.textPrimary,
                        )
                    }
                }
            },
            actions = actions,
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = appColors.background,
                titleContentColor = appColors.textPrimary,
                actionIconContentColor = appColors.textSecondary,
                navigationIconContentColor = appColors.textPrimary,
            ),
        )
        HorizontalDivider(color = appColors.borderSubtle)
    }
}

/** 应用最大档字体倍率（FontScaleOption.XLARGE.scale = 1.3×）及以上触发顶栏标题/副标题两行换行。 */
internal fun shouldWrapAppTopBarText(fontScale: Float): Boolean =
    fontScale >= FontScaleOption.XLARGE.scale

private const val MAX_TITLE_LINES = 2
private const val MAX_SUBTITLE_LINES = 2
private val VERTICAL_TEXT_PADDING = Spacing.s16
