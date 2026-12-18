/*
[INPUT]: 依赖 android.content.Context、data.AppPreferences（惰性获取偏好文件、安全编辑与异常记录）与 domain.MediaSortField、domain.SortDirection；仅使用 Kotlin 标准库与 java.util.Locale
[OUTPUT]: 导出 FolderPreferences 数据模型、FolderPreferencesStore 接口、SharedPreferencesFolderPreferencesStore（prefs 名 folder_preferences，键 sort_field/sort_direction/grid_mode，可经内部构造注入 AppPreferences）与纯编解码对象 FolderPreferencesCodec
[POS]: ui/folder 的浏览偏好持久化边界。保存排序字段、排序方向与网格/列表视图；FolderPreferencesStore 供 FolderViewModel 注入与单元测试替换；SharedPreferencesFolderPreferencesStore 经 AppPreferences 在首次读写时才获取偏好文件，构造期不触发磁盘 XML 解析，load/save 由调用方在 IO 或挂起路径调用，解析未知或非法值回退默认，读写异常记录 AppLog 并回退不影响目录页主流程。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import android.content.Context
import com.liyifan.oneframe.data.AppPreferences
import com.liyifan.oneframe.domain.MediaSortField
import com.liyifan.oneframe.domain.SortDirection
import java.util.Locale

/** 目录页跨会话保留的浏览偏好；默认值与 FolderUiState 一致：名称升序、网格视图。 */
data class FolderPreferences(
    val sortField: MediaSortField = MediaSortField.NAME,
    val sortDirection: SortDirection = SortDirection.ASC,
    val gridMode: Boolean = true,
)

interface FolderPreferencesStore {
    fun load(): FolderPreferences
    fun save(preferences: FolderPreferences)
}

/** 偏好键值纯编解码：枚举按小写名存储，解析忽略大小写与首尾空白，未知或空值回退默认。 */
object FolderPreferencesCodec {
    const val KEY_SORT_FIELD = "sort_field"
    const val KEY_SORT_DIRECTION = "sort_direction"
    const val KEY_GRID_MODE = "grid_mode"

    fun encodeSortField(field: MediaSortField): String = field.name.lowercase(Locale.ROOT)

    fun encodeSortDirection(direction: SortDirection): String = direction.name.lowercase(Locale.ROOT)

    fun parseSortField(raw: String?, default: MediaSortField = MediaSortField.NAME): MediaSortField =
        parseEnum(raw = raw, entries = MediaSortField.entries, default = default)

    fun parseSortDirection(raw: String?, default: SortDirection = SortDirection.ASC): SortDirection =
        parseEnum(raw = raw, entries = SortDirection.entries, default = default)

    fun parseGridMode(raw: Boolean?, default: Boolean = true): Boolean = raw ?: default

    fun decode(
        sortFieldRaw: String?,
        sortDirectionRaw: String?,
        gridModeRaw: Boolean?,
    ): FolderPreferences = FolderPreferences(
        sortField = parseSortField(sortFieldRaw),
        sortDirection = parseSortDirection(sortDirectionRaw),
        gridMode = parseGridMode(gridModeRaw),
    )

    private fun <T : Enum<T>> parseEnum(raw: String?, entries: List<T>, default: T): T {
        val normalized = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return default
        return entries.firstOrNull { entry -> entry.name.equals(normalized, ignoreCase = true) } ?: default
    }
}

class SharedPreferencesFolderPreferencesStore internal constructor(
    private val preferences: AppPreferences,
) : FolderPreferencesStore {
    constructor(context: Context) : this(AppPreferences(context, PREFERENCES_NAME, TAG))

    override fun load(): FolderPreferences = runCatching {
        FolderPreferencesCodec.decode(
            sortFieldRaw = preferences.readString(FolderPreferencesCodec.KEY_SORT_FIELD, null),
            sortDirectionRaw = preferences.readString(FolderPreferencesCodec.KEY_SORT_DIRECTION, null),
            gridModeRaw = preferences.getBoolean(FolderPreferencesCodec.KEY_GRID_MODE, FolderPreferences().gridMode),
        )
    }.getOrElse { FolderPreferences() }

    override fun save(preferencesModel: FolderPreferences) {
        runCatching {
            preferences.edit("保存目录偏好失败")
                .putString(
                    FolderPreferencesCodec.KEY_SORT_FIELD,
                    FolderPreferencesCodec.encodeSortField(preferencesModel.sortField),
                )
                .putString(
                    FolderPreferencesCodec.KEY_SORT_DIRECTION,
                    FolderPreferencesCodec.encodeSortDirection(preferencesModel.sortDirection),
                )
                .putBoolean(FolderPreferencesCodec.KEY_GRID_MODE, preferencesModel.gridMode)
                .apply()
        }
    }

    companion object {
        const val PREFERENCES_NAME = "folder_preferences"
        private const val TAG = "FolderPreferences"
    }
}
