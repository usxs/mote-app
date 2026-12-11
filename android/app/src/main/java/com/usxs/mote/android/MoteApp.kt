package com.usxs.mote.android

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowLayoutInfo
import com.usxs.mote.android.data.DashboardSnapshot
import com.usxs.mote.android.data.PostSummary
import com.usxs.mote.android.data.Site
import com.usxs.mote.android.data.Stats
import com.usxs.mote.android.ui.theme.MoteAccent
import com.usxs.mote.android.ui.theme.MoteCream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val BETA_VERSION = "0.2.0-beta.1"

@Composable
fun MoteApp(windowLayoutInfo: WindowLayoutInfo) {
    val viewModel: MoteViewModel = viewModel()
    val screen by viewModel.screen.collectAsState()
    val bindState by viewModel.bindState.collectAsState()
    val refreshing by viewModel.postsRefreshing.collectAsState()
    val fold = windowLayoutInfo.displayFeatures.filterIsInstance<FoldingFeature>().firstOrNull()

    LaunchedEffect(Unit) { viewModel.start() }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        when (val state = screen) {
            ScreenState.Loading -> LaunchLoadingScreen()
            ScreenState.Unbound -> BindScreen(state = bindState, onBind = viewModel::bind)
            is ScreenState.Error -> LaunchErrorScreen(
                message = state.message,
                onRetry = viewModel::reload,
                onUnbind = viewModel::unbind,
            )
            is ScreenState.Ready -> DashboardScreen(
                snapshot = state.snapshot,
                fold = fold,
                refreshing = refreshing,
                onRefresh = viewModel::reload,
                onRefreshPosts = viewModel::refreshPosts,
                onUnbind = viewModel::unbind,
            )
        }
    }
}

@Composable
private fun MoteLogo(size: Int = 72) {
    val accent = MoteAccent
    val cream = Color(0xFFFAF6F0)
    Canvas(modifier = Modifier.size(size.dp)) {
        val side = this.size.minDimension
        drawRoundRect(
            color = accent,
            cornerRadius = CornerRadius(side * 0.25f, side * 0.25f),
            size = Size(side, side),
        )
        drawCircle(
            color = cream,
            radius = side * 0.105f,
            center = Offset(side * 0.5f, side * 0.5f),
        )
        drawArc(
            color = cream,
            startAngle = -62f,
            sweepAngle = 224f,
            useCenter = false,
            topLeft = Offset(side * 0.205f, side * 0.205f),
            size = Size(side * 0.59f, side * 0.59f),
            style = Stroke(width = side * 0.055f, cap = StrokeCap.Round),
        )
    }
}

@Composable
private fun LaunchLoadingScreen() {
    val transition = rememberInfiniteTransition(label = "launch")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1150, easing = LinearEasing)),
        label = "rotation",
    )
    val pulse by transition.animateFloat(
        initialValue = 0.965f,
        targetValue = 1.035f,
        animationSpec = infiniteRepeatable(tween(1300), RepeatMode.Reverse),
        label = "pulse",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MoteCream)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center) {
                Canvas(
                    modifier = Modifier
                        .size(132.dp)
                        .rotate(rotation)
                ) {
                    drawArc(
                        color = MoteAccent.copy(alpha = 0.14f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = 2.dp.toPx()),
                    )
                    drawArc(
                        color = MoteAccent,
                        startAngle = -82f,
                        sweepAngle = 104f,
                        useCenter = false,
                        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
                MoteLogo(size = (92 * pulse).toInt())
            }
            Spacer(Modifier.height(30.dp))
            Text(
                text = "正在加载站点数据…",
                color = Color(0xFF1F1D1B),
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "同步站点信息与仪表盘指标",
                color = Color(0xFF7A746C),
                fontSize = 13.sp,
            )
        }
    }
}

@Composable
private fun LaunchErrorScreen(
    message: String,
    onRetry: () -> Unit,
    onUnbind: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.widthIn(max = 400.dp),
        ) {
            MoteLogo(size = 64)
            Spacer(Modifier.height(26.dp))
            Text(
                text = "站点暂时无法加载",
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = message,
                fontSize = 14.sp,
                lineHeight = 21.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onRetry,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(16.dp),
            ) { Text("重试") }
            Spacer(Modifier.height(4.dp))
            TextButton(onClick = onUnbind) { Text("重新绑定站点") }
        }
    }
}

@Composable
private fun BindScreen(
    state: BindState,
    onBind: (String, String) -> Unit,
) {
    var url by remember { mutableStateOf("") }
    var key by remember { mutableStateOf("") }
    var keyVisible by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MoteLogo(size = 46)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Mote",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Android Beta",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(40.dp))
            Text(
                text = "连接你的站点",
                fontSize = 28.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "输入站点地址和后台生成的写入 Key。绑定后，应用会先同步完整仪表盘数据，再一次性呈现。",
                fontSize = 14.sp,
                lineHeight = 21.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(26.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(22.dp),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                ),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "站点地址",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("https://your-site.com") },
                        singleLine = true,
                        shape = RoundedCornerShape(13.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "写入 Key",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = key,
                        onValueChange = { key = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("msk_…") },
                        singleLine = true,
                        shape = RoundedCornerShape(13.dp),
                        visualTransformation = if (keyVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            TextButton(onClick = { keyVisible = !keyVisible }) {
                                Text(if (keyVisible) "隐藏" else "显示", fontSize = 12.sp)
                            }
                        },
                    )
                    if (state.error != null) {
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = state.error,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = { onBind(url, key) },
                enabled = !state.busy && url.isNotBlank() && key.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MoteAccent),
            ) {
                if (state.busy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = Color(0xFFFAF6F0),
                    )
                    Spacer(Modifier.width(10.dp))
                }
                Text(if (state.busy) "正在验证…" else "连接站点", fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(20.dp))
            Text(
                text = "Key 使用 Android Keystore 加密保存在本机，不会上传到其他服务。",
                fontSize = 11.sp,
                lineHeight = 17.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(28.dp))
            Text(
                text = "iOS · iPadOS · Android · HarmonyOS 暂停",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            )
        }
    }
}

