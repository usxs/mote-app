package com.usxs.mote.android.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class Session(val baseUrl: String, val apiKey: String)

data class Site(
    val title: String,
    val description: String?,
    val siteUrl: String?,
)

data class Stats(
    val posts: Long,
    val drafts: Long,
    val moments: Long,
    val pages: Long,
    val categories: Long,
    val tags: Long,
    val commentsPending: Long,
    val comments: Long,
    val media: Long,
)

data class PostSummary(
    val id: Long,
    val title: String,
    val status: String,
    val updatedAt: Long,
)

data class DashboardSnapshot(
    val site: Site,
    val stats: Stats,
    val version: String?,
    val posts: List<PostSummary>,
)

class MoteApiException(message: String) : Exception(message)

class MoteApi(
    private val baseUrl: String,
    private val apiKey: String,
) {
    suspend fun loadDashboard(): DashboardSnapshot = coroutineScope {
        val meRequest = async(Dispatchers.IO) { me() }
        val siteRequest = async(Dispatchers.IO) { siteInfo() }
        val statsRequest = async(Dispatchers.IO) { statsPayload() }
        val me = meRequest.await()
        val site = siteRequest.await()
        val statsPayload = statsRequest.await()

        if (!me.optBoolean("authenticated")) {
            throw MoteApiException("认证失败，请重新绑定站点。")
        }
        if (me.optString("scope") != "write") {
            throw MoteApiException("当前 Key 只有只读权限，请使用写入权限的 Key。")
        }

        DashboardSnapshot(
            site = site,
            stats = statsPayload.first,
            version = statsPayload.second,
            posts = runCatching { recentPosts() }.getOrDefault(emptyList()),
        )
    }

    suspend fun me(): JSONObject = withContext(Dispatchers.IO) {
        dataObject("api/auth/me")
    }

    suspend fun siteInfo(): Site = withContext(Dispatchers.IO) {
        val site = dataObject("api/v1/site").getJSONObject("site")
        Site(
            title = site.optString("title", "Mote"),
            description = site.optString("description").ifBlank { null },
            siteUrl = site.optString("site_url").ifBlank { null },
        )
    }

    suspend fun statsPayload(): Pair<Stats, String?> = withContext(Dispatchers.IO) {
        val data = dataObject("api/admin/stats")
        val raw = data.getJSONObject("stats")
        Stats(
            posts = raw.optLong("posts"),
            drafts = raw.optLong("drafts"),
            moments = raw.optLong("moments"),
            pages = raw.optLong("pages"),
            categories = raw.optLong("categories"),
            tags = raw.optLong("tags"),
            commentsPending = raw.optLong("comments_pending"),
            comments = raw.optLong("comments"),
            media = raw.optLong("media"),
        ) to data.optJSONObject("version")?.optString("version")?.ifBlank { null }
    }

    suspend fun recentPosts(): List<PostSummary> = withContext(Dispatchers.IO) {
        val data = envelope("api/admin/posts?page=1&limit=20").optJSONArray("data") ?: JSONArray()
        (0 until data.length()).mapNotNull { index ->
            val item = data.optJSONObject(index) ?: return@mapNotNull null
            PostSummary(
                id = item.optLong("id"),
                title = item.optString("title", "未命名"),
                status = item.optString("status", "draft"),
                updatedAt = item.optLong("updated_at"),
            )
        }
    }

    private fun dataObject(path: String): JSONObject = envelope(path).getJSONObject("data")

    private fun envelope(path: String): JSONObject {
        val connection = (URL(buildUrl(path)).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("X-API-Key", apiKey)
            setRequestProperty("User-Agent", "Mote-Android/0.2.0-beta")
        }

        try {
            val status = connection.responseCode
            val body = (if (status in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader()
                ?.use { it.readText() }
                .orEmpty()
            val json = runCatching { JSONObject(body) }.getOrElse {
                throw MoteApiException("服务器返回了无法识别的内容（HTTP $status）。")
            }
            if (status == 401) {
                throw MoteApiException("Key 已失效，请重新绑定站点。")
            }
            if (status !in 200..299 || !json.optBoolean("ok")) {
                val message = json.optJSONObject("error")?.optString("message")
                throw MoteApiException(
                    if (message.isNullOrBlank()) "请求失败（HTTP $status）。" else message
                )
            }
            return json
        } finally {
            connection.disconnect()
        }
    }

    private fun buildUrl(path: String): String {
        return baseUrl.trimEnd('/') + "/" + path.trimStart('/')
    }
}

fun normalizedBaseUrl(raw: String): String? {
    val trimmed = raw.trim().removeSuffix("/")
    if (trimmed.isEmpty()) return null
    val withScheme = if ("://" in trimmed) trimmed else "https://$trimmed"
    return runCatching {
        val url = URL(withScheme)
        if (url.protocol != "http" && url.protocol != "https") return null
        if (url.host.isBlank()) return null
        "${url.protocol}://${url.host}${if (url.port > 0) ":${url.port}" else ""}"
    }.getOrNull()
}

fun encodeQuery(value: String): String = URLEncoder.encode(value, "UTF-8")
