/*
[INPUT]: 依赖 android.content.Context、kotlinx.coroutines.flow（MutableStateFlow、StateFlow、asStateFlow）与同包 AppPreferences
[OUTPUT]: 导出 AuthorizedSubtitleTreeAccess 接口（listTrees、addTree、removeTree、trees 状态流）与实现它的 AuthorizedSubtitleTreeStore（另提供进程内共享实例 shared(context)）；trees 状态流初值为空且读取时不读盘
[POS]: data 层的外挂字幕/歌词自助授权目录树持久化存储。经 AppPreferences 封装的 authorized_subtitle_trees 文件以换行分隔保存用户经 OpenDocumentTree 授权过的目录树 URI，addTree 去重并拒绝空白与含换行/空字符的非法值，removeTree 移除单个目录树，trees 状态流在增删后刷新供界面观察；读写异常经 AppPreferences 记录 AppLog 并安全回退，提供可注入 AppPreferences 的内部构造供单测替换。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** 已授权字幕/歌词目录树读写边界，供扫描器与播放页控制器注入与纯 JVM 测试替换。 */
interface AuthorizedSubtitleTreeAccess {
    fun listTrees(): List<String>
    fun addTree(treeUri: String): Boolean
    fun removeTree(treeUri: String): Boolean
    val trees: StateFlow<List<String>>
}

class AuthorizedSubtitleTreeStore internal constructor(
    private val preferences: AppPreferences,
) : AuthorizedSubtitleTreeAccess {
    constructor(context: Context) : this(AppPreferences(context, PREFERENCES_NAME, TAG))

    private var treesState: MutableStateFlow<List<String>>? = null

    /** 已授权目录树的可观察列表；初值为空且读取时不读盘，由控制器在 IO 线程读取并随增删刷新。 */
    override val trees: StateFlow<List<String>>
        get() = synchronized(this) {
            treesState ?: MutableStateFlow<List<String>>(emptyList()).also { state -> treesState = state }
        }

    /** 读取已持久化的目录树 URI 列表，保持授权顺序并去重；空值与损坏内容忽略。 */
    override fun listTrees(): List<String> {
        val raw = preferences.getString(KEY_AUTHORIZED_TREES, "读取授权目录树失败") ?: return emptyList()
        return raw.split(TREE_SEPARATOR)
            .map { treeUri -> treeUri.trim() }
            .filter { treeUri -> isValidTreeUri(treeUri) }
            .distinct()
    }

    /** 追加一个目录树 URI；已存在直接返回 true，非法参数或写入失败返回 false，不抛出异常。 */
    override fun addTree(treeUri: String): Boolean {
        val normalized = treeUri.trim()
        if (!isValidTreeUri(normalized)) return false
        val existing = listTrees()
        if (normalized in existing) return true
        val written = preferences.putString(
            KEY_AUTHORIZED_TREES,
            (existing + normalized).joinToString(TREE_SEPARATOR.toString()),
            "保存授权目录树失败 length=${normalized.length}",
        )
        publishTrees()
        return written
    }

    /** 移除一个目录树 URI；不存在直接返回 true，写入失败返回 false，不抛出异常。 */
    override fun removeTree(treeUri: String): Boolean {
        val normalized = treeUri.trim()
        val existing = listTrees()
        if (normalized !in existing) return true
        val remaining = existing - normalized
        val written = if (remaining.isEmpty()) {
            preferences.removeAll(listOf(KEY_AUTHORIZED_TREES), "清空授权目录树失败")
        } else {
            preferences.putString(
                KEY_AUTHORIZED_TREES,
                remaining.joinToString(TREE_SEPARATOR.toString()),
                "移除授权目录树失败 length=${normalized.length}",
            )
        }
        publishTrees()
        return written
    }

    private fun publishTrees() {
        synchronized(this) { treesState?.value = listTrees() }
    }

    private fun isValidTreeUri(treeUri: String): Boolean = treeUri.isNotEmpty() &&
        treeUri.length <= MAX_TREE_URI_LENGTH &&
        treeUri.none { char -> char == '\n' || char == '\r' || char == '\u0000' }

    companion object {
        private const val TAG = "AuthorizedSubtitleTreeStore"
        private const val PREFERENCES_NAME = "authorized_subtitle_trees"
        private const val KEY_AUTHORIZED_TREES = "tree_uris"
        private const val TREE_SEPARATOR = '\n'
        private const val MAX_TREE_URI_LENGTH = 8192

        @Volatile
        private var sharedInstance: AuthorizedSubtitleTreeStore? = null

        /** 进程内共享实例：字幕与歌词控制器共用同一份目录树与状态流。 */
        fun shared(context: Context): AuthorizedSubtitleTreeStore = sharedInstance ?: synchronized(this) {
            sharedInstance ?: AuthorizedSubtitleTreeStore(context.applicationContext)
                .also { instance -> sharedInstance = instance }
        }
    }
}
