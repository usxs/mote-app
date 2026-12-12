package com.usxs.mote.android

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.usxs.mote.android.data.BindPayload
import com.usxs.mote.android.data.Category
import com.usxs.mote.android.data.CommentSummary
import com.usxs.mote.android.data.DashboardSnapshot
import com.usxs.mote.android.data.Insights
import com.usxs.mote.android.data.MediaItem
import com.usxs.mote.android.data.Moment
import com.usxs.mote.android.data.MomentInput
import com.usxs.mote.android.data.MomentSummary
import com.usxs.mote.android.data.MoteApi
import com.usxs.mote.android.data.MoteApiException
import com.usxs.mote.android.data.MoteAuthException
import com.usxs.mote.android.data.MoteQrPayload
import com.usxs.mote.android.data.NavGroup
import com.usxs.mote.android.data.NavGroupInput
import com.usxs.mote.android.data.NavItemInput
import com.usxs.mote.android.data.PageInput
import com.usxs.mote.android.data.PageSummary
import com.usxs.mote.android.data.PostDetail
import com.usxs.mote.android.data.PostInput
import com.usxs.mote.android.data.PostSummary
import com.usxs.mote.android.data.Session
import com.usxs.mote.android.data.SessionStore
import com.usxs.mote.android.data.Site
import com.usxs.mote.android.data.Stats
import com.usxs.mote.android.data.Tag
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

data class MoteUiState(
    val session: Session? = null,
    val site: Site? = null,
    val version: String? = null,
    val stats: Stats = Stats(0, 0, 0, 0, 0, 0, 0, 0, 0),
    val insights: Insights? = null,
    val posts: List<PostSummary> = emptyList(),
    val moments: List<MomentSummary> = emptyList(),
    val pendingComments: List<CommentSummary> = emptyList(),
    val recentComments: List<CommentSummary> = emptyList(),
    val media: List<MediaItem> = emptyList(),
    val pages: List<PageSummary> = emptyList(),
    val navGroups: List<NavGroup> = emptyList(),
    val connected: Boolean = false,
    val privateOn: Boolean = false,
    val lastSyncedAt: Long? = null,
    val dashboardLoading: Boolean = false,
    val contentLoading: Boolean = false,
    val momentsLoading: Boolean = false,
    val commentsLoading: Boolean = false,
    val mediaLoading: Boolean = false,
    val pagesLoading: Boolean = false,
    val navLoading: Boolean = false,
    val message: String? = null,
    val error: String? = null,
    val launchPhase: LaunchPhase = LaunchPhase.Ready,
    val launchError: String? = null,
) {
    val online: Boolean get() = connected && error == null
}

data class BindState(
    val busy: Boolean = false,
    val error: String? = null,
    val authError: String? = null,
)

enum class LaunchPhase { Loading, Ready, Failed }

class MoteViewModel(application: Application) : AndroidViewModel(application) {
    private val store = SessionStore(application)
    private val storedSession = store.load()
    private val _state = MutableStateFlow(
        if (storedSession == null) {
            MoteUiState()
        } else {
            MoteUiState(
                session = storedSession,
                dashboardLoading = true,
                launchPhase = LaunchPhase.Loading,
            )
        }
    )
    val state: StateFlow<MoteUiState> = _state.asStateFlow()

    private val _bindState = MutableStateFlow(BindState())
    val bindState: StateFlow<BindState> = _bindState.asStateFlow()

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    private var bootJob: Job? = null
    private var started = false

    fun start() {
        if (started) return
        started = true
        val session = storedSession ?: run {
            _state.value = MoteUiState(launchPhase = LaunchPhase.Ready)
            return
        }
        _state.value = MoteUiState(
            session = session,
            dashboardLoading = true,
            launchPhase = LaunchPhase.Loading,
        )
        bootJob = viewModelScope.launch { bootstrap(session) }
    }

