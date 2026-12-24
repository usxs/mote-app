package com.usxs.mote.android.data

import com.usxs.mote.android.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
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

data class FriendLink(
    val id: Long,
    val name: String,
    val url: String,
    val icon: String = "",
    val email: String = "",
    val description: String = "",
    val status: String = "pending",
    val sortOrder: Int = 0,
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
)

data class LinkCounts(
    val pending: Long = 0,
    val approved: Long = 0,
    val rejected: Long = 0,
) {
    val all: Long get() = pending + approved + rejected
}

data class LinkList(
    val links: List<FriendLink>,
    val counts: LinkCounts,
)

data class LinkInput(
    val name: String,
    val url: String,
    val icon: String,
    val email: String,
    val description: String,
    val status: String,
    val sortOrder: Int,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("name", name)
        put("url", url)
        put("icon", icon)
        put("email", email)
        put("description", description)
        put("status", status)
        put("sort_order", sortOrder)
    }

    companion object {
        fun from(link: FriendLink): LinkInput = LinkInput(
            name = link.name,
            url = link.url,
            icon = link.icon,
            email = link.email,
            description = link.description,
            status = link.status,
            sortOrder = link.sortOrder,
        )
    }
}

data class PostSummary(
    val id: Long,
    val title: String,
    val status: String,
    val updatedAt: Long,
    val category: String? = null,
    val views: Long = 0,
    val tags: List<String> = emptyList(),
    val pinned: Boolean = false,
    val hidden: Boolean = false,
)

data class MomentSummary(
    val id: Long,
    val content: String,
    val createdAt: Long,
    val likeCount: Long = 0,
    val commentCount: Long = 0,
    val pendingCommentCount: Long = 0,
    val status: String = "published",
    val images: List<String> = emptyList(),
    val pinned: Boolean = false,
    val hidden: Boolean = false,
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
    val isMoment: Boolean get() = targetType == "moment" || momentId != null
    val targetLabel: String
        get() = if (isMoment) {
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

data class Category(
    val id: Long,
    val name: String,
    val slug: String,
    val postCount: Long = 0,
)

data class Tag(
    val id: Long,
    val name: String,
    val slug: String,
    val postCount: Long = 0,
)

data class PostDetail(
    val id: Long,
    val slug: String,
    val title: String,
    val excerpt: String,
    val content: String?,
    val contentHtml: String?,
    val cover: String,
    val categoryId: Long?,
    val category: String?,
    val tags: List<Tag>,
    val status: String,
    val pinned: Boolean,
    val allowComments: Boolean,
    val hidden: Boolean,
    val encrypted: Boolean,
    val encHint: String?,
    val locked: Boolean,
    val views: Long,
    val publishedAt: Long,
    val createdAt: Long,
    val updatedAt: Long,
)

data class PostInput(
    val slug: String,
    val title: String,
    val excerpt: String,
    val content: String,
    val cover: String,
    val categoryId: Long?,
    val tags: List<String>,
    val status: String,
    val pinned: Boolean,
    val allowComments: Boolean,
    val hidden: Boolean,
    val encrypted: Boolean,
    val encHint: String,
    val encPassword: String,
    val publishedAt: Long,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("slug", slug)
        put("title", title)
        put("excerpt", excerpt)
        put("content", content)
        put("cover", cover)
        put("category_id", categoryId ?: JSONObject.NULL)
        put("tags", JSONArray(tags))
        put("status", status)
        put("pinned", pinned)
        put("allow_comments", allowComments)
        put("hidden", hidden)
        put("encrypted", encrypted)
        put("enc_hint", encHint)
        if (encPassword.isNotBlank()) put("enc_password", encPassword)
        put("published_at", publishedAt)
    }

    companion object {
        fun from(detail: PostDetail): PostInput = PostInput(
            slug = detail.slug,
            title = detail.title,
            excerpt = detail.excerpt,
            content = detail.content.orEmpty(),
            cover = detail.cover,
            categoryId = detail.categoryId,
            tags = detail.tags.map { it.name },
            status = detail.status,
            pinned = detail.pinned,
            allowComments = detail.allowComments,
            hidden = detail.hidden,
            encrypted = detail.encrypted,
            encHint = detail.encHint.orEmpty(),
            encPassword = "",
            publishedAt = detail.publishedAt,
        )
    }
}

data class Moment(
    val id: Long,
    val content: String,
    val images: List<String>,
    val status: String,
    val createdAt: Long,
    val updatedAt: Long,
    val likeCount: Long,
    val commentCount: Long,
    val pendingCommentCount: Long,
    val pinned: Boolean = false,
    val hidden: Boolean = false,
)

data class MomentInput(
    val content: String,
    val images: List<String>,
    val status: String,
    val pinned: Boolean = false,
    val hidden: Boolean = false,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("content", content)
        put("images", JSONArray(images))
        put("status", status)
        put("pinned", pinned)
        put("hidden", hidden)
    }
}

