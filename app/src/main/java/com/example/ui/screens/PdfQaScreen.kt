package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.core.ChatMessage
import com.example.core.PdfDocumentMeta
import com.example.ui.components.CampusCard
import com.example.ui.components.MarkdownTextView
import com.example.ui.components.PurpleGradientBrush
import com.example.ui.components.RealPdfViewerDialog
import com.example.ui.components.UserAvatarCircle
import com.example.ui.components.copyTextWithFeedback
import com.example.ui.components.formatBytes
import java.io.File
import com.example.ui.theme.BadgeLavenderBg
import com.example.ui.theme.BadgeLavenderFg
import com.example.ui.theme.BadgeMintBg
import com.example.ui.theme.BadgeMintFg
import com.example.ui.theme.BadgeRedPdfBg
import com.example.ui.theme.BadgeRedPdfFg
import com.example.ui.theme.CampusPurple
import com.example.ui.theme.LocalCampusColors

@Composable
fun PdfQaScreen(
    userName: String,
    photoUrl: String,
    documents: List<PdfDocumentMeta>,
    selectedDocIds: List<String>,
    messages: List<ChatMessage>,
    isUploading: Boolean,
    uploadStatusText: String,
    isStreaming: Boolean,
    streamingText: String,
    streamingCitations: List<String>,
    fallbackNotice: String?,
    onUploadPdf: (Uri) -> Unit,
    onSelectDoc: (String, Boolean) -> Unit,
    onDeleteDoc: (String) -> Unit,
    onLoadPages: (String) -> List<Pair<Int, String>>,
    onGetLocalPdfFile: (String) -> File? = { null },
    onAskQuestion: (String) -> Unit,
    onRegenerate: () -> Unit,
    onFeedback: (String, String) -> Unit,
    speakingKey: String? = null,
    isSynthesizingVoice: Boolean = false,
    onSpeak: (String, String) -> Unit,
    onStopSpeaking: () -> Unit = {},
    onOpenVoice: () -> Unit,
    onGenerateNotes: (PdfDocumentMeta, String) -> Unit,
    onGenerateMcqs: (PdfDocumentMeta) -> Unit,
) {
    val context = LocalContext.current
    val extra = LocalCampusColors.current
    var input by remember { mutableStateOf("") }
    var multiCompareMode by remember { mutableStateOf(false) }
    var viewerDoc by remember { mutableStateOf<PdfDocumentMeta?>(null) }

    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) onUploadPdf(uri)
    }

    val activeDoc = documents.firstOrNull { it.id in selectedDocIds } ?: documents.firstOrNull()
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, streamingText.length) {
        if (messages.isNotEmpty() || streamingText.isNotEmpty()) {
            listState.animateScrollToItem((messages.size + 1).coerceAtLeast(0))
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 680.dp

        Column(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Header (Exact Fig 5.2)
                item {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(BadgeLavenderBg),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Description, contentDescription = null, tint = BadgeLavenderFg, modifier = Modifier.size(22.dp))
                            }
                            Column {
                                Text(
                                    text = "PDF Q&A",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                )
                                Text(
                                    text = "Upload a PDF and ask questions to get instant, AI-powered answers.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                // Multi-PDF Chips Selector
                if (documents.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            documents.forEach { doc ->
                                val selected = doc.id in selectedDocIds
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectDoc(doc.id, multiCompareMode) },
                                    label = { Text(doc.fileName.substringBeforeLast(".").take(22), maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BadgeLavenderBg,
                                        selectedLabelColor = CampusPurple,
                                    ),
                                )
                            }
                            FilterChip(
                                selected = multiCompareMode,
                                onClick = { multiCompareMode = !multiCompareMode },
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.CompareArrows, null, modifier = Modifier.size(16.dp)) },
                                label = { Text("Compare") },
                            )
                            OutlinedButton(
                                onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add PDF")
                            }
                        }
                    }
                }

                // Processing indicator
                if (isUploading) {
                    item {
                        CampusCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = uploadStatusText.ifBlank { "Processing PDF…" },
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = CampusPurple,
                                )
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)),
                                    color = CampusPurple,
                                    trackColor = BadgeLavenderBg,
                                )
                            }
                        }
                    }
                }

                // Empty State Upload Card
                if (activeDoc == null && !isUploading) {
                    item {
                        CampusCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier.size(60.dp).clip(RoundedCornerShape(16.dp)).background(BadgeRedPdfBg),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.PictureAsPdf, null, tint = BadgeRedPdfFg, modifier = Modifier.size(30.dp))
                                }
                                Text("Upload Lecture Notes or Textbook PDF", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                Text(
                                    "Your files are indexed privately on-device for instant semantic search, page citations, comparison tables, MCQs, and revision notes.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(6.dp))
                                Button(
                                    onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = CampusPurple),
                                    modifier = Modifier.testTag("upload_pdf_button"),
                                ) {
                                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Select PDF Document")
                                }
                            }
                        }
                    }
                }

                // Top Two-Card Row: Active PDF Card + PDF Summary Card (Exact Fig 5.2 & 5.3!)
                if (activeDoc != null) {
                    item {
                        if (isWide) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                ActivePdfCard(
                                    doc = activeDoc,
                                    onView = { viewerDoc = activeDoc },
                                    onReplace = { pdfPicker.launch(arrayOf("application/pdf")) },
                                    onDelete = { onDeleteDoc(activeDoc.id) },
                                    modifier = Modifier.weight(1f),
                                )
                                PdfSummaryCard(
                                    doc = activeDoc,
                                    onGenerateNotes = { onGenerateNotes(activeDoc, "revision_notes") },
                                    onGenerateQuestions = { onGenerateNotes(activeDoc, "important_questions") },
                                    onGenerateMcqs = { onGenerateMcqs(activeDoc) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                ActivePdfCard(
                                    doc = activeDoc,
                                    onView = { viewerDoc = activeDoc },
                                    onReplace = { pdfPicker.launch(arrayOf("application/pdf")) },
                                    onDelete = { onDeleteDoc(activeDoc.id) },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                PdfSummaryCard(
                                    doc = activeDoc,
                                    onGenerateNotes = { onGenerateNotes(activeDoc, "revision_notes") },
                                    onGenerateQuestions = { onGenerateNotes(activeDoc, "important_questions") },
                                    onGenerateMcqs = { onGenerateMcqs(activeDoc) },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }

                // Conversation Messages (Exact Fig 5.2 & Fig 5.3!)
                items(messages, key = { it.id }) { msg ->
                    if (msg.role == "user") {
                        PdfUserBubble(text = msg.content, userName = userName, photoUrl = photoUrl)
                    } else {
                        val badges = buildList {
                            if (msg.citations.isNotEmpty()) add("Grounded • ${msg.citations.size} refs")
                            else add("PDF RAG")
                        }
                        PdfAiResponseCard(
                            content = msg.content,
                            citations = msg.citations,
                            feedback = msg.feedback,
                            modelLabel = msg.modelName,
                            intelligenceBadges = badges,
                            isSpeakingThis = speakingKey == msg.id,
                            isSynthesizingThis = isSynthesizingVoice && speakingKey == msg.id,
                            onCopy = { copyTextWithFeedback(context, msg.content, "PDF answer") },
                            onRegenerate = onRegenerate,
                            onSpeak = { onSpeak(msg.content, msg.id) },
                            onStopSpeaking = onStopSpeaking,
                            onThumbUp = { onFeedback(msg.id, "up") },
                            onThumbDown = { onFeedback(msg.id, "down") },
                        )
                    }
                }

                // Live Streaming Card
                if (isStreaming && (streamingText.isNotEmpty() || fallbackNotice != null)) {
                    item {
                        if (!fallbackNotice.isNullOrBlank()) {
                            Text(
                                text = fallbackNotice,
                                style = MaterialTheme.typography.labelSmall,
                                color = CampusPurple,
                                modifier = Modifier.padding(start = 48.dp, bottom = 4.dp),
                            )
                        }
                        PdfAiResponseCard(
                            content = streamingText.ifBlank { "Searching PDF passages…" },
                            citations = streamingCitations,
                            feedback = "none",
                            isStreaming = true,
                            onCopy = {},
                            onRegenerate = {},
                            onSpeak = {},
                            onThumbUp = {},
                            onThumbDown = {},
                        )
                    }
                } else if (isStreaming) {
                    item {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(Modifier.size(20.dp), CampusPurple, strokeWidth = 2.dp)
                            Text("Reading relevant PDF pages…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                // Suggested starter prompt when PDF ready but no chat yet
                if (activeDoc != null && messages.isEmpty() && !isStreaming) {
                    item {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(
                                "Compare the key concepts in a table",
                                "Explain the main topics simply with page references",
                                "List the most important exam points from this PDF",
                            ).forEach { prompt ->
                                Surface(
                                    onClick = { onAskQuestion(prompt) },
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, extra.cardBorder),
                                ) {
                                    Text(
                                        text = prompt,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CampusPurple,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(10.dp)) }
            }

            // Sticky Bottom Composer (Exact Fig 5.2 & 5.3!)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .border(1.dp, extra.cardBorder, RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = if (extra.isDark) 0.dp else 2.dp,
            ) {
                Row(
                    modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextField(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = {
                            Text(
                                text = "Ask another question about this PDF...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        maxLines = 3,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pdf_question_input"),
                    )
                    IconButton(onClick = onOpenVoice) {
                        Icon(Icons.Rounded.Mic, contentDescription = "Voice input", tint = CampusPurple)
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(PurpleGradientBrush)
                            .clickable(enabled = input.isNotBlank() && !isStreaming && activeDoc != null) {
                                val q = input.trim()
                                input = ""
                                onAskQuestion(q)
                            }
                            .testTag("pdf_send_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send PDF question",
                            tint = Color.White,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
        }
    }

    // Real PdfRenderer Visual Page Viewer Dialog (with Extracted Text fallback)
    viewerDoc?.let { doc ->
        val pages = remember(doc.id) { onLoadPages(doc.id) }
        val localFile = remember(doc.id) { onGetLocalPdfFile(doc.id) }
        RealPdfViewerDialog(
            doc = doc,
            pdfFile = localFile,
            extractedPages = pages,
            onDismiss = { viewerDoc = null },
        )
    }
}

@Composable
private fun ActivePdfCard(
    doc: PdfDocumentMeta,
    onView: () -> Unit,
    onReplace: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CampusCard(modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(BadgeRedPdfBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "PDF",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = BadgeRedPdfFg,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = doc.fileName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "(${formatBytes(doc.fileSizeBytes)}) • ${doc.pageCount} pages",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (doc.status == "ready") {
                    Box(
                        modifier = Modifier.size(26.dp).clip(CircleShape).background(BadgeMintBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Ready", tint = BadgeMintFg, modifier = Modifier.size(16.dp))
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete PDF", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onView,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp), tint = CampusPurple)
                    Spacer(Modifier.width(6.dp))
                    Text("View PDF", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onReplace,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp), tint = CampusPurple)
                    Spacer(Modifier.width(6.dp))
                    Text("Replace", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun PdfSummaryCard(
    doc: PdfDocumentMeta,
    onGenerateNotes: () -> Unit,
    onGenerateQuestions: () -> Unit,
    onGenerateMcqs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CampusCard(modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = CampusPurple, modifier = Modifier.size(18.dp))
                Text(
                    text = "PDF Summary",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
            }
            Text(
                text = doc.summary.ifBlank { "Analyzing uploaded pages to generate a concise summary…" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MiniActionPill("Notes", onGenerateNotes)
                MiniActionPill("Imp Qs", onGenerateQuestions)
                MiniActionPill("MCQs", onGenerateMcqs)
            }
        }
    }
}

@Composable
private fun MiniActionPill(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = BadgeLavenderBg,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = CampusPurple,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        )
    }
}

@Composable
fun PdfUserBubble(
    text: String,
    userName: String,
    photoUrl: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(PurpleGradientBrush)
                .padding(horizontal = 18.dp, vertical = 12.dp),
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = Color.White,
            )
        }
        Spacer(Modifier.width(10.dp))
        UserAvatarCircle(displayName = userName, photoUrl = photoUrl, size = 34.dp)
    }
}

@Composable
fun PdfAiResponseCard(
    content: String,
    citations: List<String>,
    feedback: String,
    isStreaming: Boolean = false,
    modelLabel: String = "",
    intelligenceBadges: List<String> = emptyList(),
    isSpeakingThis: Boolean = false,
    isSynthesizingThis: Boolean = false,
    onCopy: () -> Unit,
    onRegenerate: () -> Unit,
    onSpeak: () -> Unit,
    onStopSpeaking: () -> Unit = {},
    onThumbUp: () -> Unit,
    onThumbDown: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(BadgeLavenderBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.School, contentDescription = "studyMitraAi", tint = CampusPurple, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(8.dp))
        CampusCard(modifier = Modifier.weight(1f)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Visible AI Intelligence Metadata Strip
                if (modelLabel.isNotBlank() || intelligenceBadges.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (modelLabel.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = BadgeMintBg,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, null, tint = BadgeMintFg, modifier = Modifier.size(11.dp))
                                    Text(
                                        text = modelLabel.substringAfterLast("/").take(22),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = BadgeMintFg,
                                    )
                                }
                            }
                        }
                        intelligenceBadges.forEach { badge ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = BadgeLavenderBg,
                            ) {
                                Text(
                                    text = badge,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = CampusPurple,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                }

                MarkdownTextView(markdown = content)

                if (citations.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        citations.forEach { cite ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = BadgeLavenderBg,
                            ) {
                                Text(
                                    text = cite,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = CampusPurple,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }

                if (!isStreaming) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ActionChipButton(Icons.Rounded.ContentCopy, "Copy", onCopy)
                            ActionChipButton(Icons.Rounded.Refresh, "Retry", onRegenerate)
                            if (isSpeakingThis || isSynthesizingThis) {
                                ActionChipButton(
                                    icon = Icons.Rounded.Stop,
                                    label = if (isSynthesizingThis) "Stop…" else "Stop",
                                    onClick = onStopSpeaking,
                                    containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                                    contentColor = MaterialTheme.colorScheme.error,
                                    testTag = "stop_audio_button",
                                )
                            } else {
                                ActionChipButton(
                                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                                    label = "Listen",
                                    onClick = onSpeak,
                                    testTag = "listen_audio_button",
                                )
                            }
                        }
                        Row {
                            IconButton(onClick = onThumbUp) {
                                Icon(
                                    imageVector = if (feedback == "up") Icons.Rounded.ThumbUp else Icons.Outlined.ThumbUp,
                                    contentDescription = "Helpful",
                                    tint = if (feedback == "up") CampusPurple else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(onClick = onThumbDown) {
                                Icon(
                                    imageVector = if (feedback == "down") Icons.Rounded.ThumbDown else Icons.Outlined.ThumbDown,
                                    contentDescription = "Needs improvement",
                                    tint = if (feedback == "down") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionChipButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    testTag: String? = null,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = containerColor,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(15.dp), tint = contentColor)
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = contentColor,
            )
        }
    }
}

