/*
[INPUT]: 依赖 android.content（Context、ContextWrapper、SharedPreferences）、android.net.Uri、android.os（Build、ParcelFileDescriptor）、android.Manifest、androidx.room.Room、androidx.test.platform.app.InstrumentationRegistry、AppDependencies、data（AppSettingsRepository、MediaLibraryDatabase、MediaRepository、ThumbnailStore）、domain（ImportedFolderEntity 的观察、MediaCandidate、MediaType、PlannedImportFolder、PlannedImportItem）、playback（PlaybackEngine、PlaybackService）、ui.player.ExternalMediaHandoff 与 kotlinx.coroutines（CoroutineScope、Dispatchers、SupervisorJob、flow.first、runBlocking）
[OUTPUT]: 导出 JourneyHarness（内存 Room + 真实 ExoPlayer + 隔离设置偏好夹具：setUp、tearDown、importFolder 返回 ImportedJourneyMedia、writeExternalWavFile 生成 /storage 下临时 WAV URI、grantNotificationPermissionIfNeeded）与 ImportedJourneyMedia（folderId、mediaItemId）
[POS]: androidTest/flow 端到端旅程测试共享夹具。为 SystemJourneyTest 提供不读写本机媒体库与设置的内存数据、临时测试音频与依赖装配，tearDown 释放引擎、关闭数据库、删除临时文件并清空设置偏好。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.flow

import android.Manifest
import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.liyifan.oneframe.AppDependencies
import com.liyifan.oneframe.data.AppSettingsRepository
import com.liyifan.oneframe.data.MediaLibraryDatabase
import com.liyifan.oneframe.data.MediaRepository
import com.liyifan.oneframe.data.ThumbnailStore
import com.liyifan.oneframe.domain.MediaCandidate
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.domain.PlannedImportFolder
import com.liyifan.oneframe.domain.PlannedImportItem
import com.liyifan.oneframe.playback.PlaybackEngine
import com.liyifan.oneframe.playback.PlaybackService
import com.liyifan.oneframe.ui.player.ExternalMediaHandoff
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

data class ImportedJourneyMedia(
    val folderId: Long,
    val mediaItemId: Long,
)

class JourneyHarness {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    val context: Context get() = instrumentation.targetContext.applicationContext

    lateinit var database: MediaLibraryDatabase
        private set
    lateinit var repository: MediaRepository
        private set
    lateinit var thumbnailStore: ThumbnailStore
        private set
    lateinit var settingsRepository: AppSettingsRepository
        private set
    lateinit var playbackEngine: PlaybackEngine
        private set
    lateinit var dependencies: AppDependencies
        private set

    private val temporaryFiles = mutableListOf<File>()

    fun setUp() {
        grantNotificationPermissionIfNeeded()
        clearTestSettings()
        temporaryFiles.clear()
        ExternalMediaHandoff.clear()
        database = Room.inMemoryDatabaseBuilder(context, MediaLibraryDatabase::class.java).build()
        val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        repository = MediaRepository(
            folderDao = database.importedFolderDao(),
            mediaItemDao = database.mediaItemDao(),
            externalScope = applicationScope,
        )
        lateinit var createdEngine: PlaybackEngine
        instrumentation.runOnMainSync {
            createdEngine = PlaybackEngine(context)
        }
        playbackEngine = createdEngine
        thumbnailStore = ThumbnailStore(context)
        settingsRepository = AppSettingsRepository(TestSettingsContext(context))
        dependencies = object : AppDependencies {
            override val repository: MediaRepository = this@JourneyHarness.repository
            override val thumbnailStore: ThumbnailStore = this@JourneyHarness.thumbnailStore
            override val settingsRepository: AppSettingsRepository = this@JourneyHarness.settingsRepository
            override val playbackEngine: PlaybackEngine = this@JourneyHarness.playbackEngine
        }
    }

    fun tearDown() {
        runCatching { PlaybackService.stop(context) }
        runCatching { instrumentation.runOnMainSync { playbackEngine.player.release() } }
        runCatching { database.close() }
        temporaryFiles.forEach { file -> runCatching { file.delete() } }
        temporaryFiles.clear()
        ExternalMediaHandoff.clear()
        runCatching { clearTestSettings() }
    }

    fun importFolder(
        folderName: String,
        sourcePath: String,
        mediaTitle: String,
        fileName: String = "journey_tone.wav",
    ): ImportedJourneyMedia {
        val mediaFile = createWavFile(File(context.cacheDir, fileName), durationMs = 8_000, sampleRate = 8_000)
        runBlocking {
            val candidate = MediaCandidate(
                uri = Uri.fromFile(mediaFile).toString(),
                fileName = mediaFile.name,
                title = mediaTitle,
                directoryPath = sourcePath,
                mediaType = MediaType.AUDIO,
                durationMs = 8_000L,
                sizeBytes = mediaFile.length(),
                dateModifiedMs = 0L,
            )
            repository.importFolders(
                listOf(
                    PlannedImportFolder(
                        sourcePath = sourcePath,
                        name = folderName,
                        items = listOf(
                            PlannedImportItem(
                                candidate = candidate,
                                relativePath = fileName,
                                parentPath = "",
                                fileName = fileName,
                            ),
                        ),
                    ),
                ),
            )
        }
        return runBlocking {
            val folderId = repository.observeFolders().first().first { it.name == folderName }.id
            val mediaItemId = repository.observeAllItems().first().first { it.title == mediaTitle }.id
            ImportedJourneyMedia(folderId = folderId, mediaItemId = mediaItemId)
        }
    }

    /** 在应用外部文件目录创建临时 WAV，返回位于 /storage 下且被 ExternalFilePolicy 接受的文件 URI。 */
    fun writeExternalWavFile(fileName: String): String? {
        val externalDir = context.getExternalFilesDir(null) ?: return null
        val file = File(externalDir, fileName)
        createWavFile(file, durationMs = 8_000, sampleRate = 8_000)
        return Uri.fromFile(file).toString()
    }

    private fun createWavFile(file: File, durationMs: Int, sampleRate: Int): File {
        file.parentFile?.mkdirs()
        val sampleCount = sampleRate * durationMs / 1_000
        val dataSize = sampleCount * 2
        val buffer = ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN)
        buffer.put("RIFF".toByteArray(Charsets.US_ASCII))
        buffer.putInt(36 + dataSize)
        buffer.put("WAVE".toByteArray(Charsets.US_ASCII))
        buffer.put("fmt ".toByteArray(Charsets.US_ASCII))
        buffer.putInt(16)
        buffer.putShort(1)
        buffer.putShort(1)
        buffer.putInt(sampleRate)
        buffer.putInt(sampleRate * 2)
        buffer.putShort(2)
        buffer.putShort(16)
        buffer.put("data".toByteArray(Charsets.US_ASCII))
        buffer.putInt(dataSize)
        for (index in 0 until sampleCount) {
            val sample = (sin(2.0 * PI * 440.0 * index / sampleRate) * 1_200.0).toInt().toShort()
            buffer.putShort(sample)
        }
        file.writeBytes(buffer.array())
        temporaryFiles += file
        return file
    }

    private fun grantNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val command = "pm grant ${context.packageName} ${Manifest.permission.POST_NOTIFICATIONS}"
        val descriptor = instrumentation.uiAutomation.executeShellCommand(command)
        ParcelFileDescriptor.AutoCloseInputStream(descriptor).use { it.readBytes() }
    }

    private fun clearTestSettings() {
        context.getSharedPreferences(TEST_PREFERENCES_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    private class TestSettingsContext(base: Context) : ContextWrapper(base) {
        override fun getApplicationContext(): Context = this

        override fun getSharedPreferences(name: String?, mode: Int): SharedPreferences =
            super.getSharedPreferences("${TEST_PREFERENCES_NAME_PREFIX}$name", mode)
    }

    private companion object {
        const val TEST_PREFERENCES_NAME = "e2e_journey_app_settings"
        const val TEST_PREFERENCES_NAME_PREFIX = "e2e_journey_"
    }
}
