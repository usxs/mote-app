package com.usxs.mote.android.ui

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
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.usxs.mote.android.BindState
import com.usxs.mote.android.MoteViewModel
import com.usxs.mote.android.QrScannerScreen
import com.usxs.mote.android.data.CommentSummary
import com.usxs.mote.android.data.MomentSummary
import com.usxs.mote.android.data.PostSummary
import com.usxs.mote.android.data.Site
import com.usxs.mote.android.data.formatDate
import com.usxs.mote.android.data.formatRelativeDate
import com.usxs.mote.android.ui.theme.LocalMotePalette
import com.usxs.mote.android.ui.theme.MoteAppearance
import com.usxs.mote.android.ui.theme.MoteSerif
import com.usxs.mote.android.ui.theme.ThemeMode
import com.usxs.mote.android.R
import androidx.compose.foundation.layout.navigationBarsPadding

@Composable
fun MoteApp() {
    val vm: MoteViewModel = viewModel()
    val state by vm.state.collectAsStateWithLifecycle()
    val bindState by vm.bindState.collectAsStateWithLifecycle()
    val tab by MoteChrome.selectedTab.collectAsStateWithLifecycle()
    val detail by MoteChrome.detail.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(Unit) { vm.start() }
    LaunchedEffect(state.session, detail) {
        MoteChrome.setTabBarVisible(state.session != null && detail == null)
    }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            vm.clearMessage()
        }
    }
    BackHandler(enabled = detail != null) { MoteChrome.closeDetail() }

    val palette = com.usxs.mote.android.ui.theme.LocalMotePalette.current

    Box(
        Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        if (state.session == null) {
            PairingScreen(vm = vm, bindState = bindState)
        } else {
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
                            0 -> DashboardScreen(state = state, vm = vm)
                            1 -> ContentScreen(state = state, vm = vm)
                            2 -> MomentsScreen(state = state, vm = vm)
                            3 -> CommentsScreen(state = state, vm = vm)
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

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = if (state.session == null) 16.dp else 96.dp),
        )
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
            key == "media" -> MediaLibraryScreen(vm = vm, state = state)
            key == "pages" -> PagesScreen(vm = vm, state = state)
            key == "nav" -> NavScreen(vm = vm, state = state)
            key.startsWith("post-edit:") -> {
                val id = key.removePrefix("post-edit:").toLongOrNull()
                PostEditorScreen(vm = vm, state = state, postId = id)
            }
            key == "post-new" -> PostEditorScreen(vm = vm, state = state, postId = null)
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

// ---------------------------------------------------------------------------
// 配对
// ---------------------------------------------------------------------------

