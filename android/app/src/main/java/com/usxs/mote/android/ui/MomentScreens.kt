package com.usxs.mote.android.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.usxs.mote.android.MoteUiState
import com.usxs.mote.android.MoteViewModel
import com.usxs.mote.android.data.CommentSummary
import com.usxs.mote.android.data.ContentTarget
import com.usxs.mote.android.data.MomentInput
import com.usxs.mote.android.data.MomentSummary
import com.usxs.mote.android.data.MoteApi
import com.usxs.mote.android.ui.theme.LocalMotePalette
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val momentDateFormat = SimpleDateFormat("yyyy年M月d日 HH:mm", Locale.CHINA)

/**
 * iOS 瞬间页顶部的快速发布卡片：不离开时间线就能写文字、配图或拍照。
 */
@Composable
fun MomentQuickComposer(vm: MoteViewModel, state: MoteUiState) {
    val palette = LocalMotePalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val session = state.session
    var content by rememberSaveable { mutableStateOf("") }
    var images by remember { mutableStateOf<List<String>>(emptyList()) }
    var uploading by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    suspend fun uploadUris(uris: List<Uri>) {
        val current = session ?: return
        val room = (9 - images.size).coerceAtLeast(0)
        if (room == 0) {
            error = "最多 9 张图片"
            return
        }
        uploading = true
        error = null
        try {
            val api = MoteApi(current.baseUrl, current.apiKey)
            uris.take(room).forEach { uri ->
                val picked = readPickedImage(context, uri) ?: return@forEach
                val item = api.uploadMedia(picked.bytes, picked.filename, picked.mime)
                images = images + item.path
            }
        } catch (t: Throwable) {
            error = t.localizedMessage ?: "图片上传失败"
        } finally {
            uploading = false
        }
    }

    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isNotEmpty()) scope.launch { uploadUris(uris) }
    }
    var cameraUri by remember { mutableStateOf<Uri?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = cameraUri
        if (ok && uri != null) scope.launch { uploadUris(listOf(uri)) }
    }

    fun takePhoto() {
        if (images.size >= 9) {
            error = "最多 9 张图片"
            return
        }
        val file = File.createTempFile("mote-moment-", ".jpg", context.cacheDir)
        cameraUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        camera.launch(cameraUri!!)
    }

    fun publish(status: String = "published") {
        if (saving || (content.isBlank() && images.isEmpty())) return
        saving = true
        error = null
        vm.saveMoment(
            MomentInput(content = content.trim(), images = images, status = status),
            onDone = {
                saving = false
                content = ""
                images = emptyList()
            },
            onFailure = { saving = false },
        )
    }

    Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
        MoteCard(padding = PaddingValues(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.material3.OutlinedTextField(
                    value = content,
                    onValueChange = { if (it.length <= 2000) content = it },
                    placeholder = { Text("分享此刻…", color = palette.secondary, fontSize = 13.5.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 5,
                    shape = RoundedCornerShape(12.dp),
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = palette.field,
                        unfocusedContainerColor = palette.field,
                        focusedBorderColor = palette.separator,
                        unfocusedBorderColor = palette.separator,
                        cursorColor = palette.accent,
                    ),
                )
                if (images.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        images.take(4).forEach { path ->
                            Box {
                                MoteImage(
                                    session = session,
                                    path = path,
                                    modifier = Modifier.size(56.dp),
                                    contentDescription = null,
                                )
                                Surface(
                                    color = Color.Black.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(3.dp)
                                        .size(16.dp)
                                        .clickable { images = images - path },
                                ) {
                                    Icon(
                                        Icons.Outlined.Close,
                                        contentDescription = "移除图片",
                                        tint = Color.White,
                                        modifier = Modifier.padding(2.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { gallery.launch("image/*") }, enabled = !uploading) {
                        Icon(
                            Icons.Outlined.AddPhotoAlternate,
                            contentDescription = "添加图片",
                            tint = palette.secondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(onClick = ::takePhoto, enabled = !uploading) {
                        Icon(
                            Icons.Outlined.PhotoCamera,
                            contentDescription = "拍照",
                            tint = palette.secondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    if (uploading) {
                        Text("上传中…", color = palette.secondary, fontSize = 11.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(
                        onClick = { publish("draft") },
                        enabled = !saving && !uploading && (content.isNotBlank() || images.isNotEmpty()),
                    ) {
                        Text("存草稿", color = palette.secondary, fontSize = 12.sp)
                    }
                    TextButton(
                        onClick = { publish("published") },
                        enabled = !saving && !uploading && (content.isNotBlank() || images.isNotEmpty()),
                    ) {
                        Text(
                            if (saving) "发布中…" else "发布",
                            color = palette.accent,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                if (error != null) {
                    Text(error!!, color = palette.warning, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
fun MomentComposerScreen(vm: MoteViewModel, state: MoteUiState, momentId: Long?) {
    val palette = LocalMotePalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val session = state.session

    var initialized by remember(momentId) { mutableStateOf(momentId == null) }
    var loadRequested by remember(momentId) { mutableStateOf(false) }
    var content by rememberSaveable(momentId) { mutableStateOf("") }
    var images by remember(momentId) { mutableStateOf<List<String>>(emptyList()) }
    var status by rememberSaveable(momentId) { mutableStateOf("published") }
    var pinned by remember(momentId) { mutableStateOf(false) }
    var hidden by remember(momentId) { mutableStateOf(false) }
    var uploading by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var statusMenu by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(momentId, state.moments) {
        if (!initialized) {
            val existing = state.moments.firstOrNull { it.id == momentId }
            if (existing != null) {
                content = existing.content
                images = existing.images
                status = existing.status
                pinned = existing.pinned
                hidden = existing.hidden
                initialized = true
            } else if (!state.momentsLoading && !loadRequested) {
                loadRequested = true
                vm.loadMoments()
            }
        }
    }

    suspend fun uploadUris(uris: List<Uri>) {
        val current = session ?: return
        val room = (9 - images.size).coerceAtLeast(0)
        if (room == 0) {
            error = "最多 9 张图片"
            return
        }
        uploading = true
        error = null
        try {
            val api = MoteApi(current.baseUrl, current.apiKey)
            uris.take(room).forEach { uri ->
                val picked = readPickedImage(context, uri) ?: return@forEach
                val item = api.uploadMedia(picked.bytes, picked.filename, picked.mime)
                images = images + item.path
            }
        } catch (t: Throwable) {
            error = t.localizedMessage ?: "图片上传失败"
        } finally {
            uploading = false
        }
    }

    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isNotEmpty()) scope.launch { uploadUris(uris) }
    }

    var cameraUri by remember { mutableStateOf<Uri?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = cameraUri
        if (ok && uri != null) scope.launch { uploadUris(listOf(uri)) }
    }

    fun takePhoto() {
        if (images.size >= 9) {
            error = "最多 9 张图片"
            return
        }
        val file = File.createTempFile("mote-moment-", ".jpg", context.cacheDir)
        cameraUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        camera.launch(cameraUri!!)
    }

    fun save() {
        if ((content.isBlank() && images.isEmpty()) || saving) return
        saving = true
        error = null
        vm.saveMoment(
            MomentInput(content = content.trim(), images = images, status = status, pinned = pinned, hidden = hidden),
            momentId,
            onDone = {
                saving = false
                MoteChrome.closeDetail()
            },
            onFailure = { saving = false },
        )
    }

    if (showDelete && momentId != null) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("移入回收站？") },
            text = { Text("瞬间会移入回收站，可在回收站中恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    showDelete = false
                    vm.recycleBulk("delete", listOf(ContentTarget("moment", momentId)))
                    MoteChrome.closeDetail()
                }) { Text("删除", color = palette.warning) }
            },
            dismissButton = { TextButton(onClick = { showDelete = false }) { Text("取消") } },
        )
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        ScreenHeader(
            title = if (momentId == null) "发布瞬间" else "编辑瞬间",
            subtitle = "最多 9 张图片",
            onBack = { MoteChrome.closeDetail() },
            actions = {
                if (momentId != null) {
                    IconButton(onClick = { showDelete = true }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "删除", tint = palette.warning)
                    }
                }
                TextButton(onClick = ::save, enabled = !saving && (content.isNotBlank() || images.isNotEmpty())) {
                    Text(if (saving) "发布中…" else "发布", color = palette.accent, fontWeight = FontWeight.SemiBold)
                }
            },
        )

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MoteCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    androidx.compose.material3.OutlinedTextField(
                        value = content,
                        onValueChange = { if (it.length <= 2000) content = it },
                        placeholder = { Text("分享此刻…", color = palette.secondary, fontSize = 14.sp) },
                        modifier = Modifier.fillMaxWidth().height(150.dp),
                        shape = RoundedCornerShape(13.dp),
                        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = palette.field,
                            unfocusedContainerColor = palette.field,
                            focusedBorderColor = palette.separator,
                            unfocusedBorderColor = palette.separator,
                            cursorColor = palette.accent,
                        ),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${content.length}/2000", color = palette.secondary, fontSize = 10.5.sp)
                        Spacer(Modifier.weight(1f))
                        Box {
                            Surface(
                                color = if (status == "published") palette.success.copy(alpha = 0.13f) else palette.warning.copy(alpha = 0.13f),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.clickable { statusMenu = true },
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        if (status == "published") "已发布" else "草稿",
                                        color = if (status == "published") palette.success else palette.warning,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Icon(
                                        Icons.Outlined.ArrowDropDown,
                                        contentDescription = null,
                                        tint = if (status == "published") palette.success else palette.warning,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                            DropdownMenu(expanded = statusMenu, onDismissRequest = { statusMenu = false }) {
                                DropdownMenuItem(text = { Text("发布") }, onClick = { status = "published"; statusMenu = false })
                                DropdownMenuItem(text = { Text("存为草稿") }, onClick = { status = "draft"; statusMenu = false })
                            }
                        }
                    }
                }
            }

            if (images.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    images.chunked(3).forEach { rowImages ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            rowImages.forEach { path ->
                                Box(Modifier.weight(1f).aspectRatio(1f)) {
                                    MoteImage(
                                        session = session,
                                        path = path,
                                        modifier = Modifier.fillMaxSize(),
                                        contentDescription = null,
                                    )
                                    IconButton(
                                        onClick = { images = images - path },
                                        modifier = Modifier.align(Alignment.TopEnd).size(26.dp),
                                    ) {
                                        Box(
                                            Modifier
                                                .size(20.dp)
                                                .background(palette.text.copy(alpha = 0.55f), RoundedCornerShape(50)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(Icons.Outlined.Close, contentDescription = "移除图片", tint = palette.card, modifier = Modifier.size(12.dp))
                                        }
                                    }
                                }
                            }
                            repeat(3 - rowImages.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MoteSecondaryButton(
                    text = if (uploading) "上传中…" else "相册",
                    onClick = { gallery.launch("image/*") },
                    enabled = !uploading && images.size < 9,
                )
                MoteSecondaryButton("拍照", ::takePhoto, enabled = !uploading && images.size < 9)
                Spacer(Modifier.weight(1f))
                Text("${images.size}/9", color = palette.secondary, fontSize = 11.sp, modifier = Modifier.padding(top = 12.dp))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                MotePill(
                    "置顶",
                    if (pinned) palette.accent else palette.secondary,
                    Modifier.clip(RoundedCornerShape(50)).clickable { pinned = !pinned },
                )
                MotePill(
                    "隐藏",
                    if (hidden) palette.accent else palette.secondary,
                    Modifier.clip(RoundedCornerShape(50)).clickable { hidden = !hidden },
                )
                Text("点按切换置顶或隐藏", color = palette.secondary, fontSize = 11.sp)
            }

            if (error != null) {
                ErrorCard(error!!)
            }

            MotePrimaryButton(
                text = if (momentId == null) "发布瞬间" else "保存修改",
                onClick = ::save,
                enabled = content.isNotBlank() || images.isNotEmpty(),
                busy = saving,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
fun MomentDetailScreen(vm: MoteViewModel, state: MoteUiState, momentId: Long) {
    val palette = LocalMotePalette.current
    val session = state.session
    var moment by remember(momentId) { mutableStateOf<MomentSummary?>(state.moments.firstOrNull { it.id == momentId }) }
    var comments by remember { mutableStateOf<List<CommentSummary>>(emptyList()) }
    var reply by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var viewerPath by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(momentId) {
        if (moment == null) vm.loadMoments()
        vm.momentComments(momentId) { comments = it }
    }
    LaunchedEffect(state.moments) {
        moment = state.moments.firstOrNull { it.id == momentId }
    }

    fun sendReply() {
        if (reply.isBlank() || sending) return
        sending = true
        vm.replyToMoment(momentId, reply.trim()) {
            reply = ""
            sending = false
            vm.momentComments(momentId) { comments = it }
        }
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("移入回收站？") },
            text = { Text("瞬间会移入回收站，可在回收站中恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    showDelete = false
                    vm.recycleBulk("delete", listOf(ContentTarget("moment", momentId)))
                    MoteChrome.closeDetail()
                }) { Text("删除", color = palette.warning) }
            },
            dismissButton = { TextButton(onClick = { showDelete = false }) { Text("取消") } },
        )
    }

    Column(Modifier.fillMaxSize().imePadding()) {
    LazyColumn(
        Modifier.weight(1f),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            ScreenHeader(
                title = "瞬间",
                subtitle = moment?.let { momentDateFormat.format(Date(it.createdAt * 1000)) },
                onBack = { MoteChrome.closeDetail() },
                actions = {
                    IconButton(onClick = { MoteChrome.openDetail("moment-edit:$momentId") }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "编辑", tint = palette.text)
                    }
                    IconButton(onClick = { showDelete = true }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "删除", tint = palette.warning)
                    }
                },
            )
        }
        val current = moment
        if (current == null) {
            item { LoadingCard("正在读取瞬间…", Modifier.padding(16.dp)) }
        } else {
            item {
                MoteCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(momentDateFormat.format(Date(current.createdAt * 1000)), color = palette.secondary, fontSize = 11.sp, modifier = Modifier.weight(1f))
                        if (current.pinned) {
                            MotePill("置顶", palette.accent)
                            Spacer(Modifier.width(4.dp))
                        }
                        if (current.hidden) {
                            MotePill("隐藏", palette.secondary)
                            Spacer(Modifier.width(4.dp))
                        }
                        MotePill(statusLabel(current.status), statusTint(current.status, palette))
                    }
                    if (current.content.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(current.content, color = palette.text, fontSize = 15.sp, lineHeight = 23.sp)
                    }
                    if (current.images.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            current.images.chunked(3).forEach { rowImages ->
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    rowImages.forEach { path ->
                                        MoteImage(
                                            session = session,
                                            path = path,
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clickable { viewerPath = path },
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                        )
                                    }
                                    repeat(3 - rowImages.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, tint = palette.secondary, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${current.commentCount} 条评论", color = palette.secondary, fontSize = 11.sp)
                        if (current.pendingCommentCount > 0) {
                            Spacer(Modifier.width(10.dp))
                            Text("${current.pendingCommentCount} 条待审核", color = palette.warning, fontSize = 11.sp)
                        }
                    }
                }
            }
            item {
                SectionLabel("评论", Modifier.padding(horizontal = 18.dp, vertical = 4.dp))
            }
            if (comments.isEmpty()) {
                item {
                    EmptyCard("还没有评论", "评论会出现在这里。", Modifier.padding(horizontal = 16.dp))
                }
            } else {
                items(comments, key = { it.id }) { comment ->
                    MomentCommentRow(comment)
                }
            }
        }
    }
        if (moment != null) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(palette.background)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                androidx.compose.material3.OutlinedTextField(
                    value = reply,
                    onValueChange = { reply = it },
                    placeholder = { Text("回复这条瞬间…", color = palette.secondary, fontSize = 13.sp) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(13.dp),
                    maxLines = 4,
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = palette.field,
                        unfocusedContainerColor = palette.field,
                        focusedBorderColor = palette.separator,
                        unfocusedBorderColor = palette.separator,
                        cursorColor = palette.accent,
                    ),
                )
                IconButton(onClick = ::sendReply, enabled = reply.isNotBlank() && !sending) {
                    Icon(Icons.Outlined.Send, contentDescription = "发送", tint = palette.accent)
                }
            }
        }
    }
    viewerPath?.let { path ->
        MomentImageViewer(session = session, path = path, onDismiss = { viewerPath = null })
    }
}

@Composable
private fun MomentCommentRow(comment: CommentSummary) {
    val palette = LocalMotePalette.current
    MoteCard(modifier = Modifier.padding(horizontal = 16.dp), padding = PaddingValues(13.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(comment.name, color = palette.text, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(6.dp))
            MotePill(statusLabel(comment.status), statusTint(comment.status, palette))
            Spacer(Modifier.weight(1f))
            Text(momentDateFormat.format(Date(comment.createdAt * 1000)), color = palette.secondary, fontSize = 10.sp)
        }
        Spacer(Modifier.height(5.dp))
        Text(comment.content, color = palette.text, fontSize = 13.sp, lineHeight = 19.sp, maxLines = 8, overflow = TextOverflow.Ellipsis)
    }
}
