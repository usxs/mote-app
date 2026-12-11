package com.usxs.mote.android

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.usxs.mote.android.data.BindPayload
import com.usxs.mote.android.data.DashboardSnapshot
import com.usxs.mote.android.data.MoteApi
import com.usxs.mote.android.data.MoteApiException
import com.usxs.mote.android.data.MoteQrPayload
import com.usxs.mote.android.data.Session
import com.usxs.mote.android.data.SessionStore
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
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
    ) : ScreenState
    data class Error(val message: String) : ScreenState
}

data class BindState(
    val busy: Boolean = false,
    val error: String? = null,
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
            loadSession(session)
        }
    }

    private suspend fun loadSession(session: Session) {
        try {
            val snapshot = withTimeout(5_000) {
                MoteApi(session.baseUrl, session.apiKey).loadDashboard()
            }
            _screen.value = ScreenState.Ready(session, snapshot)
        } catch (_: TimeoutCancellationException) {
            _screen.value = ScreenState.Error("站点响应超时，请检查网络后重试。")
        } catch (error: MoteApiException) {
            _screen.value = ScreenState.Error(error.message ?: "站点加载失败。")
        } catch (error: Exception) {
            _screen.value = ScreenState.Error(friendlyNetworkError(error))
        }
    }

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
                val snapshot = withTimeout(5_000) {
                    MoteApi(ready.session.baseUrl, ready.session.apiKey).loadDashboard()
                }
                _screen.value = ScreenState.Ready(ready.session, snapshot)
            } catch (error: Exception) {
                // Keep the complete snapshot visible; refresh never replaces it with a half page.
                _bindState.value = BindState(error = friendlyNetworkError(error))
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
