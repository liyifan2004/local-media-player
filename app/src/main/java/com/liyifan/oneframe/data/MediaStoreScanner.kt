/*
[INPUT]: 依赖 android.content.ContentResolver、MediaStore、Build、Environment、util.AppLog；依赖 domain.MediaCandidate、MediaType
[OUTPUT]: 导出 MediaStoreScanResult、MediaStoreScanner.scan 与 scanWithPermissions（扫描设备音视频文件并给出相对存储根的目录路径与因缺少分类权限被跳过的媒体类型）
[POS]: data 层的系统媒体库读取器。ImportViewModel 获得权限后调用它；查询 SecurityException 记录 AppLog 后按空结果降级并标记该媒体类型缺少权限；只读 MediaStore，不写文件。目录路径优先取 RELATIVE_PATH（API 29+），旧版本从 DATA 推导。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import android.content.ContentResolver
import android.content.ContentUris
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.liyifan.oneframe.domain.MediaCandidate
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.util.AppLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 扫描结果：候选项与因缺少分类权限而被跳过的媒体类型集合（Android 13+ 音视频分开授权）。 */
data class MediaStoreScanResult(
    val candidates: List<MediaCandidate>,
    val deniedMediaTypes: Set<MediaType> = emptySet(),
)

object MediaStoreScanner {
    private const val TAG = "MediaStoreScanner"

    suspend fun scan(contentResolver: ContentResolver): List<MediaCandidate> =
        scanWithPermissions(contentResolver).candidates

    suspend fun scanWithPermissions(contentResolver: ContentResolver): MediaStoreScanResult =
        withContext(Dispatchers.IO) {
            val videos = queryCollection(
                contentResolver = contentResolver,
                collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                mediaType = MediaType.VIDEO,
            )
            val audios = queryCollection(
                contentResolver = contentResolver,
                collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                mediaType = MediaType.AUDIO,
            )
            val denied = buildSet {
                if (videos.denied) add(MediaType.VIDEO)
                if (audios.denied) add(MediaType.AUDIO)
            }
            MediaStoreScanResult(
                candidates = (videos.candidates + audios.candidates)
                    .sortedByDescending { it.dateModifiedMs },
                deniedMediaTypes = denied,
            )
        }

    private data class CollectionQueryResult(
        val candidates: List<MediaCandidate>,
        val denied: Boolean,
    )

    @Suppress("DEPRECATION")
    private fun queryCollection(
        contentResolver: ContentResolver,
        collection: Uri,
        mediaType: MediaType,
    ): CollectionQueryResult {
        val hasRelativePath = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        val projection = buildList {
            add(MediaStore.MediaColumns._ID)
            add(MediaStore.MediaColumns.DISPLAY_NAME)
            add(MediaStore.MediaColumns.DURATION)
            add(MediaStore.MediaColumns.SIZE)
            add(MediaStore.MediaColumns.DATA)
            add(MediaStore.MediaColumns.DATE_MODIFIED)
            if (hasRelativePath) add(MediaStore.MediaColumns.RELATIVE_PATH)
        }.toTypedArray()

        val storageRoot = Environment.getExternalStorageDirectory().absolutePath.trimEnd('/')
        val results = mutableListOf<MediaCandidate>()
        var denied = false
        val cursor: Cursor? = try {
            contentResolver.query(
                collection,
                projection,
                null,
                null,
                "${MediaStore.MediaColumns.DATE_MODIFIED} DESC",
            )
        } catch (error: SecurityException) {
            AppLog.w(TAG, "查询系统媒体库失败 type=$mediaType", error)
            denied = true
            null
        }
        cursor?.use {
            val idColumn = it.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val nameColumn = it.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
            val durationColumn = it.getColumnIndexOrThrow(MediaStore.MediaColumns.DURATION)
            val sizeColumn = it.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
            val dateColumn = it.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)
            val dataColumn = it.getColumnIndexOrThrow(MediaStore.MediaColumns.DATA)
            val relativePathColumn = if (hasRelativePath) {
                it.getColumnIndexOrThrow(MediaStore.MediaColumns.RELATIVE_PATH)
            } else {
                -1
            }

            while (it.moveToNext()) {
                val sizeBytes = it.getLong(sizeColumn)
                if (sizeBytes <= 0L) continue
                val displayName = it.getString(nameColumn)?.takeIf { name -> name.isNotBlank() } ?: continue
                val id = it.getLong(idColumn)
                val relativePath = if (relativePathColumn >= 0 && !it.isNull(relativePathColumn)) {
                    it.getString(relativePathColumn).orEmpty().trim('/')
                } else {
                    ""
                }
                val dataPath = if (it.isNull(dataColumn)) null else it.getString(dataColumn)
                val directoryPath = relativePath.ifEmpty {
                    val parentPath = dataPath?.substringBeforeLast('/', missingDelimiterValue = "") ?: ""
                    when {
                        parentPath == storageRoot -> ""
                        parentPath.startsWith("$storageRoot/") ->
                            parentPath.removePrefix("$storageRoot/").trim('/')
                        else -> parentPath.substringAfter("/storage/emulated/0", parentPath).trim('/')
                    }
                }
                results += MediaCandidate(
                    uri = ContentUris.withAppendedId(collection, id).toString(),
                    fileName = displayName,
                    title = displayName.substringBeforeLast('.').ifBlank { displayName },
                    directoryPath = directoryPath,
                    mediaType = mediaType,
                    durationMs = if (it.isNull(durationColumn)) 0L else it.getLong(durationColumn),
                    sizeBytes = sizeBytes,
                    dateModifiedMs = it.getLong(dateColumn) * 1_000L,
                )
            }
        }
        return CollectionQueryResult(candidates = results, denied = denied)
    }
}
