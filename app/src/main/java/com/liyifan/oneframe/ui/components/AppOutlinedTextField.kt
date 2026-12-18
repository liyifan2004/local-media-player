/*
[INPUT]: 依赖 Compose foundation（BasicTextField、interaction.MutableInteractionSource/collectIsFocusedAsState、background/border/clip、布局、shape.Shape）、Material3（Icon/Text/MaterialTheme/LocalContentColor）、runtime（Composable/CompositionLocalProvider/getValue/remember）、foundation 文本键盘（KeyboardOptions/KeyboardActions）、ui.graphics（SolidColor、ImageVector）、ui.semantics（error、semantics）、ui.text.TextStyle、ui.theme（appColors、controlBorder、AppComponentTokens、Spacing）
[OUTPUT]: 导出 AppOutlinedTextField 统一填充式输入框组件与 internal resolveTextFieldVisualState 纯规则；surfaceElevated 填充容器、1dp controlBorder/accent/error/borderSubtle 描边、shapes.small/medium 圆角、48dp 最小高度、可选 label/placeholder/supportingText/errorMessage/leading/trailing 图标、IME/键盘动作、禁用态与 error 语义关联
[POS]: ui/components 的唯一输入框入口。搜索框、重命名与网络地址弹窗、标签输入等统一经 BasicTextField + decorationBox 绘制填充式外观，保持调用方传入 modifier 上的 focusRequester/semantics/liveRegion；error 语义只取非空 errorMessage，缺省时即使 isError 也不把 supportingText/计数当错误描述或设置 error 语义。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.controlBorder

internal enum class AppTextFieldVisualState {
    DISABLED,
    ERROR,
    FOCUSED,
    DEFAULT,
}

internal fun resolveTextFieldVisualState(
    enabled: Boolean,
    isError: Boolean,
    focused: Boolean,
): AppTextFieldVisualState = when {
    !enabled -> AppTextFieldVisualState.DISABLED
    isError -> AppTextFieldVisualState.ERROR
    focused -> AppTextFieldVisualState.FOCUSED
    else -> AppTextFieldVisualState.DEFAULT
}

@Composable
fun AppOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    isError: Boolean = false,
    label: String? = null,
    placeholder: String? = null,
    supportingText: String? = null,
    errorMessage: String? = null,
    leadingIcon: ImageVector? = null,
    leadingIconContentDescription: String? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    textStyle: TextStyle = MaterialTheme.typography.bodyMedium,
    shape: Shape = MaterialTheme.shapes.small,
) {
    val normalizedError = errorMessage?.takeIf { it.isNotBlank() }
    val visibleSupporting = when {
        isError && normalizedError != null -> normalizedError
        else -> supportingText
    }
    val fieldModifier = if (isError && normalizedError != null) {
        modifier.semantics { error(normalizedError) }
    } else {
        modifier
    }
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val visualState = resolveTextFieldVisualState(
        enabled = enabled,
        isError = isError,
        focused = focused,
    )
    val borderColor = when (visualState) {
        AppTextFieldVisualState.DISABLED -> appColors.borderSubtle
        AppTextFieldVisualState.ERROR -> appColors.error
        AppTextFieldVisualState.FOCUSED -> appColors.accent
        AppTextFieldVisualState.DEFAULT -> appColors.controlBorder
    }
    val labelColor = when (visualState) {
        AppTextFieldVisualState.DISABLED -> appColors.textTertiary
        AppTextFieldVisualState.ERROR -> appColors.error
        AppTextFieldVisualState.FOCUSED -> appColors.accent
        AppTextFieldVisualState.DEFAULT -> appColors.textTertiary
    }
    val iconTint = when (visualState) {
        AppTextFieldVisualState.DISABLED -> appColors.textTertiary
        AppTextFieldVisualState.ERROR -> appColors.error
        else -> appColors.textSecondary
    }
    val textColor = if (enabled) appColors.textPrimary else appColors.textTertiary
    val supportingColor = if (isError && normalizedError != null) appColors.error else appColors.textTertiary
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = fieldModifier,
        enabled = enabled,
        singleLine = singleLine,
        textStyle = textStyle.copy(color = textColor),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        interactionSource = interactionSource,
        cursorBrush = SolidColor(if (isError) appColors.error else appColors.accent),
        decorationBox = { innerTextField ->
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = AppComponentTokens.TouchTarget)
                        .clip(shape)
                        .background(appColors.surfaceElevated)
                        .border(AppComponentTokens.CardBorderWidth, borderColor, shape)
                        .padding(horizontal = Spacing.s12),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (leadingIcon != null) {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = leadingIconContentDescription,
                            tint = iconTint,
                            modifier = Modifier.size(AppComponentTokens.FieldLeadingIconSize),
                        )
                        Spacer(Modifier.width(Spacing.s8))
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = Spacing.s8),
                    ) {
                        if (label != null) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = labelColor,
                            )
                        }
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (value.isEmpty() && placeholder != null) {
                                Text(
                                    text = placeholder,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = appColors.textTertiary,
                                )
                            }
                            innerTextField()
                        }
                    }
                    if (trailingIcon != null) {
                        Spacer(Modifier.width(Spacing.s4))
                        CompositionLocalProvider(LocalContentColor provides iconTint) {
                            trailingIcon()
                        }
                    }
                }
                if (visibleSupporting != null) {
                    Text(
                        text = visibleSupporting,
                        style = MaterialTheme.typography.bodySmall,
                        color = supportingColor,
                        modifier = Modifier.padding(start = Spacing.s12, top = Spacing.s4),
                    )
                }
            }
        },
    )
}
