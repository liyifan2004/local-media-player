/*
[INPUT]: 依赖 android.content.ContentResolver/ContentUris/MediaStore/Build、util.AppLog、domain.SubtitleAutoMatchPolicy（mediaStem、normalizeDirectory、isSubtitleDirectoryScanSupported）与 domain.MediaSearchPolicy.escapeLikePattern、kotlinx.coroutines.Dispatchers/withContext/CancellationException
[OUTPUT]: 导出 SubtitleCandidateScanner.scan（suspend，在 IO 线程校验平台能力后经 MediaStore.Files 查询同目录候选，返回 List<SubtitleAutoMatchCandidate>）与 internal 查询构造 buildSubtitleCandidateQuery/SubtitleCandidateQuery
[POS]: data 层的外挂字幕/歌词同目录候选扫描器。输入媒体文件名与存储根相对目录（与 SubtitleAutoMatchPolicy.directoryKey 同一坐标系，调用方传入目录而非含文件名的相对路径）；仅在 API ≤ 29 的 MediaStore.Files 可枚举非媒体文件平台扫描，Android 11+ 直接返回空且不发查询、不记失败日志；根目录（空目录）或媒体主干为空返回空；API 29 以 RELATIVE_PATH = "目录/" 与 DISPLAY_NAME LIKE 转义媒体主干加 `.` 前缀过滤，旧版本以 DATA 目录前缀回退（目录与主干均转义 LIKE 通配符），只投影 _ID、DISPLAY_NAME 与目录列并组装 MediaStore.Files 内容 URI；查询异常与 SecurityException 记录 AppLog 后返回空；只读不写 MediaStore，最终同名与扩展名判定交由 domain.SubtitleAutoMatchPolicy。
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

internal data class SubtitleCandidateQuery(
    val mediaDirectory: String,
    val useRelativePath: Boolean,
    val projection: Array<String>,
    val selection: String,
    val selectionArgs: Array<String>,
)

/**
 * 构造同目录候选查询参数；平台不支持、媒体主干为空或目录为空（存储根目录不扫描）时返回 null。
 * 目录统一经 SubtitleAutoMatchPolicy.normalizeDirectory 规范化，查询参数与策略共用存储根相对目录坐标。
 */
@Suppress("DEPRECATION")
internal fun buildSubtitleCandidateQuery(
    mediaStem: String,
    mediaDirectory: String,
    sdkInt: Int,
): SubtitleCandidateQuery? {
    if (mediaStem.isBlank()) return null
    if (!SubtitleAutoMatchPolicy.isSubtitleDirectoryScanSupported(sdkInt)) return null
    val directory = SubtitleAutoMatchPolicy.normalizeDirectory(mediaDirectory)
    if (directory.isEmpty()) return null
    val namePattern = "${MediaSearchPolicy.escapeLikePattern(mediaStem)}.%"
    val useRelativePath = sdkInt >= Build.VERSION_CODES.Q
    return if (useRelativePath) {
        SubtitleCandidateQuery(
            mediaDirectory = directory,
            useRelativePath = true,
            projection = arrayOf(
                MediaStore.MediaColumns._ID,
                MediaStore.MediaColumns.DISPLAY_NAME,
                MediaStore.MediaColumns.RELATIVE_PATH,
            ),
            selection = "${MediaStore.MediaColumns.RELATIVE_PATH} = ? AND " +
                "${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ? ESCAPE '\\'",
            selectionArgs = arrayOf("$directory/", namePattern),
        )
    } else {
        SubtitleCandidateQuery(
            mediaDirectory = directory,
            useRelativePath = false,
            projection = arrayOf(
                MediaStore.MediaColumns._ID,
                MediaStore.MediaColumns.DISPLAY_NAME,
                MediaStore.MediaColumns.DATA,
            ),
            selection = "${MediaStore.MediaColumns.DATA} LIKE ? ESCAPE '\\'",
            selectionArgs = arrayOf(
                "%/${MediaSearchPolicy.escapeLikePattern(directory)}/$namePattern",
            ),
        )
    }
}

object SubtitleCandidateScanner {
    private const val TAG = "SubtitleCandidateScanner"
    private const val MEDIA_STORE_EXTERNAL_VOLUME = "external"

    suspend fun scan(
        contentResolver: ContentResolver,
        mediaFileName: String,
        mediaRelativePath: String,
    ): List<SubtitleAutoMatchCandidate> = withContext(Dispatchers.IO) {
        val mediaStem = SubtitleAutoMatchPolicy.mediaStem(mediaFileName)
        val query = buildSubtitleCandidateQuery(
            mediaStem = mediaStem,
            mediaDirectory = mediaRelativePath,
            sdkInt = Build.VERSION.SDK_INT,
        ) ?: return@withContext emptyList()
        try {
            queryCandidates(contentResolver, query)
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
        query: SubtitleCandidateQuery,
    ): List<SubtitleAutoMatchCandidate> {
        val collection = MediaStore.Files.getContentUri(MEDIA_STORE_EXTERNAL_VOLUME)
        val cursor = contentResolver.query(
            collection,
            query.projection,
            query.selection,
            query.selectionArgs,
            null,
        ) ?: return emptyList()
        val candidates = ArrayList<SubtitleAutoMatchCandidate>()
        cursor.use {
            val idColumn = it.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val nameColumn = it.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
            val pathColumn = if (query.useRelativePath) {
                it.getColumnIndexOrThrow(MediaStore.MediaColumns.RELATIVE_PATH)
            } else {
                it.getColumnIndexOrThrow(MediaStore.MediaColumns.DATA)
            }
            while (it.moveToNext()) {
                val id = it.getLong(idColumn)
                if (id <= 0L) continue
                val displayName = it.getString(nameColumn)?.trim().orEmpty()
                if (displayName.isEmpty()) continue
                val relativePath = if (query.useRelativePath) {
                    SubtitleAutoMatchPolicy.normalizeDirectory(it.getString(pathColumn).orEmpty())
                } else {
                    query.mediaDirectory
                }
                candidates += SubtitleAutoMatchCandidate(
                    uri = ContentUris.withAppendedId(collection, id).toString(),
                    fileName = displayName,
                    relativePath = relativePath,
                )
            }
        }
        return candidates.distinctBy { candidate -> candidate.uri }
    }
}
