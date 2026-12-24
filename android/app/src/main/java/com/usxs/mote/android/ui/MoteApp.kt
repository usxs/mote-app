package com.usxs.mote.android.ui

import com.usxs.mote.android.BuildConfig
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.usxs.mote.android.BindState
import com.usxs.mote.android.LaunchPhase
import com.usxs.mote.android.MoteUiState
import com.usxs.mote.android.MoteViewModel
import com.usxs.mote.android.QrScannerScreen
import com.usxs.mote.android.data.Category
import com.usxs.mote.android.data.CommentSummary
import com.usxs.mote.android.data.ContentTarget
import com.usxs.mote.android.data.MomentSummary
import com.usxs.mote.android.data.PostSummary
import com.usxs.mote.android.data.Site
import com.usxs.mote.android.data.formatDate
import com.usxs.mote.android.data.formatRelativeDate
import com.usxs.mote.android.ui.theme.LocalMotePalette
import com.usxs.mote.android.ui.theme.MoteAppearance
import com.usxs.mote.android.ui.theme.MoteDisplay
import com.usxs.mote.android.ui.theme.ThemeMode
import com.usxs.mote.android.R
import androidx.compose.foundation.layout.navigationBarsPadding

@Composable
fun MoteApp(deepLink: String? = null, onDeepLinkConsumed: () -> Unit = {}) {
    val vm: MoteViewModel = viewModel()
    val state by vm.state.collectAsStateWithLifecycle()
    val bindState by vm.bindState.collectAsStateWithLifecycle()
    val tab by MoteChrome.selectedTab.collectAsStateWithLifecycle()
    val detail by MoteChrome.detail.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var rebind by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { vm.start() }
    LaunchedEffect(deepLink) {
        if (deepLink.isNullOrBlank()) return@LaunchedEffect
        rebind = false
        MoteChrome.closeDetail()
        vm.bind(deepLink)
        onDeepLinkConsumed()
    }
    LaunchedEffect(state.session, state.launchPhase, detail, rebind) {
        MoteChrome.setTabBarVisible(
            state.session != null &&
                state.launchPhase == LaunchPhase.Ready &&
                detail == null &&
                !rebind,
        )
    }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            vm.clearMessage()
        }
    }
    BackHandler(enabled = detail != null) { MoteChrome.closeDetail() }
    BackHandler(enabled = rebind) { rebind = false }

    val palette = com.usxs.mote.android.ui.theme.LocalMotePalette.current

    Box(
        Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        when {
            state.launchPhase == LaunchPhase.Loading -> LaunchLoadingScreen()
            state.launchPhase == LaunchPhase.Failed -> LaunchErrorScreen(
                message = state.launchError ?: state.error ?: "无法连接站点。",
                onRetry = { vm.reload() },
            )
            state.session == null -> PairingScreen(
                vm = vm,
                bindState = bindState,
                state = state,
            )
            rebind -> PairingScreen(
                vm = vm,
                bindState = bindState,
                state = state,
                isRebind = true,
                onClose = { rebind = false },
                onBound = { rebind = false },
            )
            else -> {
                AnimatedContent(
                    targetState = tab,
                    transitionSpec = {
                        fadeIn(tween(180)) togetherWith fadeOut(tween(110))
                    },
                    label = "tabs",
                ) { index ->
                    Box(
                        Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Box(Modifier.widthIn(max = 760.dp).fillMaxSize()) {
                            when (index) {
                                0 -> DashboardScreen(state = state, vm = vm, onRebind = { rebind = true })
                                1 -> ContentScreen(state = state, vm = vm)
                                2 -> MomentsScreen(state = state, vm = vm)
                                3 -> ReviewScreen(vm = vm, state = state)
                                else -> MoreScreen(state = state, vm = vm)
                            }
                        }
                    }
                }

                AnimatedContent(
                    targetState = detail,
                    modifier = Modifier.fillMaxSize(),
                    transitionSpec = {
                        (slideInHorizontally(tween(220)) { it / 4 } + fadeIn(tween(180))) togetherWith
                            (slideOutHorizontally(tween(160)) { it / 5 } + fadeOut(tween(120)))
                    },
                    label = "detail",
                ) { key ->
                    if (key != null) {
                        DetailHost(key, vm, state)
                    } else {
                        Spacer(Modifier.size(0.dp))
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(
                    bottom = if (
                        state.session == null ||
                        state.launchPhase != LaunchPhase.Ready ||
                        rebind
                    ) 16.dp else 96.dp,
                ),
        )
    }
}

@Composable
private fun LaunchLoadingScreen() {
    val palette = LocalMotePalette.current
    Box(
        Modifier.fillMaxSize().background(palette.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            androidx.compose.foundation.Image(
                painter = painterResource(R.drawable.mote_launcher),
                contentDescription = null,
                modifier = Modifier
                    .size(88.dp)
                    .clip(RoundedCornerShape(24.dp)),
            )
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = palette.accent,
            )
            Text(
                "Mote",
                color = palette.text,
                fontSize = 28.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text("正在连接站点…", color = palette.secondary, fontSize = 13.sp)
        }
    }
}

@Composable
private fun LaunchErrorScreen(message: String, onRetry: () -> Unit) {
    val palette = LocalMotePalette.current
    Box(
        Modifier.fillMaxSize().background(palette.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 360.dp).padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            androidx.compose.foundation.Image(
                painter = painterResource(R.drawable.mote_launcher),
                contentDescription = null,
                modifier = Modifier
                    .size(68.dp)
                    .clip(RoundedCornerShape(18.dp)),
            )
            Box(
                Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(palette.warning.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.Warning,
                    contentDescription = null,
                    tint = palette.warning,
                    modifier = Modifier.size(23.dp),
                )
            }
            Text("无法连接站点", color = palette.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Text(
                message,
                color = palette.secondary,
                fontSize = 13.sp,
                lineHeight = 20.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Text(
                "检查网络或站点状态后重试。",
                color = palette.secondary,
                fontSize = 11.5.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            MotePrimaryButton(
                text = "重试",
                onClick = onRetry,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun DetailHost(key: String, vm: MoteViewModel, state: com.usxs.mote.android.MoteUiState) {
    val palette = LocalMotePalette.current
    Box(
        Modifier
            .fillMaxSize()
            .background(palette.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(Modifier.widthIn(max = 760.dp).fillMaxSize()) {
        when {
            key == "dashboard" -> DashboardDetailScreen(state = state, vm = vm)
            key == "media" -> MediaLibraryScreen(vm = vm, state = state)
            key == "recycle" -> RecycleBinScreen(vm = vm, state = state)
            key == "pages" -> PagesScreen(vm = vm, state = state)
            key == "nav" -> NavScreen(vm = vm, state = state)
            key.startsWith("post-edit:") -> {
                val id = key.removePrefix("post-edit:").toLongOrNull()
                PostEditorScreen(vm = vm, state = state, postId = id)
            }
            key == "post-new" -> PostEditorScreen(vm = vm, state = state, postId = null)
            key.startsWith("post-revisions:") -> {
                val id = key.removePrefix("post-revisions:").toLongOrNull()
                if (id != null) PostRevisionsScreen(vm = vm, state = state, postId = id)
            }
            key.startsWith("post:") -> {
                val id = key.removePrefix("post:").toLongOrNull()
                if (id != null) PostDetailScreen(vm = vm, state = state, postId = id)
            }
            key == "moment-new" -> MomentComposerScreen(vm = vm, state = state, momentId = null)
            key.startsWith("moment-edit:") -> {
                val id = key.removePrefix("moment-edit:").toLongOrNull()
                MomentComposerScreen(vm = vm, state = state, momentId = id)
            }
            key.startsWith("moment:") -> {
                val id = key.removePrefix("moment:").toLongOrNull()
                if (id != null) MomentDetailScreen(vm = vm, state = state, momentId = id)
            }
            key == "site" -> SiteSettingsScreen(vm = vm, state = state)
            key == "about" -> AboutScreen()
        }
        }
    }
}

@Composable
private fun DashboardDetailScreen(state: com.usxs.mote.android.MoteUiState, vm: MoteViewModel) {
    val palette = LocalMotePalette.current
    Column(Modifier.fillMaxSize().background(palette.background)) {
        ScreenHeader(
            title = "站点概览",
            subtitle = state.site?.title ?: "站点状态",
            onBack = { MoteChrome.closeDetail() },
        )
        DashboardScreen(state = state, vm = vm, onRebind = {})
    }
}

// ---------------------------------------------------------------------------
// 配对
// ---------------------------------------------------------------------------

@Composable
private fun PairingScreen(
    vm: MoteViewModel,
    bindState: BindState,
    state: MoteUiState,
    isRebind: Boolean = false,
    onClose: () -> Unit = {},
    onBound: () -> Unit = {},
) {
    val palette = LocalMotePalette.current
    var scanner by remember { mutableStateOf(false) }
    var manual by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { MoteChrome.setTabBarVisible(false) }

    if (scanner) {
        QrScannerScreen(
            onClose = { scanner = false },
            onCode = {
                scanner = false
                vm.bind(it, onBound)
            },
        )
        return
    }

    if (manual) {
        ManualBindPage(
            vm = vm,
            bindState = bindState,
            initialUrl = state.session?.baseUrl.orEmpty(),
            isRebind = isRebind,
            onBack = { manual = false },
            onBound = onBound,
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.foundation.Image(
                    painter = painterResource(R.drawable.mote_launcher),
                    contentDescription = null,
                    modifier = Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(16.dp)),
                )
                Spacer(Modifier.width(14.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "Mote",
                        color = palette.text,
                        fontSize = 31.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text("自托管博客管理端", color = palette.secondary, fontSize = 13.sp)
                }
                if (isRebind) {
                    Spacer(Modifier.weight(1f))
                    MoteIconButton(onClick = onClose, contentDescription = "关闭") {
                        Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (isRebind) "重新绑定 Mote" else "扫码绑定 Mote",
                    color = palette.text,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    if (isRebind) {
                        "扫描新的绑定二维码会替换当前站点与 Android Keystore 中的凭证。"
                    } else {
                        "使用后台“系统 → 移动端 App”生成的二维码，为这台设备颁发写入令牌。"
                    },
                    color = palette.secondary,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                )
            }
        }

        item {
            BindWarningCard(isRebind = isRebind)
        }

        item {
            MoteCard(padding = PaddingValues(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "扫描绑定二维码",
                            color = palette.text,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text("二维码包含站点地址与个人令牌。", color = palette.secondary, fontSize = 12.sp)
                    }
                    Box(
                        Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(palette.accentSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Outlined.QrCodeScanner,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(23.dp),
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = { scanner = true },
                    enabled = !bindState.busy,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent,
                    ),
                    contentPadding = PaddingValues(vertical = 13.dp),
                ) {
                    Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (bindState.busy) "正在验证…" else "打开相机扫码",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.height(9.dp))
                Button(
                    onClick = { manual = true },
                    enabled = !bindState.busy,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.raised,
                        contentColor = palette.text,
                    ),
                    contentPadding = PaddingValues(vertical = 12.dp),
                ) {
                    Icon(Icons.Outlined.Keyboard, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("手动输入站点与 Key", fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                }
                val error = bindState.error ?: bindState.authError
                if (error != null) {
                    Spacer(Modifier.height(12.dp))
                    Text(error, color = palette.warning, fontSize = 12.sp, lineHeight = 18.sp)
                }
                Spacer(Modifier.height(15.dp))
                HorizontalDivider(color = palette.separator)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Icon(
                        Icons.Outlined.Info,
                        contentDescription = null,
                        tint = palette.secondary,
                        modifier = Modifier.size(14.dp).padding(top = 1.dp),
                    )
                    Text(
                        "也支持 mote://bind?url=…&key=… 格式。请勿截图、分享或保存绑定二维码。",
                        color = palette.secondary,
                        fontSize = 11.5.sp,
                        lineHeight = 17.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun BindWarningCard(isRebind: Boolean) {
    val palette = LocalMotePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.warning.copy(alpha = 0.09f))
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            Icons.Outlined.Warning,
            contentDescription = null,
            tint = palette.warning,
            modifier = Modifier.size(18.dp).padding(top = 1.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("超级管理员凭证", color = palette.text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
            Text(
                if (isRebind) {
                    "二维码等同于超级管理员凭证，重新绑定会为 App 颁发新的个人令牌。不要分享或保存绑定二维码，并妥善保管已绑定设备。"
                } else {
                    "二维码等同于超级管理员凭证，绑定过程会为 App 颁发具有超级管理员权限的个人令牌。不要分享或保存绑定二维码，并妥善保管已绑定设备。"
                },
                color = palette.secondary,
                fontSize = 12.sp,
                lineHeight = 18.sp,
            )
        }
    }
}

@Composable
private fun ManualBindPage(
    vm: MoteViewModel,
    bindState: BindState,
    initialUrl: String,
    isRebind: Boolean,
    onBack: () -> Unit,
    onBound: () -> Unit,
) {
    val palette = LocalMotePalette.current
    var url by remember(initialUrl) { mutableStateOf(initialUrl) }
    var key by remember { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(title = "手动绑定", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(palette.accentSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Outlined.Link, contentDescription = null, tint = palette.accent)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("手动输入站点与 Key", color = palette.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        Text("粘贴后台生成的站点地址与个人令牌。", color = palette.secondary, fontSize = 12.sp)
                    }
                }
            }

            item {
                MoteCard(padding = PaddingValues(18.dp)) {
                    MoteTextField(
                        value = url,
                        onValueChange = { url = it },
                        label = "站点地址",
                        placeholder = "https://example.com",
                        keyboardType = KeyboardType.Uri,
                        supporting = "填写站点根地址，不需要带 /api。",
                    )
                    Spacer(Modifier.height(12.dp))
                    MoteTextField(
                        value = key,
                        onValueChange = { key = it },
                        label = "API Key",
                        placeholder = "mote_…",
                        password = !showKey,
                        supporting = "在后台「系统 → 移动端 App」中生成。",
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { showKey = !showKey }) {
                            Icon(
                                if (showKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                if (showKey) "隐藏 Key" else "显示 Key",
                                color = palette.accent,
                                fontSize = 12.sp,
                            )
                        }
                    }
                    if (isRebind) {
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            Icon(
                                Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = palette.warning,
                                modifier = Modifier.size(14.dp).padding(top = 1.dp),
                            )
                            Text(
                                "继续后会替换当前站点与 Android Keystore 中的凭证。",
                                color = palette.warning,
                                fontSize = 11.5.sp,
                                lineHeight = 17.sp,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                    val error = bindState.error ?: bindState.authError
                    if (error != null) {
                        Text(error, color = palette.warning, fontSize = 12.sp, lineHeight = 18.sp)
                        Spacer(Modifier.height(10.dp))
                    }
                    MotePrimaryButton(
                        text = if (bindState.busy) "正在验证…" else if (isRebind) "重新绑定" else "连接站点",
                        onClick = { vm.bindManually(url, key, onBound) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = url.isNotBlank() && key.isNotBlank(),
                        busy = bindState.busy,
                    )
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = palette.secondary,
                        modifier = Modifier.size(14.dp).padding(top = 1.dp),
                    )
                    Text(
                        "Key 仅保存在本机 Android Keystore 加密存储中，不会上传到其他服务器。",
                        color = palette.secondary,
                        fontSize = 11.5.sp,
                        lineHeight = 17.sp,
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 仪表盘
// ---------------------------------------------------------------------------

@Composable
private fun DashboardScreen(
    state: MoteUiState,
    vm: MoteViewModel,
    onRebind: () -> Unit,
) {
    val palette = LocalMotePalette.current
    var visible by remember { mutableStateOf(false) }
    var confirmRebind by remember { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (state.dashboardLoading) 360f else 0f,
        animationSpec = tween(600),
        label = "refresh",
    )

    LaunchedEffect(Unit) { visible = true }

    if (confirmRebind) {
        AlertDialog(
            onDismissRequest = { confirmRebind = false },
            title = { Text("重新绑定站点？") },
            text = { Text("新的二维码会替换当前站点与 Android Keystore 中的写入令牌。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmRebind = false
                        onRebind()
                    },
                ) {
                    Text("重新扫码", color = palette.accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmRebind = false }) {
                    Text("取消", color = palette.secondary)
                }
            },
            containerColor = palette.card,
            titleContentColor = palette.text,
            textContentColor = palette.secondary,
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SiteMark(state.site, state.session)
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        state.site?.title ?: "Mote",
                        color = palette.text,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        state.site?.siteUrl?.removePrefix("https://")?.removePrefix("http://")
                            ?: state.session?.baseUrl ?: "",
                        color = palette.secondary,
                        fontSize = 11.sp,
                    )
                }
                MoteIconButton(onClick = { confirmRebind = true }, contentDescription = "重新绑定") {
                    Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, modifier = Modifier.size(15.dp))
                }
                Spacer(Modifier.width(2.dp))
                MoteIconButton(onClick = { vm.refreshAll() }, contentDescription = "刷新") {
                    Icon(
                        Icons.Outlined.Refresh,
                        contentDescription = null,
                        modifier = Modifier
                            .size(15.dp)
                            .rotate(rotation),
                    )
                }
            }
        }

        if (state.error != null) {
            item {
                ErrorCard(message = state.error, onRetry = { vm.loadDashboard() })
            }
        }

        item {
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(260)) + slideInVertically(tween(260)) { it / 12 },
            ) {
                SiteHero(state)
            }
        }

        item {
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(300, delayMillis = 60)) +
                    slideInVertically(tween(300, delayMillis = 60)) { it / 14 },
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    SectionLabel("当前站点的内容状态")
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        DashboardStatCard(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Outlined.Article,
                            value = state.stats.posts.toString(),
                            title = "已发布文章",
                            caption = "${state.stats.drafts} 篇草稿",
                            onClick = { MoteChrome.selectTab(1) },
                        )
                        DashboardStatCard(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Outlined.Bolt,
                            iconRotation = 90f,
                            value = state.stats.moments.toString(),
                            title = "瞬间",
                            caption = "累计记录",
                            onClick = { MoteChrome.selectTab(2) },
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        DashboardStatCard(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Outlined.Flag,
                            value = state.stats.commentsPending.toString(),
                            title = "待审核评论",
                            caption = "评论管理",
                            onClick = { MoteChrome.selectTab(3) },
                        )
                        DashboardStatCard(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Outlined.PhotoLibrary,
                            value = state.stats.media.toString(),
                            title = "媒体库",
                            caption = "图片与附件",
                            onClick = { MoteChrome.openDetail("media") },
                        )
                    }
                }
            }
        }

        if (state.insights != null || state.recentComments.isNotEmpty() || state.posts.isNotEmpty() || state.moments.isNotEmpty()) {
            item {
                AnimatedVisibility(
                    visible = visible,
                    enter = fadeIn(tween(320, delayMillis = 110)) +
                        slideInVertically(tween(320, delayMillis = 110)) { it / 16 },
                ) {
                    DashboardInsights(state)
                }
            }
        }

        item { Spacer(Modifier.height(2.dp)) }
    }
}

@Composable
private fun SiteMark(site: Site?, session: com.usxs.mote.android.data.Session? = null) {
    val palette = LocalMotePalette.current
    if (site?.logo != null) {
        MoteImage(
            session = session,
            path = site.logo,
            modifier = Modifier.size(34.dp).clip(CircleShape),
            contentDescription = null,
        )
    } else {
        Box(
            Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(palette.accentSoft),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                (site?.title?.take(1) ?: "M").uppercase(),
                color = palette.accent,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun SiteHero(state: MoteUiState) {
    val palette = LocalMotePalette.current
    MoteCard(padding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(
                    "欢迎回来",
                    color = palette.accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    state.site?.title ?: "Mote",
                    color = palette.text,
                    fontSize = 27.sp,
                    fontFamily = MoteDisplay,
                    fontWeight = FontWeight.Normal,
                    lineHeight = 31.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    state.site?.siteUrl ?: state.session?.baseUrl.orEmpty(),
                    color = palette.secondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                if (state.connected) {
                    MotePill("已连接", palette.success)
                }
                if (state.privateOn) {
                    MotePill("私密", palette.warning)
                }
            }
        }
        Spacer(Modifier.height(11.dp))
        HorizontalDivider(color = palette.separator)
        HeroRow(Icons.Outlined.Refresh, "上次同步", state.lastSyncedAt?.let { formatDate(it) } ?: "刚刚")
        HeroRow(Icons.Outlined.Link, "权限", "写入")
        HeroRow(Icons.Outlined.Language, "版本", state.version?.let { if (it.startsWith("v")) it else "v$it" } ?: "—")
    }
}

@Composable
private fun HeroRow(icon: ImageVector, label: String, value: String) {
    val palette = LocalMotePalette.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = palette.secondary, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(9.dp))
        Text(label, color = palette.secondary, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Text(value, color = palette.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun DashboardStatCard(
    modifier: Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    title: String,
    caption: String,
    iconRotation: Float = 0f,
    onClick: () -> Unit,
) {
    val palette = LocalMotePalette.current
    MoteCard(modifier = modifier, padding = PaddingValues(13.dp), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.accentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(15.dp).rotate(iconRotation),
                )
            }
            Spacer(Modifier.weight(1f))
            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = palette.secondary, modifier = Modifier.size(14.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(value, color = palette.text, fontSize = 27.sp, fontFamily = MoteDisplay, fontWeight = FontWeight.Normal, lineHeight = 29.sp)
        Text(title, color = palette.text, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
        Text(caption, color = palette.secondary, fontSize = 10.5.sp, maxLines = 1)
    }
}

@Composable
private fun DashboardInsights(state: MoteUiState) {
    val palette = LocalMotePalette.current
    val insights = state.insights
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionLabel("数据洞察")
        if (insights != null && insights.monthly.isNotEmpty()) {
            MoteCard(padding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("发布趋势", color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text("最近 12 个月", color = palette.secondary, fontSize = 11.5.sp)
                    }
                    Text(
                        "${insights.monthly.sumOf { it.count }} 篇",
                        color = palette.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.height(16.dp))
                val maxCount = maxOf(1L, insights.monthly.maxOf { it.count })
                Row(
                    modifier = Modifier.fillMaxWidth().height(94.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    insights.monthly.forEachIndexed { index, month ->
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                        ) {
                            val barHeight = (9 + 58f * month.count / maxCount).toInt().coerceIn(9, 67)
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(barHeight.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        if (index == insights.monthly.lastIndex) palette.accent
                                        else palette.accent.copy(alpha = 0.32f)
                                    ),
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                month.month.substringAfterLast("-").trimStart('0').ifEmpty { month.month },
                                color = palette.secondary,
                                fontSize = 8.sp,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
        if (insights != null) {
            MoteCard(padding = PaddingValues(16.dp)) {
                Text("内容洞察", color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    InsightMetric(
                        label = "全站总字数",
                        value = compactNumber(insights.words),
                        modifier = Modifier.weight(1f),
                    )
                    InsightMetric(
                        label = "累计浏览",
                        value = compactNumber(insights.views),
                        modifier = Modifier.weight(1f),
                    )
                }
                if (insights.topPosts.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = palette.separator)
                    Spacer(Modifier.height(12.dp))
                    Text("热门文章", color = palette.secondary, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(8.dp))
                    insights.topPosts.take(3).forEachIndexed { index, post ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "${index + 1}",
                                color = palette.accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.width(18.dp),
                            )
                            Text(
                                post.title,
                                color = palette.text,
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "${compactNumber(post.views)} 阅读",
                                color = palette.secondary,
                                fontSize = 10.5.sp,
                            )
                        }
                    }
                }
                if (insights.categories.isNotEmpty() || insights.tags.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = palette.separator)
                    Spacer(Modifier.height(10.dp))
                    if (insights.categories.isNotEmpty()) {
                        Text(
                            "分类 · " + insights.categories.take(4).joinToString(" · ") { it.name },
                            color = palette.secondary,
                            fontSize = 11.sp,
                            maxLines = 2,
                            lineHeight = 17.sp,
                        )
                        Spacer(Modifier.height(5.dp))
                    }
                    if (insights.tags.isNotEmpty()) {
                        Text(
                            "标签 · " + insights.tags.take(5).joinToString(" · ") { it.name },
                            color = palette.secondary,
                            fontSize = 11.sp,
                            maxLines = 2,
                            lineHeight = 17.sp,
                        )
                    }
                }
            }
        }
        DashboardRecentActivityCard(state)
    }
}

@Composable
private fun InsightMetric(label: String, value: String, modifier: Modifier = Modifier) {
    val palette = LocalMotePalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(13.dp))
            .background(palette.field)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(value, color = palette.text, fontSize = 22.sp, fontFamily = MoteDisplay, fontWeight = FontWeight.Normal, lineHeight = 24.sp)
        Text(label, color = palette.secondary, fontSize = 10.5.sp)
    }
}

private data class DashboardActivity(
    val id: String,
    val date: Long,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val onClick: () -> Unit,
)

@Composable
private fun DashboardRecentActivityCard(state: MoteUiState) {
    val palette = LocalMotePalette.current
    val activities = buildList {
        state.posts.take(3).forEach { post ->
            add(
                DashboardActivity(
                    id = "post-${post.id}",
                    date = post.updatedAt,
                    title = post.title,
                    subtitle = if (post.status == "published") "已发布文章" else "草稿",
                    icon = Icons.Outlined.Article,
                    tint = palette.accent,
                    onClick = { MoteChrome.openDetail("post:${post.id}") },
                )
            )
        }
        state.moments.take(3).forEach { moment ->
            add(
                DashboardActivity(
                    id = "moment-${moment.id}",
                    date = moment.createdAt,
                    title = moment.content.replace("\n", " ").trim().ifEmpty { "瞬间" },
                    subtitle = "瞬间",
                    icon = Icons.Outlined.Bolt,
                    tint = palette.accent,
                    onClick = { MoteChrome.selectTab(2) },
                )
            )
        }
        state.recentComments.take(3).forEach { comment ->
            val target = comment.postTitle ?: comment.momentPreview ?: "评论"
            add(
                DashboardActivity(
                    id = "comment-${comment.id}",
                    date = comment.createdAt,
                    title = target,
                    subtitle = "${comment.name}：${comment.content}",
                    icon = Icons.Outlined.ChatBubbleOutline,
                    tint = palette.warning,
                    onClick = { MoteChrome.selectTab(3) },
                )
            )
        }
    }.sortedByDescending { it.date }.take(5)

    if (activities.isEmpty()) return

    MoteCard(padding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "最近动态",
                color = palette.text,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            Text("${activities.size} 条", color = palette.secondary, fontSize = 11.sp)
        }
        Spacer(Modifier.height(10.dp))
        activities.forEachIndexed { index, item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = item.onClick)
                    .padding(vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(item.tint.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        item.icon,
                        contentDescription = null,
                        tint = item.tint,
                        modifier = Modifier.size(15.dp).rotate(if (item.icon == Icons.Outlined.Bolt) 90f else 0f),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        item.title,
                        color = palette.text,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        item.subtitle,
                        color = palette.secondary,
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(formatRelativeDate(item.date), color = palette.secondary, fontSize = 10.sp)
            }
            if (index != activities.lastIndex) {
                HorizontalDivider(color = palette.separator.copy(alpha = 0.6f), modifier = Modifier.padding(start = 40.dp))
            }
        }
    }
}

private fun compactNumber(value: Long): String = when {
    value >= 10_000 -> "${value / 10_000}.${(value % 10_000) / 1_000}万"
    value >= 1_000 -> "${value / 1_000}.${(value % 1_000) / 100}k"
    else -> value.toString()
}

@Composable
private fun DashboardPostRow(post: PostSummary) {
    val palette = LocalMotePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .background(palette.card)
            .clickable { MoteChrome.openDetail("post:${post.id}") }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(post.title, color = palette.text, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "${post.category ?: "未分类"} · ${formatRelativeDate(post.updatedAt)}",
                color = palette.secondary,
                fontSize = 10.5.sp,
            )
        }
        MotePill(statusLabel(post.status), statusTint(post.status, palette))
    }
}

// ---------------------------------------------------------------------------
// 内容
// ---------------------------------------------------------------------------

@Composable
private fun ContentScreen(state: com.usxs.mote.android.MoteUiState, vm: MoteViewModel) {
    val palette = LocalMotePalette.current
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("全部") }
    var categories by remember { mutableStateOf<List<Category>>(emptyList()) }
    var categoryFilter by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        if (state.posts.isEmpty()) vm.loadContent()
        vm.categories { categories = it }
    }

    val filtered = state.posts.filter {
        (filter == "全部" || statusLabel(it.status) == filter) &&
            (categoryFilter == null || it.category == categoryFilter) &&
            (query.isBlank() || it.title.contains(query, ignoreCase = true))
    }

    Column(Modifier.fillMaxSize().padding(top = 8.dp)) {
        ScreenHeader(
            title = "内容",
            subtitle = "${state.stats.posts} 篇已发布 · ${state.stats.drafts} 篇草稿",
            actions = {
                MoteIconButton(onClick = { MoteChrome.openDetail("recycle") }, contentDescription = "回收站") {
                    Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                }
                MoteIconButton(onClick = { MoteChrome.openDetail("post-new") }, contentDescription = "新建文章") {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            },
        )
        MoteTextField(
            value = query,
            onValueChange = { query = it },
            label = "搜索文章",
            modifier = Modifier.padding(horizontal = 16.dp),
            placeholder = "标题关键词",
        )
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            listOf("全部", "已发布", "草稿").forEach {
                val selected = filter == it
                FilterChip(
                    selected = selected,
                    onClick = { filter = it },
                    label = { Text(it, fontSize = 11.5.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.accentSoft,
                        selectedLabelColor = palette.accent,
                        containerColor = palette.card,
                        labelColor = palette.secondary,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = palette.separator,
                        selectedBorderColor = Color.Transparent,
                    ),
                )
            }
        }
        if (categories.isNotEmpty()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val allCategories = categoryFilter == null
                FilterChip(
                    selected = allCategories,
                    onClick = { categoryFilter = null },
                    label = { Text("全部分类", fontSize = 11.5.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.accentSoft,
                        selectedLabelColor = palette.accent,
                        containerColor = palette.card,
                        labelColor = palette.secondary,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = allCategories,
                        borderColor = palette.separator,
                        selectedBorderColor = Color.Transparent,
                    ),
                )
                categories.forEach { category ->
                    val selected = categoryFilter == category.name
                    FilterChip(
                        selected = selected,
                        onClick = { categoryFilter = if (selected) null else category.name },
                        label = { Text(category.name, fontSize = 11.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.accentSoft,
                            selectedLabelColor = palette.accent,
                            containerColor = palette.card,
                            labelColor = palette.secondary,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = palette.separator,
                            selectedBorderColor = Color.Transparent,
                        ),
                    )
                }
            }
        } else {
            Spacer(Modifier.height(10.dp))
        }
        when {
            state.contentLoading && state.posts.isEmpty() -> LoadingCard("正在加载文章…", Modifier.padding(16.dp))
            filtered.isEmpty() -> EmptyCard(
                title = if (state.posts.isEmpty()) "还没有文章" else "没有符合条件的文章",
                message = if (state.posts.isEmpty()) "从右上角新建，或换一个筛选条件。" else "试试切换状态或分类筛选。",
                modifier = Modifier.padding(16.dp),
                action = { MotePrimaryButton("新建文章", { MoteChrome.openDetail("post-new") }) },
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 140.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                items(filtered, key = { it.id }) { post ->
                    PostRow(post, vm)
                }
            }
        }
    }
}

@Composable
private fun PostRow(post: PostSummary, vm: MoteViewModel) {
    val palette = LocalMotePalette.current
    var menu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val target = listOf(ContentTarget("post", post.id))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(17.dp))
            .background(palette.card)
            .clickable { MoteChrome.openDetail("post:${post.id}") }
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    post.title,
                    color = palette.text,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (post.pinned) {
                    Spacer(Modifier.width(6.dp))
                    MotePill("置顶", palette.accent)
                }
                if (post.hidden) {
                    Spacer(Modifier.width(4.dp))
                    MotePill("隐藏", palette.secondary)
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(
                "${post.category ?: "未分类"} · ${formatRelativeDate(post.updatedAt)} · ${post.views} 阅读",
                color = palette.secondary,
                fontSize = 10.5.sp,
            )
            if (post.tags.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    post.tags.joinToString(" / "),
                    color = palette.secondary,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        MotePill(statusLabel(post.status), statusTint(post.status, palette))
        Box {
            IconButton(onClick = { menu = true }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Outlined.MoreVert, contentDescription = "更多", tint = palette.secondary, modifier = Modifier.size(18.dp))
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(
                    text = { Text("编辑", fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(17.dp)) },
                    onClick = {
                        menu = false
                        MoteChrome.openDetail("post-edit:${post.id}")
                    },
                )
                DropdownMenuItem(
                    text = { Text(if (post.pinned) "取消置顶" else "置顶", fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Outlined.PushPin, contentDescription = null, modifier = Modifier.size(17.dp)) },
                    onClick = {
                        menu = false
                        vm.recycleBulk(if (post.pinned) "unpin" else "pin", target)
                    },
                )
                DropdownMenuItem(
                    text = { Text(if (post.hidden) "取消隐藏" else "隐藏", fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Outlined.VisibilityOff, contentDescription = null, modifier = Modifier.size(17.dp)) },
                    onClick = {
                        menu = false
                        vm.recycleBulk(if (post.hidden) "show" else "hide", target)
                    },
                )
                DropdownMenuItem(
                    text = { Text("查看", fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Outlined.Visibility, contentDescription = null, modifier = Modifier.size(17.dp)) },
                    onClick = {
                        menu = false
                        MoteChrome.openDetail("post:${post.id}")
                    },
                )
                DropdownMenuItem(
                    text = { Text("删除", fontSize = 13.sp, color = palette.warning) },
                    leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = palette.warning, modifier = Modifier.size(17.dp)) },
                    onClick = {
                        menu = false
                        confirmDelete = true
                    },
                )
            }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("移入回收站？") },
            text = { Text("文章会移入回收站，可在回收站中恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    vm.recycleBulk("delete", target)
                }) { Text("删除", color = palette.warning) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("取消") } },
        )
    }
}

// ---------------------------------------------------------------------------
// 瞬间
// ---------------------------------------------------------------------------

@Composable
private fun MomentsScreen(state: com.usxs.mote.android.MoteUiState, vm: MoteViewModel) {
    val palette = LocalMotePalette.current
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("全部") }
    var viewerPath by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { vm.loadMoments() }

    val filtered = state.moments.filter {
        (filter == "全部" || statusLabel(it.status) == filter) &&
            (query.isBlank() || it.content.contains(query, ignoreCase = true))
    }

    Column(Modifier.fillMaxSize().padding(top = 8.dp)) {
        ScreenHeader(
            title = "瞬间",
            subtitle = "${state.stats.moments} 条记录",
            actions = {
                MoteIconButton(onClick = { MoteChrome.openDetail("moment-new") }, contentDescription = "新建瞬间") {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            },
        )
        MomentQuickComposer(vm, state)
        MoteTextField(
            value = query,
            onValueChange = { query = it },
            label = "搜索瞬间",
            modifier = Modifier.padding(horizontal = 16.dp),
            placeholder = "内容关键词",
        )
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            listOf("全部", "已发布", "草稿").forEach {
                FilterChip(
                    selected = filter == it,
                    onClick = { filter = it },
                    label = { Text(it, fontSize = 11.5.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.accentSoft,
                        selectedLabelColor = palette.accent,
                        containerColor = palette.card,
                        labelColor = palette.secondary,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = filter == it,
                        borderColor = palette.separator,
                        selectedBorderColor = Color.Transparent,
                    ),
                )
            }
        }
        when {
            state.momentsLoading && state.moments.isEmpty() -> LoadingCard("正在加载瞬间…", Modifier.padding(16.dp))
            filtered.isEmpty() -> EmptyCard(
                title = "还没有瞬间",
                message = "记录一个此刻，支持最多 9 张图片。",
                modifier = Modifier.padding(16.dp),
                action = { MotePrimaryButton("发布瞬间", { MoteChrome.openDetail("moment-new") }) },
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 140.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filtered, key = { it.id }) { moment ->
                    MomentRow(moment, vm) { viewerPath = it }
                }
            }
        }
    }
    viewerPath?.let { path ->
        MomentImageViewer(session = state.session, path = path, onDismiss = { viewerPath = null })
    }
}

@Composable
private fun MomentRow(
    moment: MomentSummary,
    vm: MoteViewModel,
    onPreview: (String) -> Unit,
) {
    val palette = LocalMotePalette.current
    var menu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val target = listOf(ContentTarget("moment", moment.id))
    MoteCard(padding = PaddingValues(14.dp), onClick = { MoteChrome.openDetail("moment:${moment.id}") }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                formatRelativeDate(moment.createdAt),
                color = palette.secondary,
                fontSize = 10.5.sp,
                modifier = Modifier.weight(1f),
            )
            if (moment.pinned) {
                MotePill("置顶", palette.accent)
                Spacer(Modifier.width(4.dp))
            }
            if (moment.hidden) {
                MotePill("隐藏", palette.secondary)
                Spacer(Modifier.width(4.dp))
            }
            MotePill(statusLabel(moment.status), statusTint(moment.status, palette))
            Box {
                IconButton(onClick = { menu = true }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = "更多", tint = palette.secondary, modifier = Modifier.size(17.dp))
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text("编辑", fontSize = 13.sp) },
                        leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(17.dp)) },
                        onClick = {
                            menu = false
                            MoteChrome.openDetail("moment-edit:${moment.id}")
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(if (moment.pinned) "取消置顶" else "置顶", fontSize = 13.sp) },
                        leadingIcon = { Icon(Icons.Outlined.PushPin, contentDescription = null, modifier = Modifier.size(17.dp)) },
                        onClick = {
                            menu = false
                            vm.recycleBulk(if (moment.pinned) "unpin" else "pin", target)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(if (moment.hidden) "取消隐藏" else "隐藏", fontSize = 13.sp) },
                        leadingIcon = { Icon(Icons.Outlined.VisibilityOff, contentDescription = null, modifier = Modifier.size(17.dp)) },
                        onClick = {
                            menu = false
                            vm.recycleBulk(if (moment.hidden) "show" else "hide", target)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("删除", fontSize = 13.sp, color = palette.warning) },
                        leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = palette.warning, modifier = Modifier.size(17.dp)) },
                        onClick = {
                            menu = false
                            confirmDelete = true
                        },
                    )
                }
            }
        }
        if (moment.content.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(moment.content, color = palette.text, fontSize = 14.sp, lineHeight = 21.sp, maxLines = 6, overflow = TextOverflow.Ellipsis)
        }
        if (moment.images.isNotEmpty()) {
            Spacer(Modifier.height(9.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                moment.images.take(3).forEach { path ->
                    MoteImage(
                        session = vm.state.value.session,
                        path = path,
                        modifier = Modifier
                            .size(74.dp)
                            .clickable { onPreview(path) },
                        contentDescription = null,
                    )
                }
                if (moment.images.size > 3) {
                    Box(
                        Modifier
                            .size(74.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.raised),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("+${moment.images.size - 3}", color = palette.secondary, fontSize = 12.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, tint = palette.secondary, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(4.dp))
            Text("${moment.commentCount}", color = palette.secondary, fontSize = 10.5.sp)
            if (moment.pendingCommentCount > 0) {
                Spacer(Modifier.width(10.dp))
                Text("${moment.pendingCommentCount} 条待审核", color = palette.warning, fontSize = 10.5.sp)
            }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("移入回收站？") },
            text = { Text("瞬间会移入回收站，可在回收站中恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    vm.recycleBulk("delete", target)
                }) { Text("删除", color = palette.warning) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("取消") } },
        )
    }
}

