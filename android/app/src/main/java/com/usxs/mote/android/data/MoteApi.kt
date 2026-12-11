package com.usxs.mote.android.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Session(val baseUrl: String, val apiKey: String)

data class Site(
    val title: String,
    val description: String?,
    val siteUrl: String?,
    val logo: String?,
    val isPrivate: Boolean,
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

data class MomentSummary(
    val id: Long,
    val content: String,
    val createdAt: Long,
    val likeCount: Long = 0,
    val commentCount: Long = 0,
    val pendingCommentCount: Long = 0,
)

data class CommentSummary(
    val id: Long,
    val postId: Long?,
    val momentId: Long?,
    val postTitle: String?,
    val momentPreview: String?,
    val targetType: String,
    val parentId: Long?,
    val name: String,
    val content: String,
    val status: String,
    val isOwner: Boolean,
    val createdAt: Long,
) {
    val targetLabel: String
        get() = if (targetType == "moment") {
            "瞬间" + momentPreview.orEmpty().take(40).let { if (it.isBlank()) "" else " · $it" }
        } else {
            postTitle ?: "未关联文章"
        }
}

data class MonthlyCount(val month: String, val count: Long)

data class RankedPost(val id: Long, val title: String, val views: Long)

data class CountItem(val name: String, val count: Long)

data class Insights(
    val words: Long,
    val views: Long,
    val monthly: List<MonthlyCount>,
    val topPosts: List<RankedPost>,
    val categories: List<CountItem>,
    val tags: List<CountItem>,
)

data class DashboardSnapshot(
    val site: Site,
    val stats: Stats,
    val version: String?,
    val posts: List<PostSummary>,
    val moments: List<MomentSummary>,
    val comments: List<CommentSummary>,
    val insights: Insights?,
    val loadedAt: Long = System.currentTimeMillis() / 1000,
)

data class BindPayload(val baseUrl: String, val apiKey: String)

class MoteApiException(message: String) : Exception(message)

class MoteAuthException(message: String) : Exception(message)

object MoteQrPayload {
    fun parse(raw: String): BindPayload {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) throw MoteApiException("没有识别到二维码内容。")

        val url: String
        val key: String
        if (trimmed.startsWith("{")) {
            val json = runCatching { JSONObject(trimmed) }.getOrElse {
                throw MoteApiException("二维码内容格式不正确。")
            }
            url = json.optString("url")
            key = json.optString("key")
        } else {
            val uri = runCatching { android.net.Uri.parse(trimmed) }.getOrNull()
            if (uri?.scheme?.lowercase() != "mote" || uri.host?.lowercase() != "bind") {
                throw MoteApiException("这不是 Mote 的绑定二维码。")
            }
            url = uri.getQueryParameter("url").orEmpty()
            key = uri.getQueryParameter("key").orEmpty()
        }
        return make(url, key)
    }

    fun make(rawUrl: String, rawKey: String): BindPayload {
        val baseUrl = normalizedBaseUrl(rawUrl)
            ?: throw MoteApiException("请输入有效的站点地址。")
        val key = rawKey.trim()
        if (!key.startsWith("msk_") || key.length < 20) {
            throw MoteApiException("请输入后台生成的写入 Key。")
        }
        return BindPayload(baseUrl, key)
    }
}

