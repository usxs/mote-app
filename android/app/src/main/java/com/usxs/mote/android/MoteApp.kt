package com.usxs.mote.android

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowLayoutInfo
import com.usxs.mote.android.data.CommentSummary
import com.usxs.mote.android.data.DashboardSnapshot
import com.usxs.mote.android.data.MomentSummary
import com.usxs.mote.android.data.MoteApi
import com.usxs.mote.android.data.PostSummary
import com.usxs.mote.android.data.Session
import com.usxs.mote.android.data.Stats
import com.usxs.mote.android.data.formatDate
import com.usxs.mote.android.data.formatShortDate
import com.usxs.mote.android.ui.theme.LightAccent
import com.usxs.mote.android.ui.theme.LightBackground
import com.usxs.mote.android.ui.theme.LightCard
import com.usxs.mote.android.ui.theme.LightRaised
import com.usxs.mote.android.ui.theme.LightSecondary
import com.usxs.mote.android.ui.theme.LightSeparator
import com.usxs.mote.android.ui.theme.LightText
import com.usxs.mote.android.ui.theme.MoteAccent
import com.usxs.mote.android.ui.theme.MoteBackground
import com.usxs.mote.android.ui.theme.MoteCard
import com.usxs.mote.android.ui.theme.MoteSecondary
import com.usxs.mote.android.ui.theme.MoteSeparator
import com.usxs.mote.android.ui.theme.MoteText
import com.usxs.mote.android.ui.theme.MoteSerif
import kotlinx.coroutines.launch

