/*
[INPUT]: 依赖 androidx.compose.foundation.layout、material3.Text、MaterialTheme、semantics heading 与 semantics；依赖 ui.theme（appColors、AppSpacing、tabular）
[OUTPUT]: 导出 SectionHeader 区块标题组件（带标题语义的主标题 + 可选数量说明 + 可选右侧 trailing 操作槽）
[POS]: ui/components 的区块标题统一组件。首页、目录页、导入页共用，仅用字号与颜色区分层级，不使用装饰性色条；计数 meta 使用等宽数字特性；trailing 槽供区块标题右侧放置文本按钮等操作。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.tabular

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    meta: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = AppSpacing.tightGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = appColors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        if (meta != null) {
            Spacer(Modifier.width(AppSpacing.inlineGap))
            Text(
                text = meta,
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = appColors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        if (trailing != null) {
            if (meta == null) Spacer(Modifier.weight(1f))
            trailing()
        }
    }
}
