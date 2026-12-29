package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCampusColors

sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data class BulletItem(val marker: String, val text: String, val indent: Int = 0) : MdBlock
    data class Quote(val text: String) : MdBlock
    data class CodeBlock(val language: String, val code: String) : MdBlock
    data class Table(val headers: List<String>, val rows: List<List<String>>) : MdBlock
}

fun parseMarkdownBlocks(markdown: String): List<MdBlock> {
    val lines = markdown.replace("\r\n", "\n").lines()
    val blocks = mutableListOf<MdBlock>()
    var i = 0
    while (i < lines.size) {
        val raw = lines[i]
        val trimmed = raw.trim()

        if (trimmed.isEmpty()) {
            i++
            continue
        }

        // Fenced code block
        if (trimmed.startsWith("```")) {
            val lang = trimmed.removePrefix("```").trim()
            val codeLines = mutableListOf<String>()
            i++
            while (i < lines.size && !lines[i].trim().startsWith("```")) {
                codeLines.add(lines[i])
                i++
            }
            if (i < lines.size) i++
            blocks.add(MdBlock.CodeBlock(lang, codeLines.joinToString("\n")))
            continue
        }

        // GFM Markdown Table (header | ... + separator |---)
        if (trimmed.contains("|") && i + 1 < lines.size && isTableSeparator(lines[i + 1])) {
            val headers = splitTableRow(trimmed)
            i += 2
            val rows = mutableListOf<List<String>>()
            while (i < lines.size && lines[i].trim().contains("|") && lines[i].trim().isNotEmpty()) {
                val r = splitTableRow(lines[i].trim())
                if (r.isNotEmpty()) rows.add(r)
                i++
            }
            blocks.add(MdBlock.Table(headers, rows))
            continue
        }

        // Headings
        val headingMatch = Regex("^(#{1,4})\\s+(.+)$").find(trimmed)
        if (headingMatch != null) {
            blocks.add(MdBlock.Heading(headingMatch.groupValues[1].length, headingMatch.groupValues[2]))
            i++
            continue
        }

        // Blockquote
        if (trimmed.startsWith(">")) {
            blocks.add(MdBlock.Quote(trimmed.removePrefix(">").trim()))
            i++
            continue
        }

        // Numbered list item
        val numMatch = Regex("^(\\s*)(\\d+\\.)\\s+(.+)$").find(raw)
        if (numMatch != null) {
            val indent = (numMatch.groupValues[1].length / 2).coerceAtMost(2)
            blocks.add(MdBlock.BulletItem(numMatch.groupValues[2], numMatch.groupValues[3], indent))
            i++
            continue
        }

        // Bullet list item
        val bulletMatch = Regex("^(\\s*)([-*•])\\s+(.+)$").find(raw)
        if (bulletMatch != null) {
            val indent = (bulletMatch.groupValues[1].length / 2).coerceAtMost(2)
            blocks.add(MdBlock.BulletItem("•", bulletMatch.groupValues[3], indent))
            i++
            continue
        }

        // Paragraph (group consecutive plain lines)
        val para = mutableListOf(trimmed)
        i++
        while (i < lines.size) {
            val next = lines[i].trim()
            if (next.isEmpty() || next.startsWith("```") || next.startsWith("#") ||
                next.startsWith(">") || next.matches(Regex("^(\\d+\\.|[-*•])\\s+.*")) ||
                (next.contains("|") && i + 1 < lines.size && isTableSeparator(lines[i + 1]))
            ) break
            para.add(next)
            i++
        }
        blocks.add(MdBlock.Paragraph(para.joinToString(" ")))
    }
    return blocks
}

private fun isTableSeparator(line: String): Boolean {
    val t = line.trim()
    return t.contains("|") && t.replace("|", "").replace("-", "").replace(":", "").replace(" ", "").isEmpty() && t.contains("-")
}

private fun splitTableRow(line: String): List<String> =
    line.trim().removePrefix("|").removeSuffix("|").split("|").map { it.trim() }