@Composable
fun MoteApp(
    windowLayoutInfo: WindowLayoutInfo,
    deepLink: String?,
    onDeepLinkConsumed: () -> Unit,
) {
    val viewModel: MoteViewModel = viewModel()
    val screen by viewModel.screen.collectAsState()
    val bindState by viewModel.bindState.collectAsState()
    val refreshing by viewModel.refreshing.collectAsState()
    var scannerVisible by remember { mutableStateOf(false) }
    var manualVisible by remember { mutableStateOf(false) }
    var rebindDialogVisible by remember { mutableStateOf(false) }
    var moreDetail by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    val foldingFeature = windowLayoutInfo.displayFeatures
        .filterIsInstance<FoldingFeature>()
        .firstOrNull()
    val wideLayout = LocalConfiguration.current.screenWidthDp >= 620 ||
        (foldingFeature?.state == FoldingFeature.State.HALF_OPENED && foldingFeature.isSeparating)

    LaunchedEffect(Unit) { viewModel.start() }

    LaunchedEffect(deepLink) {
        val raw = deepLink ?: return@LaunchedEffect
        viewModel.bind(raw)
        onDeepLinkConsumed()
    }

    LaunchedEffect(screen) {
        if (screen is ScreenState.Ready) {
            scannerVisible = false
            manualVisible = false
            rebindDialogVisible = false
        }
    }

    Box(Modifier.fillMaxSize()) {
        when (val state = screen) {
            ScreenState.Loading -> LoadingScreen()
            is ScreenState.Error -> ErrorScreen(
                message = state.message,
                onRetry = viewModel::reload,
                onSwitchSite = viewModel::unbind,
            )
            ScreenState.Unbound -> BindScreen(
                bindState = bindState,
                onScan = {
                    viewModel.clearBindError()
                    scannerVisible = true
                },
                onManual = {
                    viewModel.clearBindError()
                    manualVisible = true
                },
                onClearError = viewModel::clearBindError,
            )
            is ScreenState.Ready -> ReadyScreen(
                state = state,
                selectedTab = selectedTab,
                wideLayout = wideLayout,
                refreshing = refreshing,
                moreDetail = moreDetail,
                onSelectTab = {
                    selectedTab = it
                    moreDetail = null
                },
                onOpenDetail = { moreDetail = it },
                onCloseDetail = { moreDetail = null },
                onRefresh = viewModel::refresh,
                onRebind = { rebindDialogVisible = true },
                onUnbind = viewModel::unbind,
            )
        }

        AnimatedBusyOverlay(visible = bindState.busy, label = "正在连接站点…")

        if (bindState.authError != null) {
            AlertDialog(
                onDismissRequest = viewModel::clearBindError,
                title = { Text("需要重新绑定") },
                text = { Text(bindState.authError.orEmpty()) },
                confirmButton = {
                    TextButton(onClick = viewModel::clearBindError) {
                        Text("好")
                    }
                },
            )
        }

        if (scannerVisible) {
            QrScannerScreen(
                onClose = { scannerVisible = false },
                onCode = { raw ->
                    scannerVisible = false
                    viewModel.bind(raw)
                },
            )
        }

        if (manualVisible) {
            ManualBindSheet(
                busy = bindState.busy,
                error = bindState.error,
                onDismiss = { if (!bindState.busy) manualVisible = false },
                onSubmit = { url, key ->
                    viewModel.bindManually(url, key)
                },
            )
        }

        if (rebindDialogVisible) {
            Dialog(
                onDismissRequest = { rebindDialogVisible = false },
                properties = DialogProperties(usePlatformDefaultWidth = false),
            ) {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 36.dp)
                        .fillMaxWidth()
                        .widthIn(max = 320.dp)
                        .background(LightCard, RoundedCornerShape(24.dp))
                        .padding(20.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.QrCodeScanner,
                            contentDescription = null,
                            tint = LightAccent,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "重新绑定站点",
                            fontFamily = MoteSerif,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = LightText,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "扫描新二维码将替换当前站点与本地登录凭证。",
                        color = LightSecondary,
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                    )
                    Spacer(Modifier.height(18.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            onClick = { rebindDialogVisible = false },
                            shape = RoundedCornerShape(999.dp),
                            color = LightRaised,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("取消", color = LightSecondary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                        Surface(
                            onClick = {
                                rebindDialogVisible = false
                                viewModel.clearBindError()
                                scannerVisible = true
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = LightAccent,
                            modifier = Modifier
                                .weight(1.35f)
                                .height(44.dp),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Filled.QrCodeScanner,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("继续扫描", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        if (bindState.error != null && screen !is ScreenState.Unbound && !manualVisible) {
            BindErrorBanner(
                message = bindState.error.orEmpty(),
                onClose = viewModel::clearBindError,
            )
        }
    }
}

@Composable
private fun LoadingScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            BrandLogo(size = 72)
            Spacer(Modifier.height(26.dp))
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 2.dp,
            )
            Spacer(Modifier.height(18.dp))
            Text(
                text = "Mote",
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "正在连接站点…",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
private fun ErrorScreen(
    message: String,
    onRetry: () -> Unit,
    onSwitchSite: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.widthIn(max = 420.dp),
        ) {
            BrandLogo(size = 64)
            Spacer(Modifier.height(22.dp))
            Text(
                text = "暂时无法连接站点",
                fontFamily = MoteSerif,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = message,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 14.sp,
                lineHeight = 21.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(26.dp))
            Button(
                onClick = onRetry,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            ) { Text("重新加载", fontWeight = FontWeight.SemiBold) }
            Spacer(Modifier.height(10.dp))
            TextButton(onClick = onSwitchSite) { Text("切换站点", color = LightSecondary) }
        }
    }
}

@Composable
private fun BindScreen(
    bindState: BindState,
    onScan: () -> Unit,
    onManual: () -> Unit,
    onClearError: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFF7F4EE), Color(0xFFF0E7DB))
                )
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(22.dp))
            BrandLogo(size = 64)
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Mote",
                fontFamily = MoteSerif,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = LightText,
            )
            Text(
                text = "你的站点，随身管理。",
                fontSize = 14.sp,
                color = LightSecondary,
                modifier = Modifier.padding(top = 4.dp),
            )
            Spacer(Modifier.height(28.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .shadow(12.dp, RoundedCornerShape(22.dp))
                    .background(LightCard, RoundedCornerShape(22.dp))
                    .padding(22.dp),
            ) {
                Text(
                    text = "连接你的站点",
                    fontFamily = MoteSerif,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = LightText,
                )
                Text(
                    text = "使用 Mote 后台生成的二维码，一次性完成连接。",
                    fontSize = 13.sp,
                    color = LightSecondary,
                    modifier = Modifier.padding(top = 6.dp),
                )
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = onScan,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = LightAccent),
                ) {
                    Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("扫描绑定二维码", fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onManual,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LightRaised,
                        contentColor = LightText,
                    ),
                ) {
                    Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("手动输入站点与 Key", fontWeight = FontWeight.Medium)
                }

                if (bindState.error != null) {
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFF7E5DE), RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            Icons.Filled.Warning,
                            contentDescription = null,
                            tint = LightAccent,
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(16.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = bindState.error,
                            color = Color(0xFF7B3B28),
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "关闭",
                            tint = Color(0xFF7B3B28).copy(alpha = 0.55f),
                            modifier = Modifier
                                .size(16.dp)
                                .clickable(onClick = onClearError),
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))
                HorizontalDivider(color = LightSeparator)
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Security,
                        contentDescription = null,
                        tint = LightSecondary,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "凭证仅保存在本机，不会上传到第三方。",
                        color = LightSecondary,
                        fontSize = 12.sp,
                    )
                }
            }

        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManualBindSheet(
    busy: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onSubmit: (String, String) -> Unit,
) {
    var url by remember { mutableStateOf("") }
    var key by remember { mutableStateOf("") }
    var keyVisible by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = LightCard,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 8.dp),
        ) {
            Text(
                text = "手动连接站点",
                fontFamily = MoteSerif,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = LightText,
            )
            Text(
                text = "输入站点地址与管理 Key，与扫码连接完全等价。",
                color = LightSecondary,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 6.dp),
            )
            Spacer(Modifier.height(20.dp))
            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                label = { Text("站点地址") },
                placeholder = { Text("https://example.com") },
                singleLine = true,
                enabled = !busy,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors(),
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = key,
                onValueChange = { key = it },
                label = { Text("管理 Key") },
                placeholder = { Text("msk_…") },
                singleLine = true,
                enabled = !busy,
                visualTransformation = if (keyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { keyVisible = !keyVisible }) {
                        Icon(
                            if (keyVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (keyVisible) "隐藏 Key" else "显示 Key",
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors(),
            )
            if (error != null) {
                Spacer(Modifier.height(10.dp))
                Text(error, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = { onSubmit(url, key) },
                enabled = !busy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = LightAccent),
            ) {
                if (busy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = Color.White,
                        strokeWidth = 2.dp,
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(if (busy) "正在验证…" else "连接站点", fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(22.dp))
        }
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = LightAccent,
    unfocusedBorderColor = LightSeparator,
    focusedContainerColor = LightCard,
    unfocusedContainerColor = LightCard,
    focusedLabelColor = LightAccent,
    cursorColor = LightAccent,
)

@Composable
private fun AnimatedBusyOverlay(visible: Boolean, label: String) {
    if (!visible) return
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF7F7F4EE)),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            BrandLogo(size = 54)
            Spacer(Modifier.height(18.dp))
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = LightAccent,
                strokeWidth = 2.dp,
            )
            Spacer(Modifier.height(14.dp))
            Text(label, color = LightText, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun BindErrorBanner(message: String, onClose: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .shadow(10.dp, RoundedCornerShape(14.dp))
                .background(LightCard, RoundedCornerShape(14.dp))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Warning, contentDescription = null, tint = LightAccent)
            Spacer(Modifier.width(10.dp))
            Text(message, color = LightText, fontSize = 13.sp, modifier = Modifier.weight(1f))
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, contentDescription = "关闭", tint = LightSecondary)
            }
        }
    }
}