data class MediaItem(
    val id: Long,
    val path: String,
    val filename: String,
    val mime: String,
    val size: Long,
    val width: Int?,
    val height: Int?,
    val thumbnail: String?,
    val alt: String = "",
    val groupId: Long? = null,
    val createdAt: Long,
) {
    val previewPath: String get() = thumbnail?.takeIf { it.isNotBlank() } ?: path
}

data class MediaPage(
    val items: List<MediaItem>,
    val page: Int,
    val totalPages: Int,
)

data class MediaGroup(
    val id: Long,
    val name: String,
    val uuid: String = "",
    val isDefault: Boolean = false,
    val count: Long = 0,
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
)

data class RevisionSummary(
    val id: Long,
    val targetType: String,
    val targetId: Long,
    val title: String,
    val createdAt: Long,
)

data class RevisionDetail(
    val id: Long,
    val targetType: String,
    val targetId: Long,
    val title: String,
    val createdAt: Long,
    val excerpt: String = "",
    val content: String = "",
    val status: String = "",
)

data class RecycleItem(
    val kind: String,
    val id: Long,
    val title: String,
    val slug: String = "",
    val status: String = "",
    val deletedAt: Long = 0,
    val updatedAt: Long = 0,
)

data class RecycleResult(
    val items: List<RecycleItem>,
    val retentionDays: Int = 0,
    val total: Long = 0,
)

data class ContentTarget(
    val kind: String,
    val id: Long,
)

data class PageSummary(
    val id: Long,
    val slug: String,
    val title: String,
    val status: String,
    val createdAt: Long,
    val updatedAt: Long,
)

data class PageDetail(
    val id: Long,
    val slug: String,
    val title: String,
    val content: String,
    val status: String,
    val createdAt: Long,
    val updatedAt: Long,
)

data class PageInput(
    val slug: String,
    val title: String,
    val content: String,
    val status: String,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("slug", slug)
        put("title", title)
        put("content", content)
        put("status", status)
    }
}

data class NavItem(
    val id: Long,
    val groupId: Long,
    val name: String,
    val url: String,
    val icon: String,
    val description: String,
    val sort: Int,
)

data class NavGroup(
    val id: Long,
    val name: String,
    val slug: String,
    val description: String,
    val sort: Int,
    val collapsed: Boolean,
    val items: List<NavItem>,
)

data class NavGroupInput(
    val name: String,
    val slug: String,
    val description: String,
    val sort: Int,
    val collapsed: Boolean,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("name", name)
        put("slug", slug)
        put("description", description)
        put("sort", sort)
        put("collapsed", collapsed)
    }
}

