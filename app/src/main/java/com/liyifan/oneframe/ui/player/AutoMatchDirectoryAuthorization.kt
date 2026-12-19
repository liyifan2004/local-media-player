/*
[INPUT]: 依赖 android.net.Uri、androidx.activity.compose.rememberLauncherForActivityResult、Compose runtime（Composable、remember、rememberSaveable、rememberUpdatedState、mutableStateOf）、同包 AppInitiatedOpenDocumentTreeContract 与 launchAppInitiatedExternalActivity
[OUTPUT]: 导出 AutoMatchDirectoryTarget、AuthorizedTreePicker 与 rememberAuthorizedTreePicker 可组合函数；另导出 AutoMatchDirectoryState 与 authorizedTreeDisplayName（剥离存储卷前缀）
[POS]: ui/player 的 SAF 目录授权选择器。发起授权时用 rememberSaveable 快照当前媒体 itemId+URI+文件名+存储根相对目录，经 AppInitiatedOpenDocumentTreeContract 启动 OpenDocumentTree（叠加 FLAG_ACTIVITY_NO_USER_ACTION），启动前由 launchAppInitiatedExternalActivity 标记抑制自动画中画并在启动失败时清空快照；用户确认后把目录树 URI 与快照目标交回字幕/歌词控制器；取消、切集或快照缺失时不回调。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.liyifan.oneframe.domain.SubtitleAutoMatchPolicy

/** 发起目录授权时的当前媒体快照，用于选择器返回后校验媒体未切集。 */
/** 外挂字幕/歌词自动匹配的目录授权界面状态：媒体目录是否可授权、是否已被已授权树覆盖、已授权树列表。 */
internal data class AutoMatchDirectoryState(
    val eligible: Boolean = false,
    val covered: Boolean = false,
    val trees: List<String> = emptyList(),
)

/** 已授权目录树的展示名：剥离存储卷前缀后显示可读相对路径（如 Movies/Season 1），根目录回退本地化名称。 */
internal fun authorizedTreeDisplayName(treeUri: String, rootFallback: String): String {
    val decoded = Uri.decode(treeUri.substringAfterLast('/'))
    return SubtitleAutoMatchPolicy.treeRootDirectory(decoded).ifBlank { rootFallback }
}

internal data class AutoMatchDirectoryTarget(
    val itemId: Long,
    val mediaUri: String,
    val mediaFileName: String,
    val mediaRelativePath: String,
)

/** 目录授权选择器句柄：携带当前媒体快照启动 OpenDocumentTree，返回是否成功发起。 */
internal class AuthorizedTreePicker internal constructor(
    private val launchPicker: (AutoMatchDirectoryTarget) -> Boolean,
) {
    fun launch(target: AutoMatchDirectoryTarget): Boolean = launchPicker(target)
}

@Composable
internal fun rememberAuthorizedTreePicker(
    onPicked: (treeUri: Uri, target: AutoMatchDirectoryTarget) -> Unit,
): AuthorizedTreePicker {
    var pendingItemId by rememberSaveable { mutableStateOf(Long.MIN_VALUE) }
    var pendingMediaUri by rememberSaveable { mutableStateOf("") }
    var pendingMediaFileName by rememberSaveable { mutableStateOf("") }
    var pendingMediaRelativePath by rememberSaveable { mutableStateOf("") }
    val latestOnPicked by rememberUpdatedState(onPicked)
    val launcher = rememberLauncherForActivityResult(
        AppInitiatedOpenDocumentTreeContract,
    ) { treeUri ->
        val target = if (pendingItemId != Long.MIN_VALUE) {
            AutoMatchDirectoryTarget(
                itemId = pendingItemId,
                mediaUri = pendingMediaUri,
                mediaFileName = pendingMediaFileName,
                mediaRelativePath = pendingMediaRelativePath,
            )
        } else {
            null
        }
        pendingItemId = Long.MIN_VALUE
        pendingMediaUri = ""
        pendingMediaFileName = ""
        pendingMediaRelativePath = ""
        if (treeUri != null && target != null) {
            latestOnPicked(treeUri, target)
        }
    }
    return remember(launcher) {
        AuthorizedTreePicker { target ->
            pendingItemId = target.itemId
            pendingMediaUri = target.mediaUri
            pendingMediaFileName = target.mediaFileName
            pendingMediaRelativePath = target.mediaRelativePath
            val launched = launchAppInitiatedExternalActivity {
                launcher.launch(null)
            }
            if (!launched) {
                pendingItemId = Long.MIN_VALUE
                pendingMediaUri = ""
                pendingMediaFileName = ""
                pendingMediaRelativePath = ""
            }
            launched
        }
    }
}
