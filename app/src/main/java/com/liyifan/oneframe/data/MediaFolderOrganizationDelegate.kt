/*
[INPUT]: 依赖同包 ImportedFolderDao、MediaItemDao、ImportedFolderEntity、FolderRenameResult、FolderOrganizationFailure/Result；依赖 domain（MediaFolderTree、ImportedFolderOrganizationPolicy、FolderAliasPolicy）、util.AppLog 与 kotlinx.coroutines.CancellationException
[OUTPUT]: 导出 internal 类 MediaFolderOrganizationDelegate（mergeGroupIntoParent、expandFolderIntoChildren、renameFolder）
[POS]: data 层文件夹整理与重命名委托。合并同父路径文件夹到父级、按第一层子目录拆分父文件夹并迁移条目路径、仅更新文件夹显示名称；不触碰原始文件与媒体进度，数据库异常记录 AppLog 并映射为稳定失败原因。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import com.liyifan.oneframe.domain.FolderAliasPolicy
import com.liyifan.oneframe.domain.ImportedFolderOrganizationPolicy
import com.liyifan.oneframe.domain.MediaFolderTree
import com.liyifan.oneframe.util.AppLog
import kotlinx.coroutines.CancellationException

internal class MediaFolderOrganizationDelegate(
    private val folderDao: ImportedFolderDao,
    private val mediaItemDao: MediaItemDao,
) {
    /**
     * 把同一父路径下的已导入文件夹合并到父级文件夹：创建/复用父级 folder，把子文件夹条目的
     * relativePath/parentPath 加上前缀后迁入父级，仅删除子文件夹记录，不触碰原始文件与进度。
     */
    suspend fun mergeGroupIntoParent(
        parentSourcePath: String,
        nowMs: Long = System.currentTimeMillis(),
    ): FolderOrganizationResult {
        return try {
            val parentPath = MediaFolderTree.normalizePath(parentSourcePath)
            val allFolders = folderDao.getAll()
            val children = allFolders.filter { folder ->
                val source = MediaFolderTree.normalizePath(folder.sourcePath)
                source.isNotEmpty() && ImportedFolderOrganizationPolicy.parentGroupKey(source) == parentPath
            }
            if (children.isEmpty()) return FolderOrganizationResult()
            val parentFolder = allFolders.firstOrNull {
                MediaFolderTree.normalizePath(it.sourcePath) == parentPath
            } ?: run {
                val targetName = ImportedFolderOrganizationPolicy.mergeTargetName(parentPath)
                val insertedId = folderDao.insert(
                    ImportedFolderEntity(name = targetName, sourcePath = parentPath, importedAt = nowMs),
                )
                if (insertedId != -1L) {
                    ImportedFolderEntity(id = insertedId, name = targetName, sourcePath = parentPath, importedAt = nowMs)
                } else {
                    folderDao.getBySourcePath(parentPath)
                }
            } ?: return FolderOrganizationResult(
                success = false,
                failureReason = FolderOrganizationFailure.TARGET_UNAVAILABLE,
            )
            var moved = 0
            children.forEach { child ->
                val childItems = mediaItemDao.getByFolder(child.id)
                childItems.forEach { item ->
                    val (newRelative, newParent) = ImportedFolderOrganizationPolicy.mergedItemPaths(
                        parentSourcePath = parentPath,
                        childSourcePath = child.sourcePath,
                        relativePath = item.relativePath,
                        parentPath = item.parentPath,
                    )
                    mediaItemDao.moveToFolder(
                        id = item.id,
                        folderId = parentFolder.id,
                        relativePath = newRelative,
                        parentPath = newParent,
                    )
                    moved++
                }
                folderDao.deleteFolderRow(child.id)
            }
            FolderOrganizationResult(
                foldersChanged = children.size,
                itemsMoved = moved,
                targetName = parentFolder.name,
                success = true,
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            AppLog.e(TAG, "合并文件夹失败 parentSourcePath=$parentSourcePath", error)
            FolderOrganizationResult(
                success = false,
                failureReason = FolderOrganizationFailure.DATABASE_ERROR,
            )
        }
    }

    /**
     * 把已导入父文件夹按第一层子目录拆分为多个独立导入文件夹：每个子目录复用/新建文件夹并迁入其条目，
     * 父文件夹根目录直属条目保持不动；父文件夹搬空后删除空记录。不触碰原始文件与进度。
     */
    suspend fun expandFolderIntoChildren(
        folderId: Long,
        nowMs: Long = System.currentTimeMillis(),
    ): FolderOrganizationResult {
        return try {
            val folder = folderDao.getById(folderId)
                ?: return FolderOrganizationResult(
                    success = false,
                    failureReason = FolderOrganizationFailure.NOT_FOUND,
                )
            val items = mediaItemDao.getByFolder(folderId)
            val childNames = ImportedFolderOrganizationPolicy.directChildSubfolderNames(
                items.map { it.relativePath },
            )
            if (childNames.isEmpty()) return FolderOrganizationResult()
            var createdOrReused = 0
            var moved = 0
            childNames.forEach { childName ->
                val childSourcePath = ImportedFolderOrganizationPolicy.pathKey(
                    folder.sourcePath,
                    childName,
                )
                val existing = folderDao.getBySourcePath(childSourcePath)
                val childFolderId = existing?.id ?: run {
                    val inserted = folderDao.insert(
                        ImportedFolderEntity(
                            name = childName,
                            sourcePath = childSourcePath,
                            importedAt = nowMs,
                        ),
                    )
                    if (inserted != -1L) inserted else folderDao.getBySourcePath(childSourcePath)?.id
                } ?: return@forEach
                createdOrReused++
                items.forEach { item ->
                    val split = ImportedFolderOrganizationPolicy.splitItemPaths(
                        childName = childName,
                        relativePath = item.relativePath,
                        parentPath = item.parentPath,
                    ) ?: return@forEach
                    mediaItemDao.moveToFolder(
                        id = item.id,
                        folderId = childFolderId,
                        relativePath = split.first,
                        parentPath = split.second,
                    )
                    moved++
                }
            }
            if (mediaItemDao.getByFolder(folderId).isEmpty()) {
                folderDao.deleteFolderRow(folderId)
            }
            FolderOrganizationResult(
                foldersChanged = createdOrReused,
                itemsMoved = moved,
                success = true,
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            AppLog.e(TAG, "拆分文件夹失败 folderId=$folderId", error)
            FolderOrganizationResult(
                success = false,
                failureReason = FolderOrganizationFailure.DATABASE_ERROR,
            )
        }
    }

    /**
     * 仅更新媒体库中的文件夹显示名称，不改 sourcePath、媒体条目、进度、收藏与标签。
     * 非法 id 返回 NotFound；名称经 FolderAliasPolicy 校验，非法返回 Invalid；更新行数非正或异常返回 Failure。
     */
    suspend fun renameFolder(folderId: Long, newName: String): FolderRenameResult {
        if (folderId <= 0L) return FolderRenameResult.NotFound
        val validation = FolderAliasPolicy.validateAlias(newName)
        if (validation != null) return FolderRenameResult.Invalid(validation)
        val normalized = FolderAliasPolicy.normalizeAlias(newName)
        return try {
            val existing = folderDao.getById(folderId) ?: return FolderRenameResult.NotFound
            if (existing.name == normalized) return FolderRenameResult.Success
            if (folderDao.updateName(folderId, normalized) > 0) {
                FolderRenameResult.Success
            } else {
                FolderRenameResult.Failure
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            AppLog.w(TAG, "重命名文件夹失败 folderId=$folderId", error)
            FolderRenameResult.Failure
        }
    }

    private companion object {
        const val TAG = "MediaRepository"
    }
}
