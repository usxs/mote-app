package com.usxs.mote.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.usxs.mote.android.MoteUiState
import com.usxs.mote.android.MoteViewModel
import com.usxs.mote.android.data.CommentSummary
import com.usxs.mote.android.data.ContentTarget
import com.usxs.mote.android.data.FriendLink
import com.usxs.mote.android.data.RecycleItem
import com.usxs.mote.android.data.RevisionDetail
import com.usxs.mote.android.data.RevisionSummary
import com.usxs.mote.android.data.formatRelativeDate
import com.usxs.mote.android.ui.theme.LocalMotePalette
import kotlinx.coroutines.delay

@Composable
private fun ReviewChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalMotePalette.current
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, fontSize = 11.5.sp) },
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

// ---------------------------------------------------------------------------
// 审核：评论 + 友链
// ---------------------------------------------------------------------------

@Composable
fun ReviewScreen(vm: MoteViewModel, state: MoteUiState) {
    val palette = LocalMotePalette.current
    var section by rememberSaveable { mutableStateOf("comments") }
    var commentStatus by rememberSaveable { mutableStateOf("pending") }
    var commentTarget by rememberSaveable { mutableStateOf("") }
    var linkStatus by rememberSaveable { mutableStateOf("pending") }

    LaunchedEffect(section) {
        if (section == "links") vm.loadLinks() else vm.loadComments(commentStatus, commentTarget)
    }
    LaunchedEffect(commentStatus, commentTarget) {
        if (section == "comments") vm.loadComments(commentStatus, commentTarget)
    }

    Column(Modifier.fillMaxSize().padding(top = 8.dp)) {
        ScreenHeader(
            title = "审核",
            subtitle = "评论与友链申请集中处理",
            actions = {
                MoteIconButton(onClick = {
                    if (section == "links") vm.loadLinks() else vm.loadComments(commentStatus, commentTarget)
                }, contentDescription = "刷新") {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
                }
            },
        )
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                "comments" to "评论 ${state.stats.commentsPending}",
                "links" to "友链 ${state.linkCounts.pending}",
            ).forEach { (key, label) ->
                val selected = section == key
                Text(
                    label,
                    color = if (selected) palette.onAccent else palette.text,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) palette.accent else palette.card)
                        .clickable { section = key }
                        .padding(vertical = 11.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }

        if (section == "comments") {
            CommentReviewPane(vm, state, commentStatus, commentTarget, onStatus = { commentStatus = it }, onTarget = { commentTarget = it })
        } else {
            LinkReviewPane(vm, state, linkStatus, onStatus = { linkStatus = it })
        }
    }
}

@Composable
private fun CommentReviewPane(
    vm: MoteViewModel,
    state: MoteUiState,
    status: String,
    target: String,
    onStatus: (String) -> Unit,
    onTarget: (String) -> Unit,
) {
    val palette = LocalMotePalette.current
    var replyTo by remember { mutableStateOf<CommentSummary?>(null) }
    var deleteTarget by remember { mutableStateOf<CommentSummary?>(null) }

    Column {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            listOf("pending" to "待审核", "" to "全部", "approved" to "已通过", "rejected" to "已拒绝", "spam" to "垃圾").forEach { (value, label) ->
                ReviewChip(label, status == value) { onStatus(value) }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            SectionLabel("来源", Modifier.align(Alignment.CenterVertically))
            listOf("" to "全部", "post" to "文章", "moment" to "瞬间").forEach { (value, label) ->
                ReviewChip(label, target == value) { onTarget(value) }
            }
        }
        when {
            state.commentsLoading && state.recentComments.isEmpty() -> LoadingCard("正在加载评论…", Modifier.padding(16.dp))
            state.recentComments.isEmpty() -> EmptyCard(
                "暂无评论",
                "当前筛选条件下没有需要处理的评论。",
                Modifier.padding(16.dp),
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 140.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(state.recentComments, key = { it.id }) { comment ->
                    CommentReviewCard(
                        comment = comment,
                        onStatus = { newStatus ->
                            vm.setCommentStatus(comment.id, newStatus)
                        },
                        onReply = { replyTo = comment },
                        onDelete = { deleteTarget = comment },
                    )
                }
            }
        }
    }

    replyTo?.let { comment ->
        var text by remember(comment.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { replyTo = null },
            title = { Text("回复评论") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("回复 ${comment.name}：${comment.content.take(60)}", color = palette.secondary, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    MoteTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = "回复内容",
                        singleLine = false,
                        minLines = 3,
                        maxLines = 5,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = text.isNotBlank(),
                    onClick = {
                        vm.replyToComment(comment.id, text.trim()) {
                            replyTo = null
                            vm.loadComments(status, target)
                        }
                    },
                ) { Text("发送") }
            },
            dismissButton = { TextButton(onClick = { replyTo = null }) { Text("取消") } },
        )
    }

    deleteTarget?.let { comment ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("删除这条评论？") },
            text = { Text("删除后无法恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteComment(comment.id)
                    deleteTarget = null
                }) { Text("删除", color = palette.warning) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("取消") } },
        )
    }
}

