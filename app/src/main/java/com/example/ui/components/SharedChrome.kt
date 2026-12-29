package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.CampusPurple
import com.example.ui.theme.CampusPurpleDark
import com.example.ui.theme.CampusPurpleLight
import com.example.ui.theme.LocalCampusColors
import java.util.concurrent.TimeUnit

enum class CampusRoute(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    DASHBOARD("dashboard", "Dashboard", Icons.Rounded.Home, Icons.Outlined.Home),
    PDF_QA("pdf_qa", "PDF Q&A", Icons.Rounded.Description, Icons.Outlined.Description),
    PYTHON_TUTOR("python_tutor", "Python Tutor", Icons.Rounded.Code, Icons.Outlined.Code),
    STUDY_PLANNER("study_planner", "Study Planner", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    NOTES_GENERATOR("notes_generator", "Notes Generator", Icons.AutoMirrored.Rounded.MenuBook, Icons.AutoMirrored.Outlined.MenuBook),
    AI_STUDIO("ai_studio", "AI Studio", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    CAMPUS_ASSISTANT("campus_assistant", "Campus Assistant", Icons.Rounded.SupportAgent, Icons.Outlined.SupportAgent),
    SETTINGS("settings", "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings),
}

val PurpleGradientBrush: Brush
    @Composable get() = Brush.horizontalGradient(
        listOf(CampusPurpleLight, CampusPurple, CampusPurpleDark)
    )

fun copyTextWithFeedback(context: Context, text: String, label: String = "studyMitraAi") {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
}

@Composable
fun CampusCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val extra = LocalCampusColors.current
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, extra.cardBorder),
            shadowElevation = if (extra.isDark) 0.dp else 1.5.dp,
            content = content,
        )
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, extra.cardBorder),
            shadowElevation = if (extra.isDark) 0.dp else 1.5.dp,
            content = content,
        )
    }
}

