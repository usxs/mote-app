package com.usxs.mote.android.ui

import com.usxs.mote.android.BuildConfig
import com.usxs.mote.android.data.MediaGroup
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Check
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.border
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.usxs.mote.android.MoteUiState
import com.usxs.mote.android.MoteViewModel
import com.usxs.mote.android.data.AppRelease
import com.usxs.mote.android.data.MediaItem
import com.usxs.mote.android.data.fetchLatestAppRelease
import com.usxs.mote.android.data.isDifferentAppVersion
import com.usxs.mote.android.data.MoteApi
import com.usxs.mote.android.data.NavGroup
import com.usxs.mote.android.data.NavGroupInput
import com.usxs.mote.android.data.NavItem
import com.usxs.mote.android.data.NavItemInput
import com.usxs.mote.android.data.PageDetail
import com.usxs.mote.android.data.PageInput
import com.usxs.mote.android.data.PageSummary
import com.usxs.mote.android.ui.theme.LocalMotePalette
import com.usxs.mote.android.ui.theme.MoteAppearance
import com.usxs.mote.android.ui.theme.MoteDisplay
import com.usxs.mote.android.ui.theme.ThemeMode
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val adminDate = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA)

private fun formatSize(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    if (bytes < 1024 * 1024) return String.format(Locale.US, "%.1f KB", bytes / 1024.0)
    return String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
}

// ---------------------------------------------------------------------------
// 媒体库
// ---------------------------------------------------------------------------

