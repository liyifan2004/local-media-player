/*
[INPUT]: 依赖 Compose Material3（DropdownMenu、MaterialTheme、LocalContentColor、MenuDefaults）、runtime（Composable、CompositionLocalProvider、LaunchedEffect、getValue、mutableStateOf、remember、setValue、withFrameNanos）、foundation（LocalIndication、clickable、interaction.MutableInteractionSource、layout）、ui（Modifier、focus.FocusRequester、focus.onFocusChanged、platform.LocalFocusManager、semantics.Role、unit.Dp、res.stringResource）、ui.theme（AppComponentTokens、AppFocusDefaults、AppIconSize、Spacing、appColors、rememberAppFocusIndication、rememberAppFocusIndicationForShape）与同包 rememberFocusReturnOnDismiss、rememberTelevisionOrKeyboardInput、initialFocusGroup、moveFocusOrClear
[OUTPUT]: 导出 AppDropdownMenu（主题化下拉菜单容器，可选 returnFocusRequester 与 focusCornerRadius；省略时按 shapes.medium 经 AppFocusDefaults.cornerRadiusFor 推导）与 AppDropdownMenuItem（菜单项唯一入口：共享 MutableInteractionSource + AppFocusIndication 焦点环、Role.Button、72dp/48dp 触达、始终保留 20dp 前导图标槽使全部菜单文字左对齐、支持 leadingIcon/trailingIcon/enabled/contentPadding）
[POS]: ui/components 的下拉菜单容器与菜单项组件。统一 surfaceElevated 容器、medium 圆角与 AppComponentTokens.MenuShadowElevation 低阴影，各页面菜单复用保持九套主题一致；内部经 LocalIndication 提供按菜单 shape 推导圆角的 AppFocusIndication，菜单项 AppDropdownMenuItem 显式以 rememberAppFocusIndicationForShape(shapes.medium) 绘制焦点环并保留按压覆盖层，避免 Material3 DropdownMenuItem 内置 ripple 绕过聚焦视觉；菜单项始终渲染固定 20dp 前导图标槽与 12dp 间距，无图标项留空槽位使带图标项与纯文字项文字起点一致；TV/键盘输入下展开后等待一帧将焦点移入菜单首个可聚焦项，以菜单容器 onFocusChanged 的 FocusState.hasFocus 判定成败（失败重试一次，仍失败时由 DropdownMenu 内容区获取的弹窗自身 LocalFocusManager 执行 moveFocusOrClear 兜底，焦点留在菜单窗口而不逃向遮罩后的父页面），关闭后仅在显式 returnFocusRequester 请求失败时回退到下一个可聚焦节点，未提供时保留调用方自身聚焦逻辑不抢占焦点。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppFocusDefaults
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.rememberAppFocusIndication
import com.liyifan.oneframe.ui.theme.rememberAppFocusIndicationForShape

@Composable
fun AppDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    returnFocusRequester: FocusRequester? = null,
    focusCornerRadius: Dp? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    rememberFocusReturnOnDismiss(
        visible = expanded,
        restoreRequester = returnFocusRequester,
    )
    val menuShape = MaterialTheme.shapes.medium
    val resolvedFocusCornerRadius = focusCornerRadius
        ?: AppFocusDefaults.cornerRadiusFor(menuShape, MaterialTheme.shapes)
    val menuFocusIndication = rememberAppFocusIndication(
        cornerRadius = resolvedFocusCornerRadius,
        drawPressOverlay = true,
    )
    val menuFocusRequester = remember { FocusRequester() }
    val televisionOrKeyboardInput = rememberTelevisionOrKeyboardInput()
    var menuHasFocus by remember { mutableStateOf(false) }
    var menuFocusFallbackRequested by remember { mutableStateOf(false) }
    LaunchedEffect(expanded, televisionOrKeyboardInput) {
        if (!expanded || !televisionOrKeyboardInput) return@LaunchedEffect
        menuHasFocus = false
        menuFocusFallbackRequested = false
        withFrameNanos { }
        runCatching { menuFocusRequester.requestFocus() }
        withFrameNanos { }
        var focused = menuHasFocus
        if (!focused) {
            withFrameNanos { }
            runCatching { menuFocusRequester.requestFocus() }
            withFrameNanos { }
            focused = menuHasFocus
        }
        if (!focused) {
            menuFocusFallbackRequested = true
        }
    }
    CompositionLocalProvider(LocalIndication provides menuFocusIndication) {
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismissRequest,
            modifier = modifier
                .onFocusChanged { menuHasFocus = it.hasFocus }
                .initialFocusGroup(menuFocusRequester),
            shape = menuShape,
            containerColor = appColors.surfaceElevated,
            tonalElevation = AppComponentTokens.NoElevation,
            shadowElevation = AppComponentTokens.MenuShadowElevation,
            content = {
                val menuFocusManager = LocalFocusManager.current
                LaunchedEffect(menuFocusFallbackRequested) {
                    if (menuFocusFallbackRequested) {
                        menuFocusManager.moveFocusOrClear()
                    }
                }
                content()
            },
        )
    }
}

/**
 * 统一菜单项：语义保持 Role.Button 菜单项，聚焦时绘制 AppFocusIndication 焦点环（含 TV 外圈增强与按压覆盖层），
 * 最小触达 48dp；页面不得再直接调用 Material3 DropdownMenuItem。
 */
@Composable
fun AppDropdownMenuItem(
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    contentPadding: PaddingValues = MenuDefaults.DropdownMenuItemContentPadding,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focusIndication = rememberAppFocusIndicationForShape(
        shape = MaterialTheme.shapes.medium,
        drawPressOverlay = true,
    )
    val contentColor = if (enabled) appColors.textPrimary else appColors.textTertiary
    val iconColor = if (enabled) appColors.textSecondary else appColors.textTertiary
    CompositionLocalProvider(LocalContentColor provides contentColor) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .heightIn(min = AppComponentTokens.TouchTarget)
                .clickable(
                    interactionSource = interactionSource,
                    indication = focusIndication,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                )
                .padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(AppIconSize.s20),
                contentAlignment = Alignment.Center,
            ) {
                if (leadingIcon != null) {
                    CompositionLocalProvider(LocalContentColor provides iconColor) {
                        leadingIcon()
                    }
                }
            }
            Spacer(Modifier.width(Spacing.s12))
            Box(modifier = Modifier.weight(1f)) {
                CompositionLocalProvider(LocalContentColor provides contentColor) {
                    text()
                }
            }
            if (trailingIcon != null) {
                Spacer(Modifier.width(Spacing.s12))
                CompositionLocalProvider(LocalContentColor provides iconColor) {
                    Box(
                        modifier = Modifier.size(AppIconSize.s24),
                        contentAlignment = Alignment.Center,
                    ) {
                        trailingIcon()
                    }
                }
            }
        }
    }
}
