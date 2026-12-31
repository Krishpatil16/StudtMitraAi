package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.core.AiEngineConfig
import com.example.core.AiModelPresets
import com.example.core.MemoryItem
import com.example.core.RevisionReminderManager
import com.example.core.UserProfile
import com.example.ui.components.CampusCard
import com.example.ui.theme.BadgeLavenderBg
import com.example.ui.theme.BadgeLavenderFg
import com.example.ui.theme.CampusPurple
import com.example.ui.theme.LocalCampusColors

@Composable
fun MemoryHubDialog(
    memories: List<MemoryItem>,
    autoMemoryEnabled: Boolean,
    onToggleAutoMemory: (Boolean) -> Unit,
    onSaveMemory: (String, String, Boolean, String?) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var search by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<MemoryItem?>(null) }
    var showAdd by remember { mutableStateOf(false) }

    val filtered = memories.filter {
        search.isBlank() || it.fact.contains(search, ignoreCase = true) || it.category.contains(search, ignoreCase = true)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth().height(580.dp),
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Psychology, null, tint = CampusPurple)
                        Text("My Memory", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    }
                    IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, "Close memory hub") }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-extract memories", style = MaterialTheme.typography.labelLarge)
                        Text("Isolated privately per Google account", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = autoMemoryEnabled, onCheckedChange = onToggleAutoMemory)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Search memories...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = { showAdd = true },
                        colors = ButtonDefaults.buttonColors(containerColor = CampusPurple),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add memory", modifier = Modifier.size(18.dp))
                    }
                }

                LazyColumn(modifier = Modifier.weight(1f)) {
                    if (filtered.isEmpty()) {
                        item {
                            Text(
                                "No saved memories yet. Share your stream, ongoing projects, or learning preferences in chat — or add one manually.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 24.dp),
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { mem ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Switch(
                                    checked = mem.active,
                                    onCheckedChange = { onSaveMemory(mem.category, mem.fact, it, mem.id) },
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = mem.category.replace("_", " ").uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = CampusPurple,
                                    )
                                    Text(mem.fact, style = MaterialTheme.typography.bodySmall)
                                }
                                IconButton(onClick = { editing = mem }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit memory", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteMemory(mem.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete memory", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                                }
                            }
                            HorizontalDivider(color = LocalCampusColors.current.cardBorder, thickness = 0.6.dp)
                        }
                    }
                }
            }
        }
    }

    if (showAdd || editing != null) {
        val current = editing
        var cat by remember(current) { mutableStateOf(current?.category ?: "preference") }
        var fact by remember(current) { mutableStateOf(current?.fact ?: "") }
        AlertDialog(
            onDismissRequest = { showAdd = false; editing = null },
            title = { Text(if (current == null) "Add Memory" else "Edit Memory") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("background", "project", "goal", "preference").forEach { c ->
                            FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text(c.take(5)) })
                        }
                    }
                    OutlinedTextField(
                        value = fact,
                        onValueChange = { fact = it },
                        label = { Text("Remembered fact") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (fact.isNotBlank()) {
                        onSaveMemory(cat, fact, current?.active ?: true, current?.id)
                    }
                    showAdd = false
                    editing = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAdd = false; editing = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
fun SettingsScreen(
    config: AiEngineConfig,
    profile: UserProfile?,
    memoryCount: Int,
    onUpdateConfig: ((AiEngineConfig) -> AiEngineConfig) -> Unit,
    onUpdateProfile: (String, String, String, String, String, String) -> Unit,
    onOpenMemory: () -> Unit,
    onSignOut: () -> Unit,
    isSpeakingVoice: Boolean = false,
    onTestVoice: (String) -> Unit = {},
    onStopVoice: () -> Unit = {},
) {
    val context = LocalContext.current
    var cloudflareModel by remember(config.cloudflareModel) { mutableStateOf(config.cloudflareModel) }
    var primaryModel by remember(config.primaryGeminiModel) { mutableStateOf(config.primaryGeminiModel) }
    var fallbackModel by remember(config.fallbackGeminiModel) { mutableStateOf(config.fallbackGeminiModel) }
    var openRouterModel by remember(config.openRouterModel) { mutableStateOf(config.openRouterModel) }
    var openRouterKey by remember(config.openRouterApiKey) { mutableStateOf(config.openRouterApiKey) }
    var tempSlider by remember(config.temperature) { mutableFloatStateOf(config.temperature) }
    var summarySlider by remember(config.summaryThreshold) { mutableFloatStateOf(config.summaryThreshold.toFloat()) }
    var ttsRateSlider by remember(config.ttsRate) { mutableFloatStateOf(config.ttsRate) }
    var ttsPitchSlider by remember(config.ttsPitch) { mutableFloatStateOf(config.ttsPitch) }
    var notifHint by remember { mutableStateOf<String?>(null) }
    var aiSaveHint by remember { mutableStateOf<String?>(null) }
    var profileSaveHint by remember { mutableStateOf<String?>(null) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            onUpdateConfig { it.copy(reminderEnabled = true) }
            RevisionReminderManager.scheduleDailyReminder(context, config.reminderHour, config.reminderMinute)
            notifHint = "Daily reminder scheduled!"
        } else {
            onUpdateConfig { it.copy(reminderEnabled = false) }
            notifHint = "Allow notifications in system settings to receive reminders."
        }
    }

    var pName by remember(profile?.displayName) { mutableStateOf(profile?.displayName ?: "") }
    var pStream by remember(profile?.stream) { mutableStateOf(profile?.stream ?: "") }
    var pSemester by remember(profile?.semester) { mutableStateOf(profile?.semester ?: "") }
    var pLang by remember(profile?.preferredLanguage) { mutableStateOf(profile?.preferredLanguage ?: "en") }
    var pLevel by remember(profile?.knowledgeLevel) { mutableStateOf(profile?.knowledgeLevel ?: "intermediate") }
    var pExam by remember(profile?.examFocus) { mutableStateOf(profile?.examFocus ?: "") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(BadgeLavenderBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Settings, null, tint = BadgeLavenderFg, modifier = Modifier.size(22.dp))
            }
            Column {
                Text("Settings", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
                Text("AI providers, theme, memory, voice & academic profile.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // Theme Toggle (Light Screenshot Match default vs Deep Navy Dark)
        CampusCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Deep Navy Dark Mode", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    Text("Switch between bright lavender theme and deep navy.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = config.darkMode,
                    onCheckedChange = { enabled -> onUpdateConfig { it.copy(darkMode = enabled) } },
                    modifier = Modifier.testTag("theme_dark_switch"),
                )
            }
        }

        // Daily Revision Reminders Card (Local AlarmManager + NotificationChannel)
        CampusCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, null, tint = CampusPurple, modifier = Modifier.size(20.dp))
                        Column {
                            Text("Daily Revision Reminder", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text("Local notification nudge for focus & flashcards", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(
                        checked = config.reminderEnabled,
                        onCheckedChange = { enabled ->
                            notifHint = null
                            if (!enabled) {
                                onUpdateConfig { it.copy(reminderEnabled = false) }
                                RevisionReminderManager.cancelDailyReminder(context)
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !RevisionReminderManager.hasNotificationPermission(context)
                            ) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onUpdateConfig { it.copy(reminderEnabled = true) }
                                RevisionReminderManager.scheduleDailyReminder(context, config.reminderHour, config.reminderMinute)
                                notifHint = "Daily reminder scheduled!"
                            }
                        },
                        modifier = Modifier.testTag("daily_reminder_switch"),
                    )
                }

                val timeSlots = listOf(8 to "8:00 AM", 18 to "6:00 PM", 19 to "7:00 PM", 21 to "9:00 PM")
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    timeSlots.forEach { (hour, label) ->
                        FilterChip(
                            selected = config.reminderHour == hour,
                            onClick = {
                                onUpdateConfig { it.copy(reminderHour = hour, reminderMinute = 0) }
                                if (config.reminderEnabled) {
                                    RevisionReminderManager.scheduleDailyReminder(context, hour, 0)
                                    notifHint = "Reminder moved to $label"
                                }
                            },
                            label = { Text(label) },
                        )
                    }
                }

                if (!notifHint.isNullOrBlank()) {
                    Text(notifHint.orEmpty(), style = MaterialTheme.typography.labelSmall, color = CampusPurple)
                }

                OutlinedButton(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !RevisionReminderManager.hasNotificationPermission(context)
                        ) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            RevisionReminderManager.showReminderNotification(context)
                            notifHint = "Test reminder sent!"
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("test_reminder_button"),
                ) {
                    Text("Send Test Reminder")
                }
            }
        }

        // Interchangeable AI Engine Card
        CampusCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Interchangeable AI Engine", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = config.activeProvider == "cloudflare",
                        onClick = { onUpdateConfig { it.copy(activeProvider = "cloudflare") } },
                        label = { Text("Cloudflare AI (Free)") },
                    )
                    FilterChip(
                        selected = config.activeProvider == "gemini",
                        onClick = { onUpdateConfig { it.copy(activeProvider = "gemini") } },
                        label = { Text("Gemini") },
                    )
                    FilterChip(
                        selected = config.activeProvider == "openrouter",
                        onClick = { onUpdateConfig { it.copy(activeProvider = "openrouter") } },
                        label = { Text("OpenRouter (Free)") },
                    )
                }
                OutlinedTextField(cloudflareModel, { cloudflareModel = it }, label = { Text("Cloudflare Workers AI Model ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AiModelPresets.cloudflareFree.forEach { preset ->
                        FilterChip(
                            selected = cloudflareModel.trim() == preset,
                            onClick = {
                                cloudflareModel = preset
                                onUpdateConfig { it.copy(cloudflareModel = preset) }
                                aiSaveHint = "Cloudflare model set to ${preset.substringAfterLast("/")}"
                            },
                            label = { Text(preset.substringAfterLast("/")) },
                        )
                    }
                }
                OutlinedTextField(primaryModel, { primaryModel = it }, label = { Text("Primary Gemini Model ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AiModelPresets.geminiPrimary.forEach { preset ->
                        FilterChip(
                            selected = primaryModel.trim() == preset,
                            onClick = {
                                primaryModel = preset
                                onUpdateConfig { it.copy(primaryGeminiModel = preset) }
                                aiSaveHint = "Primary model set to $preset"
                            },
                            label = { Text(preset) },
                        )
                    }
                }
                OutlinedTextField(fallbackModel, { fallbackModel = it }, label = { Text("Fallback Gemini Model ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AiModelPresets.geminiFallback.forEach { preset ->
                        FilterChip(
                            selected = fallbackModel.trim() == preset,
                            onClick = {
                                fallbackModel = preset
                                onUpdateConfig { it.copy(fallbackGeminiModel = preset) }
                                aiSaveHint = "Fallback model set to $preset"
                            },
                            label = { Text(preset) },
                        )
                    }
                }
                OutlinedTextField(openRouterModel, { openRouterModel = it }, label = { Text("OpenRouter Model ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AiModelPresets.openRouterFree.forEach { preset ->
                        FilterChip(
                            selected = openRouterModel.trim() == preset,
                            onClick = {
                                openRouterModel = preset
                                onUpdateConfig { it.copy(openRouterModel = preset) }
                                aiSaveHint = "OpenRouter model set to ${preset.substringAfterLast("/")}"
                            },
                            label = { Text(preset.substringAfterLast("/").substringBefore(":")) },
                        )
                    }
                }
                OutlinedTextField(
                    value = openRouterKey,
                    onValueChange = { openRouterKey = it },
                    label = { Text("Optional OpenRouter API Key (on-device only)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Temperature: ${"%.2f".format(tempSlider)}", style = MaterialTheme.typography.labelLarge)
                Slider(value = tempSlider, onValueChange = { tempSlider = it }, valueRange = 0f..1.2f)
                Text("Max Output Tokens", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1024, 2048, 4096).forEach { tok ->
                        FilterChip(
                            selected = config.maxOutputTokens == tok,
                            onClick = { onUpdateConfig { it.copy(maxOutputTokens = tok) } },
                            label = { Text("$tok") },
                        )
                    }
                }
                Text("Auto-summarize chat after: ${summarySlider.toInt()} messages", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = summarySlider,
                    onValueChange = { summarySlider = it },
                    valueRange = 8f..28f,
                    onValueChangeFinished = {
                        onUpdateConfig { it.copy(summaryThreshold = summarySlider.toInt()) }
                    },
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Auto-fallback on limits / timeout", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = config.autoFallback, onCheckedChange = { v -> onUpdateConfig { it.copy(autoFallback = v) } })
                }
                if (!aiSaveHint.isNullOrBlank()) {
                    Text(aiSaveHint.orEmpty(), style = MaterialTheme.typography.labelSmall, color = CampusPurple)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            val defaults = AiEngineConfig()
                            cloudflareModel = defaults.cloudflareModel
                            primaryModel = defaults.primaryGeminiModel
                            fallbackModel = defaults.fallbackGeminiModel
                            openRouterModel = defaults.openRouterModel
                            tempSlider = defaults.temperature
                            summarySlider = defaults.summaryThreshold.toFloat()
                            onUpdateConfig {
                                it.copy(
                                    activeProvider = defaults.activeProvider,
                                    cloudflareModel = defaults.cloudflareModel,
                                    primaryGeminiModel = defaults.primaryGeminiModel,
                                    fallbackGeminiModel = defaults.fallbackGeminiModel,
                                    openRouterModel = defaults.openRouterModel,
                                    temperature = defaults.temperature,
                                    maxOutputTokens = defaults.maxOutputTokens,
                                    summaryThreshold = defaults.summaryThreshold,
                                    autoFallback = defaults.autoFallback,
                                )
                            }
                            aiSaveHint = "Reset to recommended default models"
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("Reset Defaults") }
                    Button(
                        onClick = {
                            onUpdateConfig {
                                it.copy(
                                    cloudflareModel = cloudflareModel.trim(),
                                    primaryGeminiModel = primaryModel.trim(),
                                    fallbackGeminiModel = fallbackModel.trim(),
                                    openRouterModel = openRouterModel.trim(),
                                    openRouterApiKey = openRouterKey.trim(),
                                    temperature = tempSlider,
                                    summaryThreshold = summarySlider.toInt(),
                                )
                            }
                            aiSaveHint = "AI configuration saved!"
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CampusPurple),
                        modifier = Modifier.weight(1.4f),
                    ) { Text("Save AI Configuration") }
                }
            }
        }

        // Memory Shortcut & Voice AI Settings
        CampusCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Memory & Voice AI", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                OutlinedButton(onClick = onOpenMemory, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Psychology, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Manage My Memory ($memoryCount facts)")
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Human AI Voice (Gemini Neural)", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                        Text("Uses gemini-3.1-flash-tts-preview with best local neural fallback", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = config.aiNeuralVoice, onCheckedChange = { v -> onUpdateConfig { it.copy(aiNeuralVoice = v) } })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Auto-speak replies (TTS)", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = config.ttsAutoSpeak, onCheckedChange = { v -> onUpdateConfig { it.copy(ttsAutoSpeak = v) } })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("en-IN" to "English/Hinglish", "hi-IN" to "Hindi", "en-US" to "US").forEach { (tag, lbl) ->
                        FilterChip(
                            selected = config.voiceLocale == tag,
                            onClick = { onUpdateConfig { it.copy(voiceLocale = tag) } },
                            label = { Text(lbl) },
                        )
                    }
                }
                Text("Speech Rate: ${"%.2f".format(ttsRateSlider)}x", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = ttsRateSlider,
                    onValueChange = { ttsRateSlider = it },
                    valueRange = 0.7f..1.4f,
                    onValueChangeFinished = {
                        onUpdateConfig { it.copy(ttsRate = ttsRateSlider) }
                    },
                )
                Text("Voice Pitch: ${"%.2f".format(ttsPitchSlider)}x", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = ttsPitchSlider,
                    onValueChange = { ttsPitchSlider = it },
                    valueRange = 0.8f..1.2f,
                    onValueChangeFinished = {
                        onUpdateConfig { it.copy(ttsPitch = ttsPitchSlider) }
                    },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            onTestVoice("Namaste! Main CampusMind hoon, aapka intelligent study partner. Ab main aur natural human voice mein padha sakta hoon.")
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("Test Voice") }
                    if (isSpeakingVoice) {
                        Button(
                            onClick = onStopVoice,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.weight(1f),
                        ) { Text("Stop Voice") }
                    }
                }
            }
        }

        // Academic Profile
        CampusCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Academic Profile", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                OutlinedTextField(pName, { pName = it }, label = { Text("Display Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(pStream, { pStream = it }, label = { Text("Stream / Major") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(pSemester, { pSemester = it }, label = { Text("Semester") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(pExam, { pExam = it }, label = { Text("Primary Exam Focus") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("en" to "English", "hinglish" to "Hinglish", "hi" to "Hindi").forEach { (code, lbl) ->
                        FilterChip(selected = pLang == code, onClick = { pLang = code }, label = { Text(lbl) })
                    }
                }
                if (!profileSaveHint.isNullOrBlank()) {
                    Text(profileSaveHint.orEmpty(), style = MaterialTheme.typography.labelSmall, color = CampusPurple)
                }
                Button(
                    onClick = {
                        onUpdateProfile(pName, pStream, pSemester, pLang, pLevel, pExam)
                        profileSaveHint = "Academic profile updated!"
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CampusPurple),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Update Profile") }
            }
        }

        // Sign Out
        OutlinedButton(
            onClick = onSignOut,
            modifier = Modifier.fillMaxWidth().testTag("sign_out_button"),
        ) {
            Icon(Icons.AutoMirrored.Rounded.Logout, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Sign Out", color = MaterialTheme.colorScheme.error)
        }
        Spacer(Modifier.height(16.dp))
    }
}