    /**
     * 启动、重新绑定都走这里：完整 dashboard 快照到手前不挂载主界面，
     * 避免先渲染全 0 的兜底卡片再跳成站点数据。
     */
    private suspend fun bootstrap(session: Session) {
        val api = MoteApi(session.baseUrl, session.apiKey)
        try {
            val snapshot = withTimeout(25_000) { api.loadDashboard() }
            applySnapshot(session, snapshot)
        } catch (error: MoteAuthException) {
            handleAuthFailure(error.message ?: "身份校验失败，请重新绑定站点。")
        } catch (_: TimeoutCancellationException) {
            failLaunch("连接站点超时，请检查网络后重试。")
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: Exception) {
            failLaunch(friendlyNetworkError(error))
        }
    }

    private fun failLaunch(message: String) {
        _state.value = _state.value.copy(
            launchPhase = LaunchPhase.Failed,
            launchError = message,
            dashboardLoading = false,
            error = message,
        )
    }

    private fun applySnapshot(session: Session, snapshot: DashboardSnapshot) {
        _state.value = _state.value.copy(
            session = session,
            site = snapshot.site,
            version = snapshot.version,
            stats = snapshot.stats,
            insights = snapshot.insights,
            posts = snapshot.posts,
            moments = snapshot.moments,
            pendingComments = snapshot.comments.filter { it.status == "pending" },
            recentComments = snapshot.comments,
            connected = true,
            privateOn = snapshot.site.isPrivate,
            lastSyncedAt = System.currentTimeMillis() / 1000,
            dashboardLoading = false,
            error = null,
            launchPhase = LaunchPhase.Ready,
            launchError = null,
        )
    }

    fun reload() {
        bootJob?.cancel()
        val session = _state.value.session ?: store.load()
        if (session == null) {
            _state.value = MoteUiState(launchPhase = LaunchPhase.Ready)
            return
        }
        bootJob = viewModelScope.launch {
            _state.value = _state.value.copy(
                session = session,
                dashboardLoading = true,
                error = null,
                launchPhase = LaunchPhase.Loading,
                launchError = null,
            )
            bootstrap(session)
        }
    }

    fun refreshAll() {
        if (_refreshing.value) return
        _refreshing.value = true
        viewModelScope.launch {
            try {
                loadDashboard(showLoading = false)
                loadPages()
                loadNav()
            } finally {
                _refreshing.value = false
            }
        }
    }

    fun loadDashboard(showLoading: Boolean = true) {
        val session = _state.value.session ?: return
        val api = MoteApi(session.baseUrl, session.apiKey)
        viewModelScope.launch {
            if (showLoading) _state.value = _state.value.copy(dashboardLoading = true, error = null)
            try {
                val snapshot = withTimeout(25_000) { api.loadDashboard() }
                applySnapshot(session, snapshot)
            } catch (error: MoteAuthException) {
                handleAuthFailure(error.message ?: "身份校验失败，请重新绑定站点。")
            } catch (_: TimeoutCancellationException) {
                _state.value = _state.value.copy(dashboardLoading = false, error = "连接站点超时。")
            } catch (error: Exception) {
                _state.value = _state.value.copy(dashboardLoading = false, error = friendlyNetworkError(error))
            }
        }
    }

    fun loadContent() {
        val session = _state.value.session ?: return
        val api = MoteApi(session.baseUrl, session.apiKey)
        viewModelScope.launch {
            _state.value = _state.value.copy(contentLoading = true, error = null)
            try {
                val posts = api.posts(limit = 80)
                val stats = api.statsPayload().first
                _state.value = _state.value.copy(posts = posts, stats = stats, contentLoading = false)
            } catch (error: MoteAuthException) {
                handleAuthFailure(error.message ?: "身份校验失败。")
            } catch (error: Exception) {
                _state.value = _state.value.copy(contentLoading = false, error = friendlyNetworkError(error))
            }
        }
    }