data class NavItemInput(
    val groupId: Long,
    val name: String,
    val url: String,
    val icon: String,
    val description: String,
    val sort: Int,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("group_id", groupId)
        put("name", name)
        put("url", url)
        put("icon", icon)
        put("description", description)
        put("sort", sort)
    }
}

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
        posts(page = 1, limit = 40)
    }

    suspend fun posts(
        page: Int = 1,
        limit: Int = 40,
        query: String = "",
        status: String = "",
        category: String = "",
        tag: String = "",
    ): List<PostSummary> = withContext(Dispatchers.IO) {
        val params = buildList {
            add("page=$page")
            add("limit=$limit")
            if (query.isNotBlank()) add("q=${encodeQuery(query)}")
            if (status.isNotBlank()) add("status=${encodeQuery(status)}")
            if (category.isNotBlank()) add("category=${encodeQuery(category)}")
            if (tag.isNotBlank()) add("tag=${encodeQuery(tag)}")
        }
        envelope("api/admin/posts?${params.joinToString("&")}")
            .optJSONArray("data").objects().map { it.toPostSummary() }
    }

    suspend fun links(status: String = ""): LinkList = withContext(Dispatchers.IO) {
        val suffix = if (status.isBlank()) "" else "?status=${encodeQuery(status)}"
        val data = envelope("api/admin/links$suffix").optJSONObject("data")
        val countsRaw = data?.optJSONObject("counts") ?: JSONObject()
        LinkList(
            links = (data?.optJSONArray("links") ?: JSONArray()).objects().map { it.toFriendLink() },
            counts = LinkCounts(
                pending = countsRaw.optLong("pending"),
                approved = countsRaw.optLong("approved"),
                rejected = countsRaw.optLong("rejected"),
            ),
        )
    }

    suspend fun updateLink(id: Long, input: LinkInput, reason: String = ""): FriendLink = withContext(Dispatchers.IO) {
        val body = input.toJson().apply { if (reason.isNotBlank()) put("reason", reason) }
        envelope("api/admin/links/$id", "PUT", body).getJSONObject("data").toFriendLink()
    }

    suspend fun deleteLink(id: Long) = withContext(Dispatchers.IO) {
        envelope("api/admin/links/$id", "DELETE")
        Unit
    }

    suspend fun post(id: Long): PostDetail = withContext(Dispatchers.IO) {
        envelope("api/admin/posts/$id").getJSONObject("data").toPostDetail()
    }

    suspend fun createPost(input: PostInput): PostDetail = withContext(Dispatchers.IO) {
        envelope("api/admin/posts", "POST", input.toJson()).getJSONObject("data").toPostDetail()
    }

    suspend fun updatePost(id: Long, input: PostInput): PostDetail = withContext(Dispatchers.IO) {
        envelope("api/admin/posts/$id", "PUT", input.toJson()).getJSONObject("data").toPostDetail()
    }

    suspend fun deletePost(id: Long) = withContext(Dispatchers.IO) {
        envelope("api/admin/posts/$id", "DELETE")
        Unit
    }

    suspend fun unlockPost(id: Long, password: String): String = withContext(Dispatchers.IO) {
        val body = JSONObject().put("password", password)
        envelope("api/admin/posts/$id/unlock", "POST", body)
            .getJSONObject("data")
            .optString("content")
    }

    suspend fun preview(content: String): String = withContext(Dispatchers.IO) {
        val body = JSONObject().put("content", content)
        envelope("api/admin/preview", "POST", body)
            .getJSONObject("data")
            .optString("html")
    }

    suspend fun categories(): List<Category> = withContext(Dispatchers.IO) {
        envelope("api/admin/categories").optJSONArray("data").objects().map {
            Category(
                id = it.optLong("id"),
                name = it.optString("name", "未命名"),
                slug = it.optString("slug"),
                postCount = it.optLong("post_count"),
            )
        }
    }

    suspend fun tags(): List<Tag> = withContext(Dispatchers.IO) {
        envelope("api/admin/tags").optJSONArray("data").objects().map {
            Tag(
                id = it.optLong("id"),
                name = it.optString("name", "未命名"),
                slug = it.optString("slug"),
                postCount = it.optLong("post_count"),
            )
        }
    }

    suspend fun recentMoments(): List<MomentSummary> = withContext(Dispatchers.IO) {
        envelope("api/admin/moments").optJSONArray("data").objects().map { it.toMomentSummary() }
    }

    suspend fun moments(): List<Moment> = withContext(Dispatchers.IO) {
        envelope("api/admin/moments").optJSONArray("data").objects().map { it.toMoment() }
    }

    suspend fun createMoment(input: MomentInput): Moment = withContext(Dispatchers.IO) {
        envelope("api/admin/moments", "POST", input.toJson()).getJSONObject("data").toMoment()
    }

    suspend fun updateMoment(id: Long, input: MomentInput): Moment = withContext(Dispatchers.IO) {
        envelope("api/admin/moments/$id", "PUT", input.toJson()).getJSONObject("data").toMoment()
    }

    suspend fun deleteMoment(id: Long) = withContext(Dispatchers.IO) {
        envelope("api/admin/moments/$id", "DELETE")
        Unit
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
        runCatching {
            envelope("api/admin/moments/$momentId/reply", "POST", body)
                .getJSONObject("data")
                .toCommentSummary()
        }.getOrElse {
            // Older Mote builds exposed the same action under /comments.
            envelope("api/admin/moments/$momentId/comments", "POST", body)
                .getJSONObject("data")
                .toCommentSummary()
        }
    }

    suspend fun comments(
        page: Int = 1,
        limit: Int = 40,
        status: String = "",
        target: String = "",
    ): List<CommentSummary> =
        withContext(Dispatchers.IO) {
            val params = buildList {
                add("page=$page")
                add("limit=$limit")
                if (status.isNotBlank()) add("status=${encodeQuery(status)}")
                if (target.isNotBlank()) add("target=${encodeQuery(target)}")
            }
            envelope("api/admin/comments?${params.joinToString("&")}")
                .optJSONArray("data").objects().map { it.toCommentSummary() }
        }

    suspend fun recentComments(): List<CommentSummary> = withContext(Dispatchers.IO) {
        envelope("api/admin/comments?page=1&limit=40").optJSONArray("data").objects().map { it.toCommentSummary() }
    }

    suspend fun updateCommentStatus(id: Long, status: String): String = withContext(Dispatchers.IO) {
        val body = JSONObject().put("status", status)
        envelope("api/admin/comments/$id", "PUT", body)
            .getJSONObject("data")
            .optString("status", status)
    }

    suspend fun deleteComment(id: Long) = withContext(Dispatchers.IO) {
        envelope("api/admin/comments/$id", "DELETE")
        Unit
    }

    suspend fun media(
        page: Int = 1,
        limit: Int = 60,
        query: String = "",
        groupId: Long? = null,
    ): MediaPage =
        withContext(Dispatchers.IO) {
            val suffix = buildString {
                if (query.isNotBlank()) append("&q=${encodeQuery(query)}")
                if (groupId != null && groupId > 0) append("&group_id=$groupId")
            }
            val json = envelope("api/admin/media?page=$page&limit=$limit$suffix")
            val meta = json.optJSONObject("meta")?.optJSONObject("pagination")
            MediaPage(
                items = json.optJSONArray("data").objects().map { it.toMediaItem() },
                page = meta?.optInt("page") ?: page,
                totalPages = meta?.optInt("total_pages") ?: page,
            )
        }

    suspend fun uploadMedia(
        bytes: ByteArray,
        filename: String,
        mime: String,
        groupId: Long? = null,
    ): MediaItem =
        withContext(Dispatchers.IO) {
            val boundary = "MoteBoundary${System.currentTimeMillis()}"
            val safeName = filename.ifBlank { "image.jpg" }
            val output = ByteArrayOutputStream()
            if (groupId != null && groupId > 0) {
                output.write("--$boundary\r\n".toByteArray())
                output.write("Content-Disposition: form-data; name=\"group_id\"\r\n\r\n".toByteArray())
                output.write(groupId.toString().toByteArray())
                output.write("\r\n".toByteArray())
            }
            output.write(
                "--$boundary\r\n".toByteArray()
            )
            output.write(
                "Content-Disposition: form-data; name=\"file\"; filename=\"$safeName\"\r\n".toByteArray()
            )
            output.write("Content-Type: ${mime.ifBlank { "application/octet-stream" }}\r\n\r\n".toByteArray())
            output.write(bytes)
            output.write("\r\n--$boundary--\r\n".toByteArray())
            val json = request(
                path = "api/admin/media",
                method = "POST",
                body = output.toByteArray(),
                contentType = "multipart/form-data; boundary=$boundary",
            )
            json.getJSONObject("data").toMediaItem()
        }

    suspend fun deleteMedia(id: Long) = withContext(Dispatchers.IO) {
        envelope("api/admin/media/$id", "DELETE")
        Unit
    }

    suspend fun updateMediaAlt(id: Long, alt: String): MediaItem = withContext(Dispatchers.IO) {
        val body = JSONObject().put("alt", alt)
        envelope("api/admin/media/$id/alt", "PATCH", body).getJSONObject("data").toMediaItem()
    }

    suspend fun mediaGroups(): List<MediaGroup> = withContext(Dispatchers.IO) {
        envelope("api/admin/media/groups").optJSONArray("data").objects().map { it.toMediaGroup() }
    }

    suspend fun createMediaGroup(name: String): MediaGroup = withContext(Dispatchers.IO) {
        val body = JSONObject().put("name", name)
        envelope("api/admin/media/groups", "POST", body).getJSONObject("data").toMediaGroup()
    }

    suspend fun updateMediaGroup(id: Long, name: String): MediaGroup = withContext(Dispatchers.IO) {
        val body = JSONObject().put("name", name)
        envelope("api/admin/media/groups/$id", "PUT", body).getJSONObject("data").toMediaGroup()
    }

    suspend fun deleteMediaGroup(id: Long) = withContext(Dispatchers.IO) {
        envelope("api/admin/media/groups/$id", "DELETE")
        Unit
    }

    suspend fun moveMedia(ids: List<Long>, groupId: Long) = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("ids", JSONArray(ids))
            put("group_id", groupId)
        }
        envelope("api/admin/media/move", "POST", body)
        Unit
    }

    suspend fun postRevisions(postId: Long): List<RevisionSummary> = withContext(Dispatchers.IO) {
        envelope("api/admin/posts/$postId/revisions").optJSONArray("data").objects().map { it.toRevisionSummary() }
    }

    suspend fun revision(id: Long): RevisionDetail = withContext(Dispatchers.IO) {
        val data = envelope("api/admin/revisions/$id").getJSONObject("data")
        val payload = data.optJSONObject("data") ?: JSONObject()
        RevisionDetail(
            id = data.optLong("id"),
            targetType = data.optString("target_type"),
            targetId = data.optLong("target_id"),
            title = data.optString("title", payload.optString("title")),
            createdAt = data.optLong("created_at"),
            excerpt = payload.optString("excerpt"),
            content = payload.optString("content"),
            status = payload.optString("status"),
        )
    }

    suspend fun restoreRevision(id: Long) = withContext(Dispatchers.IO) {
        envelope("api/admin/revisions/$id/restore", "POST", JSONObject())
        Unit
    }

    suspend fun recycle(kind: String = "", query: String = ""): RecycleResult = withContext(Dispatchers.IO) {
        val params = buildList {
            add("page=1")
            add("limit=100")
            if (kind.isNotBlank()) add("kind=${encodeQuery(kind)}")
            if (query.isNotBlank()) add("q=${encodeQuery(query)}")
        }
        val json = envelope("api/admin/recycle?${params.joinToString("&")}")
        val data = json.optJSONObject("data")
        RecycleResult(
            items = (data?.optJSONArray("items") ?: JSONArray()).objects().map {
                RecycleItem(
                    kind = it.optString("kind"),
                    id = it.optLong("id"),
                    title = it.optString("title", "未命名"),
                    slug = it.optString("slug"),
                    status = it.optString("status"),
                    deletedAt = it.optLong("deleted_at"),
                    updatedAt = it.optLong("updated_at"),
                )
            },
            retentionDays = data?.optInt("retention_days") ?: 0,
            total = json.optJSONObject("meta")?.optJSONObject("pagination")?.optLong("total") ?: 0,
        )
    }

    suspend fun recycleBulk(action: String, items: List<ContentTarget>) = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("action", action)
            put("items", JSONArray().apply {
                items.forEach { item ->
                    put(JSONObject().apply {
                        put("kind", item.kind)
                        put("id", item.id)
                    })
                }
            })
        }
        envelope("api/admin/recycle/bulk", "POST", body)
        Unit
    }

    suspend fun pages(): List<PageSummary> = withContext(Dispatchers.IO) {
        envelope("api/admin/pages").optJSONArray("data").objects().map {
            PageSummary(
                id = it.optLong("id"),
                slug = it.optString("slug"),
                title = it.optString("title", "未命名"),
                status = it.optString("status", "draft"),
                createdAt = it.optLong("created_at"),
                updatedAt = it.optLong("updated_at"),
            )
        }
    }

    suspend fun page(id: Long): PageDetail = withContext(Dispatchers.IO) {
        envelope("api/admin/pages/$id").getJSONObject("data").toPageDetail()
    }

    suspend fun createPage(input: PageInput): PageDetail = withContext(Dispatchers.IO) {
        envelope("api/admin/pages", "POST", input.toJson()).getJSONObject("data").toPageDetail()
    }

    suspend fun updatePage(id: Long, input: PageInput): PageDetail = withContext(Dispatchers.IO) {
        envelope("api/admin/pages/$id", "PUT", input.toJson()).getJSONObject("data").toPageDetail()
    }

    suspend fun deletePage(id: Long) = withContext(Dispatchers.IO) {
        envelope("api/admin/pages/$id", "DELETE")
        Unit
    }

    suspend fun nav(): List<NavGroup> = withContext(Dispatchers.IO) {
        envelope("api/admin/nav").getJSONObject("data").optJSONArray("groups").objects().map { group ->
            NavGroup(
                id = group.optLong("id"),
                name = group.optString("name", "未命名"),
                slug = group.optString("slug"),
                description = group.optString("description"),
                sort = group.optInt("sort"),
                collapsed = group.optBoolean("collapsed"),
                items = group.optJSONArray("items").objects().map {
                    NavItem(
                        id = it.optLong("id"),
                        groupId = it.optLong("group_id", group.optLong("id")),
                        name = it.optString("name", "未命名"),
                        url = it.optString("url"),
                        icon = it.optString("icon"),
                        description = it.optString("description"),
                        sort = it.optInt("sort"),
                    )
                },
            )
        }
    }

    suspend fun createNavGroup(input: NavGroupInput): NavGroup = withContext(Dispatchers.IO) {
        envelope("api/admin/nav/groups", "POST", input.toJson()).getJSONObject("data").toNavGroup()
    }

    suspend fun updateNavGroup(id: Long, input: NavGroupInput): NavGroup = withContext(Dispatchers.IO) {
        envelope("api/admin/nav/groups/$id", "PUT", input.toJson()).getJSONObject("data").toNavGroup()
    }

    suspend fun deleteNavGroup(id: Long) = withContext(Dispatchers.IO) {
        envelope("api/admin/nav/groups/$id", "DELETE")
        Unit
    }

    suspend fun createNavItem(input: NavItemInput): NavItem = withContext(Dispatchers.IO) {
        envelope("api/admin/nav/items", "POST", input.toJson()).getJSONObject("data").toNavItem(input.groupId)
    }

    suspend fun updateNavItem(id: Long, input: NavItemInput): NavItem = withContext(Dispatchers.IO) {
        envelope("api/admin/nav/items/$id", "PUT", input.toJson()).getJSONObject("data").toNavItem(input.groupId)
    }

    suspend fun deleteNavItem(id: Long) = withContext(Dispatchers.IO) {
        envelope("api/admin/nav/items/$id", "DELETE")
        Unit
    }

    suspend fun reorderNav(groupIds: List<Long>, itemIds: List<Long>) = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("group_ids", JSONArray(groupIds))
            put("item_ids", JSONArray(itemIds))
        }
        envelope("api/admin/nav/reorder", "POST", body)
        Unit
    }

    fun resolveUrl(path: String?): String? {
        if (path.isNullOrBlank()) return null
        if (path.startsWith("http://") || path.startsWith("https://")) return path
        return baseUrl.trimEnd('/') + "/" + path.trimStart('/')
    }

    private fun JSONObject.toPostSummary(): PostSummary = PostSummary(
        id = optLong("id"),
        title = optString("title", "未命名"),
        status = optString("status", "draft"),
        updatedAt = optLong("updated_at"),
        category = categoryOrNull(),
        views = optLong("views"),
        tags = optJSONArray("tags").objects().map { it.optString("name") }.filter { it.isNotBlank() },
        pinned = optBoolean("pinned"),
        hidden = optBoolean("hidden"),
    )

    private fun JSONObject.categoryOrNull(): String? {
        val raw = opt("category")
        return when (raw) {
            is JSONObject -> raw.optString("name").ifBlank { null }
            is String -> raw.ifBlank { null }
            else -> null
        }
    }

    private fun JSONObject.toPostDetail(): PostDetail {
        val categoryObject = optJSONObject("category")
        val categoryIdRaw = optLong("category_id").takeIf { it > 0 }
            ?: categoryObject?.optLong("id")?.takeIf { it > 0 }
        return PostDetail(
            id = optLong("id"),
            slug = optString("slug"),
            title = optString("title", "未命名"),
            excerpt = optString("excerpt"),
            content = optString("content").ifBlank { null },
            contentHtml = optString("content_html").ifBlank { null },
            cover = optString("cover"),
            categoryId = categoryIdRaw,
            category = categoryObject?.optString("name")?.ifBlank { null }
                ?: optString("category").ifBlank { null },
            tags = optJSONArray("tags").objects().map {
                Tag(it.optLong("id"), it.optString("name"), it.optString("slug"))
            },
            status = optString("status", "draft"),
            pinned = optBoolean("pinned"),
            allowComments = optBoolean("allow_comments", true),
            hidden = optBoolean("hidden"),
            encrypted = optBoolean("encrypted"),
            encHint = optString("enc_hint").ifBlank { null },
            locked = optBoolean("locked"),
            views = optLong("views"),
            publishedAt = optLong("published_at"),
            createdAt = optLong("created_at"),
            updatedAt = optLong("updated_at"),
        )
    }

    private fun JSONObject.toMomentSummary(): MomentSummary = MomentSummary(
        id = optLong("id"),
        content = optString("content"),
        createdAt = optLong("created_at"),
        likeCount = optLong("like_count"),
        commentCount = optLong("comment_count"),
        pendingCommentCount = optLong("pending_comment_count"),
        status = optString("status", "published"),
        images = optJSONArray("images").strings(),
        pinned = optBoolean("pinned"),
        hidden = optBoolean("hidden"),
    )

    private fun JSONObject.toMoment(): Moment = Moment(
        id = optLong("id"),
        content = optString("content"),
        images = optJSONArray("images").strings(),
        status = optString("status", "published"),
        createdAt = optLong("created_at"),
        updatedAt = optLong("updated_at"),
        likeCount = optLong("like_count"),
        commentCount = optLong("comment_count"),
        pendingCommentCount = optLong("pending_comment_count"),
        pinned = optBoolean("pinned"),
        hidden = optBoolean("hidden"),
    )

    private fun JSONObject.toFriendLink(): FriendLink = FriendLink(
        id = optLong("id"),
        name = optString("name", "未命名"),
        url = optString("url"),
        icon = optString("icon"),
        email = optString("email"),
        description = optString("description"),
        status = optString("status", "pending"),
        sortOrder = optInt("sort_order"),
        createdAt = optLong("created_at"),
        updatedAt = optLong("updated_at"),
    )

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

    private fun JSONObject.toMediaItem(): MediaItem = MediaItem(
        id = optLong("id"),
        path = optString("path"),
        filename = optString("filename"),
        mime = optString("mime"),
        size = optLong("size"),
        width = optInt("width").takeIf { it > 0 },
        height = optInt("height").takeIf { it > 0 },
        thumbnail = optString("thumbnail").ifBlank { null },
        alt = optString("alt"),
        groupId = optLong("group_id").takeIf { it > 0 },
        createdAt = optLong("created_at"),
    )

    private fun JSONObject.toMediaGroup(): MediaGroup = MediaGroup(
        id = optLong("id"),
        name = optString("name", "未命名"),
        uuid = optString("uuid"),
        isDefault = optBoolean("is_default"),
        count = optLong("count"),
        createdAt = optLong("created_at"),
        updatedAt = optLong("updated_at"),
    )

    private fun JSONObject.toRevisionSummary(): RevisionSummary = RevisionSummary(
        id = optLong("id"),
        targetType = optString("target_type"),
        targetId = optLong("target_id"),
        title = optString("title", "未命名"),
        createdAt = optLong("created_at"),
    )

    private fun JSONObject.toPageDetail(): PageDetail = PageDetail(
        id = optLong("id"),
        slug = optString("slug"),
        title = optString("title", "未命名"),
        content = optString("content"),
        status = optString("status", "draft"),
        createdAt = optLong("created_at"),
        updatedAt = optLong("updated_at"),
    )

    private fun JSONObject.toNavGroup(): NavGroup = NavGroup(
        id = optLong("id"),
        name = optString("name", "未命名"),
        slug = optString("slug"),
        description = optString("description"),
        sort = optInt("sort"),
        collapsed = optBoolean("collapsed"),
        items = optJSONArray("items").objects().map { it.toNavItem(optLong("id")) },
    )

    private fun JSONObject.toNavItem(groupId: Long): NavItem = NavItem(
        id = optLong("id"),
        groupId = optLong("group_id", groupId),
        name = optString("name", "未命名"),
        url = optString("url"),
        icon = optString("icon"),
        description = optString("description"),
        sort = optInt("sort"),
    )

    private fun dataObject(path: String): JSONObject = envelope(path).getJSONObject("data")

    private fun envelope(path: String, method: String = "GET", payload: JSONObject? = null): JSONObject =
        request(
            path = path,
            method = method,
            body = payload?.toString()?.toByteArray(Charsets.UTF_8),
            contentType = if (payload != null) "application/json; charset=utf-8" else null,
        )

    private fun request(
        path: String,
        method: String,
        body: ByteArray? = null,
        contentType: String? = null,
    ): JSONObject {
        val connection = (URL(buildUrl(path)).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 12_000
            readTimeout = if (method == "GET") 20_000 else 120_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("X-API-Key", apiKey)
            setRequestProperty("User-Agent", "Mote-Android/${BuildConfig.VERSION_NAME}")
            if (body != null) {
                doOutput = true
                if (contentType != null) setRequestProperty("Content-Type", contentType)
                outputStream.use { it.write(body) }
            }
        }

        try {
            val status = connection.responseCode
            val responseBody = (if (status in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader()
                ?.use { it.readText() }
                .orEmpty()
            val json = runCatching { JSONObject(responseBody) }.getOrElse {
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

private fun JSONArray?.strings(): List<String> {
    if (this == null) return emptyList()
    return (0 until length()).mapNotNull { optString(it).takeIf { value -> value.isNotBlank() } }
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

fun formatRelativeDate(seconds: Long): String {
    if (seconds <= 0) return "—"
    val diff = System.currentTimeMillis() / 1000 - seconds
    return when {
        diff < 60 -> "刚刚"
        diff < 3600 -> "${diff / 60} 分钟前"
        diff < 86_400 -> "${diff / 3600} 小时前"
        diff < 604_800 -> "${diff / 86_400} 天前"
        else -> formatShortDate(seconds)
    }
}