@Composable
private fun PairingScreen(vm: MoteViewModel, bindState: BindState) {
    val palette = LocalMotePalette.current
    var scanner by remember { mutableStateOf(false) }
    var url by remember { mutableStateOf("") }
    var key by remember { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { MoteChrome.setTabBarVisible(false) }

    if (scanner) {
        QrScannerScreen(
            onClose = { scanner = false },
            onCode = {
                scanner = false
                vm.bind(it)
            },
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "StarSpace",
                    color = palette.secondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.4.sp,
                )
                Text(
                    "欢迎回来",
                    color = palette.text,
                    fontSize = 34.sp,
                    fontFamily = MoteSerif,
                    fontWeight = FontWeight.Normal,
                )
                Text(
                    "连接你的 Mote 站点，开始管理内容。",
                    color = palette.secondary,
                    fontSize = 13.sp,
                )
            }
        }

        item {
            MoteCard(padding = PaddingValues(18.dp)) {
                Text("连接站点", color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(12.dp))
                MoteTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = "站点地址",
                    placeholder = "https://example.com",
                    keyboardType = KeyboardType.Uri,
                )
                Spacer(Modifier.height(10.dp))
                MoteTextField(
                    value = key,
                    onValueChange = { key = it },
                    label = "API Key",
                    placeholder = "后台「连接客户端」中生成",
                    password = !showKey,
                    supporting = null,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { showKey = !showKey }) {
                        Text(if (showKey) "隐藏 Key" else "显示 Key", color = palette.accent, fontSize = 12.sp)
                    }
                }
                val error = bindState.error
                if (error != null) {
                    Text(error, color = palette.warning, fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                }
                MotePrimaryButton(
                    text = if (bindState.busy) "正在连接…" else "连接",
                    onClick = { vm.bindManually(url, key) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = url.isNotBlank() && key.isNotBlank(),
                    busy = bindState.busy,
                )
            }
        }

        item {
            MoteCard(
                padding = PaddingValues(18.dp),
                onClick = { scanner = true },
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(palette.accentSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, tint = palette.accent)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("扫描二维码连接", color = palette.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text("在站点后台打开「连接客户端」", color = palette.secondary, fontSize = 12.sp)
                    }
                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = palette.secondary)
                }
            }
        }

        item {
            Text(
                "连接后可管理文章、瞬间、评论、媒体、页面与导航；Key 仅保存在本机 Android Keystore 加密存储中。",
                color = palette.secondary,
                fontSize = 11.5.sp,
                lineHeight = 18.sp,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 仪表盘
// ---------------------------------------------------------------------------

@Composable
private fun DashboardScreen(state: com.usxs.mote.android.MoteUiState, vm: MoteViewModel) {
    val palette = LocalMotePalette.current
    var visible by remember { mutableStateOf(false) }
    var scanner by remember { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (state.dashboardLoading) 360f else 0f,
        animationSpec = tween(600),
        label = "refresh",
    )

    LaunchedEffect(Unit) { visible = true }
    if (scanner) {
        QrScannerScreen(
            onClose = { scanner = false },
            onCode = {
                scanner = false
                vm.bind(it)
            },
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SiteMark(state.site, state.session)
                Spacer(Modifier.width(10.dp))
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
                MoteIconButton(onClick = { scanner = true }, contentDescription = "扫码") {
                    Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(8.dp))
                MoteIconButton(onClick = { vm.refreshAll() }, contentDescription = "刷新") {
                    Icon(
                        Icons.Outlined.Refresh,
                        contentDescription = null,
                        modifier = Modifier
                            .size(18.dp)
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
                SiteHero(state, vm)
            }
        }

        item {
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(300, delayMillis = 60)) +
                    slideInVertically(tween(300, delayMillis = 60)) { it / 14 },
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel("当前站点的内容状态")
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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

        if (state.posts.isNotEmpty()) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionLabel("最近文章", Modifier.weight(1f))
                    TextButton(onClick = { MoteChrome.selectTab(1) }) {
                        Text("全部", color = palette.accent, fontSize = 12.sp)
                    }
                }
            }
            items(state.posts.take(3), key = { "post-${it.id}" }) { post ->
                DashboardPostRow(post)
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            Text(
                "下拉或点右上角刷新同步站点数据",
                color = palette.secondary,
                fontSize = 11.sp,
                modifier = Modifier.fillMaxWidth(),
            )
        }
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
private fun SiteHero(state: com.usxs.mote.android.MoteUiState, vm: MoteViewModel) {
    val palette = LocalMotePalette.current
    val context = LocalContext.current
    MoteCard(padding = PaddingValues(18.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text("欢迎回来", color = palette.secondary, fontSize = 11.5.sp)
                Text(
                    state.site?.title ?: "Mote",
                    color = palette.text,
                    fontSize = 30.sp,
                    fontFamily = MoteSerif,
                    lineHeight = 34.sp,
                )
                Text(
                    state.site?.siteUrl ?: state.session?.baseUrl.orEmpty(),
                    color = palette.secondary,
                    fontSize = 11.5.sp,
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (state.connected) {
                    MotePill("已连接", palette.success)
                }
                if (state.privateOn) {
                    MotePill("私密", palette.warning)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = palette.separator)
        HeroRow(Icons.Outlined.Refresh, "上次同步", state.lastSyncedAt?.let { formatDate(it) } ?: "刚刚")
        HeroRow(Icons.Outlined.Link, "权限", "写入")
        HeroRow(Icons.Outlined.Language, "版本", state.version ?: "v0.3.3")
        Spacer(Modifier.height(6.dp))
        MoteSecondaryButton(
            text = "打开站点",
            onClick = {
                val url = state.site?.siteUrl ?: state.session?.baseUrl ?: return@MoteSecondaryButton
                runCatching {
                    context.startActivity(
                        android.content.Intent(
                            android.content.Intent.ACTION_VIEW,
                            android.net.Uri.parse(url),
                        )
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun HeroRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: String) {
    val palette = LocalMotePalette.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp),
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
    MoteCard(modifier = modifier, padding = PaddingValues(14.dp), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(palette.accentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(16.dp).rotate(iconRotation),
                )
            }
            Spacer(Modifier.weight(1f))
            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = palette.secondary, modifier = Modifier.size(15.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text(value, color = palette.text, fontSize = 30.sp, fontFamily = MoteSerif, lineHeight = 32.sp)
        Text(title, color = palette.text, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Text(caption, color = palette.secondary, fontSize = 10.5.sp)
    }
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
    LaunchedEffect(Unit) { if (state.posts.isEmpty()) vm.loadContent() }

    val filtered = state.posts.filter {
        (filter == "全部" || statusLabel(it.status) == filter) &&
            (query.isBlank() || it.title.contains(query, ignoreCase = true))
    }

    Column(Modifier.fillMaxSize().padding(top = 8.dp)) {
        ScreenHeader(
            title = "内容",
            subtitle = "${state.stats.posts} 篇已发布 · ${state.stats.drafts} 篇草稿",
            actions = {
                MoteIconButton(onClick = { MoteChrome.openDetail("post-new") }, contentDescription = "新建文章") {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(19.dp))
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
        when {
            state.contentLoading && state.posts.isEmpty() -> LoadingCard("正在加载文章…", Modifier.padding(16.dp))
            filtered.isEmpty() -> EmptyCard(
                title = "还没有文章",
                message = "从右上角新建，或换一个筛选条件。",
                modifier = Modifier.padding(16.dp),
                action = { MotePrimaryButton("新建文章", { MoteChrome.openDetail("post-new") }) },
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 140.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                items(filtered, key = { it.id }) { post ->
                    PostRow(post)
                }
            }
        }
    }
}

@Composable
private fun PostRow(post: PostSummary) {
    val palette = LocalMotePalette.current
    var menu by remember { mutableStateOf(false) }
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
            Text(post.title, color = palette.text, fontSize = 14.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(3.dp))
            Text(
                "${post.category ?: "未分类"} · ${formatRelativeDate(post.updatedAt)} · ${post.views} 阅读",
                color = palette.secondary,
                fontSize = 10.5.sp,
            )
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
                    text = { Text("查看", fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Outlined.Visibility, contentDescription = null, modifier = Modifier.size(17.dp)) },
                    onClick = {
                        menu = false
                        MoteChrome.openDetail("post:${post.id}")
                    },
                )
            }
        }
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
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(19.dp))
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
                    MomentRow(moment, vm)
                }
            }
        }
    }
}

@Composable
private fun MomentRow(moment: MomentSummary, vm: MoteViewModel) {
    val palette = LocalMotePalette.current
    var menu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    MoteCard(padding = PaddingValues(14.dp), onClick = { MoteChrome.openDetail("moment:${moment.id}") }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                formatRelativeDate(moment.createdAt),
                color = palette.secondary,
                fontSize = 10.5.sp,
                modifier = Modifier.weight(1f),
            )
            MotePill(statusLabel(moment.status), statusTint(moment.status, palette))
            Box {
                IconButton(onClick = { menu = true }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = "更多", tint = palette.secondary, modifier = Modifier.size(17.dp))
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text("编辑", fontSize = 13.sp) },
                        onClick = {
                            menu = false
                            MoteChrome.openDetail("moment-edit:${moment.id}")
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("删除", fontSize = 13.sp, color = palette.warning) },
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
                        modifier = Modifier.size(74.dp),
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
            title = { Text("删除瞬间？") },
            text = { Text("删除后无法恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    vm.deleteMoment(moment.id)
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
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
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
                    MotePill("v0.3.3", palette.accent)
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
                MoreRow("版本", Icons.Outlined.Article, "0.3.3") { MoteChrome.openDetail("about") }
                MoreDivider()
                MoreRow("解除绑定", Icons.Outlined.Person) { confirmUnbind = true }
            }
        }
        item {
            Text(
                "Mote for Android · 与 iOS 共用同一套 Mote API",
                color = palette.secondary,
                fontSize = 10.5.sp,
                modifier = Modifier.fillMaxWidth(),
            )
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
