/*
[INPUT]: 依赖 Compose foundation.layout（Row、Spacer、fillMaxWidth、padding、width）、material3（MaterialTheme、Text）、ui.Modifier、semantics（heading、paneTitle、semantics）、text.style.TextOverflow、ui.res.stringResource 与 R.string 的 history_date_header_* 字符串资源；依赖 domain.HistoryDateLabel（结构化日期标题）与 java.util.Locale；依赖 ui.theme（appColors、AppSpacing、tabular）
[OUTPUT]: 导出 HistoryDateHeader 可组合函数（日期分组标题：标签文本 + 条数说明，heading 与 paneTitle 语义）与 formatHistoryDateLabel 纯格式化函数（把 HistoryDateLabel 按调用方传入的中英文案与格式串渲染）
[POS]: ui/history 的播放历史日期分组标题行。HistoryScreen 的 HistoryList 在每个日期组条目之前插入该组件，并用资源文案经 formatHistoryDateLabel 生成日期标签；标签单行省略、条数等宽数字，超出长日期不撑破布局。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.history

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
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.HistoryDateLabel
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.tabular
import java.util.Locale

/** 把结构化日期标题按调用方提供的文案与格式串渲染；格式串占位符须与对应语言资源一致。 */
internal fun formatHistoryDateLabel(
    label: HistoryDateLabel,
    todayText: String,
    yesterdayText: String,
    unknownText: String,
    monthDayFormat: String,
    fullDateFormat: String,
): String = when (label) {
    HistoryDateLabel.Today -> todayText
    HistoryDateLabel.Yesterday -> yesterdayText
    HistoryDateLabel.Unknown -> unknownText
    is HistoryDateLabel.MonthDay -> String.format(
        Locale.ROOT,
        monthDayFormat,
        label.month,
        label.day,
    )
    is HistoryDateLabel.FullDate -> String.format(
        Locale.ROOT,
        fullDateFormat,
        label.year,
        label.month,
        label.day,
    )
}

@Composable
internal fun HistoryDateHeader(
    label: String,
    count: Int,
    modifier: Modifier = Modifier,
) {
    val countText = stringResource(R.string.history_date_header_count, count)
    val paneTitleText = stringResource(
        R.string.history_date_header_pane_title,
        label,
        count,
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                heading()
                paneTitle = paneTitleText
            }
            .padding(vertical = AppSpacing.tightGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = appColors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(AppSpacing.inlineGap))
        Text(
            text = countText,
            style = MaterialTheme.typography.bodySmall.tabular(),
            color = appColors.textTertiary,
            maxLines = 1,
        )
    }
}