@Composable
private fun ReadyScreen(
    state: ScreenState.Ready,
    selectedTab: Int,
    wideLayout: Boolean,
    refreshing: Boolean,
    moreDetail: String?,
    onSelectTab: (Int) -> Unit,
    onOpenDetail: (String) -> Unit,
    onCloseDetail: () -> Unit,
    onRefresh: () -> Unit,
    onRebind: () -> Unit,
    onUnbind: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .background(MaterialTheme.colorScheme.background),
    ) {
        if (state.offline) {
            OfflineBanner(
                message = state.offlineMessage ?: "暂时无法连接站点，部分数据可能不是最新。",
                retrying = refreshing,
                onRetry = onRefresh,
            )
        }
        Row(Modifier.weight(1f)) {
            Box(Modifier.weight(1f)) {
                if (moreDetail != null) {
                    val momentId = moreDetail.removePrefix("moment:").toLongOrNull()
                    val moment = momentId?.let { id -> state.snapshot.moments.firstOrNull { it.id == id } }
                    if (moment != null) {
                        MomentDetailScreen(
                            session = state.session,
                            moment = moment,
                            onBack = onCloseDetail,
                            onChanged = onRefresh,
                        )
                    } else {
                        DetailPage(
                            kind = moreDetail,
                            snapshot = state.snapshot,
                            onBack = onCloseDetail,
                        )
                    }
                } else {
                    when (selectedTab) {
                        0 -> DashboardScreen(
                            session = state.session,
                            snapshot = state.snapshot,
                            wideLayout = wideLayout,
                            refreshing = refreshing,
                            onRefresh = onRefresh,
                            onRebind = onRebind,
                            onOpenContent = { onSelectTab(1) },
                            onOpenMoments = { onSelectTab(2) },
                            onOpenComments = { onSelectTab(3) },
                            onOpenDetail = onOpenDetail,
                        )
                        1 -> ContentScreen(
                            snapshot = state.snapshot,
                            refreshing = refreshing,
                            onRefresh = onRefresh,
                            onOpenDetail = onOpenDetail,
                        )
                        2 -> MomentsScreen(
                            snapshot = state.snapshot,
                            refreshing = refreshing,
                            onRefresh = onRefresh,
                            onOpenDetail = onOpenDetail,
                        )
                        3 -> CommentsScreen(
                            snapshot = state.snapshot,
                            refreshing = refreshing,
                            onRefresh = onRefresh,
                        )
                        else -> MoreScreen(
                            session = state.session,
                            snapshot = state.snapshot,
                            onRefresh = onRefresh,
                            onRebind = onRebind,
                            onUnbind = onUnbind,
                        )
                    }
                }
            }
            if (wideLayout) {
                MoteSideRail(selected = selectedTab, onSelect = onSelectTab)
            }
        }
        if (!wideLayout) {
            MoteTabBar(selected = selectedTab, onSelect = onSelectTab)
        }
    }
}

