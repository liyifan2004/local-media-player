/*
[INPUT]: 依赖 android.app.Activity、android.content.Context、ContextWrapper
[OUTPUT]: 导出 Context.findActivity 扩展（向上查找宿主 Activity）
[POS]: ui 层的通用 Context 扩展。导入页权限判断与播放器沉浸式系统栏控制都通过它获取 Activity。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