    fun loadMoments() {
        val session = _state.value.session ?: return
        val api = MoteApi(session.baseUrl, session.apiKey)
        viewModelScope.launch {
            _state.value = _state.value.copy(momentsLoading = true, error = null)
            try {
                val moments = api.moments()
                _state.value = _state.value.copy(
                    moments = moments.map {
                        MomentSummary(
                            id = it.id,
                            content = it.content,
                            createdAt = it.createdAt,
                            likeCount = it.likeCount,
                            commentCount = it.commentCount,
                            pendingCommentCount = it.pendingCommentCount,
                            status = it.status,
                            images = it.images,
                        )
                    },
                    momentsLoading = false,
                )
            } catch (error: MoteAuthException) {
                handleAuthFailure(error.message ?: "身份校验失败。")
            } catch (error: Exception) {
                _state.value = _state.value.copy(momentsLoading = false, error = friendlyNetworkError(error))
            }
        }
    }

    fun loadComments(status: String = "") {
        val session = _state.value.session ?: return
        val api = MoteApi(session.baseUrl, session.apiKey)
        viewModelScope.launch {
            _state.value = _state.value.copy(commentsLoading = true, error = null)
            try {
                val comments = api.comments(status = status)
                _state.value = _state.value.copy(
                    pendingComments = comments.filter { it.status == "pending" },
                    recentComments = comments,
                    commentsLoading = false,
                )
            } catch (error: MoteAuthException) {
                handleAuthFailure(error.message ?: "身份校验失败。")
            } catch (error: Exception) {
                _state.value = _state.value.copy(commentsLoading = false, error = friendlyNetworkError(error))
            }
        }
    }

    fun loadMedia(query: String = "") {
        val session = _state.value.session ?: return
        val api = MoteApi(session.baseUrl, session.apiKey)
        viewModelScope.launch {
            _state.value = _state.value.copy(mediaLoading = true, error = null)
            try {
                val page = api.media(query = query)
                _state.value = _state.value.copy(media = page.items, mediaLoading = false)
            } catch (error: MoteAuthException) {
                handleAuthFailure(error.message ?: "身份校验失败。")
            } catch (error: Exception) {
                _state.value = _state.value.copy(mediaLoading = false, error = friendlyNetworkError(error))
            }
        }
    }

    fun loadPages() {
        val session = _state.value.session ?: return
        val api = MoteApi(session.baseUrl, session.apiKey)
        viewModelScope.launch {
            _state.value = _state.value.copy(pagesLoading = true, error = null)
            try {
                val pages = api.pages()
                _state.value = _state.value.copy(pages = pages, pagesLoading = false)
            } catch (error: MoteAuthException) {
                handleAuthFailure(error.message ?: "身份校验失败。")
            } catch (error: Exception) {
                _state.value = _state.value.copy(pagesLoading = false, error = friendlyNetworkError(error))
            }
        }
    }

    fun loadNav() {
        val session = _state.value.session ?: return
        val api = MoteApi(session.baseUrl, session.apiKey)
        viewModelScope.launch {
            _state.value = _state.value.copy(navLoading = true, error = null)
            try {
                val groups = api.nav()
                _state.value = _state.value.copy(navGroups = groups, navLoading = false)
            } catch (error: MoteAuthException) {
                handleAuthFailure(error.message ?: "身份校验失败。")
            } catch (error: Exception) {
                _state.value = _state.value.copy(navLoading = false, error = friendlyNetworkError(error))
            }
        }
    }

    fun publishPost(
        input: PostInput,
        id: Long? = null,
        onDone: (PostDetail) -> Unit = {},
        onFailure: () -> Unit = {},
    ) {
        val session = _state.value.session ?: return
        viewModelScope.launch {
            try {
                val api = MoteApi(session.baseUrl, session.apiKey)
                val detail = if (id == null) api.createPost(input) else api.updatePost(id, input)
                _state.value = _state.value.copy(message = if (id == null) "文章已创建" else "文章已保存")
                loadContent()
                loadDashboard(showLoading = false)
                onDone(detail)
            } catch (error: Exception) {
                setError(error.localizedMessage ?: "保存失败。")
                onFailure()
            }
        }
    }

    fun deletePost(id: Long) {
        val session = _state.value.session ?: return
        viewModelScope.launch {
            try {
                MoteApi(session.baseUrl, session.apiKey).deletePost(id)
                _state.value = _state.value.copy(message = "文章已删除")
                loadContent()
                loadDashboard(showLoading = false)
            } catch (error: Exception) {
                setError(error.localizedMessage ?: "删除失败。")
            }
        }
    }