@Composable
private fun MoteSideRail(selected: Int, onSelect: (Int) -> Unit) {
    Surface(
        color = LightCard.copy(alpha = 0.97f),
        shape = RoundedCornerShape(30.dp),
        shadowElevation = 10.dp,
        modifier = Modifier
            .padding(end = 14.dp, top = 20.dp, bottom = 20.dp)
            .width(58.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
        ) {
            tabs.forEachIndexed { index, tab ->
                val active = selected == index
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(if (active) LightRaised else Color.Transparent)
                        .clickable { onSelect(index) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = if (active) LightAccent else LightSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

private data class TabItem(val label: String, val icon: ImageVector)

private val tabs = listOf(
    TabItem("仪表盘", Icons.Filled.GridView),
    TabItem("内容", Icons.Filled.Description),
    TabItem("瞬间", Icons.Filled.Bolt),
    TabItem("评论", Icons.Filled.ChatBubble),
    TabItem("更多", Icons.Filled.MoreHoriz),
)

@Composable
private fun MoteTabBar(selected: Int, onSelect: (Int) -> Unit) {
    Surface(
        color = LightCard,
        shadowElevation = 10.dp,
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(vertical = 7.dp),
        ) {
            tabs.forEachIndexed { index, tab ->
                val active = selected == index
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelect(index) }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = if (active) LightAccent else LightSecondary,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = tab.label,
                        color = if (active) LightAccent else LightSecondary,
                        fontSize = 10.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}

@Composable
private fun OfflineBanner(
    message: String,
    retrying: Boolean,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Filled.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = "未连接",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            TextButton(onClick = onRetry, enabled = !retrying) {
                if (retrying) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text("重试", fontSize = 12.sp)
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
    }
}

@Composable
private fun DashboardScreen(
    session: Session,
    snapshot: DashboardSnapshot,
    wideLayout: Boolean,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onRebind: () -> Unit,
    onOpenContent: () -> Unit,
    onOpenMoments: () -> Unit,
    onOpenComments: () -> Unit,
    onOpenDetail: (String) -> Unit,
) {
    val stats = snapshot.stats
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 8.dp,
            bottom = 28.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            DashboardHeader(
                snapshot = snapshot,
                refreshing = refreshing,
                onRefresh = onRefresh,
                onRebind = onRebind,
            )
        }
        item {
            DashboardOverview(
                siteTitle = snapshot.site.title,
                version = snapshot.version,
                host = hostOf(session.baseUrl),
                loadedAt = snapshot.loadedAt,
            )
        }
        item {
            Text(
                text = "概览",
                fontFamily = MoteSerif,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                color = LightText,
            )
            Text(
                text = "当前站点的内容状态",
                color = LightSecondary,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        item {
            MetricGrid(stats = stats, columns = if (wideLayout) 4 else 2, onClick = { id ->
                when (id) {
                    0 -> onOpenContent()
                    1 -> onOpenMoments()
                    2 -> onOpenComments()
                    else -> Unit
                }
            })
        }
        snapshot.insights?.let { insights ->
            item {
                InsightsCard(
                    words = insights.words,
                    views = insights.views,
                    monthly = insights.monthly,
                    topPosts = insights.topPosts,
                    categories = insights.categories,
                )
            }
        }
        item {
            RecentActivityCard(
                snapshot = snapshot,
                onOpenDetail = onOpenDetail,
            )
        }
    }
}

@Composable
private fun DashboardHeader(
    snapshot: DashboardSnapshot,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onRebind: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = "Mote",
                fontFamily = MoteSerif,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = LightText,
            )
            Text(
                text = snapshot.site.title,
                color = LightSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        RoundIconButton(
            icon = Icons.Filled.QrCodeScanner,
            label = "重新绑定站点",
            onClick = onRebind,
        )
        Spacer(Modifier.width(8.dp))
        RoundIconButton(
            icon = Icons.Filled.Refresh,
            label = "刷新",
            spinning = refreshing,
            onClick = onRefresh,
        )
    }
}

@Composable
private fun RoundIconButton(
    icon: ImageVector,
    label: String,
    spinning: Boolean = false,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = LightRaised,
        modifier = Modifier.size(38.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (spinning) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 1.8.dp,
                    color = LightAccent,
                )
            } else {
                Icon(icon, contentDescription = label, tint = LightText, modifier = Modifier.size(17.dp))
            }
        }
    }
}

@Composable
private fun DashboardOverview(
    siteTitle: String,
    version: String?,
    host: String,
    loadedAt: Long,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(10.dp, RoundedCornerShape(22.dp))
            .background(LightCard, RoundedCornerShape(22.dp))
            .padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("欢迎回来", color = LightAccent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text = siteTitle,
                    fontFamily = MoteSerif,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = LightText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = host,
                    color = LightSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Pill(text = "已连接", color = Color(0xFF217A4B), background = Color(0xFFE6F4EC))
                Spacer(Modifier.height(5.dp))
                Pill(text = "已发布", color = Color(0xFF9A5B18), background = Color(0xFFFFF1DE))
            }
        }

        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(LightSeparator),
        ) {}
        Spacer(Modifier.height(12.dp))

        InfoRow(Icons.Filled.Schedule, "上次同步", formatDate(loadedAt))
        InfoRow(Icons.Filled.Key, "权限", "写入")
        InfoRow(Icons.Filled.Language, "版本", version ?: "—", last = true)
    }
}

@Composable
private fun InfoRow(icon: ImageVector, label: String, value: String, last: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = LightSecondary, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(9.dp))
        Text(label, color = LightSecondary, fontSize = 12.sp)
        Spacer(Modifier.weight(1f))
        Text(value, color = LightText, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
    if (!last) HorizontalDivider(color = LightSeparator.copy(alpha = 0.7f))
}