@Composable
private fun DashboardScreen(
    snapshot: DashboardSnapshot,
    fold: FoldingFeature?,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onRefreshPosts: () -> Unit,
    onUnbind: () -> Unit,
) {
    var confirmUnbind by remember { mutableStateOf(false) }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        val twoPane = maxWidth >= 620.dp || fold?.isSeparating == true
        Column(Modifier.fillMaxSize()) {
            DashboardTopBar(
                snapshot = snapshot,
                onRefresh = onRefresh,
                onUnbind = { confirmUnbind = true },
            )
            if (twoPane) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(26.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 24.dp),
                    ) {
                        OverviewContent(snapshot)
                    }
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    )
                    PostsPane(
                        posts = snapshot.posts,
                        refreshing = refreshing,
                        onRefresh = onRefreshPosts,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(bottom = 24.dp),
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp),
                ) {
                    OverviewContent(snapshot)
                    Spacer(Modifier.height(26.dp))
                    PostsPane(
                        posts = snapshot.posts,
                        refreshing = refreshing,
                        onRefresh = onRefreshPosts,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }

    if (confirmUnbind) {
        AlertDialog(
            onDismissRequest = { confirmUnbind = false },
            title = { Text("解除站点绑定？") },
            text = { Text("本机保存的 Key 会被删除，需要重新输入才能访问后台。") },
            confirmButton = {
                TextButton(onClick = {
                    confirmUnbind = false
                    onUnbind()
                }) { Text("解除绑定", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmUnbind = false }) { Text("取消") }
            },
        )
    }
}

@Composable
private fun DashboardTopBar(
    snapshot: DashboardSnapshot,
    onRefresh: () -> Unit,
    onUnbind: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MoteLogo(size = 30)
        Spacer(Modifier.width(9.dp))
        Text(
            text = "Mote",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.width(8.dp))
        Surface(
            color = MoteAccent.copy(alpha = 0.12f),
            shape = RoundedCornerShape(50),
        ) {
            Text(
                text = "BETA",
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = MoteAccent,
            )
        }
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onRefresh) {
            Icon(Icons.Filled.Refresh, contentDescription = "刷新")
        }
        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(Icons.Filled.MoreVert, contentDescription = "更多")
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text("站点：${snapshot.site.title}") },
                    onClick = { menuOpen = false },
                )
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text("解除绑定", color = MaterialTheme.colorScheme.error) },
                    onClick = {
                        menuOpen = false
                        onUnbind()
                    },
                )
            }
        }
    }
}

@Composable
private fun OverviewContent(snapshot: DashboardSnapshot) {
    val site = snapshot.site
    val stats = snapshot.stats
    Column(modifier = Modifier.padding(top = 8.dp)) {
        Text(
            text = site.title,
            fontSize = 30.sp,
            lineHeight = 35.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (!site.description.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = site.description,
                fontSize = 14.sp,
                lineHeight = 21.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF4E8B68))
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "数据已同步",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!snapshot.version.isNullOrBlank()) {
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Mote ${snapshot.version}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                )
            }
        }
        Spacer(Modifier.height(22.dp))
        Text(
            text = "发布概况",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        StatsGrid(stats)
    }
}

@Composable
private fun StatsGrid(stats: Stats) {
    val items = listOf(
        "文章" to stats.posts,
        "草稿" to stats.drafts,
        "瞬间" to stats.moments,
        "页面" to stats.pages,
        "分类" to stats.categories,
        "标签" to stats.tags,
        "待审评论" to stats.commentsPending,
        "评论" to stats.comments,
        "媒体" to stats.media,
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { (label, value) ->
                    StatCard(label = label, value = value, modifier = Modifier.weight(1f))
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: Long, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
        ),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = value.toString(),
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun PostsPane(
    posts: List<PostSummary>,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "最近文章",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.weight(1f))
            if (refreshing) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(4.dp))
            }
            TextButton(onClick = onRefresh) { Text("刷新") }
        }
        if (posts.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text(
                    text = "还没有文章。",
                    modifier = Modifier.padding(16.dp),
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                posts.forEach { post -> PostRow(post) }
            }
        }
    }
}

@Composable
private fun PostRow(post: PostSummary) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = post.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${statusLabel(post.status)} · ${formatTime(post.updatedAt)}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = "›",
                fontSize = 20.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            )
        }
    }
}

private fun statusLabel(status: String): String = when (status) {
    "published" -> "已发布"
    "draft" -> "草稿"
    else -> status
}

private fun formatTime(seconds: Long): String {
    if (seconds <= 0) return "—"
    return SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(seconds * 1000))
}