    fun saveMoment(
        input: MomentInput,
        id: Long? = null,
        onDone: (Moment) -> Unit = {},
        onFailure: () -> Unit = {},
    ) {
        val session = _state.value.session ?: return
        viewModelScope.launch {
            try {
                val api = MoteApi(session.baseUrl, session.apiKey)
                val moment = if (id == null) api.createMoment(input) else api.updateMoment(id, input)
                _state.value = _state.value.copy(message = if (id == null) "瞬间已发布" else "瞬间已保存")
                loadMoments()
                loadDashboard(showLoading = false)
                onDone(moment)
            } catch (error: Exception) {
                setError(error.localizedMessage ?: "保存失败。")
                onFailure()
            }
        }
    }

    fun deleteMoment(id: Long) {
        val session = _state.value.session ?: return
        viewModelScope.launch {
            try {
                MoteApi(session.baseUrl, session.apiKey).deleteMoment(id)
                _state.value = _state.value.copy(message = "瞬间已删除")
                loadMoments()
            } catch (error: Exception) {
                setError(error.localizedMessage ?: "删除失败。")
            }
        }
    }

    fun replyToMoment(momentId: Long, content: String, onDone: () -> Unit = {}) {
        val session = _state.value.session ?: return
        viewModelScope.launch {
            try {
                MoteApi(session.baseUrl, session.apiKey).replyToMoment(momentId, content)
                _state.value = _state.value.copy(message = "评论已回复")
                onDone()
            } catch (error: Exception) {
                setError(error.localizedMessage ?: "回复失败。")
            }
        }
    }

    fun replyToComment(commentId: Long, content: String, onDone: () -> Unit = {}) {
        val session = _state.value.session ?: return
        viewModelScope.launch {
            try {
                MoteApi(session.baseUrl, session.apiKey).replyToComment(commentId, content)
                _state.value = _state.value.copy(message = "回复已发送")
                onDone()
            } catch (error: Exception) {
                setError(error.localizedMessage ?: "回复失败。")
            }
        }
    }

    fun setCommentStatus(id: Long, status: String) {
        val session = _state.value.session ?: return
        viewModelScope.launch {
            try {
                MoteApi(session.baseUrl, session.apiKey).updateCommentStatus(id, status)
                _state.value = _state.value.copy(message = "评论状态已更新")
                loadComments()
            } catch (error: Exception) {
                setError(error.localizedMessage ?: "更新失败。")
            }
        }
    }

    fun deleteComment(id: Long) {
        val session = _state.value.session ?: return
        viewModelScope.launch {
            try {
                MoteApi(session.baseUrl, session.apiKey).deleteComment(id)
                _state.value = _state.value.copy(message = "评论已删除")
                loadComments()
            } catch (error: Exception) {
                setError(error.localizedMessage ?: "删除失败。")
            }
        }
    }

    fun uploadMedia(bytes: ByteArray, filename: String, mime: String, onDone: (MediaItem) -> Unit = {}) {
        val session = _state.value.session ?: return
        viewModelScope.launch {
            try {
                val item = MoteApi(session.baseUrl, session.apiKey).uploadMedia(bytes, filename, mime)
                _state.value = _state.value.copy(message = "图片已上传")
                loadMedia()
                onDone(item)
            } catch (error: Exception) {
                setError(error.localizedMessage ?: "上传失败。")
            }
        }
    }

    fun deleteMedia(id: Long) {
        val session = _state.value.session ?: return
        viewModelScope.launch {
            try {
                MoteApi(session.baseUrl, session.apiKey).deleteMedia(id)
                _state.value = _state.value.copy(message = "图片已删除")
                loadMedia()
            } catch (error: Exception) {
                setError(error.localizedMessage ?: "删除失败。")
            }
        }
    }