@Composable
private fun CommentReviewCard(
    comment: CommentSummary,
    onStatus: (String) -> Unit,
    onReply: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = LocalMotePalette.current
    MoteCard(padding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.accentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Text(comment.name.take(1).ifBlank { "访" }, color = palette.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(comment.name, color = palette.text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${comment.targetLabel} · ${formatRelativeDate(comment.createdAt)}",
                    color = palette.secondary,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            MotePill(commentStatusLabel(comment.status), statusTint(comment.status, palette))
        }
        if (comment.isOwner) {
            Spacer(Modifier.height(6.dp))
            Text("博主", color = palette.accent, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(8.dp))
        Text(comment.content, color = palette.text, fontSize = 13.5.sp, lineHeight = 20.sp, maxLines = 8, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (comment.status != "approved") {
                ActionChip("通过", Icons.Outlined.Check, palette.success) { onStatus("approved") }
            }
            if (comment.status != "rejected") {
                ActionChip("拒绝", Icons.Outlined.Close, palette.secondary) { onStatus("rejected") }
            }
            if (comment.status != "spam") {
                ActionChip("垃圾", Icons.Outlined.Close, palette.warning) { onStatus("spam") }
            }
            ActionChip("回复", Icons.Outlined.ChatBubbleOutline, palette.accent, onReply)
            ActionChip("删除", Icons.Outlined.DeleteOutline, palette.warning, onDelete)
        }
    }
}

@Composable
private fun ActionChip(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, color: Color, onClick: () -> Unit) {
    val palette = LocalMotePalette.current
    Row(
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(palette.raised)
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, color = color, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
    }
}

private fun commentStatusLabel(status: String): String = when (status) {
    "pending" -> "待审核"
    "approved" -> "已通过"
    "rejected" -> "已拒绝"
    "spam" -> "垃圾"
    else -> status
}

@Composable
private fun LinkReviewPane(
    vm: MoteViewModel,
    state: MoteUiState,
    status: String,
    onStatus: (String) -> Unit,
) {
    val palette = LocalMotePalette.current
    var rejectTarget by remember { mutableStateOf<FriendLink?>(null) }
    var deleteTarget by remember { mutableStateOf<FriendLink?>(null) }

    val counts = state.linkCounts
    val chips = listOf(
        "" to "全部 ${counts.all}",
        "pending" to "待审核 ${counts.pending}",
        "approved" to "已通过 ${counts.approved}",
        "rejected" to "已拒绝 ${counts.rejected}",
    )
    Column {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            chips.forEach { (value, label) ->
                ReviewChip(label, status == value) { onStatus(value) }
            }
        }
        val filtered = state.links.filter { status.isBlank() || it.status == status }
        when {
            state.linksLoading && state.links.isEmpty() -> LoadingCard("正在加载友链…", Modifier.padding(16.dp))
            filtered.isEmpty() -> EmptyCard(
                "暂无友链",
                "当前筛选条件下没有友链申请。",
                Modifier.padding(16.dp),
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 140.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filtered, key = { it.id }) { link ->
                    LinkReviewCard(
                        link = link,
                        onApprove = { vm.setLinkStatus(link, "approved") },
                        onReject = { rejectTarget = link },
                        onDelete = { deleteTarget = link },
                    )
                }
            }
        }
    }

    rejectTarget?.let { link ->
        var reason by remember(link.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { rejectTarget = null },
            title = { Text("拒绝友链申请") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${link.name} · ${link.url}", color = palette.secondary, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    MoteTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = "拒绝原因",
                        placeholder = "不符合友链要求",
                        singleLine = false,
                        minLines = 2,
                        maxLines = 4,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.setLinkStatus(link, "rejected", reason.trim().ifBlank { "不符合友链要求" })
                    rejectTarget = null
                }) { Text("拒绝", color = palette.warning) }
            },
            dismissButton = { TextButton(onClick = { rejectTarget = null }) { Text("取消") } },
        )
    }

    deleteTarget?.let { link ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("删除友链？") },
            text = { Text("确定删除 ${link.name} 吗？") },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteLink(link.id)
                    deleteTarget = null
                }) { Text("删除", color = palette.warning) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("取消") } },
        )
    }
}

