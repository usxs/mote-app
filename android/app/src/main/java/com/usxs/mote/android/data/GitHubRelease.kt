package com.usxs.mote.android.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AppRelease(
    val tagName: String,
    val htmlUrl: String,
    val apkUrl: String?,
)

suspend fun fetchLatestAppRelease(): AppRelease = withContext(Dispatchers.IO) {
    val connection = URL("https://api.github.com/repos/usxs/mote-app/releases/latest")
        .openConnection() as HttpURLConnection
    connection.connectTimeout = 10_000
    connection.readTimeout = 10_000
    connection.requestMethod = "GET"
    connection.setRequestProperty("Accept", "application/vnd.github+json")
    connection.setRequestProperty("User-Agent", "Mote-Android")
    try {
        val status = connection.responseCode
        if (status !in 200..299) error("GitHub release request failed: $status")
        val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val json = JSONObject(body)
        val tagName = json.optString("tag_name").trim()
        val htmlUrl = json.optString("html_url").trim()
        if (tagName.isEmpty() || htmlUrl.isEmpty()) error("Invalid GitHub release response")

        val normalizedTag = tagName.trimStart('v', 'V')
        val assets = json.optJSONArray("assets")
        var preferredApk: String? = null
        var fallbackApk: String? = null
        if (assets != null) {
            for (index in 0 until assets.length()) {
                val asset = assets.optJSONObject(index) ?: continue
                val name = asset.optString("name")
                val url = asset.optString("browser_download_url")
                if (!name.endsWith(".apk", ignoreCase = true) || url.isBlank()) continue
                if (fallbackApk == null) fallbackApk = url
                if (normalizedTag.isNotEmpty() && name.contains(normalizedTag, ignoreCase = true)) {
                    preferredApk = url
                    break
                }
            }
        }
        AppRelease(tagName = tagName, htmlUrl = htmlUrl, apkUrl = preferredApk ?: fallbackApk)
    } finally {
        connection.disconnect()
    }
}

fun isDifferentAppVersion(current: String, releaseTag: String): Boolean {
    val currentParts = parseVersion(current)
    val releaseParts = parseVersion(releaseTag)
    val count = maxOf(currentParts.size, releaseParts.size)
    for (index in 0 until count) {
        if (currentParts.getOrElse(index) { 0 } != releaseParts.getOrElse(index) { 0 }) return true
    }
    return false
}

private fun parseVersion(value: String): List<Int> {
    val cleaned = value.trim().trimStart('v', 'V')
    return cleaned.split('.').map { part ->
        part.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
    }
}