@Composable
fun MarkdownTextView(
    markdown: String,
    modifier: Modifier = Modifier,
) {
    val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val codeBg = if (LocalCampusColors.current.isDark) Color(0xFF1F2A48) else Color(0xFFF0EDFF)

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        blocks.forEach { block ->
            when (block) {
                is MdBlock.Heading -> {
                    val style = when (block.level) {
                        1 -> MaterialTheme.typography.titleLarge
                        2 -> MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        else -> MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = buildInlineMarkdown(block.text, primary, codeBg),
                        style = style,
                        color = onSurface,
                    )
                }

                is MdBlock.Paragraph -> {
                    Text(
                        text = buildInlineMarkdown(block.text, primary, codeBg),
                        style = MaterialTheme.typography.bodyMedium,
                        color = onSurface,
                    )
                }

                is MdBlock.BulletItem -> {
                    Row(
                        modifier = Modifier.padding(start = (block.indent * 16).dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Text(
                            text = block.marker,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (block.marker == "•") onSurface else primary,
                        )
                        Text(
                            text = buildInlineMarkdown(block.text, primary, codeBg),
                            style = MaterialTheme.typography.bodyMedium,
                            color = onSurface,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                is MdBlock.Quote -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(20.dp)
                                .background(primary, RoundedCornerShape(2.dp))
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = buildInlineMarkdown(block.text, primary, codeBg),
                            style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                is MdBlock.CodeBlock -> {
                    SyntaxHighlightedCodeCard(
                        language = block.language.ifBlank { "code" },
                        code = block.code,
                    )
                }

                is MdBlock.Table -> {
                    ComparisonTableCard(headers = block.headers, rows = block.rows)
                }
            }
        }
    }
}

@Composable
private fun ComparisonTableCard(
    headers: List<String>,
    rows: List<List<String>>,
) {
    val extra = LocalCampusColors.current
    val scroll = rememberScrollState()
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, extra.cardBorder, RoundedCornerShape(12.dp)),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.horizontalScroll(scroll)) {
            Row(
                modifier = Modifier
                    .background(extra.tableHeaderBg)
                    .padding(vertical = 10.dp, horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                headers.forEach { h ->
                    Text(
                        text = h.replace("**", ""),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .widthIn(min = 104.dp, max = 210.dp)
                            .padding(end = 12.dp),
                    )
                }
            }
            rows.forEachIndexed { idx, row ->
                HorizontalDivider(color = extra.cardBorder, thickness = 0.8.dp)
                Row(
                    modifier = Modifier
                        .background(
                            if (idx % 2 == 1) extra.tableRowAltBg else MaterialTheme.colorScheme.surface
                        )
                        .padding(vertical = 9.dp, horizontal = 12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    headers.indices.forEach { colIdx ->
                        val cell = row.getOrElse(colIdx) { "" }
                        Text(
                            text = cell.replace("**", ""),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = if (colIdx == 0) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .widthIn(min = 104.dp, max = 210.dp)
                                .padding(end = 12.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SyntaxHighlightedCodeCard(
    language: String,
    code: String,
) {
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(1500L)
            copied = false
        }
    }
    val highlighted = remember(code, language) { highlightCode(code) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF14182B),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1E2440))
                    .padding(start = 14.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = language.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = Color(0xFFB4A5FF),
                )
                IconButton(
                    onClick = {
                        copyTextWithFeedback(context, code, "Code snippet")
                        copied = true
                    },
                ) {
                    Icon(
                        imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = if (copied) "Copied" else "Copy code",
                        tint = if (copied) Color(0xFF4ADE80) else Color(0xFFD0D5EE),
                        modifier = Modifier.height(18.dp),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(14.dp),
            ) {
                Text(
                    text = highlighted,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        lineHeight = 19.sp,
                    ),
                )
            }
        }
    }
}

private fun buildInlineMarkdown(
    text: String,
    accent: Color,
    codeBg: Color,
): AnnotatedString = buildAnnotatedString {
    val regex = Regex("(\\*\\*[^*]+\\*\\*|\\*[^*]+\\*|`[^`]+`|\\[Page\\s+\\d+\\])")
    var lastEnd = 0
    regex.findAll(text).forEach { match ->
        if (match.range.first > lastEnd) append(text.substring(lastEnd, match.range.first))
        val token = match.value
        when {
            token.startsWith("**") && token.endsWith("**") ->
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    append(token.removeSurrounding("**"))
                }
            token.startsWith("*") && token.endsWith("*") ->
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                    append(token.removeSurrounding("*"))
                }
            token.startsWith("`") && token.endsWith("`") ->
                withStyle(
                    SpanStyle(
                        fontFamily = JetBrainsMonoFamily,
                        background = codeBg,
                        color = accent,
                        fontSize = 13.sp,
                    )
                ) {
                    append(" ${token.removeSurrounding("`")} ")
                }
            token.startsWith("[Page") ->
                withStyle(
                    SpanStyle(
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                        background = codeBg,
                        fontSize = 11.5.sp,
                    )
                ) {
                    append(" $token ")
                }
            else -> append(token)
        }
        lastEnd = match.range.last + 1
    }
    if (lastEnd < text.length) append(text.substring(lastEnd))
}

private val CODE_KEYWORDS = setOf(
    "def", "class", "return", "import", "from", "for", "while", "if", "elif", "else",
    "try", "except", "finally", "with", "as", "in", "not", "and", "or", "True", "False", "None",
    "fun", "val", "var", "when", "object", "suspend", "data", "int", "void", "public", "private",
    "SELECT", "FROM", "WHERE", "JOIN", "ON", "GROUP", "BY", "ORDER", "INSERT", "UPDATE", "DELETE",
    "function", "const", "let", "async", "await", "export",
)

private fun highlightCode(code: String): AnnotatedString = buildAnnotatedString {
    val lines = code.lines()
    lines.forEachIndexed { idx, line ->
        val trimmed = line.trimStart()
        if (trimmed.startsWith("#") || trimmed.startsWith("//") || trimmed.startsWith("--")) {
            withStyle(SpanStyle(color = Color(0xFF7A85A8), fontStyle = FontStyle.Italic)) {
                append(line)
            }
        } else {
            val tokenRegex = Regex("(\"[^\"]*\"|'[^']*'|\\b\\d+\\b|\\b[A-Za-z_][A-Za-z0-9_]*\\b)")
            var pos = 0
            tokenRegex.findAll(line).forEach { m ->
                if (m.range.first > pos) {
                    withStyle(SpanStyle(color = Color(0xFFE6E9FA))) {
                        append(line.substring(pos, m.range.first))
                    }
                }
                val tok = m.value
                val color = when {
                    tok.startsWith("\"") || tok.startsWith("'") -> Color(0xFF7EE787)
                    tok.first().isDigit() -> Color(0xFFFFB86C)
                    tok in CODE_KEYWORDS -> Color(0xFFC4A7FF)
                    else -> Color(0xFFE6E9FA)
                }
                withStyle(SpanStyle(color = color)) { append(tok) }
                pos = m.range.last + 1
            }
            if (pos < line.length) {
                withStyle(SpanStyle(color = Color(0xFFE6E9FA))) { append(line.substring(pos)) }
            }
        }
        if (idx < lines.lastIndex) append("\n")
    }
}