// ---------------------------------------------------------------------------
// 评论
// ---------------------------------------------------------------------------

@Composable
private fun CommentsScreen(state: com.usxs.mote.android.MoteUiState, vm: MoteViewModel) {
    val palette = LocalMotePalette.current
    var filter by remember { mutableStateOf("待审核") }
    var replyTarget by remember { mutableStateOf<CommentSummary?>(null) }
    var replyText by remember { mutableStateOf("") }
    LaunchedEffect(filter) {
        vm.loadComments(
            when (filter) {
                "待审核" -> "pending"
                "已通过" -> "approved"
                "垃圾" -> "spam"
                else -> ""
            }
        )
    }

    Column(Modifier.fillMaxSize().padding(top = 8.dp)) {
        ScreenHeader(
            title = "评论",
            subtitle = "${state.stats.commentsPending} 条待审核",
            actions = {
                MoteIconButton(onClick = { vm.loadComments() }, contentDescription = "刷新") {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                }
            },
        )
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            listOf("待审核", "全部", "已通过", "垃圾").forEach {
                FilterChip(
                    selected = filter == it,
                    onClick = { filter = it },
                    label = { Text(it, fontSize = 11.5.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.accentSoft,
                        selectedLabelColor = palette.accent,
                        containerColor = palette.card,
                        labelColor = palette.secondary,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = filter == it,
                        borderColor = palette.separator,
                        selectedBorderColor = Color.Transparent,
                    ),
                )
            }
        }
        if (state.commentsLoading && state.recentComments.isEmpty()) {
            LoadingCard("正在加载评论…", Modifier.padding(16.dp))
        } else if (state.recentComments.isEmpty()) {
            EmptyCard("没有评论", "这个筛选下暂时没有内容。", Modifier.padding(16.dp))
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 140.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(state.recentComments, key = { it.id }) { comment ->
                    CommentCard(
                        comment = comment,
                        onApprove = { vm.setCommentStatus(comment.id, "approved") },
                        onSpam = { vm.setCommentStatus(comment.id, "spam") },
                        onDelete = { vm.deleteComment(comment.id) },
                        onReply = {
                            replyTarget = comment
                            replyText = ""
                        },
                    )
                }
            }
        }
    }

    val target = replyTarget
    if (target != null) {
        AlertDialog(
            onDismissRequest = { replyTarget = null },
            title = { Text("回复 ${target.name}") },
            text = {
                Column {
                    Text(target.content, color = palette.secondary, fontSize = 12.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(10.dp))
                    MoteTextField(
                        value = replyText,
                        onValueChange = { replyText = it },
                        label = "回复内容",
                        singleLine = false,
                        minLines = 3,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = replyText.isNotBlank(),
                    onClick = {
                        val id = target.id
                        replyTarget = null
                        vm.replyToComment(id, replyText)
                    },
                ) { Text("发送", color = palette.accent) }
            },
            dismissButton = { TextButton(onClick = { replyTarget = null }) { Text("取消") } },
        )
    }
}

