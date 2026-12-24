package com.usxs.mote.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.usxs.mote.android.data.Session
import com.usxs.mote.android.ui.theme.LocalMotePalette
import com.usxs.mote.android.ui.theme.MoteDisplay
import com.usxs.mote.android.ui.theme.MotePalette
import org.commonmark.ext.gfm.strikethrough.Strikethrough
import org.commonmark.ext.gfm.strikethrough.StrikethroughExtension
import org.commonmark.ext.gfm.tables.TableBlock
import org.commonmark.ext.gfm.tables.TableCell
import org.commonmark.ext.gfm.tables.TableHead
import org.commonmark.ext.gfm.tables.TableRow
import org.commonmark.ext.gfm.tables.TablesExtension
import org.commonmark.node.BlockQuote
import org.commonmark.node.BulletList
import org.commonmark.node.Code
import org.commonmark.node.Emphasis
import org.commonmark.node.FencedCodeBlock
import org.commonmark.node.HardLineBreak
import org.commonmark.node.Heading
import org.commonmark.node.HtmlBlock
import org.commonmark.node.HtmlInline
import org.commonmark.node.Image
import org.commonmark.node.IndentedCodeBlock
import org.commonmark.node.Link
import org.commonmark.node.ListItem
import org.commonmark.node.Node
import org.commonmark.node.OrderedList
import org.commonmark.node.Paragraph
import org.commonmark.node.SoftLineBreak
import org.commonmark.node.StrongEmphasis
import org.commonmark.node.Text as MarkdownText
import org.commonmark.node.ThematicBreak
import org.commonmark.parser.Parser

/**
 * A small Compose renderer for the Markdown the Mote editor produces.
 * CommonMark + GFM tables/strikethrough are parsed with the official parser;
 * images use the same authenticated Coil pipeline as the rest of the app.
 */
@Composable
fun MoteMarkdown(
    markdown: String,
    session: Session?,
    modifier: Modifier = Modifier,
) {
    val palette = LocalMotePalette.current
    val parser = remember {
        Parser.builder()
            .extensions(listOf(TablesExtension.create(), StrikethroughExtension.create()))
            .build()
    }
    val document = remember(markdown) { parser.parse(markdown) }
    SelectionContainer {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            RenderBlocks(document, session, palette)
        }
    }
}

@Composable
private fun RenderBlocks(parent: Node, session: Session?, palette: MotePalette) {
    var child = parent.firstChild
    while (child != null) {
        RenderBlock(child, session, palette)
        child = child.next
    }
}

@Composable
private fun RenderBlock(node: Node, session: Session?, palette: MotePalette) {
    when (node) {
        is Heading -> {
            val size = when (node.level) {
                1 -> 25.sp
                2 -> 21.sp
                3 -> 18.sp
                4 -> 16.sp
                else -> 15.sp
            }
            Text(
                text = inlineText(node, palette),
                color = palette.text,
                fontSize = size,
                lineHeight = size * 1.28f,
                fontFamily = MoteDisplay,
                fontWeight = FontWeight.Normal,
                modifier = Modifier.padding(top = if (node.level <= 2) 8.dp else 2.dp),
            )
        }

        is Paragraph -> {
            val onlyImage = node.firstChild is Image && node.firstChild === node.lastChild
            if (onlyImage) {
                val image = node.firstChild as Image
                MoteImage(
                    session = session,
                    path = image.destination,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    contentDescription = image.title ?: "文章图片",
                    contentScale = androidx.compose.ui.layout.ContentScale.FillWidth,
                )
            } else {
                Text(
                    text = inlineText(node, palette),
                    color = palette.text,
                    fontSize = 15.sp,
                    lineHeight = 25.sp,
                )
            }
        }

        is BulletList -> Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            RenderListItems(node, session, palette, ordered = false)
        }

        is OrderedList -> Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            RenderListItems(node, session, palette, ordered = true)
        }

        is BlockQuote -> Row(modifier = Modifier.fillMaxWidth()) {
            Box(
                Modifier
                    .width(3.dp)
                    .heightIn(min = 24.dp)
                    .background(palette.accent, RoundedCornerShape(2.dp))
            )
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                RenderBlocks(node, session, palette)
            }
        }

        is FencedCodeBlock -> CodeBlock(node.literal, palette)
        is IndentedCodeBlock -> CodeBlock(node.literal, palette)

        is ThematicBreak -> HorizontalDivider(color = palette.separator)

        is TableBlock -> MarkdownTable(node, palette)

        is HtmlBlock -> {
            val text = stripHtml(node.literal.orEmpty())
            if (text.isNotBlank()) {
                Text(text, color = palette.text, fontSize = 15.sp, lineHeight = 24.sp)
            }
        }

        is ListItem -> {
            // A ListItem outside a list is unusual, but render its children.
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                RenderBlocks(node, session, palette)
            }
        }

        else -> {
            if (node.firstChild != null) {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    RenderBlocks(node, session, palette)
                }
            } else {
                val literal = (node as? org.commonmark.node.Text)?.literal.orEmpty()
                if (literal.isNotBlank()) {
                    Text(literal, color = palette.text, fontSize = 15.sp, lineHeight = 24.sp)
                }
            }
        }
    }
}

