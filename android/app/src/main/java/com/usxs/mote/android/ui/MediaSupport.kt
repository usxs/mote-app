package com.usxs.mote.android.ui

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.usxs.mote.android.data.Session
import com.usxs.mote.android.ui.theme.LocalMotePalette

data class PickedImage(
    val bytes: ByteArray,
    val filename: String,
    val mime: String,
)

fun readPickedImage(context: Context, uri: Uri): PickedImage? {
    val resolver = context.contentResolver
    val mime = resolver.getType(uri) ?: "image/jpeg"
    val filename = runCatching {
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull() ?: "image-${System.currentTimeMillis()}.jpg"
    val bytes = runCatching { resolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
        ?: return null
    return PickedImage(bytes, filename, mime)
}

fun mediaUrl(session: Session, path: String?): String? {
    if (path.isNullOrBlank()) return null
    if (path.startsWith("http://") || path.startsWith("https://")) return path
    return session.baseUrl.trimEnd('/') + "/" + path.trimStart('/')
}

@Composable
fun MoteImage(
    session: Session?,
    path: String?,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val palette = LocalMotePalette.current
    val url = session?.let { mediaUrl(it, path) }
    val context = LocalContext.current
    val request = url?.let {
        ImageRequest.Builder(context)
            .data(it)
            .apply {
                if (session != null) {
                    headers(
                        okhttp3.Headers.Builder()
                            .set("X-API-Key", session.apiKey)
                            .build()
                    )
                }
            }
            .crossfade(true)
            .build()
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(palette.imagePlaceholder),
        contentAlignment = Alignment.Center,
    ) {
        if (request == null) {
            Icon(
                Icons.Outlined.BrokenImage,
                contentDescription = contentDescription,
                tint = palette.secondary,
                modifier = Modifier.fillMaxSize(0.32f),
            )
        } else {
            SubcomposeAsyncImage(
                model = request,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize(),
                loading = {
                    Box(Modifier.fillMaxSize().background(palette.imagePlaceholder))
                },
                error = {
                    Icon(
                        Icons.Outlined.BrokenImage,
                        contentDescription = contentDescription,
                        tint = palette.secondary,
                        modifier = Modifier.fillMaxSize(0.32f),
                    )
                },
            )
        }
    }
}

fun statusLabel(status: String): String = when (status) {
    "published" -> "已发布"
    "draft" -> "草稿"
    "pending" -> "待审核"
    "approved" -> "已通过"
    "spam" -> "垃圾"
    else -> status
}

fun statusColor(status: String, accent: Color, warning: Color, secondary: Color, success: Color): Color =
    when (status) {
        "published", "approved" -> success
        "draft" -> secondary
        "pending" -> warning
        "spam" -> Color(0xFFC0392B)
        else -> accent
    }