@Composable
private fun Pill(text: String, color: Color, background: Color) {
    Box(
        modifier = Modifier
            .background(background, RoundedCornerShape(999.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp),
    ) {
        Text(text, color = color, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun MetricGrid(stats: Stats, columns: Int, onClick: (Int) -> Unit) {
    val metrics = listOf(
        MetricData("已发布文章", stats.posts.toString(), "${stats.drafts} 篇草稿", Icons.Filled.Description, 0),
        MetricData("瞬间", stats.moments.toString(), "累计记录", Icons.Filled.Bolt, 1),
        MetricData("待审核评论", stats.commentsPending.toString(), "需要处理", Icons.Filled.ChatBubble, 2),
        MetricData("媒体库", stats.media.toString(), "已上传文件", Icons.Filled.Image, 3),
    )
    val rows = metrics.chunked(columns)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { metric ->
                    MetricCard(metric, Modifier.weight(1f), onClick)
                }
                repeat(columns - row.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

private data class MetricData(
    val label: String,
    val value: String,
    val detail: String,
    val icon: ImageVector,
    val id: Int,
)

@Composable
private fun MetricCard(data: MetricData, modifier: Modifier, onClick: (Int) -> Unit) {
    Surface(
        onClick = { onClick(data.id) },
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = LightCard,
        shadowElevation = 3.dp,
    ) {
        Column(Modifier.padding(15.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .background(LightAccent.copy(alpha = 0.11f), RoundedCornerShape(9.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(data.icon, contentDescription = null, tint = LightAccent, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.weight(1f))
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = LightSecondary.copy(alpha = 0.45f),
                    modifier = Modifier.size(16.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = data.value,
                fontFamily = MoteSerif,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = LightText,
            )
            Text(data.label, color = LightSecondary, fontSize = 11.sp)
            Text(data.detail, color = LightSecondary.copy(alpha = 0.7f), fontSize = 10.sp)
        }
    }
}

@Composable
private fun InsightsCard(
    words: Long,
    views: Long,
    monthly: List<com.usxs.mote.android.data.MonthlyCount>,
    topPosts: List<com.usxs.mote.android.data.RankedPost>,
    categories: List<com.usxs.mote.android.data.CountItem>,
) {
    val max = monthly.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(LightCard, RoundedCornerShape(20.dp))
            .padding(18.dp),
    ) {
        Text("发布趋势", fontFamily = MoteSerif, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = LightText)
        Spacer(Modifier.height(4.dp))
        Row {
            Text("累计 $words 字 · $views 次浏览", color = LightSecondary, fontSize = 11.sp)
        }
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            monthly.takeLast(6).forEach { item ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((12 + 70 * (item.count.toFloat() / max)).dp)
                            .background(
                                if (item.count == max) LightAccent else LightAccent.copy(alpha = 0.22f),
                                RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp),
                            ),
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(item.month, color = LightSecondary, fontSize = 8.sp)
                }
            }
        }
        if (monthly.isEmpty()) {
            Text("暂无趋势数据", color = LightSecondary, fontSize = 12.sp)
        }
        Spacer(Modifier.height(16.dp))
        HorizontalDivider(color = LightSeparator)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            InsightTotal("文章", topPosts.size.toString())
            InsightTotal("分类", categories.size.toString())
            InsightTotal("累计浏览", views.toString())
        }
        if (topPosts.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text("热门文章", color = LightSecondary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            topPosts.take(3).forEach { post ->
                Row(
                    modifier = Modifier.padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(post.title, color = LightText, fontSize = 12.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${post.views} 次", color = LightSecondary, fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
private fun InsightTotal(label: String, value: String) {
    Column {
        Text(value, fontFamily = MoteSerif, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = LightText)
        Text(label, color = LightSecondary, fontSize = 9.sp)
    }
}

@Composable
private fun RecentActivityCard(snapshot: DashboardSnapshot, onOpenDetail: (String) -> Unit) {
    val items = buildList {
        snapshot.posts.take(2).forEach {
            add(ActivityItem("post", it.title, statusLabel(it.status), it.updatedAt, it.id))
        }
        snapshot.moments.take(1).forEach {
            add(ActivityItem("moment", it.content, "已发布", it.createdAt, it.id))
        }
        snapshot.comments.filter { it.status == "pending" }.take(2).forEach {
            add(ActivityItem("comment", "${it.name} · ${it.postTitle ?: "评论"}", "待审核", it.createdAt, it.id))
        }
    }.sortedByDescending { it.time }.take(5)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(LightCard, RoundedCornerShape(20.dp))
            .padding(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("最近动态", fontFamily = MoteSerif, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = LightText)
            Spacer(Modifier.weight(1f))
            Icon(Icons.Filled.Schedule, contentDescription = null, tint = LightSecondary, modifier = Modifier.size(14.dp))
        }
        Spacer(Modifier.height(10.dp))
        if (items.isEmpty()) {
            Text("还没有可展示的动态。", color = LightSecondary, fontSize = 12.sp)
        }
        items.forEachIndexed { index, item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenDetail(item.kind + ":" + item.id) }
                    .padding(vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(LightRaised, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        when (item.kind) {
                            "moment" -> Icons.Filled.Bolt
                            "comment" -> Icons.Filled.ChatBubble
                            else -> Icons.Filled.Description
                        },
                        contentDescription = null,
                        tint = LightAccent,
                        modifier = Modifier.size(14.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(item.title, color = LightText, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(item.status, color = LightSecondary, fontSize = 9.sp)
                }
                Text(formatShortDate(item.time), color = LightSecondary, fontSize = 10.sp)
            }
            if (index != items.lastIndex) HorizontalDivider(color = LightSeparator.copy(alpha = 0.7f))
        }
    }
}

private data class ActivityItem(
    val kind: String,
    val title: String,
    val status: String,
    val time: Long,
    val id: Long,
)

@Composable
private fun ContentScreen(
    snapshot: DashboardSnapshot,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onOpenDetail: (String) -> Unit,
) {
    ScreenShell(
        title = "内容",
        subtitle = "${snapshot.stats.posts} 篇文章 · ${snapshot.stats.drafts} 篇草稿",
        onRefresh = onRefresh,
        refreshing = refreshing,
    ) {
        if (snapshot.posts.isEmpty()) {
            item { EmptyCard("还没有文章内容。") }
        }
        items(snapshot.posts, key = { it.id }) { post ->
            ListCard(
                icon = Icons.Filled.Description,
                title = post.title,
                subtitle = "更新于 ${formatDate(post.updatedAt)}",
                status = statusLabel(post.status),
                accent = post.status == "published",
                onClick = { onOpenDetail("post:${post.id}") },
            )
        }
    }
}

@Composable
private fun MomentsScreen(
    snapshot: DashboardSnapshot,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onOpenDetail: (String) -> Unit,
) {
    ScreenShell(
        title = "瞬间",
        subtitle = "${snapshot.stats.moments} 条记录",
        onRefresh = onRefresh,
        refreshing = refreshing,
    ) {
        if (snapshot.moments.isEmpty()) {
            item { EmptyCard("还没有瞬间记录。") }
        }
        items(snapshot.moments, key = { it.id }) { moment ->
            ListCard(
                icon = Icons.Filled.Bolt,
                title = moment.content,
                subtitle = buildString {
                    append(formatDate(moment.createdAt))
                    append(" · ")
                    append(moment.likeCount)
                    append(" 人点赞 · ")
                    append(moment.commentCount)
                    append(" 条评论")
                },
                status = if (moment.pendingCommentCount > 0L) "${moment.pendingCommentCount} 待审" else null,
                accent = moment.pendingCommentCount == 0L,
                onClick = { onOpenDetail("moment:${moment.id}") },
            )
        }
    }
}

@Composable
private fun CommentsScreen(
    snapshot: DashboardSnapshot,
    refreshing: Boolean,
    onRefresh: () -> Unit,
) {
    val pending = snapshot.comments.filter { it.status == "pending" }
    ScreenShell(
        title = "评论",
        subtitle = "${snapshot.stats.commentsPending} 条待审核 · ${snapshot.stats.comments} 条总计",
        onRefresh = onRefresh,
        refreshing = refreshing,
    ) {
        if (snapshot.comments.isEmpty()) {
            item { EmptyCard("还没有评论。") }
        }
        items(snapshot.comments, key = { it.id }) { comment ->
            CommentCard(comment)
        }
        if (pending.isNotEmpty()) {
            item {
                Text(
                    "待审核评论可在网页后台或 iOS 端处理；瞬间详情页支持以站长身份回复。",
                    color = LightSecondary,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                    modifier = Modifier.padding(top = 6.dp, bottom = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun ScreenShell(
    title: String,
    subtitle: String,
    onRefresh: () -> Unit,
    refreshing: Boolean,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, fontFamily = MoteSerif, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = LightText)
                Text(subtitle, color = LightSecondary, fontSize = 11.sp)
            }
            RoundIconButton(Icons.Filled.Refresh, "刷新", refreshing, onRefresh)
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun ListCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    status: String?,
    accent: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val modifier = Modifier
        .fillMaxWidth()
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        .background(LightCard, RoundedCornerShape(18.dp))
        .padding(16.dp)
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(LightRaised, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = LightAccent, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = LightText, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = LightSecondary, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (status != null) {
            Spacer(Modifier.width(8.dp))
            Pill(
                text = status,
                color = if (accent) Color(0xFF217A4B) else Color(0xFF9A5B18),
                background = if (accent) Color(0xFFE6F4EC) else Color(0xFFFFF1DE),
            )
        }
        if (onClick != null) {
            Spacer(Modifier.width(4.dp))
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = LightSecondary.copy(alpha = 0.5f),
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun EmptyCard(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(LightCard, RoundedCornerShape(18.dp))
            .padding(28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = LightSecondary, fontSize = 12.sp)
    }
}

@Composable
private fun OwnerBadge() {
    Box(
        modifier = Modifier
            .size(15.dp)
            .background(LightAccent, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Filled.Check,
            contentDescription = "站长",
            tint = Color.White,
            modifier = Modifier.size(10.dp),
        )
    }
}

@Composable
private fun CommentCard(comment: CommentSummary, showTarget: Boolean = true, onReply: (() -> Unit)? = null) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(LightCard, RoundedCornerShape(16.dp))
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(comment.name, color = LightText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            if (comment.isOwner) {
                Spacer(Modifier.width(4.dp))
                OwnerBadge()
            }
            Spacer(Modifier.weight(1f))
            Text(formatShortDate(comment.createdAt), color = LightSecondary, fontSize = 10.sp)
        }
        Spacer(Modifier.height(6.dp))
        Text(comment.content, color = LightText, fontSize = 13.sp, lineHeight = 19.sp)
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
            if (comment.status == "pending") {
                Pill("待审", color = Color(0xFF9A5B18), background = Color(0xFFFFF1DE))
                Spacer(Modifier.width(8.dp))
            }
            if (showTarget) {
                Text(
                    comment.targetLabel,
                    color = LightSecondary,
                    fontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Spacer(Modifier.weight(1f))
            }
            if (onReply != null) {
                TextButton(
                    onClick = onReply,
                    contentPadding = PaddingValues(horizontal = 6.dp),
                ) {
                    Text("回复", color = LightAccent, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun MomentDetailScreen(
    session: Session,
    moment: MomentSummary,
    onBack: () -> Unit,
    onChanged: () -> Unit,
) {
    val api = remember(session) { MoteApi(session.baseUrl, session.apiKey) }
    val scope = rememberCoroutineScope()
    var comments by remember { mutableStateOf<List<CommentSummary>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var actionError by remember { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }
    var newComment by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var replyTarget by remember { mutableStateOf<CommentSummary?>(null) }
    var replyText by remember { mutableStateOf("") }

    LaunchedEffect(reloadKey) {
        loading = true
        loadError = null
        try {
            comments = api.momentComments(moment.id)
        } catch (error: Exception) {
            loadError = error.localizedMessage ?: "评论加载失败。"
        } finally {
            loading = false
        }
    }

    val submitComment: () -> Unit = submit@{
        val text = newComment.trim()
        if (text.isEmpty() || sending) return@submit
        sending = true
        actionError = null
        scope.launch {
            try {
                api.replyToMoment(moment.id, text)
                newComment = ""
                reloadKey++
                onChanged()
            } catch (error: Exception) {
                actionError = error.localizedMessage ?: "评论发送失败。"
            } finally {
                sending = false
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .background(MoteBackground),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = LightText)
            }
            Column(Modifier.weight(1f)) {
                Text("瞬间", fontFamily = MoteSerif, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = LightText)
                Text(formatDate(moment.createdAt), color = LightSecondary, fontSize = 11.sp)
            }
            RoundIconButton(Icons.Filled.Refresh, "刷新", loading, { reloadKey++ })
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(LightCard, RoundedCornerShape(18.dp))
                        .padding(18.dp),
                ) {
                    Text(moment.content, color = LightText, fontSize = 15.sp, lineHeight = 23.sp)
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${moment.likeCount} 人点赞", color = LightAccent, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                        Text(" · ${moment.commentCount} 条评论", color = LightSecondary, fontSize = 11.sp)
                        if (moment.pendingCommentCount > 0L) {
                            Spacer(Modifier.width(8.dp))
                            Pill("${moment.pendingCommentCount} 待审", color = Color(0xFF9A5B18), background = Color(0xFFFFF1DE))
                        }
                    }
                }
            }
            if (loading) {
                item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = LightAccent, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
                    }
                }
            } else if (loadError != null) {
                item {
                    Column(
                        Modifier.fillMaxWidth().background(LightCard, RoundedCornerShape(16.dp)).padding(16.dp),
                    ) {
                        Text(loadError ?: "评论加载失败。", color = LightSecondary, fontSize = 12.sp)
                        TextButton(onClick = { reloadKey++ }) { Text("重试", color = LightAccent) }
                    }
                }
            } else {
                if (comments.isEmpty()) {
                    item { EmptyCard("还没有评论，写下第一条站长留言吧。") }
                }
                items(comments, key = { it.id }) { comment ->
                    CommentCard(comment, showTarget = false) {
                        replyTarget = comment
                        replyText = ""
                        actionError = null
                    }
                }
            }
            item {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(LightCard, RoundedCornerShape(18.dp))
                        .padding(16.dp),
                ) {
                    Text("以站长身份评论", color = LightText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newComment,
                        onValueChange = { newComment = it },
                        placeholder = { Text("写下你的回复…", color = LightSecondary, fontSize = 13.sp) },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    )
                    if (actionError != null) {
                        Text(actionError ?: "", color = Color(0xFFB42318), fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
                        Button(
                            onClick = submitComment,
                            enabled = newComment.isNotBlank() && !sending,
                            colors = ButtonDefaults.buttonColors(containerColor = LightAccent),
                        ) {
                            Text(if (sending) "发送中…" else "发送", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }

    val target = replyTarget
    if (target != null) {
        AlertDialog(
            onDismissRequest = { if (!sending) replyTarget = null },
            title = { Text("回复 ${target.name}", fontSize = 17.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { replyText = it },
                        placeholder = { Text("写下回复…", color = LightSecondary, fontSize = 13.sp) },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    )
                    if (actionError != null) {
                        Text(actionError ?: "", color = Color(0xFFB42318), fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = replyText.isNotBlank() && !sending,
                    onClick = {
                        val text = replyText.trim()
                        if (text.isEmpty() || sending) return@TextButton
                        sending = true
                        actionError = null
                        scope.launch {
                            try {
                                api.replyToComment(target.id, text)
                                replyTarget = null
                                replyText = ""
                                reloadKey++
                                onChanged()
                            } catch (error: Exception) {
                                actionError = error.localizedMessage ?: "回复失败。"
                            } finally {
                                sending = false
                            }
                        }
                    },
                ) {
                    Text(if (sending) "发送中…" else "回复", color = LightAccent)
                }
            },
            dismissButton = {
                TextButton(onClick = { replyTarget = null }, enabled = !sending) {
                    Text("取消", color = LightSecondary)
                }
            },
        )
    }
}

@Composable
private fun DetailPage(
    kind: String,
    snapshot: DashboardSnapshot,
    onBack: () -> Unit,
) {
    val parts = kind.split(":", limit = 2)
    val id = parts.getOrNull(1)?.toLongOrNull() ?: 0L
    val title: String
    val subtitle: String
    val body: String
    when (parts.firstOrNull()) {
        "post" -> {
            val post = snapshot.posts.firstOrNull { it.id == id }
            title = post?.title ?: "文章"
            subtitle = post?.let { statusLabel(it.status) + " · " + formatDate(it.updatedAt) } ?: ""
            body = "文章正文编辑将在后续 Android Beta 中接入；当前版本与 iOS 使用同一套站点数据。"
        }
        "moment" -> {
            val moment = snapshot.moments.firstOrNull { it.id == id }
            title = "瞬间"
            subtitle = moment?.let { formatDate(it.createdAt) } ?: ""
            body = moment?.content ?: ""
        }
        else -> {
            title = "动态"
            subtitle = ""
            body = "详情内容暂不可用。"
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = LightText)
        }
        Spacer(Modifier.height(12.dp))
        Text(title, fontFamily = MoteSerif, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = LightText)
        if (subtitle.isNotBlank()) {
            Text(subtitle, color = LightSecondary, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text(
            body,
            color = LightText,
            fontSize = 14.sp,
            lineHeight = 22.sp,
            modifier = Modifier
                .fillMaxWidth()
                .background(LightCard, RoundedCornerShape(18.dp))
                .padding(18.dp),
        )
    }
}

@Composable
private fun MoreScreen(
    session: Session,
    snapshot: DashboardSnapshot,
    onRefresh: () -> Unit,
    onRebind: () -> Unit,
    onUnbind: () -> Unit,
) {
    var confirmUnbind by remember { mutableStateOf(false) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text("更多", fontFamily = MoteSerif, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = LightText)
            Text("连接、偏好与客户端信息", color = LightSecondary, fontSize = 11.sp)
        }
        item {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(LightCard, RoundedCornerShape(20.dp))
                    .padding(18.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BrandLogo(size = 38)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(snapshot.site.title, color = LightText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(hostOf(session.baseUrl), color = LightSecondary, fontSize = 10.sp)
                    }
                    Pill("已连接", Color(0xFF217A4B), Color(0xFFE6F4EC))
                }
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = LightSeparator)
                Spacer(Modifier.height(12.dp))
                InfoRow(Icons.Filled.Language, "站点版本", snapshot.version ?: "—")
                InfoRow(Icons.Filled.Schedule, "上次同步", formatDate(snapshot.loadedAt), last = true)
            }
        }
        item {
            SettingsRow(Icons.Filled.Refresh, "刷新站点数据", onRefresh)
        }
        item {
            SettingsRow(Icons.Filled.QrCodeScanner, "重新绑定站点", onRebind)
        }
        item {
            SettingsRow(
                Icons.Filled.Link,
                "关于 Mote Android",
                null,
                trailing = "${BuildConfig.VERSION_NAME.substringBefore("-")} Beta",
            )
        }
        item {
            SettingsRow(Icons.Filled.Security, "凭证安全", null, trailing = "仅本机")
        }
        item {
            Surface(
                onClick = { confirmUnbind = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = LightCard,
            ) {
                Text(
                    "断开连接",
                    color = Color(0xFFB0442C),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(16.dp),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }

    if (confirmUnbind) {
        AlertDialog(
            onDismissRequest = { confirmUnbind = false },
            title = { Text("断开连接？") },
            text = { Text("本地保存的站点地址与 Key 会被清除，需要重新扫码才能连接。") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmUnbind = false
                        onUnbind()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB0442C)),
                ) { Text("断开") }
            },
            dismissButton = { TextButton(onClick = { confirmUnbind = false }) { Text("取消") } },
        )
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    onClick: (() -> Unit)?,
    trailing: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .background(LightCard, RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = LightAccent, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(12.dp))
        Text(title, color = LightText, fontSize = 13.sp, modifier = Modifier.weight(1f))
        if (trailing != null) Text(trailing, color = LightSecondary, fontSize = 11.sp)
        if (onClick != null) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = LightSecondary.copy(alpha = 0.5f),
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun BrandLogo(size: Int) {
    Image(
        painter = painterResource(R.drawable.mote_logo),
        contentDescription = "Mote",
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(size.dp)
            .clip(RoundedCornerShape((size * 0.23f).dp))
            .shadow(8.dp, RoundedCornerShape((size * 0.23f).dp)),
    )
}

private fun hostOf(baseUrl: String): String {
    return runCatching {
        val uri = Uri.parse(baseUrl)
        uri.host ?: baseUrl
    }.getOrDefault(baseUrl)
}

private fun statusLabel(status: String): String = when (status) {
    "published" -> "已发布"
    "draft" -> "草稿"
    "scheduled" -> "定时"
    "private" -> "私密"
    "pending" -> "待审核"
    "approved" -> "已通过"
    "spam" -> "垃圾"
    else -> status
}