@Composable
private fun CommentCard(
    comment: CommentSummary,
    onApprove: () -> Unit,
    onSpam: () -> Unit,
    onDelete: () -> Unit,
    onReply: () -> Unit,
) {
    val palette = LocalMotePalette.current
    MoteCard(padding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(30.dp).clip(CircleShape).background(palette.accentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Text(comment.name.take(1).ifBlank { "?" }, color = palette.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(comment.name, color = palette.text, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                Text(comment.targetLabel, color = palette.secondary, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            MotePill(statusLabel(comment.status), statusTint(comment.status, palette))
        }
        Spacer(Modifier.height(8.dp))
        Text(comment.content, color = palette.text, fontSize = 13.sp, lineHeight = 19.sp)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(formatRelativeDate(comment.createdAt), color = palette.secondary, fontSize = 10.5.sp, modifier = Modifier.weight(1f))
            if (comment.status != "approved") {
                TextButton(onClick = onApprove) { Text("通过", color = palette.success, fontSize = 11.5.sp) }
            }
            if (comment.status != "spam") {
                TextButton(onClick = onSpam) { Text("垃圾", color = palette.secondary, fontSize = 11.5.sp) }
            }
            TextButton(onClick = onReply) { Text("回复", color = palette.accent, fontSize = 11.5.sp) }
            IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Outlined.Delete, contentDescription = "删除", tint = palette.secondary, modifier = Modifier.size(16.dp))
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 更多
// ---------------------------------------------------------------------------

@Composable
private fun MoreScreen(state: com.usxs.mote.android.MoteUiState, vm: MoteViewModel) {
    val palette = LocalMotePalette.current
    val mode by MoteAppearance.mode.collectAsStateWithLifecycle()
    var confirmUnbind by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(title = "更多", subtitle = "站点、外观与工具")
        }
        item {
            MoteCard(padding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SiteMark(state.site, state.session)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(state.site?.title ?: "Mote", color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text(state.session?.baseUrl.orEmpty(), color = palette.secondary, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    MotePill("v${BuildConfig.VERSION_NAME}", palette.accent)
                }
                Spacer(Modifier.height(10.dp))
                Text("Android 客户端", color = palette.secondary, fontSize = 11.sp)
            }
        }
        item {
            SectionLabel("外观")
            MoteCard(padding = PaddingValues(14.dp)) {
                Text("主题", color = palette.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    ThemeChoice("跟随系统", mode == ThemeMode.System) { MoteAppearance.set(ThemeMode.System) }
                    ThemeChoice("浅色", mode == ThemeMode.Light) { MoteAppearance.set(ThemeMode.Light) }
                    ThemeChoice("深色", mode == ThemeMode.Dark) { MoteAppearance.set(ThemeMode.Dark) }
                }
                Spacer(Modifier.height(8.dp))
                Text("跟随系统时会随 Android 深色模式自动切换。", color = palette.secondary, fontSize = 10.5.sp)
            }
        }
        item {
            SectionLabel("管理")
            MoteCard(padding = PaddingValues(0.dp)) {
                MoreRow("媒体库", Icons.Outlined.PhotoLibrary, state.stats.media.toString()) { MoteChrome.openDetail("media") }
                MoreDivider()
                MoreRow("回收站", Icons.Outlined.Delete) { MoteChrome.openDetail("recycle") }
                MoreDivider()
                MoreRow("页面", Icons.Outlined.Description, state.stats.pages.toString()) { MoteChrome.openDetail("pages") }
                MoreDivider()
                MoreRow("导航菜单", Icons.Outlined.Link) { MoteChrome.openDetail("nav") }
                MoreDivider()
                MoreRow("站点信息", Icons.Outlined.Settings) { MoteChrome.openDetail("site") }
            }
        }
        item {
            SectionLabel("关于")
            MoteCard(padding = PaddingValues(0.dp)) {
                MoreRow("版本", Icons.Outlined.Article, BuildConfig.VERSION_NAME) { MoteChrome.openDetail("about") }
                MoreDivider()
                MoreRow("解除绑定", Icons.Outlined.Person) { confirmUnbind = true }
            }
        }
    }

    if (confirmUnbind) {
        AlertDialog(
            onDismissRequest = { confirmUnbind = false },
            title = { Text("解除绑定？") },
            text = { Text("本机保存的站点地址与 Key 会被清除，需要重新扫码或手动连接。") },
            confirmButton = {
                TextButton(onClick = {
                    confirmUnbind = false
                    vm.unbind()
                }) { Text("解除", color = palette.warning) }
            },
            dismissButton = { TextButton(onClick = { confirmUnbind = false }) { Text("取消") } },
        )
    }
}

@Composable
private fun MoreRow(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String? = null,
    onClick: () -> Unit,
) {
    val palette = LocalMotePalette.current
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = palette.secondary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(12.dp))
        Text(title, color = palette.text, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
        if (value != null) Text(value, color = palette.secondary, fontSize = 11.5.sp)
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = palette.secondary, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun MoreDivider() {
    HorizontalDivider(
        color = LocalMotePalette.current.separator,
        modifier = Modifier.padding(horizontal = 16.dp),
    )
}

@Composable
private fun ThemeChoice(label: String, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalMotePalette.current
    Text(
        text = label,
        color = if (selected) palette.onAccent else palette.secondary,
        fontSize = 11.5.sp,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) palette.accent else palette.raised)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    )
}

// ---------------------------------------------------------------------------
// 小工具
// ---------------------------------------------------------------------------

@Composable
internal fun BackHeader(title: String) {
    ScreenHeader(title = title, onBack = { MoteChrome.closeDetail() })
}

@Composable
internal fun EmptyDetail(title: String) {
    AdminScreen(title = title, onBack = { MoteChrome.closeDetail() }) {
        EmptyCard("暂不可用", "该模块正在接入 Mote API。", Modifier.padding(16.dp))
    }
}