@Composable
private fun RenderListItems(
    list: Node,
    session: Session?,
    palette: MotePalette,
    ordered: Boolean,
) {
    var index = 0
    var child = list.firstChild
    while (child != null) {
        if (child is ListItem) {
            index++
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (ordered) "$index." else "•",
                    color = palette.accent,
                    fontSize = 15.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.width(24.dp),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    RenderBlocks(child, session, palette)
                }
            }
        }
        child = child.next
    }
}

@Composable
private fun CodeBlock(code: String, palette: MotePalette) {
    val scroll = rememberScrollState()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.field)
            .padding(horizontal = 13.dp, vertical = 11.dp)
    ) {
        Text(
            text = code.trimEnd(),
            color = palette.text,
            fontFamily = FontFamily.Monospace,
            fontSize = 12.5.sp,
            lineHeight = 19.sp,
            modifier = Modifier.horizontalScroll(scroll),
        )
    }
}

@Composable
private fun MarkdownTable(table: TableBlock, palette: MotePalette) {
    val headRow = (table.firstChild as? TableHead)?.firstChild as? TableRow
    val bodyRows = generateSequence(headRow?.next ?: table.firstChild) { it.next }
        .filterIsInstance<TableRow>()
        .toList()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(palette.card)
    ) {
        headRow?.let { TableRowView(it.cells(), palette, isHeader = true) }
        bodyRows.forEach { row ->
            HorizontalDivider(color = palette.separator)
            TableRowView(row.cells(), palette, isHeader = false)
        }
    }
}

private fun TableRow.cells(): List<TableCell> =
    generateSequence(firstChild) { it.next }.filterIsInstance<TableCell>().toList()

@Composable
private fun TableRowView(cells: List<TableCell>, palette: MotePalette, isHeader: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isHeader) palette.raised else Color.Transparent)
            .padding(vertical = 9.dp, horizontal = 10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        cells.forEachIndexed { index, cell ->
            if (index > 0) Spacer(Modifier.width(10.dp))
            Text(
                text = inlineText(cell, palette),
                color = palette.text,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                fontWeight = if (isHeader) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

private fun inlineText(parent: Node, palette: MotePalette): AnnotatedString {
    val builder = AnnotatedString.Builder()
    appendInline(builder, parent, palette)
    return builder.toAnnotatedString()
}

private fun appendInline(
    builder: AnnotatedString.Builder,
    parent: Node,
    palette: MotePalette,
) {
    var child = parent.firstChild
    while (child != null) {
        when (child) {
            is MarkdownText -> builder.append(child.literal)

            is Emphasis -> builder.withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                appendInline(builder, child, palette)
            }

            is StrongEmphasis -> builder.withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                appendInline(builder, child, palette)
            }

            is Strikethrough -> builder.withStyle(
                SpanStyle(textDecoration = TextDecoration.LineThrough)
            ) {
                appendInline(builder, child, palette)
            }

            is Code -> builder.withStyle(
                SpanStyle(
                    fontFamily = FontFamily.Monospace,
                    background = palette.raised,
                    fontSize = 13.sp,
                )
            ) {
                builder.append(child.literal)
            }

            is Link -> {
                val link = child
                builder.withLink(
                    LinkAnnotation.Url(
                        url = link.destination,
                        styles = TextLinkStyles(
                            style = SpanStyle(
                                color = palette.accent,
                                textDecoration = TextDecoration.Underline,
                            )
                        ),
                    )
                ) {
                    appendInline(builder, link, palette)
                }
            }

            is Image -> builder.append(child.title ?: "图片")

            is SoftLineBreak -> builder.append(" ")
            is HardLineBreak -> builder.append("\n")

            is HtmlInline -> builder.append(stripHtml(child.literal))

            else -> {
                if (child.firstChild != null) {
                    appendInline(builder, child, palette)
                } else if (child is org.commonmark.node.Text) {
                    builder.append(child.literal)
                }
            }
        }
        child = child.next
    }
}

private fun stripHtml(raw: String): String =
    raw.replace(Regex("<[^>]+>"), "").replace("&nbsp;", " ").trim()