@Composable
fun MediaLibraryScreen(vm: MoteViewModel, state: MoteUiState, embedded: Boolean = false) {
    val palette = LocalMotePalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val session = state.session
    var query by remember { mutableStateOf("") }
    var uploading by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<MediaItem?>(null) }
    var selecting by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var error by remember { mutableStateOf<String?>(null) }
    var manageGroups by remember { mutableStateOf(false) }
    var newGroupName by remember { mutableStateOf("") }
    var renamingGroup by remember { mutableStateOf<MediaGroup?>(null) }
    var deletingGroup by remember { mutableStateOf<MediaGroup?>(null) }
    var pendingBatchDelete by remember { mutableStateOf(false) }
    var moveDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        vm.loadMediaGroups()
        vm.loadMedia(query, state.mediaGroupId)
    }
    LaunchedEffect(query) {
        kotlinx.coroutines.delay(300)
        vm.loadMedia(query, state.mediaGroupId)
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isEmpty() || session == null) return@rememberLauncherForActivityResult
        val targetGroup = state.mediaGroupId
        scope.launch {
            uploading = true
            error = null
            try {
                val api = MoteApi(session.baseUrl, session.apiKey)
                uris.forEach { uri ->
                    val picked = readPickedImage(context, uri) ?: return@forEach
                    api.uploadMedia(picked.bytes, picked.filename, picked.mime, groupId = targetGroup)
                }
                vm.loadMediaGroups()
                vm.loadMedia(query, targetGroup)
            } catch (t: Throwable) {
                error = t.localizedMessage ?: "上传失败"
            } finally {
                uploading = false
            }
        }
    }

    fun clearSelection() {
        selectedIds = emptySet()
        selecting = false
    }

    if (selected != null) {
        val item = selected!!
        var alt by remember(item.id, item.alt) { mutableStateOf(item.alt) }
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(item.filename, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MoteImage(
                        session = session,
                        path = item.path,
                        modifier = Modifier.fillMaxWidth().height(200.dp),
                        contentScale = ContentScale.Fit,
                    )
                    Text("${formatSize(item.size)} · ${item.width ?: "?"}×${item.height ?: "?"}", color = palette.secondary, fontSize = 11.sp)
                    Text(item.path, color = palette.secondary, fontSize = 10.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    MoteTextField(alt, { alt = it }, "替代文本 ALT", placeholder = "用于无障碍与 SEO")
                    MoteSecondaryButton(
                        text = "复制 Markdown",
                        onClick = {
                            val url = session?.let { mediaUrl(it, item.path) } ?: item.path
                            val markdown = "![${item.filename}]($url)"
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Markdown", markdown))
                            selected = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.updateMediaAlt(item.id, alt.trim())
                    selected = null
                }) { Text("保存 ALT") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        selected = null
                        vm.deleteMedia(item.id)
                    }) { Text("删除", color = palette.warning) }
                    TextButton(onClick = { selected = null }) { Text("关闭") }
                }
            },
        )
    }

    if (pendingBatchDelete) {
        AlertDialog(
            onDismissRequest = { pendingBatchDelete = false },
            title = { Text("删除 ${selectedIds.size} 张图片？") },
            text = { Text("确定删除所选图片吗？引用了它们的文章会出现空图。") },
            confirmButton = {
                TextButton(onClick = {
                    val ids = selectedIds.toList()
                    pendingBatchDelete = false
                    vm.deleteMediaItems(ids)
                    clearSelection()
                }) { Text("删除", color = palette.warning) }
            },
            dismissButton = { TextButton(onClick = { pendingBatchDelete = false }) { Text("取消") } },
        )
    }

    if (moveDialog) {
        AlertDialog(
            onDismissRequest = { moveDialog = false },
            title = { Text("移动到分组") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("default" to "默认").let { _ ->
                        state.mediaGroups.forEach { group ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.raised)
                                    .clickable {
                                        moveDialog = false
                                        vm.moveMedia(selectedIds.toList(), group.id)
                                        clearSelection()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(group.name, color = palette.text, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
                                Text("${group.count}", color = palette.secondary, fontSize = 11.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { moveDialog = false }) { Text("取消") } },
        )
    }

    if (manageGroups) {
        AlertDialog(
            onDismissRequest = { manageGroups = false },
            title = { Text("分组管理") },
            text = {
                Column(
                    Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    state.mediaGroups.forEach { group ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.raised)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(group.name, color = palette.text, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${group.count} 张" + if (group.isDefault) " · 默认分组" else "", color = palette.secondary, fontSize = 10.5.sp)
                            }
                            IconButton(onClick = { renamingGroup = group }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Outlined.Edit, contentDescription = "重命名", tint = palette.secondary, modifier = Modifier.size(16.dp))
                            }
                            if (!group.isDefault) {
                                IconButton(onClick = { deletingGroup = group }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "删除分组", tint = palette.warning, modifier = Modifier.size(17.dp))
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    SectionLabel("新建分组")
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MoteTextField(
                            value = newGroupName,
                            onValueChange = { newGroupName = it },
                            label = "分组名称",
                            modifier = Modifier.weight(1f),
                        )
                        MoteSecondaryButton("新建", onClick = {
                            if (newGroupName.isNotBlank()) {
                                vm.saveMediaGroup(newGroupName.trim()) { newGroupName = "" }
                            }
                        }, enabled = newGroupName.isNotBlank())
                    }
                }
            },
            confirmButton = { TextButton(onClick = { manageGroups = false }) { Text("完成") } },
        )
    }

    renamingGroup?.let { group ->
        var name by remember(group.id) { mutableStateOf(group.name) }
        AlertDialog(
            onDismissRequest = { renamingGroup = null },
            title = { Text("重命名分组") },
            text = {
                MoteTextField(name, { name = it }, "分组名称")
            },
            confirmButton = {
                TextButton(enabled = name.isNotBlank(), onClick = {
                    vm.saveMediaGroup(name.trim(), group.id) { renamingGroup = null }
                }) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { renamingGroup = null }) { Text("取消") } },
        )
    }

    deletingGroup?.let { group ->
        AlertDialog(
            onDismissRequest = { deletingGroup = null },
            title = { Text("删除分组「${group.name}」？") },
            text = { Text("分组内的图片会移动到默认分组。") },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteMediaGroup(group.id)
                    deletingGroup = null
                }) { Text("删除", color = palette.warning) }
            },
            dismissButton = { TextButton(onClick = { deletingGroup = null }) { Text("取消") } },
        )
    }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "媒体",
            subtitle = "${state.media.size} 个文件" + (state.mediaGroups.firstOrNull { it.id == state.mediaGroupId }?.let { " · ${it.name}" } ?: ""),
            onBack = if (embedded) null else ({ MoteChrome.closeDetail() }),
            actions = {
                TextButton(onClick = {
                    selecting = !selecting
                    if (!selecting) selectedIds = emptySet()
                }) {
                    Text(if (selecting) "取消" else "多选", color = palette.accent, fontSize = 13.sp)
                }
                MoteIconButton(onClick = { picker.launch("image/*") }, contentDescription = "上传图片") {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(19.dp))
                }
            },
        )
        MoteTextField(
            value = query,
            onValueChange = { query = it },
            label = "搜索媒体",
            modifier = Modifier.padding(horizontal = 16.dp),
            placeholder = "文件名",
        )
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            val allSelected = state.mediaGroupId == null
            GroupChip("全部", allSelected) {
                clearSelection()
                vm.loadMedia(query, null)
            }
            state.mediaGroups.forEach { group ->
                GroupChip(group.name, state.mediaGroupId == group.id) {
                    clearSelection()
                    vm.loadMedia(query, group.id)
                }
            }
            Row(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(palette.raised)
                    .clickable { manageGroups = true }
                    .padding(horizontal = 11.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Settings, contentDescription = null, tint = palette.secondary, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("分组管理", color = palette.secondary, fontSize = 11.5.sp)
            }
        }
        if (selectedIds.isNotEmpty()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(palette.accentSoft)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("已选 ${selectedIds.size} 张", color = palette.accent, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                TextButton(onClick = { moveDialog = true }) { Text("移动", color = palette.accent) }
                TextButton(onClick = { pendingBatchDelete = true }) { Text("删除", color = palette.warning) }
            }
        }
        if (uploading) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = palette.accent)
                Spacer(Modifier.width(8.dp))
                Text("正在上传…", color = palette.secondary, fontSize = 11.sp)
            }
        }
        if (error != null) {
            ErrorCard(error!!, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
        }
        when {
            state.mediaLoading && state.media.isEmpty() -> LoadingCard("正在加载媒体…", Modifier.padding(16.dp))
            state.media.isEmpty() -> EmptyCard(
                "媒体库为空",
                if (state.mediaGroupId != null) "当前分组还没有图片。" else "上传图片后可以在文章和瞬间里使用。",
                Modifier.padding(16.dp),
                action = { MotePrimaryButton("上传图片", { picker.launch("image/*") }) },
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(16.dp, 10.dp, 16.dp, 140.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(state.media.chunked(3), key = { row -> row.joinToString("-") { it.id.toString() } }) { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { item ->
                            val isSelected = item.id in selectedIds
                            Box(
                                Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .then(
                                        if (isSelected) Modifier.border(2.dp, palette.accent, RoundedCornerShape(12.dp)) else Modifier,
                                    )
                                    .clickable {
                                        if (selecting) {
                                            selectedIds = if (isSelected) selectedIds - item.id else selectedIds + item.id
                                        } else {
                                            selected = item
                                        }
                                    },
                            ) {
                                MoteImage(
                                    session = state.session,
                                    path = item.previewPath,
                                    modifier = Modifier.fillMaxSize(),
                                    contentDescription = item.filename,
                                )
                                if (selecting) {
                                    Box(
                                        Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) palette.accent else android.graphics.Color.argb(110, 0, 0, 0).let { Color(it) }),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (isSelected) {
                                            Icon(Icons.Outlined.Check, contentDescription = null, tint = palette.onAccent, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalMotePalette.current
    Text(
        text = label,
        color = if (selected) palette.onAccent else palette.secondary,
        fontSize = 12.sp,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) palette.accent else palette.card)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    )
}

// ---------------------------------------------------------------------------
// 页面
// ---------------------------------------------------------------------------

@Composable
fun PagesScreen(vm: MoteViewModel, state: MoteUiState) {
    val palette = LocalMotePalette.current
    var editing by remember { mutableStateOf<Long?>(null) }
    var creating by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { vm.loadPages() }

    if (creating || editing != null) {
        PageEditorScreen(vm, state, editing, onClose = {
            creating = false
            editing = null
        })
        return
    }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "页面",
            subtitle = "关于、隐私、友链等独立页面",
            onBack = { MoteChrome.closeDetail() },
            actions = {
                MoteIconButton(onClick = { creating = true }, contentDescription = "新建页面") {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(19.dp))
                }
            },
        )
        when {
            state.pagesLoading && state.pages.isEmpty() -> LoadingCard("正在加载页面…", Modifier.padding(16.dp))
            state.pages.isEmpty() -> EmptyCard(
                "还没有页面",
                "创建一个独立页面，并在站点导航里引用。",
                Modifier.padding(16.dp),
                action = { MotePrimaryButton("新建页面", { creating = true }) },
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(16.dp, 6.dp, 16.dp, 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(state.pages, key = { it.id }) { page ->
                    PageRow(page, onClick = { editing = page.id })
                }
            }
        }
    }
}

@Composable
private fun PageRow(page: PageSummary, onClick: () -> Unit) {
    val palette = LocalMotePalette.current
    MoteCard(onClick = onClick, padding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(page.title, color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(2.dp))
                Text("/${page.slug}", color = palette.secondary, fontSize = 11.sp)
            }
            MotePill(statusLabel(page.status), statusTint(page.status, palette))
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "更新于 ${adminDate.format(Date(page.updatedAt * 1000))}",
            color = palette.secondary,
            fontSize = 10.5.sp,
        )
    }
}

@Composable
private fun PageEditorScreen(vm: MoteViewModel, state: MoteUiState, pageId: Long?, onClose: () -> Unit) {
    val palette = LocalMotePalette.current
    var loading by remember { mutableStateOf(pageId != null) }
    var title by rememberSaveable { mutableStateOf("") }
    var slug by rememberSaveable { mutableStateOf("") }
    var content by rememberSaveable { mutableStateOf("") }
    var status by rememberSaveable { mutableStateOf("published") }
    var saving by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(pageId) {
        if (pageId == null) return@LaunchedEffect
        val session = state.session ?: return@LaunchedEffect
        runCatching { MoteApi(session.baseUrl, session.apiKey).page(pageId) }
            .onSuccess {
                title = it.title
                slug = it.slug
                content = it.content
                status = it.status
            }
            .onFailure { error = it.localizedMessage }
        loading = false
    }

    if (showDelete && pageId != null) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("删除页面") },
            text = { Text("删除后无法恢复，确定继续吗？") },
            confirmButton = {
                TextButton(onClick = {
                    showDelete = false
                    vm.deletePage(pageId)
                    onClose()
                }) { Text("删除", color = palette.warning) }
            },
            dismissButton = { TextButton(onClick = { showDelete = false }) { Text("取消") } },
        )
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        ScreenHeader(
            title = if (pageId == null) "新建页面" else "编辑页面",
            subtitle = "Markdown",
            onBack = onClose,
            actions = {
                if (pageId != null) {
                    IconButton(onClick = { showDelete = true }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "删除", tint = palette.warning)
                    }
                }
                TextButton(
                    onClick = {
                        saving = true
                        vm.savePage(
                            PageInput(slug = slug.ifBlank { title.lowercase().replace(" ", "-") }, title = title.trim(), content = content, status = status),
                            pageId,
                        ) {
                            saving = false
                            onClose()
                        }
                    },
                    enabled = title.isNotBlank() && !saving,
                ) { Text(if (saving) "保存中…" else "保存", color = palette.accent) }
            },
        )
        if (loading) {
            LoadingCard("正在读取页面…", Modifier.padding(16.dp))
        } else {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (error != null) ErrorCard(error!!)
                MoteTextField(title, { title = it }, "标题")
                MoteTextField(slug, { slug = it }, "Slug", placeholder = "about")
                MoteTextField(content, { content = it }, "正文", singleLine = false, minLines = 12, maxLines = 30)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("published" to "已发布", "draft" to "草稿").forEach { (value, label) ->
                        val selected = status == value
                        androidx.compose.material3.FilterChip(
                            selected = selected,
                            onClick = { status = value },
                            label = { Text(label, fontSize = 12.sp) },
                            colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.accentSoft,
                                selectedLabelColor = palette.accent,
                                containerColor = palette.card,
                                labelColor = palette.secondary,
                            ),
                        )
                    }
                }
                MotePrimaryButton(
                    text = if (pageId == null) "创建页面" else "保存修改",
                    onClick = {
                        saving = true
                        vm.savePage(
                            PageInput(slug = slug.ifBlank { title.lowercase().replace(" ", "-") }, title = title.trim(), content = content, status = status),
                            pageId,
                        ) {
                            saving = false
                            onClose()
                        }
                    },
                    enabled = title.isNotBlank(),
                    busy = saving,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 导航管理
// ---------------------------------------------------------------------------

@Composable
fun NavScreen(vm: MoteViewModel, state: MoteUiState) {
    val palette = LocalMotePalette.current
    var groupEditor by remember { mutableStateOf<NavGroup?>(null) }
    var creatingGroup by remember { mutableStateOf(false) }
    var itemEditor by remember { mutableStateOf<Pair<Long, NavItem?>?>(null) }
    var deleteTarget by remember { mutableStateOf<Pair<String, Long>?>(null) }

    LaunchedEffect(Unit) { vm.loadNav() }

    if (creatingGroup || groupEditor != null) {
        NavGroupDialog(
            group = groupEditor,
            onDismiss = {
                creatingGroup = false
                groupEditor = null
            },
            onSave = { input ->
                vm.saveNavGroup(input, groupEditor?.id) {
                    creatingGroup = false
                    groupEditor = null
                }
            },
        )
    }
    if (itemEditor != null) {
        val (groupId, item) = itemEditor!!
        NavItemDialog(
            groupId = groupId,
            item = item,
            onDismiss = { itemEditor = null },
            onSave = { input ->
                vm.saveNavItem(input, item?.id) { itemEditor = null }
            },
        )
    }
    if (deleteTarget != null) {
        val (type, id) = deleteTarget!!
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(if (type == "group") "删除分组" else "删除导航项") },
            text = { Text("删除后无法恢复，确定继续吗？") },
            confirmButton = {
                TextButton(onClick = {
                    deleteTarget = null
                    if (type == "group") vm.deleteNavGroup(id) else vm.deleteNavItem(id)
                }) { Text("删除", color = palette.warning) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("取消") } },
        )
    }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "导航",
            subtitle = "站点顶部菜单",
            onBack = { MoteChrome.closeDetail() },
            actions = {
                MoteIconButton(onClick = { creatingGroup = true }, contentDescription = "新建分组") {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(19.dp))
                }
            },
        )
        when {
            state.navLoading && state.navGroups.isEmpty() -> LoadingCard("正在加载导航…", Modifier.padding(16.dp))
            state.navGroups.isEmpty() -> EmptyCard(
                "还没有导航",
                "创建分组，再添加链接。",
                Modifier.padding(16.dp),
                action = { MotePrimaryButton("新建分组", { creatingGroup = true }) },
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(16.dp, 6.dp, 16.dp, 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(state.navGroups.sortedBy { it.sort }, key = { it.id }) { group ->
                    val groupIndex = state.navGroups.sortedBy { it.sort }.indexOfFirst { it.id == group.id }
                    MoteCard(padding = PaddingValues(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(group.name, color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "/${group.slug} · ${group.items.size} 项",
                                    color = palette.secondary,
                                    fontSize = 10.5.sp,
                                )
                            }
                            IconButton(
                                onClick = {
                                    val ordered = state.navGroups.sortedBy { it.sort }.toMutableList()
                                    if (groupIndex > 0) {
                                        val tmp = ordered[groupIndex - 1]
                                        ordered[groupIndex - 1] = ordered[groupIndex]
                                        ordered[groupIndex] = tmp
                                        vm.reorderNav(ordered.map { it.id }, ordered.flatMap { it.items }.map { it.id })
                                    }
                                },
                                modifier = Modifier.size(28.dp),
                                enabled = groupIndex > 0,
                            ) {
                                Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = "上移", tint = palette.secondary, modifier = Modifier.size(17.dp))
                            }
                            IconButton(
                                onClick = {
                                    val ordered = state.navGroups.sortedBy { it.sort }.toMutableList()
                                    if (groupIndex < ordered.lastIndex) {
                                        val tmp = ordered[groupIndex + 1]
                                        ordered[groupIndex + 1] = ordered[groupIndex]
                                        ordered[groupIndex] = tmp
                                        vm.reorderNav(ordered.map { it.id }, ordered.flatMap { it.items }.map { it.id })
                                    }
                                },
                                modifier = Modifier.size(28.dp),
                                enabled = groupIndex < state.navGroups.lastIndex,
                            ) {
                                Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "下移", tint = palette.secondary, modifier = Modifier.size(17.dp))
                            }
                            IconButton(onClick = { groupEditor = group }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Outlined.Edit, contentDescription = "编辑分组", tint = palette.secondary, modifier = Modifier.size(17.dp))
                            }
                            IconButton(onClick = { deleteTarget = "group" to group.id }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "删除分组", tint = palette.warning, modifier = Modifier.size(17.dp))
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        group.items.sortedBy { it.sort }.forEach { item ->
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Outlined.Link, contentDescription = null, tint = palette.secondary, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(7.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(item.name, color = palette.text, fontSize = 13.sp)
                                    Text(item.url, color = palette.secondary, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = { itemEditor = group.id to item }, modifier = Modifier.size(26.dp)) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "编辑", tint = palette.secondary, modifier = Modifier.size(14.dp))
                                }
                                IconButton(onClick = { deleteTarget = "item" to item.id }, modifier = Modifier.size(26.dp)) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "删除", tint = palette.warning, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                        TextButton(onClick = { itemEditor = group.id to null }) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(15.dp), tint = palette.accent)
                            Spacer(Modifier.width(4.dp))
                            Text("添加导航项", color = palette.accent, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NavGroupDialog(group: NavGroup?, onDismiss: () -> Unit, onSave: (NavGroupInput) -> Unit) {
    var name by rememberSaveable { mutableStateOf(group?.name.orEmpty()) }
    var slug by rememberSaveable { mutableStateOf(group?.slug.orEmpty()) }
    var description by rememberSaveable { mutableStateOf(group?.description.orEmpty()) }
    var sort by rememberSaveable { mutableStateOf((group?.sort ?: 0).toString()) }
    var collapsed by rememberSaveable { mutableStateOf(group?.collapsed ?: false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (group == null) "新建分组" else "编辑分组") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MoteTextField(name, { name = it }, "名称")
                MoteTextField(slug, { slug = it }, "Slug")
                MoteTextField(description, { description = it }, "描述", singleLine = false, minLines = 2, maxLines = 3)
                MoteTextField(sort, { sort = it.filter(Char::isDigit) }, "排序", keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("默认折叠", color = LocalMotePalette.current.text, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Switch(checked = collapsed, onCheckedChange = { collapsed = it })
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        NavGroupInput(
                            name = name.trim(),
                            slug = slug.trim(),
                            description = description.trim(),
                            sort = sort.toIntOrNull() ?: 0,
                            collapsed = collapsed,
                        )
                    )
                },
                enabled = name.isNotBlank(),
            ) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun NavItemDialog(groupId: Long, item: NavItem?, onDismiss: () -> Unit, onSave: (NavItemInput) -> Unit) {
    var name by rememberSaveable { mutableStateOf(item?.name.orEmpty()) }
    var url by rememberSaveable { mutableStateOf(item?.url.orEmpty()) }
    var icon by rememberSaveable { mutableStateOf(item?.icon.orEmpty()) }
    var description by rememberSaveable { mutableStateOf(item?.description.orEmpty()) }
    var sort by rememberSaveable { mutableStateOf((item?.sort ?: 0).toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (item == null) "添加导航项" else "编辑导航项") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MoteTextField(name, { name = it }, "名称")
                MoteTextField(url, { url = it }, "链接")
                MoteTextField(icon, { icon = it }, "图标", placeholder = "可选，emoji 或图标名")
                MoteTextField(description, { description = it }, "描述", singleLine = false, minLines = 2, maxLines = 3)
                MoteTextField(sort, { sort = it.filter(Char::isDigit) }, "排序", keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        NavItemInput(
                            groupId = groupId,
                            name = name.trim(),
                            url = url.trim(),
                            icon = icon.trim(),
                            description = description.trim(),
                            sort = sort.toIntOrNull() ?: 0,
                        )
                    )
                },
                enabled = name.isNotBlank() && url.isNotBlank(),
            ) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

// ---------------------------------------------------------------------------
// 站点信息 / 关于
// ---------------------------------------------------------------------------

@Composable
fun SiteSettingsScreen(vm: MoteViewModel, state: MoteUiState) {
    val palette = LocalMotePalette.current
    val context = LocalContext.current
    val mode by MoteAppearance.mode.collectAsStateWithLifecycle()
    var showUnbind by remember { mutableStateOf(false) }

    if (showUnbind) {
        AlertDialog(
            onDismissRequest = { showUnbind = false },
            title = { Text("解除绑定") },
            text = { Text("解除后需要重新扫描二维码或输入 API Key 才能访问站点。") },
            confirmButton = {
                TextButton(onClick = {
                    showUnbind = false
                    vm.unbind()
                    MoteChrome.closeDetail()
                }) { Text("解除绑定", color = palette.warning) }
            },
            dismissButton = { TextButton(onClick = { showUnbind = false }) { Text("取消") } },
        )
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            ScreenHeader(
                title = "站点信息",
                subtitle = state.site?.siteUrl,
                onBack = { MoteChrome.closeDetail() },
            )
        }
        item {
            MoteCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(state.site?.title ?: "StarSpace", color = palette.text, fontFamily = MoteDisplay, fontSize = 24.sp, fontWeight = FontWeight.Normal)
                    if (!state.site?.description.isNullOrBlank()) {
                        Text(state.site?.description.orEmpty(), color = palette.secondary, fontSize = 12.5.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Public, contentDescription = null, tint = palette.secondary, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(state.site?.siteUrl.orEmpty(), color = palette.accent, fontSize = 12.sp, modifier = Modifier.clickable {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(state.site?.siteUrl)))
                            }
                        })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MotePill(if (state.connected) "已连接" else "未连接", if (state.connected) palette.success else palette.warning)
                        if (state.privateOn) MotePill("私密模式", palette.warning)
                        MotePill(state.version ?: "—", palette.secondary)
                    }
                }
            }
        }
        item {
            MoteCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionLabel("连接")
                    InfoRow("API 地址", state.session?.baseUrl.orEmpty())
                    InfoRow("权限", "写入")
                    InfoRow("上次同步", state.lastSyncedAt?.let { adminDate.format(Date(it * 1000)) } ?: "从未")
                    MoteSecondaryButton("立即同步", { vm.refreshAll() }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
        item {
            MoteCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SectionLabel("外观")
                    Text("跟随系统 / 浅色 / 深色", color = palette.secondary, fontSize = 11.sp)
                    ThemeMode.entries.forEach { option ->
                        Row(
                            Modifier.fillMaxWidth().clickable { MoteAppearance.set(option) }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                when (option) {
                                    ThemeMode.System -> "跟随系统"
                                    ThemeMode.Light -> "浅色"
                                    ThemeMode.Dark -> "深色"
                                },
                                color = palette.text,
                                fontSize = 14.sp,
                                modifier = Modifier.weight(1f),
                            )
                            if (mode == option) {
                                MotePill("当前", palette.accent)
                            }
                        }
                    }
                }
            }
        }
        item {
            MoteCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel("数据")
                    InfoRow("文章", "${state.stats.posts} 已发布 · ${state.stats.drafts} 草稿")
                    InfoRow("瞬间", "${state.stats.moments}")
                    InfoRow("媒体", "${state.stats.media}")
                    InfoRow("待审核评论", "${state.stats.commentsPending}")
                }
            }
        }
        item {
            MoteCard(
                modifier = Modifier.padding(horizontal = 16.dp),
                onClick = { showUnbind = true },
            ) {
                Text("解除绑定", color = palette.warning, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    val palette = LocalMotePalette.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = palette.secondary, fontSize = 12.sp)
        Spacer(Modifier.weight(1f))
        Text(
            value,
            color = palette.text,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private sealed interface AboutUpdateState {
    data object Checking : AboutUpdateState
    data object UpToDate : AboutUpdateState
    data class Available(val tag: String) : AboutUpdateState
    data object Failed : AboutUpdateState
}

@Composable
fun AboutScreen() {
    val palette = LocalMotePalette.current
    val context = LocalContext.current
    var updateState by remember { mutableStateOf<AboutUpdateState>(AboutUpdateState.Checking) }
    var release by remember { mutableStateOf<AppRelease?>(null) }
    var checkKey by remember { mutableStateOf(0) }

    LaunchedEffect(checkKey) {
        updateState = AboutUpdateState.Checking
        runCatching { fetchLatestAppRelease() }
            .onSuccess { latest ->
                release = latest
                updateState = if (isDifferentAppVersion(BuildConfig.VERSION_NAME, latest.tagName)) {
                    AboutUpdateState.Available(latest.tagName)
                } else {
                    AboutUpdateState.UpToDate
                }
            }
            .onFailure {
                release = null
                updateState = AboutUpdateState.Failed
            }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            ScreenHeader(
                title = "关于",
                onBack = { MoteChrome.closeDetail() },
            )
        }
        item {
            MoteCard(
                modifier = Modifier.padding(horizontal = 16.dp),
                padding = PaddingValues(0.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Outlined.Info,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "Mote",
                        color = palette.text,
                        fontFamily = MoteDisplay,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                    )
                    Text("Android", color = palette.secondary, fontSize = 13.sp)
                }
                AboutDivider()
                AboutRow("当前版本") {
                    Text(BuildConfig.VERSION_NAME, color = palette.text, fontSize = 13.sp)
                }
                AboutDivider()
                AboutRow("版本检测") {
                    when (val current = updateState) {
                        AboutUpdateState.Checking -> Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(12.dp),
                                strokeWidth = 1.5.dp,
                                color = palette.secondary,
                            )
                            Text("正在检查…", color = palette.secondary, fontSize = 13.sp)
                        }
                        AboutUpdateState.UpToDate -> Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = palette.success,
                                modifier = Modifier.size(15.dp),
                            )
                            Text("已是最新版本", color = palette.success, fontSize = 13.sp)
                        }
                        is AboutUpdateState.Available -> Text(
                            "发现新版本",
                            color = palette.accent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        AboutUpdateState.Failed -> Text(
                            "检查失败，点击重试",
                            color = palette.accent,
                            fontSize = 13.sp,
                            modifier = Modifier.clickable { checkKey += 1 },
                        )
                    }
                }
                if (updateState is AboutUpdateState.Available) {
                    AboutDivider()
                    val tag = (updateState as AboutUpdateState.Available).tag
                    val downloadUrl = release?.apkUrl ?: release?.htmlUrl
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable(enabled = downloadUrl != null) {
                                downloadUrl?.let { url ->
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Outlined.Download,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            if (release?.apkUrl != null) "下载新版本 $tag" else "前往 GitHub 下载新版本 $tag",
                            color = palette.accent,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
                AboutDivider()
                Row(
                    Modifier.fillMaxWidth()
                        .clickable {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/usxs/mote-app"))
                            )
                        }
                        .padding(horizontal = 16.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Outlined.Link,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "GitHub 仓库",
                        color = palette.text,
                        fontSize = 13.5.sp,
                        modifier = Modifier.weight(1f),
                    )
                    Text("usxs/mote-app", color = palette.secondary, fontSize = 12.sp)
                    Spacer(Modifier.width(5.dp))
                    Icon(
                        Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = null,
                        tint = palette.secondary,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutRow(label: String, trailing: @Composable () -> Unit) {
    val palette = LocalMotePalette.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = palette.secondary, fontSize = 13.sp, modifier = Modifier.weight(1f))
        trailing()
    }
}

@Composable
private fun AboutDivider() {
    HorizontalDivider(
        color = LocalMotePalette.current.separator,
        modifier = Modifier.padding(horizontal = 16.dp),
    )
}
