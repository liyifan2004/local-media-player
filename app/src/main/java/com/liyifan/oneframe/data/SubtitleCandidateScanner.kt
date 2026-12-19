/*
[INPUT]: 依赖 android.content.ContentResolver/ContentUris/MediaStore/Build、android.content.Context、android.net.Uri、android.provider.DocumentsContract、androidx.documentfile.provider.DocumentFile、util.AppLog、domain.SubtitleAutoMatchPolicy（mediaStem、normalizeDirectory、isSubtitleDirectoryScanSupported、isAuthorizedTreeScanSupported、treeRootDirectory、relativeDirectoryWithinTree、selectFromFileNames）与 domain.MediaSearchPolicy.escapeLikePattern、kotlinx.coroutines.Dispatchers/withContext/CancellationException
[OUTPUT]: 导出 SubtitleCandidateScanner.scan（suspend，MediaStore 版本在 IO 线程校验平台能力后经 MediaStore.Files 查询同目录候选；Context+AuthorizedSubtitleTreeAccess 重载合并 MediaStore 与已授权 SAF 目录树候选）、SubtitleCandidateScanner.scanAuthorizedTrees（在 IO 线程用 DocumentFile 沿授权树定位媒体同目录子目录并用纯规则选出候选）与 internal 查询构造 buildSubtitleCandidateQuery/SubtitleCandidateQuery；另导出 isMediaDirectoryCovered 与 isTreeCoveringMediaDirectory（仅主存储卷目录树可覆盖媒体目录）
[POS]: data 层的外挂字幕/歌词同目录候选扫描器。输入媒体文件名与存储根相对目录（与 SubtitleAutoMatchPolicy.directoryKey 同一坐标系，调用方传入目录而非含文件名的相对路径）；MediaStore 路径仅在 API ≤ 29 的 MediaStore.Files 可枚举非媒体文件平台扫描，API 29 以 RELATIVE_PATH = "目录/" 与 DISPLAY_NAME LIKE 转义媒体主干加 `.` 前缀过滤，旧版本以 DATA 目录前缀回退（目录与主干均转义 LIKE 通配符）并组装 MediaStore.Files 内容 URI；Android 11+（API ≥ 30）改由 scanAuthorizedTrees 遍历已持久化的目录树 URI，经 treeRootDirectory/relativeDirectoryWithinTree 判断媒体目录是否在树内并沿子目录层级定位，用 DocumentFile.listFiles 取文件后交 selectFromFileNames 选出候选，未授权或目录不在树内返回空且不弹授权提示；查询与解析异常、SecurityException 记录 AppLog 后返回空，取消异常重抛；只读不写 MediaStore 与用户文件。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.documentfile.provider.DocumentFile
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

    /** 合并 MediaStore（API ≤ 29）与已授权 SAF 目录树（API ≥ 30）的同目录候选，按 URI 去重。 */
    suspend fun scan(
        context: Context,
        mediaFileName: String,
        mediaRelativePath: String,
        authorizedTrees: AuthorizedSubtitleTreeAccess,
    ): List<SubtitleAutoMatchCandidate> = withContext(Dispatchers.IO) {
        val mediaStoreCandidates = scan(
            contentResolver = context.contentResolver,
            mediaFileName = mediaFileName,
            mediaRelativePath = mediaRelativePath,
        )
        val authorizedTreeCandidates = scanAuthorizedTrees(
            context = context,
            authorizedTrees = authorizedTrees,
            mediaFileName = mediaFileName,
            mediaRelativePath = mediaRelativePath,
        )
        (mediaStoreCandidates + authorizedTreeCandidates).distinctBy { candidate -> candidate.uri }
    }

    /** 遍历已授权目录树，定位到媒体同目录后列出文件名并交纯规则选出候选；未授权树不覆盖时返回空。 */
    suspend fun scanAuthorizedTrees(
        context: Context,
        authorizedTrees: AuthorizedSubtitleTreeAccess,
        mediaFileName: String,
        mediaRelativePath: String,
    ): List<SubtitleAutoMatchCandidate> = withContext(Dispatchers.IO) {
        if (mediaFileName.isBlank()) return@withContext emptyList()
        if (!SubtitleAutoMatchPolicy.isAuthorizedTreeScanSupported(Build.VERSION.SDK_INT)) {
            return@withContext emptyList()
        }
        try {
            val treeUris = authorizedTrees.listTrees()
            if (treeUris.isEmpty()) return@withContext emptyList()
            scanAuthorizedTreeCandidates(context, treeUris, mediaFileName, mediaRelativePath)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            AppLog.w(TAG, "扫描授权目录树字幕候选失败", error)
            emptyList()
        }
    }

    /** 已授权目录树中是否存在覆盖媒体所在目录的树；媒体目录为空（外部媒体或读取失败）时恒为 false。 */
    suspend fun isMediaDirectoryCovered(
        context: Context,
        mediaRelativePath: String,
        authorizedTrees: AuthorizedSubtitleTreeAccess,
    ): Boolean = withContext(Dispatchers.IO) {
        if (mediaRelativePath.isBlank()) return@withContext false
        authorizedTrees.listTrees().any { treeUriText ->
            isTreeCoveringMediaDirectory(treeUriText, mediaRelativePath)
        }
    }

    /** 单个目录树是否覆盖媒体所在目录（树根为媒体目录或其上级）。 */
    fun isTreeCoveringMediaDirectory(
        treeUriText: String,
        mediaRelativePath: String,
    ): Boolean {
        if (mediaRelativePath.isBlank()) return false
        val treeUri = runCatching { Uri.parse(treeUriText) }.getOrNull() ?: return false
        val treeDocumentId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull() ?: return false
        if (!SubtitleAutoMatchPolicy.isPrimaryVolumeTree(treeDocumentId)) return false
        return SubtitleAutoMatchPolicy.relativeDirectoryWithinTree(
            mediaDirectory = mediaRelativePath,
            treeDirectory = SubtitleAutoMatchPolicy.treeRootDirectory(treeDocumentId),
        ) != null
    }

    private fun scanAuthorizedTreeCandidates(
        context: Context,
        treeUris: List<String>,
        mediaFileName: String,
        mediaRelativePath: String,
    ): List<SubtitleAutoMatchCandidate> {
        val candidates = ArrayList<SubtitleAutoMatchCandidate>()
        for (treeUriText in treeUris) {
            val treeUri = runCatching { Uri.parse(treeUriText) }.getOrNull() ?: continue
            val treeDocumentId = try {
                DocumentsContract.getTreeDocumentId(treeUri)
            } catch (error: Exception) {
                AppLog.w(TAG, "解析授权目录树失败 uriLength=${treeUriText.length}", error)
                continue
            }
            if (!SubtitleAutoMatchPolicy.isPrimaryVolumeTree(treeDocumentId)) continue
            val treeDirectory = SubtitleAutoMatchPolicy.treeRootDirectory(treeDocumentId)
            val relativeDirectory = SubtitleAutoMatchPolicy.relativeDirectoryWithinTree(
                mediaDirectory = mediaRelativePath,
                treeDirectory = treeDirectory,
            ) ?: continue
            val root = runCatching { DocumentFile.fromTreeUri(context, treeUri) }.getOrNull() ?: continue
            if (!root.isDirectory || !root.canRead()) continue
            val directory = resolveTreeChildDirectory(root, relativeDirectory) ?: continue
            val fileEntries = listTreeFiles(directory) ?: continue
            if (fileEntries.isEmpty()) continue
            val selection = SubtitleAutoMatchPolicy.selectFromFileNames(
                mediaFileName = mediaFileName,
                mediaRelativePath = mediaRelativePath,
                fileNames = fileEntries.map { entry -> entry.first },
            )
            val urisByName = fileEntries.groupBy({ entry -> entry.first }, { entry -> entry.second })
            for (matched in listOfNotNull(selection.subtitle, selection.lyrics)) {
                val matchedUri = urisByName[matched.fileName]?.firstOrNull() ?: continue
                candidates += SubtitleAutoMatchCandidate(
                    uri = matchedUri,
                    fileName = matched.fileName,
                    relativePath = mediaRelativePath,
                )
            }
        }
        return candidates.distinctBy { candidate -> candidate.uri }
    }

    private fun resolveTreeChildDirectory(root: DocumentFile, relativeDirectory: String): DocumentFile? {
        val normalized = SubtitleAutoMatchPolicy.normalizeDirectory(relativeDirectory)
        if (normalized.isEmpty()) return root
        var current = root
        for (segment in normalized.split('/')) {
            val children = try {
                current.listFiles()
            } catch (error: Exception) {
                AppLog.w(TAG, "列出授权目录子目录失败", error)
                return null
            }
            val next = children.firstOrNull { child ->
                child.isDirectory && child.name?.equals(segment, ignoreCase = true) == true
            } ?: return null
            if (!next.canRead()) return null
            current = next
        }
        return current
    }

    private fun listTreeFiles(directory: DocumentFile): List<Pair<String, String>>? = try {
        directory.listFiles()
            .asSequence()
            .filter { file -> file.isFile }
            .mapNotNull { file ->
                val name = file.name?.trim()?.takeIf { value -> value.isNotEmpty() } ?: return@mapNotNull null
                name to file.uri.toString()
            }
            .sortedBy { entry -> entry.second }
            .toList()
    } catch (error: Exception) {
        AppLog.w(TAG, "列出授权目录文件失败", error)
        null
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