class MoteApi(
    private val baseUrl: String,
    private val apiKey: String,
) {
    suspend fun loadDashboard(): DashboardSnapshot = coroutineScope {
        val meRequest = async(Dispatchers.IO) { me() }
        val siteRequest = async(Dispatchers.IO) { siteInfo() }
        val statsRequest = async(Dispatchers.IO) { statsPayload() }
        val insightsRequest = async(Dispatchers.IO) { runCatching { insightsPayload() }.getOrNull() }
        val postsRequest = async(Dispatchers.IO) { runCatching { recentPosts() }.getOrDefault(emptyList()) }
        val momentsRequest = async(Dispatchers.IO) { runCatching { recentMoments() }.getOrDefault(emptyList()) }
        val commentsRequest = async(Dispatchers.IO) { runCatching { recentComments() }.getOrDefault(emptyList()) }

        val me = meRequest.await()
        val site = siteRequest.await()
        val statsPayload = statsRequest.await()
        val insights = insightsRequest.await()
        val posts = postsRequest.await()
        val moments = momentsRequest.await()
        val comments = commentsRequest.await()

        if (!me.optBoolean("authenticated")) {
            throw MoteAuthException("认证失败，请重新绑定站点。")
        }
        if (me.optString("scope") != "write") {
            throw MoteAuthException("当前 Key 只有只读权限，请使用写入权限的 Key。")
        }

        DashboardSnapshot(
            site = site,
            stats = statsPayload.first,
            version = statsPayload.second,
            posts = posts,
            moments = moments,
            comments = comments,
            insights = insights,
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
            logo = site.optString("logo").ifBlank { null },
            isPrivate = site.optBoolean("private"),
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

    suspend fun insightsPayload(): Insights = withContext(Dispatchers.IO) {
        val raw = envelope("api/admin/insights").getJSONObject("data").getJSONObject("insights")
        val totals = raw.optJSONObject("totals") ?: JSONObject()
        Insights(
            words = totals.optLong("words"),
            views = totals.optLong("views"),
            monthly = raw.optJSONArray("monthly").objects().map {
                MonthlyCount(it.optString("month"), it.optLong("count"))
            },
            topPosts = raw.optJSONArray("top_posts").objects().map {
                RankedPost(it.optLong("id"), it.optString("title", "未命名"), it.optLong("views"))
            },
            categories = raw.optJSONArray("categories").objects().map {
                CountItem(it.optString("name"), it.optLong("count"))
            },
            tags = raw.optJSONArray("tags").objects().map {
                CountItem(it.optString("name"), it.optLong("count"))
            },
        )
    }

    suspend fun recentPosts(): List<PostSummary> = withContext(Dispatchers.IO) {
        envelope("api/admin/posts?page=1&limit=40").optJSONArray("data").objects().mapNotNull { item ->
            PostSummary(
                id = item.optLong("id"),
                title = item.optString("title", "未命名"),
                status = item.optString("status", "draft"),
                updatedAt = item.optLong("updated_at"),
            )
        }
    }

    suspend fun recentMoments(): List<MomentSummary> = withContext(Dispatchers.IO) {
        envelope("api/admin/moments").optJSONArray("data").objects().mapNotNull { item ->
            MomentSummary(
                id = item.optLong("id"),
                content = item.optString("content"),
                createdAt = item.optLong("created_at"),
                likeCount = item.optLong("like_count"),
                commentCount = item.optLong("comment_count"),
                pendingCommentCount = item.optLong("pending_comment_count"),
            )
        }
    }

    suspend fun momentComments(momentId: Long): List<CommentSummary> = withContext(Dispatchers.IO) {
        envelope("api/admin/moments/$momentId/comments").optJSONArray("data").objects().map { it.toCommentSummary() }
    }

    suspend fun replyToComment(commentId: Long, content: String): CommentSummary = withContext(Dispatchers.IO) {
        val body = JSONObject().put("content", content)
        envelope("api/admin/comments/$commentId/reply", "POST", body)
            .getJSONObject("data")
            .toCommentSummary()
    }

    suspend fun replyToMoment(momentId: Long, content: String): CommentSummary = withContext(Dispatchers.IO) {
        val body = JSONObject().put("content", content)
        envelope("api/admin/moments/$momentId/comments", "POST", body)
            .getJSONObject("data")
            .toCommentSummary()
    }

    suspend fun recentComments(): List<CommentSummary> = withContext(Dispatchers.IO) {
        envelope("api/admin/comments?page=1&limit=40").optJSONArray("data").objects().map { it.toCommentSummary() }
    }

    private fun JSONObject.toCommentSummary(): CommentSummary = CommentSummary(
        id = optLong("id"),
        postId = optLong("post_id").takeIf { it > 0 },
        momentId = optLong("moment_id").takeIf { it > 0 },
        postTitle = optString("post_title").ifBlank { null },
        momentPreview = optString("moment_preview").ifBlank { null },
        targetType = optString("target_type").ifBlank { "post" },
        parentId = optLong("parent_id").takeIf { it > 0 },
        name = optString("name", "访客"),
        content = optString("content"),
        status = optString("status", "pending"),
        isOwner = optBoolean("is_owner"),
        createdAt = optLong("created_at"),
    )

    private fun dataObject(path: String): JSONObject = envelope(path).getJSONObject("data")

    private fun envelope(path: String, method: String = "GET", payload: JSONObject? = null): JSONObject {
        val connection = (URL(buildUrl(path)).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 8_000
            readTimeout = 12_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("X-API-Key", apiKey)
            setRequestProperty("User-Agent", "Mote-Android/0.3.1")
            if (payload != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            }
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
                throw MoteAuthException("Key 已失效，请重新绑定站点。")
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

private fun JSONArray?.objects(): List<JSONObject> {
    if (this == null) return emptyList()
    return (0 until length()).mapNotNull { optJSONObject(it) }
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
fun decodeQuery(value: String): String = URLDecoder.decode(value, "UTF-8")

fun formatDate(seconds: Long): String {
    if (seconds <= 0) return "—"
    return SimpleDateFormat("yyyy年M月d日 HH:mm", Locale.getDefault()).format(Date(seconds * 1000))
}

fun formatShortDate(seconds: Long): String {
    if (seconds <= 0) return "—"
    return SimpleDateFormat("M月d日", Locale.getDefault()).format(Date(seconds * 1000))
}
