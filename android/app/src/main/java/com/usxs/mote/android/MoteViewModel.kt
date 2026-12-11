package com.usxs.mote.android

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.usxs.mote.android.data.BindPayload
import com.usxs.mote.android.data.DashboardSnapshot
import com.usxs.mote.android.data.MoteApi
import com.usxs.mote.android.data.MoteApiException
import com.usxs.mote.android.data.MoteAuthException
import com.usxs.mote.android.data.MoteQrPayload
import com.usxs.mote.android.data.Session
import com.usxs.mote.android.data.SessionStore
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

sealed interface ScreenState {
    data object Loading : ScreenState
    data object Unbound : ScreenState
    data class Ready(
        val session: Session,
        val snapshot: DashboardSnapshot,
        val offline: Boolean = false,
        val offlineMessage: String? = null,
    ) : ScreenState
    data class Error(val message: String) : ScreenState
}

data class BindState(
    val busy: Boolean = false,
    val error: String? = null,
    val authError: String? = null,
)

class MoteViewModel(application: Application) : AndroidViewModel(application) {
    private val store = SessionStore(application)
    private val _screen = MutableStateFlow<ScreenState>(ScreenState.Loading)
    val screen: StateFlow<ScreenState> = _screen.asStateFlow()

    private val _bindState = MutableStateFlow(BindState())
    val bindState: StateFlow<BindState> = _bindState.asStateFlow()

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    private var bootJob: Job? = null
    private var started = false

    fun start() {
        if (started) return
        started = true
        reload()
    }

    fun reload() {
        bootJob?.cancel()
        bootJob = viewModelScope.launch {
            _screen.value = ScreenState.Loading
            val session = store.load()
            if (session == null) {
                _screen.value = ScreenState.Unbound
                return@launch
            }
            try {
                withTimeout(20_000) { loadSession(session) }
            } catch (_: TimeoutCancellationException) {
                enterOffline(session, "连接站点超时，已进入离线模式。")
            }
        }
    }

    private suspend fun loadSession(session: Session) {
        val api = MoteApi(session.baseUrl, session.apiKey)

        // Identity is checked separately so a revoked key never masquerades as
        // a network failure. Three failures almost always mean the app was
        // removed in the admin, so return to pairing with an explicit alert.
        var authError: MoteAuthException? = null
        for (attempt in 1..3) {
            try {
                val me = api.me()
                if (!me.optBoolean("authenticated")) {
                    throw MoteAuthException("认证失败，请重新绑定站点。")
                }
                if (me.optString("scope") != "write") {
                    throw MoteAuthException("当前 Key 只有只读权限，请使用写入权限的 Key。")
                }
                authError = null
                break
            } catch (error: MoteAuthException) {
                authError = error
                if (attempt < 3) delay(700)
            } catch (_: TimeoutCancellationException) {
                enterOffline(session, "连接站点超时，已进入离线模式。")
                return
            } catch (error: Exception) {
                enterOffline(session, friendlyNetworkError(error))
                return
            }
        }
        authError?.let {
            handleAuthFailure(it.message ?: "身份校验失败，请重新绑定站点。")
            return
        }

        try {
            val snapshot = withTimeout(20_000) { api.loadDashboard() }
            _screen.value = ScreenState.Ready(session, snapshot)
        } catch (error: MoteAuthException) {
            handleAuthFailure(error.message ?: "身份校验失败，请重新绑定站点。")
        } catch (_: TimeoutCancellationException) {
            enterOffline(session, "连接站点超时，已进入离线模式。")
        } catch (error: Exception) {
            enterOffline(session, friendlyNetworkError(error))
        }
    }

    private fun handleAuthFailure(message: String) {
        store.clear()
        _screen.value = ScreenState.Unbound
        _bindState.value = BindState(error = message, authError = message)
    }

    private fun enterOffline(session: Session, message: String) {
        _screen.value = ScreenState.Ready(
            session = session,
            snapshot = offlineSnapshot(session),
            offline = true,
            offlineMessage = message,
        )
    }

    private fun offlineSnapshot(session: Session): DashboardSnapshot = DashboardSnapshot(
        site = com.usxs.mote.android.data.Site(
            title = "Mote",
            description = null,
            siteUrl = session.baseUrl,
            logo = null,
            isPrivate = false,
        ),
        stats = com.usxs.mote.android.data.Stats(0, 0, 0, 0, 0, 0, 0, 0, 0),
        version = null,
        posts = emptyList(),
        moments = emptyList(),
        comments = emptyList(),
        insights = null,
    )

    fun bind(rawPayload: String) {
        if (_bindState.value.busy) return
        val payload = try {
            MoteQrPayload.parse(rawPayload)
        } catch (error: MoteApiException) {
            _bindState.value = BindState(error = error.message ?: "二维码无法识别。")
            return
        }
        bind(payload)
    }

    fun bindManually(rawUrl: String, rawKey: String) {
        if (_bindState.value.busy) return
        val payload = try {
            MoteQrPayload.make(rawUrl, rawKey)
        } catch (error: MoteApiException) {
            _bindState.value = BindState(error = error.message ?: "绑定信息不正确。")
            return
        }
        bind(payload)
    }

    private fun bind(payload: BindPayload) {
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
                api.siteInfo()
                val session = Session(payload.baseUrl, payload.apiKey)
                store.save(session)
                _bindState.value = BindState()
                _screen.value = ScreenState.Loading
                loadSession(session)
            } catch (error: MoteAuthException) {
                _bindState.value = BindState(
                    error = error.message ?: "认证失败，请重新绑定站点。",
                    authError = error.message ?: "认证失败，请重新绑定站点。",
                )
            } catch (error: MoteApiException) {
                _bindState.value = BindState(error = error.message ?: "绑定失败。")
            } catch (error: Exception) {
                _bindState.value = BindState(error = friendlyNetworkError(error))
            }
        }
    }

    fun clearBindError() {
        if (!_bindState.value.busy && _bindState.value.error != null) {
            _bindState.value = BindState()
        }
    }

    fun clearAuthError() {
        if (!_bindState.value.busy) {
            _bindState.value = _bindState.value.copy(authError = null)
        }
    }

    fun unbind() {
        store.clear()
        _screen.value = ScreenState.Unbound
        _bindState.value = BindState()
    }

    fun refresh() {
        val ready = _screen.value as? ScreenState.Ready ?: return
        if (_refreshing.value) return
        _refreshing.value = true
        viewModelScope.launch {
            try {
                val api = MoteApi(ready.session.baseUrl, ready.session.apiKey)
                for (attempt in 1..3) {
                    try {
                        val snapshot = withTimeout(20_000) { api.loadDashboard() }
                        _screen.value = ScreenState.Ready(ready.session, snapshot)
                        return@launch
                    } catch (error: MoteAuthException) {
                        if (attempt < 3) {
                            delay(700)
                        } else {
                            handleAuthFailure(error.message ?: "身份校验失败，请重新绑定站点。")
                            return@launch
                        }
                    }
                }
            } catch (error: Exception) {
                // Keep the complete snapshot visible; refresh never replaces it with a half page.
                _screen.value = ready.copy(
                    offline = true,
                    offlineMessage = friendlyNetworkError(error),
                )
            } finally {
                _refreshing.value = false
            }
        }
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
