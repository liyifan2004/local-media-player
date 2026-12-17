/*
[INPUT]: 依赖 Compose Material3 TopAppBar、TopAppBarDefaults、HorizontalDivider、Icon、MaterialTheme、AppIcons.ArrowBack、runtime.Composable、semantics（heading、paneTitle）、ui.res.stringResource 与 R.string.components_back；依赖同包 AppFocusIconButton 与 rememberTelevisionDevice；依赖 ui.theme（appColors、MotionDuration、MotionEasing）
[OUTPUT]: 导出 AppTopBar 统一顶栏可组合函数（可选返回按钮、标题与副标题、右侧操作区，底部 1dp 发丝分隔线；标题带 heading 语义、根容器带 paneTitle；TV/非触屏设备隐藏屏幕返回按钮；返回按钮默认内容描述取字符串资源）
[POS]: ui/components 的顶部导航统一组件。首页、设置、导入、目录页共用它，经 appTopSafeInsets 始终避让状态栏、横向系统栏与屏幕开孔（即使系统栏显隐切换或转场期间），过扫描安全边距由 AppNavHost 统一提供；标题切换进入用 EmphasizedDecelerate、退出用 EmphasizedAccelerate 曲线；TV/非触屏设备不渲染虚拟返回按钮、把首焦点留给页面主操作；返回按钮统一复用 AppFocusIconButton（圆角 24dp 焦点环），与其他图标操作保持同一焦点视觉。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.R
import com.liyifan.oneframe.ui.theme.MotionDuration
import com.liyifan.oneframe.ui.theme.MotionEasing
import com.liyifan.oneframe.ui.theme.appColors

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
    Column(
        modifier = modifier.semantics { paneTitle = title },
    ) {
        TopAppBar(
            windowInsets = appTopSafeInsets(),
            title = {
                Column {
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
                            style = MaterialTheme.typography.titleLarge,
                            color = appColors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.semantics { heading() },
                        )
                    }
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = appColors.textTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            },
            navigationIcon = {
                if (onBack != null && !televisionDevice) {
                    AppFocusIconButton(
                        onClick = onBack,
                        focusCornerRadius = 24.dp,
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