@Composable
fun SidebarContent(
    currentRoute: CampusRoute,
    onNavigate: (CampusRoute) -> Unit,
    onOpenMemory: () -> Unit,
    memoryCount: Int,
    activeModelLabel: String,
    modifier: Modifier = Modifier,
) {
    val extra = LocalCampusColors.current
    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(248.dp)
            .background(extra.sidebar)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 20.dp),
    ) {
        // Brand Wordmark (exact screenshot header)
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Text(
                text = "studyMitraAi",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "AI-Powered Study Assistant",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(18.dp))

        // Exact 7-item screenshot navigation list
        CampusRoute.entries.forEach { dest ->
            val selected = currentRoute == dest
            val bgModifier = if (selected) {
                Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(PurpleGradientBrush)
            } else {
                Modifier.clip(RoundedCornerShape(12.dp))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .then(bgModifier)
                    .clickable { onNavigate(dest) }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("nav_${dest.route}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = dest.label,
                    tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = dest.label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = if (selected) Color.White else MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(Modifier.weight(1f, fill = true))
        Spacer(Modifier.height(20.dp))

        // Bottom Cap Card (mirrors screenshot layout, wired to real Memory & AI Hub!)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, extra.cardBorder, RoundedCornerShape(18.dp)),
            shape = RoundedCornerShape(18.dp),
            color = extra.capCardBg,
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val preview = if (LocalInspectionMode.current) painterResource(R.drawable.img_sidebar_cap) else null
                AsyncImage(
                    model = R.drawable.img_sidebar_cap,
                    contentDescription = "Graduation cap illustration",
                    placeholder = preview,
                    error = preview,
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Crop,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Smart Memory & AI",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "$memoryCount saved facts • ${activeModelLabel.substringAfterLast("/").take(18)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(PurpleGradientBrush)
                        .clickable { onOpenMemory() }
                        .testTag("sidebar_open_memory"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Open Memory Hub",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
fun CampusTopBar(
    showMenuButton: Boolean,
    onMenuClick: () -> Unit,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    userName: String,
    photoUrl: String,
    notificationCount: Int,
    onNotificationClick: () -> Unit,
    onOpenMemory: () -> Unit,
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit,
) {
    val extra = LocalCampusColors.current
    var profileMenuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (showMenuButton) {
            IconButton(
                onClick = onMenuClick,
                modifier = Modifier.testTag("menu_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Menu,
                    contentDescription = "Open menu",
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
        }

        // Global Search Pill (exact screenshot copy)
        Surface(
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .border(1.dp, extra.cardBorder, RoundedCornerShape(14.dp)),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            TextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = {
                    Text(
                        text = "Search anything (notes, topics, PDFs...)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search", modifier = Modifier.size(18.dp))
                        }
                    }
                },
                singleLine = true,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
                textStyle = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // Notifications Bell
        Box {
            IconButton(
                onClick = onNotificationClick,
                modifier = Modifier.testTag("notifications_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = "Notifications",
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            if (notificationCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 10.dp, end = 10.dp)
                        .size(8.dp)
                        .background(Color(0xFFEF4444), CircleShape)
                )
            }
        }

        // Student Avatar + Dropdown
        Box {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { profileMenuExpanded = true }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("profile_menu_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                UserAvatarCircle(displayName = userName, photoUrl = photoUrl, size = 36.dp)
                if (!showMenuButton) {
                    Column {
                        Text(
                            text = userName.substringBefore(" "),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                        )
                        Text(
                            text = "Student",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Account menu",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
            DropdownMenu(
                expanded = profileMenuExpanded,
                onDismissRequest = { profileMenuExpanded = false },
            ) {
                DropdownMenuItem(
                    text = { Text("My Memory") },
                    onClick = { profileMenuExpanded = false; onOpenMemory() },
                )
                DropdownMenuItem(
                    text = { Text("Settings & AI Engine") },
                    onClick = { profileMenuExpanded = false; onOpenSettings() },
                )
                DropdownMenuItem(
                    text = { Text("Sign Out", color = MaterialTheme.colorScheme.error) },
                    onClick = { profileMenuExpanded = false; onSignOut() },
                )
            }
        }
    }
}

@Composable
fun UserAvatarCircle(
    displayName: String,
    photoUrl: String,
    size: Dp = 36.dp,
) {
    if (photoUrl.isNotBlank()) {
        AsyncImage(
            model = photoUrl,
            contentDescription = "$displayName avatar",
            modifier = Modifier
                .size(size)
                .clip(CircleShape),
            contentScale = ContentScale.Crop,
        )
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(PurpleGradientBrush),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = displayName.firstOrNull()?.uppercase() ?: "S",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
            )
        }
    }
}

@Composable
fun VoiceConversationDialog(
    isListening: Boolean,
    isSpeaking: Boolean,
    isSynthesizing: Boolean = false,
    activeVoiceLabel: String = "",
    partialTranscript: String,
    rmsLevel: Float,
    voiceError: String?,
    localeTag: String,
    onToggleLocale: (String) -> Unit,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onStopSpeaking: () -> Unit,
    onDismiss: () -> Unit,
) {
    val infinite = rememberInfiniteTransition(label = "voice_pulse")
    val pulse by infinite.animateFloat(
        initialValue = 0.6f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "pulse",
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Voice AI Mode",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close voice mode")
                    }
                }
                Spacer(Modifier.height(10.dp))

                // Language selector pills
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("en-IN" to "English / Hinglish", "hi-IN" to "Hindi", "en-US" to "US English").forEach { (tag, lbl) ->
                        val active = localeTag == tag
                        Surface(
                            onClick = { onToggleLocale(tag) },
                            shape = RoundedCornerShape(20.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))

                // Animated Waveform Visualizer
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.height(64.dp),
                ) {
                    listOf(0.4f, 0.8f, 1.0f, 0.7f, 0.5f, 0.9f, 0.4f).forEachIndexed { idx, factor ->
                        val activeScale = when {
                            isListening -> (0.25f + rmsLevel * factor).coerceIn(0.2f, 1f)
                            isSpeaking -> (0.3f + pulse * factor * 0.6f).coerceIn(0.2f, 1f)
                            else -> 0.18f
                        }
                        Box(
                            modifier = Modifier
                                .width(8.dp)
                                .height((58 * activeScale).dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (isSpeaking) Color(0xFF3B82F6) else CampusPurple
                                )
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text(
                    text = when {
                        isListening -> if (partialTranscript.isNotBlank()) partialTranscript else "Listening… speak your question"
                        isSynthesizing -> "Preparing human voice…"
                        isSpeaking -> if (activeVoiceLabel.isNotBlank()) "$activeVoiceLabel • tap Stop to interrupt" else "Speaking reply… tap stop to interrupt"
                        !voiceError.isNullOrBlank() -> voiceError
                        else -> "Tap microphone to talk with studyMitraAi"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(22.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (isSpeaking || isSynthesizing) {
                        Button(
                            onClick = onStopSpeaking,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        ) {
                            Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Stop Audio")
                        }
                    }
                    Button(
                        onClick = { if (isListening) onStopListening() else onStartListening() },
                        colors = ButtonDefaults.buttonColors(containerColor = CampusPurple),
                    ) {
                        Icon(
                            imageVector = if (isListening) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (isListening) "Listening…" else "Speak Now")
                    }
                }
            }
        }
    }
}

fun formatRelativeTime(timestampMillis: Long?): String {
    if (timestampMillis == null || timestampMillis <= 0L) return "Just now"
    val diffMs = (System.currentTimeMillis() - timestampMillis).coerceAtLeast(0L)
    val mins = TimeUnit.MILLISECONDS.toMinutes(diffMs)
    val hours = TimeUnit.MILLISECONDS.toHours(diffMs)
    val days = TimeUnit.MILLISECONDS.toDays(diffMs)
    return when {
        mins < 2 -> "Just now"
        mins < 60 -> "$mins min ago"
        hours < 24 -> "$hours hour${if (hours == 1L) "" else "s"} ago"
        days == 1L -> "Yesterday"
        else -> "$days days ago"
    }
}

fun formatBytes(bytes: Long): String = when {
    bytes <= 0L -> "PDF"
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "${bytes / 1024} KB"
    else -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
}