    fun savePage(input: PageInput, id: Long? = null, onDone: () -> Unit = {}) {
        val session = _state.value.session ?: return
        viewModelScope.launch {
            try {
                val api = MoteApi(session.baseUrl, session.apiKey)
                if (id == null) api.createPage(input) else api.updatePage(id, input)
                _state.value = _state.value.copy(message = "页面已保存")
                loadPages()
                onDone()
            } catch (error: Exception) {
                setError(error.localizedMessage ?: "保存失败。")
            }
        }
    }

    fun deletePage(id: Long) {
        val session = _state.value.session ?: return
        viewModelScope.launch {
            try {
                MoteApi(session.baseUrl, session.apiKey).deletePage(id)
                _state.value = _state.value.copy(message = "页面已删除")
                loadPages()
            } catch (error: Exception) {
                setError(error.localizedMessage ?: "删除失败。")
            }
        }
    }

    fun saveNavGroup(input: NavGroupInput, id: Long? = null, onDone: () -> Unit = {}) {
        val session = _state.value.session ?: return
        viewModelScope.launch {
            try {
                val api = MoteApi(session.baseUrl, session.apiKey)
                if (id == null) api.createNavGroup(input) else api.updateNavGroup(id, input)
                _state.value = _state.value.copy(message = "分组已保存")
                loadNav()
                onDone()
            } catch (error: Exception) {
                setError(error.localizedMessage ?: "保存失败。")
            }
        }
    }

    fun deleteNavGroup(id: Long) {
        val session = _state.value.session ?: return
        viewModelScope.launch {
            try {
                MoteApi(session.baseUrl, session.apiKey).deleteNavGroup(id)
                _state.value = _state.value.copy(message = "分组已删除")
                loadNav()
            } catch (error: Exception) {
                setError(error.localizedMessage ?: "删除失败。")
            }
        }
    }

    fun saveNavItem(input: NavItemInput, id: Long? = null, onDone: () -> Unit = {}) {
        val session = _state.value.session ?: return
        viewModelScope.launch {
            try {
                val api = MoteApi(session.baseUrl, session.apiKey)
                if (id == null) api.createNavItem(input) else api.updateNavItem(id, input)
                _state.value = _state.value.copy(message = "导航已保存")
                loadNav()
                onDone()
            } catch (error: Exception) {
                setError(error.localizedMessage ?: "保存失败。")
            }
        }
    }

    fun reorderNav(groupIds: List<Long>, itemIds: List<Long>, onDone: () -> Unit = {}) {
        val session = _state.value.session ?: return
        viewModelScope.launch {
            try {
                MoteApi(session.baseUrl, session.apiKey).reorderNav(groupIds, itemIds)
                loadNav()
                onDone()
            } catch (error: Exception) {
                setError(error.localizedMessage ?: "排序失败。")
            }
        }
    }

    fun deleteNavItem(id: Long) {
        val session = _state.value.session ?: return
        viewModelScope.launch {
            try {
                MoteApi(session.baseUrl, session.apiKey).deleteNavItem(id)
                _state.value = _state.value.copy(message = "导航已删除")
                loadNav()
            } catch (error: Exception) {
                setError(error.localizedMessage ?: "删除失败。")
            }
        }
    }

    fun post(id: Long, onResult: (PostDetail) -> Unit, onFailure: (String) -> Unit = {}) {
        val session = _state.value.session ?: return
        viewModelScope.launch {
            try {
                onResult(MoteApi(session.baseUrl, session.apiKey).post(id))
            } catch (error: Exception) {
                onFailure(error.localizedMessage ?: "加载失败。")
            }
        }
    }

    fun categories(onResult: (List<Category>) -> Unit) {
        val session = _state.value.session ?: return
        viewModelScope.launch {
            runCatching { MoteApi(session.baseUrl, session.apiKey).categories() }
                .onSuccess(onResult)
        }
    }

    fun tags(onResult: (List<Tag>) -> Unit) {
        val session = _state.value.session ?: return
        viewModelScope.launch {
            runCatching { MoteApi(session.baseUrl, session.apiKey).tags() }
                .onSuccess(onResult)
        }
    }

