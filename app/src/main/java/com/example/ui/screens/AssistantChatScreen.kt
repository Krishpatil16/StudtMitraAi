package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.core.CampusPersonas
import com.example.core.ChatMessage
import com.example.core.Conversation
import com.example.ui.components.CampusCard
import com.example.ui.components.PurpleGradientBrush
import com.example.ui.components.UserAvatarCircle
import com.example.ui.theme.BadgeLavenderBg
import com.example.ui.theme.CampusPurple
import com.example.ui.theme.LocalCampusColors

@Composable
fun AssistantChatScreen(
    userName: String,
    photoUrl: String,
    selectedPersonaId: String,
    isPythonTutorMode: Boolean,
    conversations: List<Conversation>,
    activeConversationId: String?,
    messages: List<ChatMessage>,
    isStreaming: Boolean,
    streamingText: String,
    fallbackNotice: String?,
    onSelectPersona: (String) -> Unit,
    onSelectConversation: (String?) -> Unit,
    onNewChat: (String) -> Unit,
    onRenameConversation: (String, String) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onClearConversation: () -> Unit,
    onExportConversation: (String) -> String,
    onSendMessage: (String, String) -> Unit,
    onStopStreaming: () -> Unit,
    onRegenerate: () -> Unit,
    onEditUserMessage: (ChatMessage, String) -> Unit,
    onFeedback: (String, String) -> Unit,
    memoryCount: Int = 0,
    speakingKey: String? = null,
    isSynthesizingVoice: Boolean = false,
    onSpeak: (String, String) -> Unit,
    onStopSpeaking: () -> Unit = {},
    onOpenVoice: () -> Unit,
    onOpenMemory: () -> Unit,
    onOpenStudio: () -> Unit = {},
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val extra = LocalCampusColors.current
    val persona = CampusPersonas.byId(if (isPythonTutorMode) "python_tutor" else selectedPersonaId)

    var input by remember { mutableStateOf("") }
    var showHistory by remember { mutableStateOf(false) }
    var editingMsg by remember { mutableStateOf<ChatMessage?>(null) }
    var editBuffer by remember { mutableStateOf("") }
    var renamingConv by remember { mutableStateOf<Conversation?>(null) }
    var renameBuffer by remember { mutableStateOf("") }
    var historyQuery by remember { mutableStateOf("") }

    val listState = rememberLazyListState()
    LaunchedEffect(messages.size, streamingText.length) {
        if (messages.isNotEmpty() || streamingText.isNotEmpty()) {
            listState.animateScrollToItem((messages.size + 1).coerceAtLeast(0))
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header Bar with Persona Switcher + History/New/Memory/Export controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(persona.iconBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isPythonTutorMode) Icons.Rounded.Code else Icons.Rounded.SupportAgent,
                            contentDescription = null,
                            tint = persona.iconFg,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column {
                        Text(
                            text = persona.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                        )
                        Text(
                            text = persona.shortRole,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onOpenStudio) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = "Open AI Studio", tint = CampusPurple)
                    }
                    IconButton(onClick = onOpenMemory) {
                        Icon(Icons.Rounded.Psychology, contentDescription = "My Memory", tint = CampusPurple)
                    }
                    IconButton(onClick = { showHistory = true }) {
                        Icon(Icons.Rounded.History, contentDescription = "Chat history")
                    }
                    IconButton(onClick = { onNewChat(persona.id) }) {
                        Icon(Icons.Rounded.Add, contentDescription = "New conversation")
                    }
                    if (!activeConversationId.isNullOrBlank()) {
                        IconButton(onClick = {
                            val md = onExportConversation(activeConversationId)
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, md)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Export Conversation"))
                        }) {
                            Icon(Icons.Rounded.Share, contentDescription = "Export chat", modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }

            // All 6 Specialized AI Personas Switcher
            if (!isPythonTutorMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CampusPersonas.all.forEach { p ->
                        val active = p.id == persona.id
                        FilterChip(
                            selected = active,
                            onClick = { onSelectPersona(p.id) },
                            label = { Text(p.name, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BadgeLavenderBg,
                                selectedLabelColor = CampusPurple,
                            ),
                        )
                    }
                }
            }
        }

        // Chat Feed
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (messages.isEmpty() && !isStreaming) {
                item {
                    Spacer(Modifier.height(10.dp))
                    CampusCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = persona.iconFg)
                                Text(
                                    text = "Start with ${persona.name}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                            Text(
                                text = persona.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(4.dp))
                            persona.starterPrompts.forEach { starter ->
                                Surface(
                                    onClick = { onSendMessage(starter, persona.id) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    border = BorderStroke(1.dp, extra.cardBorder),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = starter,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(12.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                if (msg.role == "user") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = {
                                editingMsg = msg
                                editBuffer = msg.content
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit message",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .clip(RoundedCornerShape(18.dp))
                                .background(PurpleGradientBrush)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            Text(
                                text = msg.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        UserAvatarCircle(displayName = userName, photoUrl = photoUrl, size = 32.dp)
                    }
                } else {
                    val badges = buildList {
                        add(CampusPersonas.byId(msg.personaId).name)
                        if (memoryCount > 0) add("Memory Active")
                    }
                    PdfAiResponseCard(
                        content = msg.content,
                        citations = msg.citations,
                        feedback = msg.feedback,
                        modelLabel = msg.modelName,
                        intelligenceBadges = badges,
                        isSpeakingThis = speakingKey == msg.id,
                        isSynthesizingThis = isSynthesizingVoice && speakingKey == msg.id,
                        onCopy = { clipboard.setText(AnnotatedString(msg.content)) },
                        onRegenerate = onRegenerate,
                        onSpeak = { onSpeak(msg.content, msg.id) },
                        onStopSpeaking = onStopSpeaking,
                        onThumbUp = { onFeedback(msg.id, "up") },
                        onThumbDown = { onFeedback(msg.id, "down") },
                    )
                }
            }

            if (isStreaming) {
                item {
                    if (!fallbackNotice.isNullOrBlank()) {
                        Text(
                            text = fallbackNotice,
                            style = MaterialTheme.typography.labelSmall,
                            color = CampusPurple,
                            modifier = Modifier.padding(start = 48.dp, bottom = 4.dp),
                        )
                    }
                    if (streamingText.isNotEmpty()) {
                        PdfAiResponseCard(
                            content = streamingText,
                            citations = emptyList(),
                            feedback = "none",
                            isStreaming = true,
                            onCopy = {},
                            onRegenerate = {},
                            onSpeak = {},
                            onThumbUp = {},
                            onThumbDown = {},
                        )
                    } else {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(Modifier.size(18.dp), CampusPurple, strokeWidth = 2.dp)
                            Text("${persona.name} is thinking…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(10.dp)) }
        }

        // Python Tutor / Coding Assistant Quick-Action Bar
        if (isPythonTutorMode || persona.id == "coding_assistant") {
            val langLabel = if (isPythonTutorMode) "Python" else "code"
            val quickActions = listOf(
                Triple("Debug Error", Icons.Rounded.BugReport, "Debug this $langLabel code, pinpoint the exact error, explain why it happens, and give the fixed runnable code:\n"),
                Triple("Line-by-Line", Icons.Rounded.FormatListNumbered, "Explain this $langLabel code line-by-line in simple student-friendly terms with a dry run:\n"),
                Triple("Optimize", Icons.Rounded.Speed, "Refactor and optimize this $langLabel code with clean best practices plus time & space complexity:\n"),
                Triple("Practice", Icons.Rounded.Quiz, "Give me one bite-sized $langLabel practice problem with input/output example and a hint (don't reveal the full solution yet)."),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                quickActions.forEach { (label, icon, promptPrefix) ->
                    Surface(
                        onClick = {
                            if (label == "Practice") {
                                onSendMessage(promptPrefix, persona.id)
                            } else if (input.isNotBlank()) {
                                val combined = "$promptPrefix\n```\n${input.trim()}\n```"
                                input = ""
                                onSendMessage(combined, persona.id)
                            } else {
                                input = promptPrefix
                            }
                        },
                        enabled = !isStreaming,
                        shape = RoundedCornerShape(12.dp),
                        color = BadgeLavenderBg,
                        border = BorderStroke(1.dp, CampusPurple.copy(alpha = 0.25f)),
                        modifier = Modifier.testTag("python_quick_${label.lowercase().replace(" ", "_").replace("-", "_")}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(icon, contentDescription = label, tint = CampusPurple, modifier = Modifier.size(16.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = CampusPurple,
                            )
                        }
                    }
                }
            }
        } else {
            // Academic Quick-Study Mode Chips
            val academicModes = listOf(
                "10-Mark Answer" to "Write a structured 10-mark university exam answer with intro, headings, bold keywords, ASCII/flow diagram if helpful, and conclusion on: ",
                "ELI10" to "Explain this concept in ultra-simple everyday language like I'm 10 years old using a relatable analogy: ",
                "Viva Q&A" to "Ask me 5 probable university viva questions with crisp 2-line answers on: ",
                "Formula Sheet" to "Give me a crisp formula sheet / key laws table + common exam traps for: ",
                "Compare Table" to "Compare these concepts side-by-side in a clear Markdown table with exam differences: ",
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                academicModes.forEach { (label, prefix) ->
                    Surface(
                        onClick = {
                            if (input.isNotBlank()) {
                                val combined = "$prefix${input.trim()}"
                                input = ""
                                onSendMessage(combined, persona.id)
                            } else {
                                input = prefix
                            }
                        },
                        enabled = !isStreaming,
                        shape = RoundedCornerShape(12.dp),
                        color = BadgeLavenderBg,
                        border = BorderStroke(1.dp, CampusPurple.copy(alpha = 0.25f)),
                        modifier = Modifier.testTag("academic_mode_${label.lowercase().replace(" ", "_").replace("-", "_")}"),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = CampusPurple,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        )
                    }
                }
            }
        }

        // Composer
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .border(1.dp, extra.cardBorder, RoundedCornerShape(16.dp)),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = if (extra.isDark) 0.dp else 2.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = {
                        Text(
                            text = if (isPythonTutorMode) "Paste Python code or ask a concept..." else "Ask ${persona.name} anything...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    },
                    maxLines = 4,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                    ),
                    modifier = Modifier.weight(1f).testTag("chat_input"),
                )
                IconButton(onClick = onOpenVoice) {
                    Icon(Icons.Rounded.Mic, contentDescription = "Voice chat", tint = CampusPurple)
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isStreaming) androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.error) else PurpleGradientBrush)
                        .clickable {
                            if (isStreaming) {
                                onStopStreaming()
                            } else if (input.isNotBlank()) {
                                val text = input.trim()
                                input = ""
                                onSendMessage(text, persona.id)
                            }
                        }
                        .testTag("chat_send_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isStreaming) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.Send,
                        contentDescription = if (isStreaming) "Stop generation" else "Send message",
                        tint = Color.White,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }
    }

    // History Dialog
    if (showHistory) {
        val filtered = conversations.filter {
            historyQuery.isBlank() || it.title.contains(historyQuery, ignoreCase = true) ||
                it.lastMessagePreview.contains(historyQuery, ignoreCase = true)
        }
        Dialog(onDismissRequest = { showHistory = false }) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().height(520.dp),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Conversation History", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        IconButton(onClick = { showHistory = false }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close history")
                        }
                    }
                    OutlinedTextField(
                        value = historyQuery,
                        onValueChange = { historyQuery = it },
                        placeholder = { Text("Search chats...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onNewChat(persona.id); showHistory = false },
                            modifier = Modifier.weight(1f),
                        ) { Text("New Chat") }
                        if (!activeConversationId.isNullOrBlank()) {
                            OutlinedButton(
                                onClick = { onClearConversation(); showHistory = false },
                                modifier = Modifier.weight(1f),
                            ) { Text("Clear Current") }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        items(filtered, key = { it.id }) { conv ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectConversation(conv.id)
                                        showHistory = false
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(conv.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = "${CampusPersonas.byId(conv.personaId).name} • ${conv.lastMessagePreview.take(40)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                                IconButton(onClick = { renamingConv = conv; renameBuffer = conv.title }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Rename", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteConversation(conv.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                                }
                            }
                            HorizontalDivider(color = extra.cardBorder, thickness = 0.6.dp)
                        }
                    }
                }
            }
        }
    }

    // Edit Message Dialog
    editingMsg?.let { msg ->
        AlertDialog(
            onDismissRequest = { editingMsg = null },
            title = { Text("Edit & Resend Message") },
            text = {
                OutlinedTextField(
                    value = editBuffer,
                    onValueChange = { editBuffer = it },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val trimmed = editBuffer.trim()
                    editingMsg = null
                    if (trimmed.isNotBlank()) onEditUserMessage(msg, trimmed)
                }) { Text("Resend") }
            },
            dismissButton = {
                TextButton(onClick = { editingMsg = null }) { Text("Cancel") }
            },
        )
    }

    // Rename Conversation Dialog
    renamingConv?.let { conv ->
        AlertDialog(
            onDismissRequest = { renamingConv = null },
            title = { Text("Rename Conversation") },
            text = {
                OutlinedTextField(
                    value = renameBuffer,
                    onValueChange = { renameBuffer = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val trimmed = renameBuffer.trim()
                    renamingConv = null
                    if (trimmed.isNotBlank()) onRenameConversation(conv.id, trimmed)
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renamingConv = null }) { Text("Cancel") }
            },
        )
    }
}
