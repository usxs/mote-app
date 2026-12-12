package com.usxs.mote.android.ui

import com.usxs.mote.android.BuildConfig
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import com.usxs.mote.android.data.MediaItem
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
fun MediaLibraryScreen(vm: MoteViewModel, state: MoteUiState) {
    val palette = LocalMotePalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val session = state.session
    var query by remember { mutableStateOf("") }
    var uploading by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<MediaItem?>(null) }
    var pendingDelete by remember { mutableStateOf<MediaItem?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { vm.loadMedia() }
    LaunchedEffect(query) {
        kotlinx.coroutines.delay(300)
        vm.loadMedia(query)
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isEmpty() || session == null) return@rememberLauncherForActivityResult
        scope.launch {
            uploading = true
            error = null
            try {
                val api = MoteApi(session.baseUrl, session.apiKey)
                uris.forEach { uri ->
                    val picked = readPickedImage(context, uri) ?: return@forEach
                    api.uploadMedia(picked.bytes, picked.filename, picked.mime)
                }
                vm.loadMedia(query)
            } catch (t: Throwable) {
                error = t.localizedMessage ?: "上传失败"
            } finally {
                uploading = false
            }
        }
    }

    if (selected != null) {
        val item = selected!!
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(item.filename, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MoteImage(
                        session = session,
                        path = item.path,
                        modifier = Modifier.fillMaxWidth().height(220.dp),
                        contentScale = ContentScale.Fit,
                    )
                    Text("${formatSize(item.size)} · ${item.width ?: "?"}×${item.height ?: "?"}", color = palette.secondary, fontSize = 11.sp)
                    Text(item.path, color = palette.secondary, fontSize = 10.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val url = session?.let { mediaUrl(it, item.path) } ?: item.path
                    val markdown = "![${item.filename}]($url)"
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Markdown", markdown))
                    selected = null
                }) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("复制 Markdown")
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        pendingDelete = item
                        selected = null
                    }) { Text("删除", color = palette.warning) }
                    TextButton(onClick = { selected = null }) { Text("关闭") }
                }
            },
        )
    }

    if (pendingDelete != null) {
        val item = pendingDelete!!
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("删除媒体") },
            text = { Text("确定删除 ${item.filename} 吗？引用了它的文章会出现空图。") },
            confirmButton = {
                TextButton(onClick = {
                    pendingDelete = null
                    vm.deleteMedia(item.id)
                }) { Text("删除", color = palette.warning) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("取消") } },
        )
    }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "媒体库",
            subtitle = "${state.media.size} 个文件",
            onBack = { MoteChrome.closeDetail() },
            actions = {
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
                "上传图片后可以在文章和瞬间里使用。",
                Modifier.padding(16.dp),
                action = { MotePrimaryButton("上传图片", { picker.launch("image/*") }) },
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(16.dp, 10.dp, 16.dp, 96.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(state.media.chunked(3), key = { row -> row.joinToString("-") { it.id.toString() } }) { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { item ->
                            Box(Modifier.weight(1f).aspectRatio(1f).clickable { selected = item }) {
                                MoteImage(
                                    session = state.session,
                                    path = item.previewPath,
                                    modifier = Modifier.fillMaxSize(),
                                    contentDescription = item.filename,
                                )
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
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
                    Text(state.site?.title ?: "StarSpace", color = palette.text, fontFamily = com.usxs.mote.android.ui.theme.MoteSerif, fontSize = 24.sp)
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

@Composable
fun AboutScreen() {
    val palette = LocalMotePalette.current
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            ScreenHeader(
                title = "关于",
                subtitle = "Mote for Android",
                onBack = { MoteChrome.closeDetail() },
            )
        }
        item {
            MoteCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Mote", color = palette.text, fontFamily = com.usxs.mote.android.ui.theme.MoteSerif, fontSize = 30.sp)
                    Text("一个安静写字的角落。", color = palette.secondary, fontSize = 13.sp)
                    Text("版本 ${BuildConfig.VERSION_NAME}", color = palette.text, fontSize = 12.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Android 客户端与 iOS 共用同一套站点 API。文章、瞬间、评论、媒体、页面和导航都在这里管理。",
                        color = palette.secondary,
                        fontSize = 12.5.sp,
                        lineHeight = 20.sp,
                    )
                }
            }
        }
        item {
            MoteCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SectionLabel("本版本")
                    Text("· 液态玻璃底栏与深色模式", color = palette.text, fontSize = 12.5.sp)
                    Text("· 正文编辑器与瞬间完整同步 iOS", color = palette.text, fontSize = 12.5.sp)
                    Text("· 页面、导航、媒体库管理", color = palette.text, fontSize = 12.5.sp)
                    Text("· 克制的内容转场动效", color = palette.text, fontSize = 12.5.sp)
                }
            }
        }
    }
}
