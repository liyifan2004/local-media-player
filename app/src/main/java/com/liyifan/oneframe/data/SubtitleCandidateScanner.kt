/*
[INPUT]: 依赖 android.content.ContentResolver/ContentUris/MediaStore/Build、util.AppLog、domain.SubtitleAutoMatchPolicy 与 domain.MediaSearchPolicy.escapeLikePattern、kotlinx.coroutines.Dispatchers/withContext/CancellationException
[OUTPUT]: 导出 SubtitleCandidateScanner.scan（suspend，在 IO 线程查询 MediaStore.Files 同 RELATIVE_PATH 且 DISPLAY_NAME 为媒体主干前缀的候选，返回 List<SubtitleAutoMatchCandidate>）
[POS]: data 层的外挂字幕/歌词同目录候选扫描器。给定媒体文件名与相对目录，经 MediaStore.Files（API 29+ 按 RELATIVE_PATH 等值过滤，旧版本回退 DATA 目录前缀）按无扩展名媒体主干加 `.` 前缀匹配同目录文件，只投影 _ID、DISPLAY_NAME 与目录列并组装 MediaStore.Files 内容 URI；相对目录为空（外部媒体或无目录上下文）或媒体主干为空直接返回空，查询异常与 SecurityException 记录 AppLog 后返回空；只读不写 MediaStore，最终同名与扩展名判定交由 domain.SubtitleAutoMatchPolicy。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import android.content.ContentResolver
import android.content.ContentUris
import android.os.Build
import android.provider.MediaStore
import com.liyifan.oneframe.domain.MediaSearchPolicy
import com.liyifan.oneframe.domain.SubtitleAutoMatchCandidate
import com.liyifan.oneframe.domain.SubtitleAutoMatchPolicy
import com.liyifan.oneframe.util.AppLog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object SubtitleCandidateScanner {
    private const val TAG = "SubtitleCandidateScanner"
    private const val MEDIA_STORE_EXTERNAL_VOLUME = "external"

    suspend fun scan(
        contentResolver: ContentResolver,
        mediaFileName: String,
        mediaRelativePath: String,
    ): List<SubtitleAutoMatchCandidate> = withContext(Dispatchers.IO) {
        val mediaStem = SubtitleAutoMatchPolicy.mediaStem(mediaFileName)
        val directory = mediaRelativePath.trim().replace('\\', '/').trim('/')
        if (mediaStem.isBlank() || directory.isEmpty()) return@withContext emptyList()
        try {
            queryCandidates(contentResolver, mediaStem, directory)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            AppLog.w(TAG, "扫描同目录字幕候选失败 stemLength=${mediaStem.length}", error)
            emptyList()
        }
    }

    @Suppress("DEPRECATION")
    private fun queryCandidates(
        contentResolver: ContentResolver,
        mediaStem: String,
        directory: String,
    ): List<SubtitleAutoMatchCandidate> {
        val collection = MediaStore.Files.getContentUri(MEDIA_STORE_EXTERNAL_VOLUME)
        val namePattern = "${MediaSearchPolicy.escapeLikePattern(mediaStem)}.%"
        val useRelativePath = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        val projection: Array<String>
        val selection: String
        val selectionArgs: Array<String>
        if (useRelativePath) {
            projection = arrayOf(
                MediaStore.MediaColumns._ID,
                MediaStore.MediaColumns.DISPLAY_NAME,
                MediaStore.MediaColumns.RELATIVE_PATH,
            )
            selection = "${MediaStore.MediaColumns.RELATIVE_PATH} = ? AND " +
                "${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ? ESCAPE '\\'"
            selectionArgs = arrayOf("$directory/", namePattern)
        } else {
            projection = arrayOf(
                MediaStore.MediaColumns._ID,
                MediaStore.MediaColumns.DISPLAY_NAME,
                MediaStore.MediaColumns.DATA,
            )
            selection = "${MediaStore.MediaColumns.DATA} LIKE ? ESCAPE '\\'"
            selectionArgs = arrayOf(
                "%/${MediaSearchPolicy.escapeLikePattern(directory)}/$namePattern",
            )
        }
        val cursor = contentResolver.query(
            collection,
            projection,
            selection,
            selectionArgs,
            null,
        ) ?: return emptyList()
        val candidates = ArrayList<SubtitleAutoMatchCandidate>()
        cursor.use {
            val idColumn = it.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val nameColumn = it.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
            val pathColumn = if (useRelativePath) {
                it.getColumnIndexOrThrow(MediaStore.MediaColumns.RELATIVE_PATH)
            } else {
                it.getColumnIndexOrThrow(MediaStore.MediaColumns.DATA)
            }
            while (it.moveToNext()) {
                val id = it.getLong(idColumn)
                if (id <= 0L) continue
                val displayName = it.getString(nameColumn)?.trim().orEmpty()
                if (displayName.isEmpty()) continue
                val relativePath = if (useRelativePath) {
                    it.getString(pathColumn).orEmpty()
                } else {
                    directory
                }
                candidates += SubtitleAutoMatchCandidate(
                    uri = ContentUris.withAppendedId(collection, id).toString(),
                    fileName = displayName,
                    relativePath = relativePath.trim('/'),
                )
            }
        }
        return candidates.distinctBy { candidate -> candidate.uri }
    }
}
