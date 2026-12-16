/*
[INPUT]: 依赖 android.content.ContentResolver、MediaStore、Build；依赖同包的 MediaCandidate、MediaType
[OUTPUT]: 导出 MediaStoreScanner.scan（扫描设备音视频文件并按修改时间倒序返回）
[POS]: data 层的系统媒体库读取器。ImportViewModel 在获得读取权限后调用它。只读系统 MediaStore，不写文件，也不持有权限。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.data

import android.content.ContentResolver
import android.content.ContentUris
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object MediaStoreScanner {
    suspend fun scan(contentResolver: ContentResolver): List<MediaCandidate> =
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
            (videos + audios).sortedByDescending { it.dateModifiedMs }
        }

    @Suppress("DEPRECATION")
    private fun queryCollection(
        contentResolver: ContentResolver,
        collection: Uri,
        mediaType: MediaType,
    ): List<MediaCandidate> {
        val useBucketColumns = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        val projection = if (useBucketColumns) {
            arrayOf(
                MediaStore.MediaColumns._ID,
                MediaStore.MediaColumns.DISPLAY_NAME,
                MediaStore.MediaColumns.DURATION,
                MediaStore.MediaColumns.SIZE,
                MediaStore.MediaColumns.BUCKET_DISPLAY_NAME,
                MediaStore.MediaColumns.BUCKET_ID,
                MediaStore.MediaColumns.DATE_MODIFIED,
            )
        } else {
            arrayOf(
                MediaStore.MediaColumns._ID,
                MediaStore.MediaColumns.DISPLAY_NAME,
                MediaStore.MediaColumns.DURATION,
                MediaStore.MediaColumns.SIZE,
                MediaStore.MediaColumns.DATA,
                MediaStore.MediaColumns.DATE_MODIFIED,
            )
        }

        val results = mutableListOf<MediaCandidate>()
        val cursor: Cursor? = try {
            contentResolver.query(
                collection,
                projection,
                null,
                null,
                "${MediaStore.MediaColumns.DATE_MODIFIED} DESC",
            )
        } catch (_: SecurityException) {
            null
        }
        cursor?.use {
            val idColumn = it.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val nameColumn = it.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
            val durationColumn = it.getColumnIndexOrThrow(MediaStore.MediaColumns.DURATION)
            val sizeColumn = it.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
            val dateColumn = it.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)
            val bucketNameColumn = if (useBucketColumns) {
                it.getColumnIndexOrThrow(MediaStore.MediaColumns.BUCKET_DISPLAY_NAME)
            } else {
                -1
            }
            val bucketIdColumn = if (useBucketColumns) {
                it.getColumnIndexOrThrow(MediaStore.MediaColumns.BUCKET_ID)
            } else {
                -1
            }
            val dataColumn = if (useBucketColumns) {
                -1
            } else {
                it.getColumnIndexOrThrow(MediaStore.MediaColumns.DATA)
            }

            while (it.moveToNext()) {
                val sizeBytes = it.getLong(sizeColumn)
                if (sizeBytes <= 0L) continue
                val displayName = it.getString(nameColumn) ?: continue
                val id = it.getLong(idColumn)
                val dataPath = if (dataColumn >= 0) it.getString(dataColumn) else null
                val parentPath = dataPath?.substringBeforeLast('/', missingDelimiterValue = "") ?: ""
                val folderName = when {
                    bucketNameColumn >= 0 && !it.isNull(bucketNameColumn) ->
                        it.getString(bucketNameColumn).orEmpty().ifBlank { "未分类" }
                    parentPath.isNotBlank() -> parentPath.substringAfterLast('/').ifBlank { "未分类" }
                    else -> "未分类"
                }
                val folderKey = when {
                    bucketIdColumn >= 0 && !it.isNull(bucketIdColumn) -> it.getLong(bucketIdColumn).toString()
                    parentPath.isNotBlank() -> parentPath
                    else -> folderName
                }
                results += MediaCandidate(
                    uri = ContentUris.withAppendedId(collection, id).toString(),
                    title = displayName.substringBeforeLast('.').ifBlank { displayName },
                    folderName = folderName,
                    folderKey = folderKey,
                    mediaType = mediaType,
                    durationMs = if (it.isNull(durationColumn)) 0L else it.getLong(durationColumn),
                    sizeBytes = sizeBytes,
                    dateModifiedMs = it.getLong(dateColumn) * 1000L,
                )
            }
        }
        return results
    }
}
