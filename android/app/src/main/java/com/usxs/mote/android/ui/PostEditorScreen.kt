package com.usxs.mote.android.ui

import android.app.DatePickerDialog as PlatformDatePickerDialog
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.usxs.mote.android.MoteUiState
import com.usxs.mote.android.MoteViewModel
import com.usxs.mote.android.data.Category
import com.usxs.mote.android.data.MoteApi
import com.usxs.mote.android.data.PostDetail
import com.usxs.mote.android.data.PostInput
import com.usxs.mote.android.data.Tag
import com.usxs.mote.android.ui.theme.LocalMotePalette
import com.usxs.mote.android.ui.theme.MoteDisplay
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val editorDate = SimpleDateFormat("yyyy年M月d日", Locale.CHINA)

@Composable
fun PostEditorScreen(vm: MoteViewModel, state: MoteUiState, postId: Long?) {
    val palette = LocalMotePalette.current
    val context = LocalContext.current
    val session = state.session
    val scope = rememberCoroutineScope()

    var loading by remember { mutableStateOf(postId != null) }
    var title by rememberSaveable(postId) { mutableStateOf("") }
    var content by remember(postId) { mutableStateOf(TextFieldValue("")) }
    var slug by rememberSaveable(postId) { mutableStateOf("") }
    var excerpt by rememberSaveable(postId) { mutableStateOf("") }
    var cover by rememberSaveable(postId) { mutableStateOf("") }
    var status by rememberSaveable(postId) { mutableStateOf("draft") }
    var categoryId by rememberSaveable(postId) { mutableStateOf<Long?>(null) }
    var selectedTags by remember(postId) { mutableStateOf<Set<String>>(emptySet()) }
    var tagInput by rememberSaveable(postId) { mutableStateOf("") }
    var pinned by rememberSaveable(postId) { mutableStateOf(false) }
    var allowComments by rememberSaveable(postId) { mutableStateOf(true) }
    var hidden by rememberSaveable(postId) { mutableStateOf(false) }
    var encrypted by rememberSaveable(postId) { mutableStateOf(false) }
    var encHint by rememberSaveable(postId) { mutableStateOf("") }
    var encPassword by rememberSaveable(postId) { mutableStateOf("") }
    var publishedAt by rememberSaveable(postId) { mutableStateOf(0L) }
    var preview by rememberSaveable(postId) { mutableStateOf(false) }
    var showSettings by rememberSaveable(postId) { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var uploadingCover by remember { mutableStateOf(false) }
    var uploadingImage by remember { mutableStateOf(false) }
    var categories by remember { mutableStateOf<List<Category>>(emptyList()) }
    var allTags by remember { mutableStateOf<List<Tag>>(emptyList()) }
    var categoryMenu by remember { mutableStateOf(false) }
    var statusMenu by remember { mutableStateOf(false) }

    fun applyDetail(detail: PostDetail) {
        title = detail.title
        content = TextFieldValue(detail.content.orEmpty())
        slug = detail.slug
        excerpt = detail.excerpt
        cover = detail.cover
        status = detail.status
        categoryId = detail.categoryId
        selectedTags = detail.tags.map { it.name }.toSet()
        pinned = detail.pinned
        allowComments = detail.allowComments
        hidden = detail.hidden
        encrypted = detail.encrypted
        encHint = detail.encHint.orEmpty()
        publishedAt = detail.publishedAt
        loading = false
    }

    LaunchedEffect(postId) {
        vm.categories { categories = it }
        vm.tags { allTags = it }
        if (postId != null) {
            vm.post(postId, onResult = ::applyDetail) { loading = false }
        }
    }

    fun upload(bytes: ByteArray, filename: String, mime: String, onPath: (String) -> Unit) {
        vm.uploadMedia(bytes, filename, mime, onDone = { onPath(it.path) })
    }

    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val picked = readPickedImage(context, uri) ?: return@rememberLauncherForActivityResult
            uploadingCover = true
            upload(picked.bytes, picked.filename, picked.mime) {
                cover = it
                uploadingCover = false
            }
        }
    }

    val inlinePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val picked = readPickedImage(context, uri) ?: return@rememberLauncherForActivityResult
            uploadingImage = true
            upload(picked.bytes, picked.filename, picked.mime) {
                val imageUrl = session?.let { s -> mediaUrl(s, it) } ?: it
                insertAtCursor(content, "![图片]($imageUrl)", "") { content = it }
                uploadingImage = false
            }
        }
    }

    var cameraUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var cameraInline by remember { mutableStateOf(false) }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok && cameraUri != null) {
            val picked = readPickedImage(context, cameraUri!!)
            if (picked != null) {
                if (cameraInline) uploadingImage = true else uploadingCover = true
                upload(picked.bytes, picked.filename, picked.mime) {
                    if (cameraInline) {
                        val imageUrl = session?.let { s -> mediaUrl(s, it) } ?: it
                        insertAtCursor(content, "![图片]($imageUrl)", "") { content = it }
                        uploadingImage = false
                    } else {
                        cover = it
                        uploadingCover = false
                    }
                }
            }
        }
    }

    fun takePhoto(inline: Boolean) {
        val file = File.createTempFile("mote-", ".jpg", context.cacheDir)
        cameraUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        cameraInline = inline
        cameraLauncher.launch(cameraUri!!)
    }

    fun save() {
        if (title.isBlank() || saving) return
        val payload = PostInput(
            slug = slug.ifBlank { slugify(title) },
            title = title.trim(),
            excerpt = excerpt.trim(),
            content = content.text,
            cover = cover,
            categoryId = categoryId,
            tags = selectedTags.toList(),
            status = status,
            pinned = pinned,
            allowComments = allowComments,
            hidden = hidden,
            encrypted = encrypted,
            encHint = encHint.trim(),
            encPassword = encPassword,
            publishedAt = publishedAt,
        )
        saving = true
        vm.publishPost(payload, postId, onDone = {
            saving = false
            MoteChrome.closeDetail()
        }, onFailure = { saving = false })
    }

    if (showDatePicker) {
        val calendar = remember(publishedAt) {
            Calendar.getInstance().apply {
                if (publishedAt > 0) timeInMillis = publishedAt * 1000
            }
        }
        PlatformDatePickerDialog(
            context,
            { _, year, month, day ->
                val picked = Calendar.getInstance().apply {
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, day)
                    set(Calendar.HOUR_OF_DAY, 9)
                    set(Calendar.MINUTE, 0)
                }
                publishedAt = picked.timeInMillis / 1000
                showDatePicker = false
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH),
        ).apply {
            setOnCancelListener { showDatePicker = false }
            show()
        }
    }

    if (showDelete && postId != null) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("移入回收站？") },
            text = { Text("文章会移入回收站，可在回收站中恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    showDelete = false
                    vm.deletePost(postId)
                    MoteChrome.closeDetail()
                }) { Text("删除", color = palette.warning) }
            },
            dismissButton = { TextButton(onClick = { showDelete = false }) { Text("取消") } },
        )
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().imePadding()) {
            ScreenHeader(
                title = if (postId == null) "新建文章" else "编辑文章",
                subtitle = if (postId == null) "Markdown · 与站点同步" else "ID $postId",
                onBack = { MoteChrome.closeDetail() },
                actions = {
                    IconButton(onClick = { preview = !preview }) {
                        Icon(
                            if (preview) Icons.Outlined.Edit else Icons.Outlined.Visibility,
                            contentDescription = if (preview) "编辑" else "预览",
                            tint = palette.text,
                        )
                    }
                    if (postId != null) {
                        IconButton(onClick = { MoteChrome.openDetail("post-revisions:$postId") }) {
                            Icon(Icons.Outlined.History, contentDescription = "历史版本", tint = palette.text)
                        }
                        IconButton(onClick = { showDelete = true }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "删除", tint = palette.warning)
                        }
                    }
                    TextButton(onClick = ::save, enabled = title.isNotBlank() && !saving) {
                        Text(if (saving) "保存中…" else "保存", color = palette.accent, fontWeight = FontWeight.SemiBold)
                    }
                },
            )

            if (loading) {
                LoadingCard("正在读取文章…", Modifier.padding(16.dp))
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MoteCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = title,
                                onValueChange = { title = it },
                                placeholder = { Text("文章标题", color = palette.secondary, fontFamily = MoteDisplay, fontSize = 24.sp) },
                                textStyle = TextStyle(
                                    color = palette.text,
                                    fontFamily = MoteDisplay,
                                    fontSize = 24.sp,
                                    lineHeight = 32.sp,
                                    fontWeight = FontWeight.Normal,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    focusedBorderColor = Color.Transparent,
                                    unfocusedBorderColor = Color.Transparent,
                                    cursorColor = palette.accent,
                                ),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatusChip(status, onClick = { statusMenu = true })
                                Box {
                                    DropdownMenu(expanded = statusMenu, onDismissRequest = { statusMenu = false }) {
                                        DropdownMenuItem(text = { Text("草稿") }, onClick = { status = "draft"; statusMenu = false })
                                        DropdownMenuItem(text = { Text("已发布") }, onClick = { status = "published"; statusMenu = false })
                                    }
                                }
                                if (publishedAt > 0) {
                                    MotePill(editorDate.format(Date(publishedAt * 1000)), palette.secondary)
                                }
                            }
                        }
                    }

                    if (!preview) {
                        MoteCard(padding = PaddingValues(12.dp)) {
                            EditorToolbar(
                                uploadingImage = uploadingImage,
                                onBold = { insertAtCursor(content, "**", "**") { content = it } },
                                onItalic = { insertAtCursor(content, "*", "*") { content = it } },
                                onHeading = { insertAtCursor(content, "## ", "") { content = it } },
                                onLink = { insertAtCursor(content, "[链接](", ")") { content = it } },
                                onCode = { insertAtCursor(content, "`", "`") { content = it } },
                                onQuote = { insertAtCursor(content, "> ", "") { content = it } },
                                onList = { insertAtCursor(content, "- ", "") { content = it } },
                                onImage = { inlinePicker.launch("image/*") },
                                onCamera = { takePhoto(true) },
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = content,
                                onValueChange = { content = it },
                                placeholder = { Text("写点什么…支持 Markdown", color = palette.secondary, fontSize = 14.sp) },
                                textStyle = TextStyle(
                                    color = palette.text,
                                    fontSize = 15.sp,
                                    lineHeight = 23.sp,
                                    fontFamily = FontFamily.Monospace,
                                ),
                                modifier = Modifier.fillMaxWidth().height(320.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = palette.field,
                                    unfocusedContainerColor = palette.field,
                                    focusedBorderColor = palette.separator,
                                    unfocusedBorderColor = palette.separator,
                                    cursorColor = palette.accent,
                                ),
                                shape = RoundedCornerShape(13.dp),
                            )
                            Row(
                                Modifier.fillMaxWidth().padding(top = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("${content.text.length} 字符", color = palette.secondary, fontSize = 11.sp)
                                Text("Markdown", color = palette.secondary, fontSize = 11.sp)
                            }
                        }
                    } else {
                        MoteCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SectionLabel("预览")
                                if (content.text.isBlank()) {
                                    Text("还没有正文。", color = palette.secondary, fontSize = 13.sp)
                                } else {
                                    MoteMarkdown(content.text, session)
                                }
                            }
                        }
                    }

                    MoteCard(onClick = { showSettings = !showSettings }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SectionLabel("文章设置", Modifier.weight(1f))
                            Icon(Icons.Outlined.ArrowDropDown, contentDescription = null, tint = palette.secondary)
                        }
                        AnimatedVisibility(visible = showSettings) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Spacer(Modifier.height(10.dp))
                                MoteTextField(slug, { slug = it }, "Slug", placeholder = "留空自动生成")
                                MoteTextField(
                                    excerpt,
                                    { excerpt = it },
                                    "摘要",
                                    placeholder = "列表页展示的一句话",
                                    singleLine = false,
                                    minLines = 2,
                                    maxLines = 4,
                                )
                                CoverPicker(
                                    cover = cover,
                                    session = session,
                                    uploading = uploadingCover,
                                    onPick = { coverPicker.launch("image/*") },
                                    onCamera = { takePhoto(false) },
                                    onClear = { cover = "" },
                                )
                                SettingValueRow(
                                    label = "分类",
                                    value = categories.firstOrNull { it.id == categoryId }?.name ?: "未分类",
                                    onClick = { categoryMenu = true },
                                )
                                Box {
                                    DropdownMenu(expanded = categoryMenu, onDismissRequest = { categoryMenu = false }) {
                                        DropdownMenuItem(text = { Text("未分类") }, onClick = {
                                            categoryId = null
                                            categoryMenu = false
                                        })
                                        categories.forEach { category ->
                                            DropdownMenuItem(
                                                text = { Text(category.name) },
                                                onClick = {
                                                    categoryId = category.id
                                                    categoryMenu = false
                                                },
                                            )
                                        }
                                    }
                                }
                                TagsEditor(
                                    selected = selectedTags,
                                    input = tagInput,
                                    onInput = { tagInput = it },
                                    suggestions = allTags
                                        .filter { it.name.contains(tagInput, ignoreCase = true) && it.name !in selectedTags }
                                        .take(6),
                                    onAdd = { name ->
                                        if (name.isNotBlank()) selectedTags = selectedTags + name.trim()
                                        tagInput = ""
                                    },
                                    onRemove = { selectedTags = selectedTags - it },
                                )
                                SettingValueRow(
                                    label = "定时发布",
                                    value = if (publishedAt > 0) editorDate.format(Date(publishedAt * 1000)) else "立即",
                                    onClick = { showDatePicker = true },
                                )
                                if (publishedAt > 0) {
                                    TextButton(onClick = { publishedAt = 0 }) {
                                        Text("清除定时", color = palette.secondary, fontSize = 12.sp)
                                    }
                                }
                                ToggleRow("置顶", pinned) { pinned = it }
                                ToggleRow("允许评论", allowComments) { allowComments = it }
                                ToggleRow("隐藏", hidden) { hidden = it }
                                ToggleRow("加密正文", encrypted) { encrypted = it }
                                AnimatedVisibility(visible = encrypted) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        MoteTextField(encHint, { encHint = it }, "密码提示", placeholder = "给读者的提示")
                                        MoteTextField(
                                            encPassword,
                                            { encPassword = it },
                                            if (postId == null) "加密密码" else "新密码（留空不改）",
                                            password = true,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    MotePrimaryButton(
                        text = if (postId == null) "保存文章" else "保存修改",
                        onClick = ::save,
                        enabled = title.isNotBlank(),
                        busy = saving,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(28.dp))
                }
            }
        }
    }
}