    fun momentComments(momentId: Long, onResult: (List<CommentSummary>) -> Unit) {
        val session = _state.value.session ?: return
        viewModelScope.launch {
            runCatching { MoteApi(session.baseUrl, session.apiKey).momentComments(momentId) }
                .onSuccess(onResult)
        }
    }

    fun bind(rawPayload: String, onBound: () -> Unit = {}) {
        if (_bindState.value.busy) return
        val payload = try {
            MoteQrPayload.parse(rawPayload)
        } catch (error: MoteApiException) {
            _bindState.value = BindState(error = error.message ?: "二维码无法识别。")
            return
        }
        bind(payload, onBound)
    }

    fun bindManually(rawUrl: String, rawKey: String, onBound: () -> Unit = {}) {
        if (_bindState.value.busy) return
        val payload = try {
            MoteQrPayload.make(rawUrl, rawKey)
        } catch (error: MoteApiException) {
            _bindState.value = BindState(error = error.message ?: "绑定信息不正确。")
            return
        }
        bind(payload, onBound)
    }

    private fun bind(payload: BindPayload, onBound: () -> Unit = {}) {
        if (_bindState.value.busy) return
        _bindState.value = BindState(busy = true)
        viewModelScope.launch {
            try {
                val api = MoteApi(payload.baseUrl, payload.apiKey)
                val me = api.me()
                if (!me.optBoolean("authenticated")) {
                    throw MoteApiException("认证失败，请检查站点与 Key。")
                }
                if (me.optString("scope") != "write") {
                    throw MoteApiException("该 Key 只有只读权限，请使用写入权限的 Key。")
                }
                val site = api.siteInfo()
                val session = Session(payload.baseUrl, payload.apiKey)
                bootJob?.cancel()
                store.save(session)
                _bindState.value = BindState()
                _state.value = MoteUiState(
                    session = session,
                    site = site,
                    dashboardLoading = true,
                    launchPhase = LaunchPhase.Loading,
                )
                onBound()
                bootstrap(session)
            } catch (error: MoteAuthException) {
                _bindState.value = BindState(
                    error = error.message ?: "认证失败，请重新绑定站点。",
                    authError = error.message ?: "认证失败，请重新绑定站点。",
                )
            } catch (error: Exception) {
                _bindState.value = BindState(error = friendlyNetworkError(error))
            }
        }
    }

    fun clearBindError() {
        if (!_bindState.value.busy) _bindState.value = _bindState.value.copy(error = null)
    }

    fun clearAuthError() {
        if (!_bindState.value.busy) _bindState.value = _bindState.value.copy(authError = null)
    }

    fun unbind() {
        store.clear()
        _state.value = MoteUiState()
        _bindState.value = BindState()
    }

    fun clearMessage() {
        _state.value = _state.value.copy(message = null)
    }

    fun clearError() {
        _state.value = _state.value.copy(error = null)
    }

    private fun setError(message: String) {
        _state.value = _state.value.copy(error = message)
    }

    private fun handleAuthFailure(message: String) {
        store.clear()
        _state.value = MoteUiState()
        _bindState.value = BindState(error = message, authError = message)
    }

    private fun friendlyNetworkError(error: Exception): String {
        val raw = error.localizedMessage.orEmpty()
        return when {
            raw.contains("Cleartext", ignoreCase = true) ->
                "该地址使用 HTTP 明文传输，正式版仅支持 HTTPS；调试版可连接局域网 HTTP。"
            raw.contains("Unable to resolve host", ignoreCase = true) ->
                "无法解析站点域名，请检查地址与网络。"
            raw.contains("timed out", ignoreCase = true) ->
                "连接站点超时，请检查网络后重试。"
            raw.contains("Connection refused", ignoreCase = true) ->
                "站点拒绝连接，请确认服务已启动且地址正确。"
            raw.contains("SSL", ignoreCase = true) || raw.contains("certificate", ignoreCase = true) ->
                "无法建立安全连接，请检查站点 HTTPS 证书。"
            else -> "无法连接站点，请检查地址与网络后重试。"
        }
    }
}
