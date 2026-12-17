/*
[INPUT]: 依赖 Compose 预览注解与布局（Preview、Column、Row、Box、background、padding、height、fillMaxWidth、fillMaxSize、Arrangement），依赖同包 OneFrameTheme、appColors、AppLayout、AppSpacing、Spacing、AppIconSize、AppIcons 与 domain.AppThemeId；依赖 ui.components（AppTopBar、AppPrimaryButton、AppSecondaryButton、AppTextButton、AppAlertDialog、AlertDialogInitialFocus、AppOutlinedTextField、AppCardContainer、ChoiceChip、SectionHeader、AppStatusMessage、AppMessageSeverity、EmptyState、DurationBadge、WatchStatusBadge、PlaybackProgressBar、PlayerSeekBar、SkeletonPlaceholder）
[OUTPUT]: 导出九套主题、1.4 倍/2.0 倍大字号、组件状态（加载/危险按钮/卡片/芯片）、RTL、确认对话框与播放器进度条拖动气泡预览（共 15 个 @Preview），供 Android Studio 与 android preview render 无设备出图
[POS]: ui/theme 的 Compose 视觉预览样本。只组合已有组件与令牌，不含业务状态，不改动真实页面；组件状态与对话框预览用于评审加载、危险操作、错误输入与弹层焦点态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.liyifan.oneframe.domain.AppThemeId
import com.liyifan.oneframe.ui.components.AlertDialogInitialFocus
import com.liyifan.oneframe.ui.components.AppAlertDialog
import com.liyifan.oneframe.ui.components.AppCardContainer
import com.liyifan.oneframe.ui.components.AppMessageSeverity
import com.liyifan.oneframe.ui.components.AppOutlinedTextField
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppSecondaryButton
import com.liyifan.oneframe.ui.components.AppStatusMessage
import com.liyifan.oneframe.ui.components.AppTextButton
import com.liyifan.oneframe.ui.components.AppTopBar
import com.liyifan.oneframe.ui.components.ChoiceChip
import com.liyifan.oneframe.ui.components.DurationBadge
import com.liyifan.oneframe.ui.components.EmptyState
import com.liyifan.oneframe.ui.components.PlaybackProgressBar
import com.liyifan.oneframe.ui.components.PlayerSeekBar
import com.liyifan.oneframe.ui.components.SectionHeader
import com.liyifan.oneframe.ui.components.SkeletonPlaceholder
import com.liyifan.oneframe.ui.components.WatchStatusBadge

@Composable
private fun DesignSystemPreviewContent(
    themeId: AppThemeId,
    fontScale: Float = 1f,
) {
    OneFrameTheme(themeId = themeId, followSystemTheme = false, fontScale = fontScale) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(appColors.background),
        ) {
            AppTopBar(
                title = "一格",
                subtitle = "本地音视频播放器",
                onBack = {},
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppLayout.screenHorizontal),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.blockGap),
            ) {
                SectionHeader(title = "外观", meta = themeId.title)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s8)) {
                    ChoiceChip(text = "全部", selected = true, onClick = {})
                    ChoiceChip(text = "视频", selected = false, onClick = {})
                    ChoiceChip(text = "音频", selected = false, onClick = {})
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppPrimaryButton(text = "导入文件夹", onClick = {})
                    AppSecondaryButton(text = "取消", onClick = {})
                }
                AppOutlinedTextField(
                    value = "",
                    onValueChange = {},
                    modifier = Modifier.fillMaxWidth(),
                    label = "标签名称",
                    placeholder = "输入标签名称",
                    leadingIcon = AppIcons.Sell,
                    leadingIconContentDescription = null,
                )
                AppOutlinedTextField(
                    value = "超长标签名称示例",
                    onValueChange = {},
                    modifier = Modifier.fillMaxWidth(),
                    isError = true,
                    label = "标签名称",
                    supportingText = "标签名称不能超过 24 个字符",
                )
                AppStatusMessage(
                    text = "无法读取该文件夹，请检查存储权限后重试。",
                    severity = AppMessageSeverity.ERROR,
                )
                AppStatusMessage(
                    text = "还有 3 个媒体文件未找到。",
                    severity = AppMessageSeverity.WARNING,
                )
                AppCardContainer {
                    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.inlineGap)) {
                        Text(
                            text = "示例媒体 · 第 1 集",
                            style = MaterialTheme.typography.titleSmall,
                            color = appColors.textPrimary,
                        )
                        Text(
                            text = "上次播放到 12:34 / 45:00",
                            style = MaterialTheme.typography.bodySmall,
                            color = appColors.textSecondary,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            DurationBadge(durationMs = 2_700_000L)
                            WatchStatusBadge(positionMs = 754_000L, durationMs = 2_700_000L)
                        }
                        PlaybackProgressBar(
                            progress = 0.28f,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                SkeletonPlaceholder(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(Spacing.s56),
                )
                EmptyState(
                    icon = AppIcons.FolderOpen,
                    title = "还没有媒体",
                    description = "导入一个本地文件夹，即可开始浏览与播放。",
                    action = {
                        AppPrimaryButton(text = "导入文件夹", onClick = {})
                    },
                )
                Spacer(Modifier.height(Spacing.s16))
            }
        }
    }
}

@Preview(name = "Zinc Light", group = "themes", widthDp = 360, heightDp = 900, showBackground = true)
@Composable
fun DesignSystemPreviewZincLight() {
    DesignSystemPreviewContent(AppThemeId.ZINC_LIGHT)
}

@Preview(name = "Zinc Dark", group = "themes", widthDp = 360, heightDp = 900, showBackground = true)
@Composable
fun DesignSystemPreviewZincDark() {
    DesignSystemPreviewContent(AppThemeId.ZINC_DARK)
}

@Preview(name = "Paper Cinnabar", group = "themes", widthDp = 360, heightDp = 900, showBackground = true)
@Composable
fun DesignSystemPreviewPaperCinnabar() {
    DesignSystemPreviewContent(AppThemeId.PAPER_CINNABAR)
}

@Preview(name = "Ink Gilt", group = "themes", widthDp = 360, heightDp = 900, showBackground = true)
@Composable
fun DesignSystemPreviewInkGilt() {
    DesignSystemPreviewContent(AppThemeId.INK_GILT)
}

@Preview(name = "Pine Persimmon", group = "themes", widthDp = 360, heightDp = 900, showBackground = true)
@Composable
fun DesignSystemPreviewPinePersimmon() {
    DesignSystemPreviewContent(AppThemeId.PINE_PERSIMMON)
}

@Preview(name = "Moon Bamboo", group = "themes", widthDp = 360, heightDp = 900, showBackground = true)
@Composable
fun DesignSystemPreviewMoonBamboo() {
    DesignSystemPreviewContent(AppThemeId.MOON_BAMBOO)
}

@Preview(name = "Rose Plum", group = "themes", widthDp = 360, heightDp = 900, showBackground = true)
@Composable
fun DesignSystemPreviewRosePlum() {
    DesignSystemPreviewContent(AppThemeId.ROSE_PLUM)
}

@Preview(name = "Night Berry", group = "themes", widthDp = 360, heightDp = 900, showBackground = true)
@Composable
fun DesignSystemPreviewNightBerry() {
    DesignSystemPreviewContent(AppThemeId.NIGHT_BERRY)
}

@Preview(name = "Amoled Black", group = "themes", widthDp = 360, heightDp = 900, showBackground = true)
@Composable
fun DesignSystemPreviewAmoledBlack() {
    DesignSystemPreviewContent(AppThemeId.AMOLED_BLACK)
}

@Preview(name = "Zinc Light Large Text", group = "font-scale", widthDp = 360, heightDp = 900, showBackground = true, fontScale = 1.4f)
@Composable
fun DesignSystemPreviewZincLightLargeText() {
    DesignSystemPreviewContent(AppThemeId.ZINC_LIGHT, fontScale = 1.4f)
}

@Preview(name = "Zinc Light Two X Text", group = "font-scale", widthDp = 360, heightDp = 900, showBackground = true, fontScale = 2.0f)
@Composable
fun DesignSystemPreviewZincLightTwoXText() {
    DesignSystemPreviewContent(AppThemeId.ZINC_LIGHT, fontScale = 2.0f)
}

@Composable
private fun ComponentStatePreviewContent(themeId: AppThemeId) {
    OneFrameTheme(themeId = themeId, followSystemTheme = false, fontScale = 1f) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(appColors.background)
                .padding(AppLayout.screenHorizontal),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.blockGap),
        ) {
            SectionHeader(title = "组件状态")
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s8)) {
                ChoiceChip(selected = true, onClick = {}) {
                    Text(
                        text = "已选",
                        style = MaterialTheme.typography.labelMedium,
                        color = appColors.onAccent,
                    )
                }
                ChoiceChip(
                    selected = false,
                    onClick = {},
                    role = androidx.compose.ui.semantics.Role.Checkbox,
                ) {
                    Text(
                        text = "未选",
                        style = MaterialTheme.typography.labelMedium,
                        color = appColors.textSecondary,
                    )
                }
            }
            AppCardContainer(elevated = true) {
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.inlineGap)) {
                    Text(
                        text = "elevated 卡片",
                        style = MaterialTheme.typography.titleSmall,
                        color = appColors.textPrimary,
                    )
                    Text(
                        text = "统一圆角、描边与内边距",
                        style = MaterialTheme.typography.bodySmall,
                        color = appColors.textSecondary,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s8)) {
                AppPrimaryButton(text = "处理中", onClick = {}, loading = true)
                AppSecondaryButton(text = "恢复默认", onClick = {}, destructive = true)
            }
            AppOutlinedTextField(
                value = "invalid",
                onValueChange = {},
                modifier = Modifier.fillMaxWidth(),
                isError = true,
                label = "媒体地址",
                errorMessage = "仅支持 HTTPS 链接",
            )
        }
    }
}

@Preview(name = "Component States", group = "components", widthDp = 360, heightDp = 640, showBackground = true)
@Composable
fun DesignSystemPreviewComponentStates() {
    ComponentStatePreviewContent(AppThemeId.ZINC_DARK)
}

@Preview(name = "Component States RTL", group = "components", widthDp = 360, heightDp = 640, showBackground = true, locale = "ar")
@Composable
fun DesignSystemPreviewComponentStatesRtl() {
    ComponentStatePreviewContent(AppThemeId.PAPER_CINNABAR)
}

@Preview(name = "Confirm Dialog", group = "overlays", widthDp = 360, heightDp = 640, showBackground = true)
@Composable
fun DesignSystemPreviewConfirmDialog() {
    OneFrameTheme(themeId = AppThemeId.ZINC_LIGHT, followSystemTheme = false, fontScale = 1f) {
        AppAlertDialog(
            onDismissRequest = {},
            title = {
                Text(
                    text = "移除导入的文件夹",
                    style = MaterialTheme.typography.titleMedium,
                    color = appColors.textPrimary,
                )
            },
            text = {
                Text(
                    text = "原文件不会被删除，重新导入同一路径可恢复播放记录。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = appColors.textSecondary,
                )
            },
            confirmButton = {
                AppTextButton(onClick = {}) {
                    Text(text = "移除", color = appColors.error)
                }
            },
            dismissButton = {
                AppTextButton(onClick = {}) {
                    Text(text = "取消", color = appColors.textPrimary)
                }
            },
            initialFocus = AlertDialogInitialFocus.DISMISS,
        )
    }
}

@Preview(name = "Player Seek Bar Scrub", group = "overlays", widthDp = 360, heightDp = 260, showBackground = true)
@Composable
fun DesignSystemPreviewPlayerSeekBar() {
    OneFrameTheme(themeId = AppThemeId.ZINC_DARK, followSystemTheme = false, fontScale = 1f) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(appColors.background)
                .padding(AppLayout.screenHorizontal),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.blockGap),
        ) {
            SectionHeader(title = "播放器进度条")
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(Spacing.s96),
                contentAlignment = Alignment.Center,
            ) {
                PlayerSeekBar(
                    positionMs = 30_000L,
                    bufferedPositionMs = 45_000L,
                    durationMs = 60_000L,
                    isScrubbing = true,
                    onScrubStart = {},
                    onScrub = {},
                    onScrubEnd = {},
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