@Composable
private fun StatusChip(status: String, onClick: () -> Unit) {
    val palette = LocalMotePalette.current
    val color = if (status == "published") palette.success else palette.warning
    Surface(
        color = color.copy(alpha = 0.13f),
        shape = RoundedCornerShape(50),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (status == "published") "已发布" else "草稿",
                color = color,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Icon(Icons.Outlined.ArrowDropDown, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
private fun EditorToolbar(
    uploadingImage: Boolean,
    onBold: () -> Unit,
    onItalic: () -> Unit,
    onHeading: () -> Unit,
    onLink: () -> Unit,
    onCode: () -> Unit,
    onQuote: () -> Unit,
    onList: () -> Unit,
    onImage: () -> Unit,
    onCamera: () -> Unit,
) {
    val palette = LocalMotePalette.current
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        listOf(
            "B" to onBold,
            "I" to onItalic,
            "H" to onHeading,
            "链接" to onLink,
            "</>" to onCode,
            "引用" to onQuote,
            "列表" to onList,
        ).forEach { (label, action) ->
            TextButton(onClick = action) {
                Text(label, color = palette.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        TextButton(onClick = onImage, enabled = !uploadingImage) {
            Icon(Icons.Outlined.PhotoLibrary, contentDescription = "从相册插入", tint = palette.text, modifier = Modifier.size(18.dp))
        }
        TextButton(onClick = onCamera, enabled = !uploadingImage) {
            Icon(Icons.Outlined.PhotoCamera, contentDescription = "拍照", tint = palette.text, modifier = Modifier.size(18.dp))
        }
        if (uploadingImage) {
            Text("上传中…", color = palette.secondary, fontSize = 11.sp, modifier = Modifier.padding(8.dp))
        }
    }
}

@Composable
private fun CoverPicker(
    cover: String,
    session: com.usxs.mote.android.data.Session?,
    uploading: Boolean,
    onPick: () -> Unit,
    onCamera: () -> Unit,
    onClear: () -> Unit,
) {
    val palette = LocalMotePalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(78.dp)
                .background(palette.raised, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (cover.isNotBlank()) {
                MoteImage(session = session, path = cover, modifier = Modifier.fillMaxSize())
            } else {
                Icon(Icons.Outlined.Image, contentDescription = null, tint = palette.secondary)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(if (cover.isBlank()) "未选择封面" else cover.substringAfterLast('/'), color = palette.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MoteSecondaryButton(if (uploading) "上传中…" else "相册", onPick, enabled = !uploading)
                MoteSecondaryButton("拍照", onCamera, enabled = !uploading)
                if (cover.isNotBlank()) {
                    TextButton(onClick = onClear) { Text("移除", color = palette.secondary, fontSize = 12.sp) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagsEditor(
    selected: Set<String>,
    input: String,
    onInput: (String) -> Unit,
    suggestions: List<Tag>,
    onAdd: (String) -> Unit,
    onRemove: (String) -> Unit,
) {
    val palette = LocalMotePalette.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel("标签")
        if (selected.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                selected.forEach { tag ->
                    Row(
                        Modifier
                            .background(palette.accentSoft, RoundedCornerShape(50))
                            .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(tag, color = palette.accent, fontSize = 11.sp)
                        IconButton(onClick = { onRemove(tag) }, modifier = Modifier.size(20.dp)) {
                            Icon(Icons.Outlined.Close, contentDescription = "移除", tint = palette.accent, modifier = Modifier.size(12.dp))
                        }
                    }
                }
            }
        }
        OutlinedTextField(
            value = input,
            onValueChange = onInput,
            placeholder = { Text("添加标签", color = palette.secondary, fontSize = 12.sp) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = palette.field,
                unfocusedContainerColor = palette.field,
                focusedBorderColor = palette.separator,
                unfocusedBorderColor = palette.separator,
                cursorColor = palette.accent,
            ),
            trailingIcon = {
                TextButton(onClick = { onAdd(input) }, enabled = input.isNotBlank()) {
                    Text("添加", color = palette.accent, fontSize = 11.sp)
                }
            },
        )
        if (input.isNotBlank() && suggestions.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                suggestions.forEach { tag ->
                    FilterChip(
                        selected = false,
                        onClick = { onAdd(tag.name) },
                        label = { Text(tag.name, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = palette.raised,
                            labelColor = palette.text,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingValueRow(label: String, value: String, onClick: () -> Unit) {
    val palette = LocalMotePalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = palette.text, fontSize = 13.sp)
        Spacer(Modifier.weight(1f))
        Text(value, color = palette.secondary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Icon(Icons.Outlined.ArrowDropDown, contentDescription = null, tint = palette.secondary, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val palette = LocalMotePalette.current
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = palette.text, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = androidx.compose.material3.SwitchDefaults.colors(
                checkedThumbColor = palette.onAccent,
                checkedTrackColor = palette.accent,
                uncheckedThumbColor = palette.secondary,
                uncheckedTrackColor = palette.raised,
            ),
        )
    }
}

private fun insertAtCursor(
    value: TextFieldValue,
    prefix: String,
    suffix: String,
    apply: (TextFieldValue) -> Unit,
) {
    val text = value.text
    val start = value.selection.start.coerceIn(0, text.length)
    val end = value.selection.end.coerceIn(0, text.length)
    val selected = text.substring(minOf(start, end), maxOf(start, end))
    val newText = text.substring(0, start) + prefix + selected + suffix + text.substring(end)
    apply(
        value.copy(
            text = newText,
            selection = TextRange(start + prefix.length, start + prefix.length + selected.length),
        )
    )
}

private fun slugify(title: String): String {
    val base = title.lowercase(Locale.ROOT)
        .replace(Regex("[^a-z0-9\\u4e00-\\u9fa5]+"), "-")
        .trim('-')
    return base.ifBlank { "post-${System.currentTimeMillis()}" }
}

@Composable
fun PostDetailScreen(vm: MoteViewModel, state: MoteUiState, postId: Long) {
    val palette = LocalMotePalette.current
    val session = state.session
    val scope = rememberCoroutineScope()
    var post by remember(postId) { mutableStateOf<PostDetail?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var showDelete by remember { mutableStateOf(false) }
    var showUnlock by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    var unlocked by remember { mutableStateOf<String?>(null) }

    fun load() {
        loading = true
        vm.post(postId, onResult = {
            post = it
            loading = false
        }) {
            error = it
            loading = false
        }
    }

    LaunchedEffect(postId) { load() }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("删除文章") },
            text = { Text("删除后无法恢复，确定继续吗？") },
            confirmButton = {
                TextButton(onClick = {
                    showDelete = false
                    vm.deletePost(postId)
                    MoteChrome.closeDetail()
                }) { Text("删除", color = palette.warning) }
            },
            dismissButton = { TextButton(onClick = { showDelete = false }) { Text("取消") } },
        )
    }

    if (showUnlock) {
        AlertDialog(
            onDismissRequest = { showUnlock = false },
            title = { Text("解锁文章") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(post?.encHint?.takeIf { it.isNotBlank() } ?: "请输入文章密码", color = palette.secondary, fontSize = 12.sp)
                    MoteTextField(password, { password = it }, "密码", password = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val current = session ?: return@TextButton
                    scope.launch {
                        runCatching { MoteApi(current.baseUrl, current.apiKey).unlockPost(postId, password) }
                            .onSuccess {
                                unlocked = it
                                showUnlock = false
                            }
                            .onFailure { error = it.localizedMessage ?: "解锁失败" }
                    }
                }, enabled = password.isNotBlank()) { Text("解锁", color = palette.accent) }
            },
            dismissButton = { TextButton(onClick = { showUnlock = false }) { Text("取消") } },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 40.dp),
    ) {
        item {
            ScreenHeader(
                title = "文章详情",
                subtitle = post?.slug,
                onBack = { MoteChrome.closeDetail() },
                actions = {
                    IconButton(onClick = { MoteChrome.openDetail("post-edit:$postId") }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "编辑", tint = palette.text)
                    }
                    IconButton(onClick = { showDelete = true }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "删除", tint = palette.warning)
                    }
                },
            )
        }
        when {
            loading -> item { LoadingCard("正在读取文章…", Modifier.padding(16.dp)) }
            error != null -> item { ErrorCard(error!!, onRetry = ::load, modifier = Modifier.padding(16.dp)) }
            post == null -> item { EmptyCard("文章不存在", "可能已被删除。", Modifier.padding(16.dp)) }
            else -> {
                val detail = post!!
                item {
                    Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (detail.cover.isNotBlank()) {
                            MoteImage(
                                session = session,
                                path = detail.cover,
                                modifier = Modifier.fillMaxWidth().height(190.dp),
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MotePill(statusLabel(detail.status), statusColor(detail.status, palette.accent, palette.warning, palette.secondary, palette.success))
                            if (detail.pinned) MotePill("置顶", palette.accent)
                            if (detail.hidden) MotePill("隐藏", palette.secondary)
                            if (detail.encrypted) MotePill("加密", palette.warning)
                        }
                        Text(
                            detail.title,
                            color = palette.text,
                            fontFamily = MoteDisplay,
                            fontSize = 27.sp,
                            lineHeight = 36.sp,
                            fontWeight = FontWeight.Normal,
                        )
                        if (detail.excerpt.isNotBlank()) {
                            Text(detail.excerpt, color = palette.secondary, fontSize = 14.sp, lineHeight = 22.sp)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${detail.views} 次阅读", color = palette.secondary, fontSize = 11.sp)
                            Spacer(Modifier.weight(1f))
                            Text(editorDate.format(Date(detail.publishedAt * 1000)), color = palette.secondary, fontSize = 11.sp)
                        }
                        if (detail.tags.isNotEmpty()) {
                            Text(detail.tags.joinToString(" · ") { "#${it.name}" }, color = palette.accent, fontSize = 12.sp)
                        }
                        Box(Modifier.fillMaxWidth().height(1.dp).background(palette.separator))
                        val body = unlocked ?: detail.content
                        if (body != null) {
                            MoteMarkdown(body, session)
                        } else if (detail.locked) {
                            MoteCard {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = palette.warning)
                                    Text("正文已加密", color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                    Text(detail.encHint.orEmpty(), color = palette.secondary, fontSize = 12.sp)
                                    MotePrimaryButton("解锁阅读", { showUnlock = true })
                                }
                            }
                        } else {
                            MoteMarkdown(detail.contentHtml.orEmpty(), session)
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}
