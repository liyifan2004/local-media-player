/*
[INPUT]: 依赖 Compose Material3 OutlinedTextField/Icon/Text/MaterialTheme、foundation 文本键盘（KeyboardOptions/KeyboardActions）、foundation.shape.Shape、runtime Composable、ui.text.TextStyle/ImageVector、ui.unit.AppIconSize、ui.theme（appColors、appOutlinedTextFieldColors、AppComponentTokens）
[OUTPUT]: 导出 AppOutlinedTextField 统一输入框组件（统一 surfaceElevated 容器、controlBorder/accent 边框、error 状态、可选标签/占位/辅助说明/前置与后置图标、shapes.small 圆角）
[POS]: ui/components 的唯一输入框入口。搜索框、重命名与网络地址弹窗、标签输入等应通过它复用 appOutlinedTextFieldColors() 与语义标签，页面不再直接调用 OutlinedTextFieldDefaults.colors；保持调用方传入 modifier 上的 focusRequester/semantics。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.Shape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.appOutlinedTextFieldColors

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
    leadingIcon: ImageVector? = null,
    leadingIconContentDescription: String? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    textStyle: TextStyle = MaterialTheme.typography.bodyMedium,
    shape: Shape = MaterialTheme.shapes.small,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        isError = isError,
        singleLine = singleLine,
        textStyle = textStyle,
        label = label?.let { text ->
            {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        },
        placeholder = placeholder?.let { text ->
            {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = appColors.textTertiary,
                )
            }
        },
        leadingIcon = leadingIcon?.let { icon ->
            {
                Icon(
                    imageVector = icon,
                    contentDescription = leadingIconContentDescription,
                    modifier = Modifier.size(AppComponentTokens.FieldLeadingIconSize),
                )
            }
        },
        trailingIcon = trailingIcon,
        supportingText = supportingText?.let { text ->
            {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isError) appColors.error else appColors.textTertiary,
                )
            }
        },
        shape = shape,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        colors = appOutlinedTextFieldColors(),
    )
}