@Composable
private fun LinkReviewCard(
    link: FriendLink,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = LocalMotePalette.current
    MoteCard(padding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(palette.accentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Link, contentDescription = null, tint = palette.accent, modifier = Modifier.size(17.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(link.name, color = palette.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(link.url, color = palette.accent, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            MotePill(linkStatusLabel(link.status), statusTint(link.status, palette))
        }
        if (link.description.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(link.description, color = palette.text, fontSize = 13.sp, lineHeight = 19.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            buildList {
                add("申请于 ${formatRelativeDate(link.createdAt)}")
                if (link.email.isNotBlank()) add(link.email)
            }.joinToString(" · "),
            color = palette.secondary,
            fontSize = 10.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (link.status != "approved") {
                ActionChip("通过", Icons.Outlined.Check, palette.success, onApprove)
            }
            if (link.status != "rejected") {
                ActionChip("拒绝", Icons.Outlined.Close, palette.secondary, onReject)
            }
            ActionChip("删除", Icons.Outlined.DeleteOutline, palette.warning, onDelete)
        }
    }
}

private fun linkStatusLabel(status: String): String = when (status) {
    "pending" -> "待审核"
    "approved" -> "已通过"
    "rejected" -> "已拒绝"
    else -> status
}

// ---------------------------------------------------------------------------
// 回收站
// ---------------------------------------------------------------------------

private val recycleKey = { kind: String, id: Long -> "$kind:$id" }

@Composable
fun RecycleBinScreen(vm: MoteViewModel, state: MoteUiState) {
    val palette = LocalMotePalette.current
    var kind by rememberSaveable { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var selecting by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var confirmPurge by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { vm.loadRecycle(kind, query) }
    LaunchedEffect(kind, query) {
        delay(280)
        selected = emptySet()
        vm.loadRecycle(kind, query)
    }

    fun targets(keys: Set<String>): List<ContentTarget> = state.recycleItems
        .filter { recycleKey(it.kind, it.id) in keys }
        .map { ContentTarget(it.kind, it.id) }

    val selectedItems = targets(selected)

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "回收站",
            subtitle = if (state.recycleRetentionDays > 0) "保留 ${state.recycleRetentionDays} 天，可恢复或彻底删除" else "已删除的文章、瞬间与页面",
            onBack = { MoteChrome.closeDetail() },
            actions = {
                TextButton(onClick = {
                    selecting = !selecting
                    if (!selecting) selected = emptySet()
                }) {
                    Text(if (selecting) "取消" else "多选", color = palette.accent, fontSize = 13.sp)
                }
            },
        )
        MoteTextField(
            value = query,
            onValueChange = { query = it },
            label = "搜索回收站",
            modifier = Modifier.padding(horizontal = 16.dp),
            placeholder = "标题关键词",
        )
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            listOf("" to "全部", "post" to "文章", "moment" to "瞬间", "page" to "页面").forEach { (value, label) ->
                ReviewChip(label, kind == value) { kind = value }
            }
        }

        if (selectedItems.isNotEmpty()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(palette.accentSoft)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("已选 ${selectedItems.size} 项", color = palette.accent, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                TextButton(onClick = {
                    vm.recycleBulk("restore", selectedItems) {
                        selected = emptySet()
                        selecting = false
                        vm.loadRecycle(kind, query)
                    }
                }) { Text("恢复", color = palette.accent) }
                TextButton(onClick = { confirmPurge = true }) { Text("彻底删除", color = palette.warning) }
            }
        }

        when {
            state.recycleLoading && state.recycleItems.isEmpty() -> LoadingCard("正在读取回收站…", Modifier.padding(16.dp))
            state.recycleItems.isEmpty() -> EmptyCard(
                "回收站为空",
                "删除的文章、瞬间和页面会先进入这里。",
                Modifier.padding(16.dp),
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 140.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                items(state.recycleItems, key = { recycleKey(it.kind, it.id) }) { item ->
                    val key = recycleKey(item.kind, item.id)
                    val isSelected = key in selected
                    RecycleRow(
                        item = item,
                        selecting = selecting,
                        selected = isSelected,
                        onToggle = {
                            selected = if (isSelected) selected - key else selected + key
                        },
                        onRestore = {
                            vm.recycleBulk("restore", listOf(ContentTarget(item.kind, item.id))) {
                                vm.loadRecycle(kind, query)
                            }
                        },
                        onPurge = {
                            vm.recycleBulk("purge", listOf(ContentTarget(item.kind, item.id))) {
                                vm.loadRecycle(kind, query)
                            }
                        },
                    )
                }
            }
        }
    }

    if (confirmPurge) {
        AlertDialog(
            onDismissRequest = { confirmPurge = false },
            title = { Text("彻底删除 ${selectedItems.size} 项？") },
            text = { Text("彻底删除后无法恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    confirmPurge = false
                    vm.recycleBulk("purge", selectedItems) {
                        selected = emptySet()
                        selecting = false
                        vm.loadRecycle(kind, query)
                    }
                }) { Text("彻底删除", color = palette.warning) }
            },
            dismissButton = { TextButton(onClick = { confirmPurge = false }) { Text("取消") } },
        )
    }
}

@Composable
private fun RecycleRow(
    item: RecycleItem,
    selecting: Boolean,
    selected: Boolean,
    onToggle: () -> Unit,
    onRestore: () -> Unit,
    onPurge: () -> Unit,
) {
    val palette = LocalMotePalette.current
    val icon = when (item.kind) {
        "moment" -> Icons.Outlined.ChatBubbleOutline
        "page" -> Icons.Outlined.Description
        else -> Icons.Outlined.Article
    }
    val kindLabel = when (item.kind) {
        "moment" -> "瞬间"
        "page" -> "页面"
        else -> "文章"
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(17.dp))
            .background(if (selected) palette.accentSoft else palette.card)
            .clickable(enabled = selecting, onClick = onToggle)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selecting) {
            Box(
                Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (selected) palette.accent else palette.raised),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) Icon(Icons.Outlined.Check, contentDescription = null, tint = palette.onAccent, modifier = Modifier.size(14.dp))
            }
            Spacer(Modifier.width(10.dp))
        } else {
            Box(
                Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.raised),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = palette.secondary, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(item.title.ifBlank { "未命名" }, color = palette.text, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Text(
                "$kindLabel · 删除于 ${formatRelativeDate(if (item.deletedAt > 0) item.deletedAt else item.updatedAt)}",
                color = palette.secondary,
                fontSize = 10.5.sp,
            )
        }
        if (!selecting) {
            TextButton(onClick = onRestore, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)) {
                Text("恢复", color = palette.accent, fontSize = 12.sp)
            }
            TextButton(onClick = onPurge, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)) {
                Text("删除", color = palette.warning, fontSize = 12.sp)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 文章历史版本
// ---------------------------------------------------------------------------

@Composable
fun PostRevisionsScreen(vm: MoteViewModel, state: MoteUiState, postId: Long) {
    val palette = LocalMotePalette.current
    var preview by remember { mutableStateOf<RevisionDetail?>(null) }
    var previewLoading by remember { mutableStateOf(false) }
    var previewError by remember { mutableStateOf<String?>(null) }
    var confirmRestore by remember { mutableStateOf<RevisionSummary?>(null) }

    LaunchedEffect(postId) { vm.loadPostRevisions(postId) }

    val backToEditor = { MoteChrome.openDetail("post-edit:$postId") }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "历史版本",
            subtitle = "文章 #$postId · 共 ${state.revisions.size} 个版本",
            onBack = backToEditor,
        )
        when {
            state.revisionsLoading && state.revisions.isEmpty() -> LoadingCard("正在读取历史版本…", Modifier.padding(16.dp))
            state.revisions.isEmpty() -> EmptyCard(
                "暂无历史版本",
                "保存文章后会自动保留修改前的版本。",
                Modifier.padding(16.dp),
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(16.dp, 6.dp, 16.dp, 96.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                items(state.revisions, key = { it.id }) { revision ->
                    MoteCard(padding = PaddingValues(14.dp), onClick = {
                        previewLoading = true
                        previewError = null
                        vm.revisionDetail(revision.id, onResult = {
                            previewLoading = false
                            preview = it
                        }, onFailure = {
                            previewLoading = false
                            previewError = it
                        })
                    }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    revision.title.ifBlank { "未命名" },
                                    color = palette.text,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(formatRelativeDate(revision.createdAt), color = palette.secondary, fontSize = 10.5.sp)
                            }
                            MotePill("查看", palette.accent)
                        }
                    }
                }
            }
        }
        if (previewLoading) {
            LoadingCard("正在读取版本内容…", Modifier.padding(horizontal = 16.dp))
        }
        if (previewError != null) {
            ErrorCard(previewError!!, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
        }
    }

    preview?.let { revision ->
        AlertDialog(
            onDismissRequest = { preview = null },
            title = { Text("版本预览", fontSize = 17.sp) },
            text = {
                Column(
                    Modifier.height(360.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(revision.title.ifBlank { "未命名" }, color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text(formatRelativeDate(revision.createdAt), color = palette.secondary, fontSize = 11.sp)
                    if (revision.excerpt.isNotBlank()) {
                        Text(revision.excerpt, color = palette.secondary, fontSize = 12.5.sp, lineHeight = 19.sp)
                    }
                    if (revision.content.isBlank()) {
                        Text("（无正文）", color = palette.secondary, fontSize = 12.5.sp)
                    } else {
                        MoteMarkdown(revision.content, null)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmRestore = RevisionSummary(revision.id, revision.targetType, revision.targetId, revision.title, revision.createdAt)
                    preview = null
                }) { Text("恢复此版本", color = palette.accent) }
            },
            dismissButton = { TextButton(onClick = { preview = null }) { Text("关闭") } },
        )
    }

    confirmRestore?.let { revision ->
        AlertDialog(
            onDismissRequest = { confirmRestore = null },
            title = { Text("恢复到此版本？") },
            text = { Text("当前内容会被该版本覆盖，恢复前的内容仍会保留为历史版本。") },
            confirmButton = {
                TextButton(onClick = {
                    confirmRestore = null
                    vm.restoreRevision(revision.id) { backToEditor() }
                }) { Text("恢复", color = palette.accent) }
            },
            dismissButton = { TextButton(onClick = { confirmRestore = null }) { Text("取消") } },
        )
    }
}

