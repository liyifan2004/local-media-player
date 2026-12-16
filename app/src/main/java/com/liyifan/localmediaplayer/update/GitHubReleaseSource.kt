/*
[INPUT]: 依赖 java.net.HttpURLConnection/URL、org.json.JSONObject/JSONArray、kotlinx.coroutines.Dispatchers/withContext 与 domain.AppVersion
[OUTPUT]: 导出 GitHubReleaseSource（拉取最新 GitHub Release 并解析 APK 资产）与 parseLatestReleaseJson 纯解析函数
[POS]: update 包的更新信息源。UpdateManager 在 IO 线程调用 fetchLatest；仓库为公开仓库，匿名访问 Releases API，无需内置任何密钥。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.update

import com.liyifan.localmediaplayer.domain.AppVersion
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

class GitHubReleaseSource(
    private val repository: String = DEFAULT_REPOSITORY,
) {
    suspend fun fetchLatest(): ReleaseInfo? = withContext(Dispatchers.IO) {
        val url = URL("https://api.github.com/repos/$repository/releases/latest")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", USER_AGENT)
        }
        try {
            val code = connection.responseCode
            if (code == HttpURLConnection.HTTP_NOT_FOUND) return@withContext null
            if (code !in 200..299) throw IOException("GitHub 返回 HTTP $code")
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            return@withContext parseLatestReleaseJson(body)
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        const val DEFAULT_REPOSITORY: String = "liyifan2004/local-media-player"
        private const val USER_AGENT = "local-media-player-updater"

        /**
         * 解析 GitHub Releases API 的 latest 响应；缺少标签或 APK 资产时返回 null。
         */
        fun parseLatestReleaseJson(json: String): ReleaseInfo? {
            val root = JSONObject(json)
            val tagName = root.optString("tag_name").trim()
            if (tagName.isEmpty()) return null
            val versionName = AppVersion.normalizeTag(tagName)
            if (versionName.isEmpty()) return null
            val assets = root.optJSONArray("assets") ?: return null
            var apkUrl: String? = null
            for (index in 0 until assets.length()) {
                val asset = assets.optJSONObject(index) ?: continue
                val name = asset.optString("name")
                if (name.endsWith(".apk", ignoreCase = true)) {
                    val url = asset.optString("browser_download_url")
                    if (url.isNotBlank()) {
                        apkUrl = url
                        break
                    }
                }
            }
            if (apkUrl == null) return null
            return ReleaseInfo(
                versionName = versionName,
                tagName = tagName,
                apkUrl = apkUrl,
                releaseNotes = root.optString("body"),
                releaseUrl = root.optString("html_url"),
            )
        }
    }
}
