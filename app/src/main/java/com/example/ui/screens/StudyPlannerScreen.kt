package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.core.StudyTask
import com.example.core.SubjectItem
import com.example.ui.components.CampusCard
import com.example.ui.components.PomodoroFocusCard
import com.example.ui.components.WeeklyFocusBarChartCard
import com.example.ui.theme.BadgeAmberBg
import com.example.ui.theme.BadgeAmberFg
import com.example.ui.theme.BadgeBlueBg
import com.example.ui.theme.BadgeBlueFg
import com.example.ui.theme.BadgeLavenderBg
import com.example.ui.theme.BadgeLavenderFg
import com.example.ui.theme.BadgeMintBg
import com.example.ui.theme.BadgeMintFg
import com.example.ui.theme.CampusPurple
import com.example.ui.theme.LocalCampusColors

@Composable
fun StudyPlannerScreen(
    subjects: List<SubjectItem>,
    tasks: List<StudyTask>,
    isGenerating: Boolean,
    statusText: String,
    onAddSubject: (String, String, Long, Long?, String?, Long?) -> Unit,
    onLogSubjectHours: (SubjectItem, Long) -> Unit = { _, _ -> },
    onDeleteSubject: (String) -> Unit,
    onAddTask: (String, String, String) -> Unit,
    onToggleTask: (StudyTask) -> Unit,
    onDeleteTask: (String) -> Unit,
    onGeneratePlan: (Int) -> Unit,
    focusMinutesByDay: Map<String, Int> = emptyMap(),
    onPomodoroComplete: (Int, SubjectItem?) -> Unit = { _, _ -> },
) {
    val extra = LocalCampusColors.current
    var showAddSubject by remember { mutableStateOf(false) }
    var editingSubject by remember { mutableStateOf<SubjectItem?>(null) }
    var showAddTask by remember { mutableStateOf(false) }
    var dailyHours by remember { mutableIntStateOf(3) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Header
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
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(BadgeAmberBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.CalendarMonth, null, tint = BadgeAmberFg, modifier = Modifier.size(22.dp))
                }
                Column {
                    Text("Study Planner", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
                    Text("Exam countdowns, AI schedules & live progress tracking.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Pomodoro Focus Mode + 7-day trend
        PomodoroFocusCard(
            subjects = subjects,
            onSessionComplete = onPomodoroComplete,
        )
        WeeklyFocusBarChartCard(focusMinutesByDay = focusMinutesByDay)

        // Daily Study Target Chips + AI Generate Study Plan Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Daily target:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            listOf(2, 3, 4, 6).forEach { hrs ->
                FilterChip(
                    selected = dailyHours == hrs,
                    onClick = { dailyHours = hrs },
                    label = { Text("${hrs}h") },
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = { onGeneratePlan(dailyHours) },
                enabled = !isGenerating,
                colors = ButtonDefaults.buttonColors(containerColor = CampusPurple),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).testTag("generate_study_plan_button"),
            ) {
                if (isGenerating) {
                    CircularProgressIndicator(Modifier.size(16.dp), Color.White, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(statusText.ifBlank { "Generating…" }, maxLines = 1)
                } else {
                    Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("AI Study Plan (${dailyHours}h/day)")
                }
            }
            OutlinedButton(
                onClick = { showAddTask = true },
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Task")
            }
        }

        // Subjects & Exam Countdowns
        CampusCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Subjects & Exam Countdowns", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    TextButton(onClick = { showAddSubject = true }) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Subject")
                    }
                }
                if (subjects.isEmpty()) {
                    Text(
                        "Add your semester subjects and exam dates to unlock countdown badges and targeted AI schedules.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    subjects.forEachIndexed { idx, sub ->
                        if (idx > 0) HorizontalDivider(color = extra.cardBorder, thickness = 0.7.dp)
                        val daysLeft = sub.examDateMillis?.let {
                            ((it - System.currentTimeMillis()) / 86_400_000L).coerceAtLeast(0L)
                        }
                        val subTasks = tasks.filter { it.subjectName.equals(sub.name, ignoreCase = true) }
                        val progress = if (subTasks.isNotEmpty()) {
                            subTasks.count { it.completed }.toFloat() / subTasks.size
                        } else if (sub.targetHours > 0) {
                            (sub.completedHours.toFloat() / sub.targetHours).coerceIn(0f, 1f)
                        } else 0f

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sub.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                    Text(
                                        text = buildString {
                                            if (sub.code.isNotBlank()) append("${sub.code} • ")
                                            append("${sub.completedHours}/${sub.targetHours}h logged")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (daysLeft != null) {
                                    Surface(shape = RoundedCornerShape(10.dp), color = BadgeAmberBg) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(Icons.Rounded.Event, null, tint = BadgeAmberFg, modifier = Modifier.size(13.dp))
                                            Text("${daysLeft}d left", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = BadgeAmberFg)
                                        }
                                    }
                                }
                                TextButton(onClick = { onLogSubjectHours(sub, 1L) }) {
                                    Text("+1h", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = CampusPurple)
                                }
                                IconButton(onClick = { editingSubject = sub }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit subject", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteSubject(sub.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete subject", modifier = Modifier.size(18.dp))
                                }
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                                color = CampusPurple,
                                trackColor = BadgeLavenderBg,
                            )
                        }
                    }
                }
            }
        }

        // Daily & Weekly Targets
        CampusCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Study Targets (${tasks.count { it.completed }}/${tasks.size} done)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
                if (tasks.isEmpty()) {
                    Text(
                        "Tap 'AI Study Plan' above to auto-generate a balanced schedule, or add your own task.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    tasks.forEachIndexed { idx, task ->
                        if (idx > 0) HorizontalDivider(color = extra.cardBorder, thickness = 0.6.dp)
                        val (bg, fg, lbl) = when (task.category) {
                            "python" -> Triple(BadgeMintBg, BadgeMintFg, "Python")
                            "notes" -> Triple(BadgeBlueBg, BadgeBlueFg, "Notes")
                            else -> Triple(BadgeLavenderBg, BadgeLavenderFg, "Study")
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = task.completed,
                                onCheckedChange = { onToggleTask(task) },
                                colors = CheckboxDefaults.colors(checkedColor = CampusPurple),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Medium,
                                        textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                                    ),
                                    color = if (task.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "${task.subjectName} • ${task.durationMinutes} min",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Surface(shape = RoundedCornerShape(8.dp), color = bg) {
                                Text(lbl, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = fg, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                            }
                            IconButton(onClick = { onDeleteTask(task.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete task", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    if (showAddSubject || editingSubject != null) {
        val current = editingSubject
        val initialDays = current?.examDateMillis?.let {
            (((it - System.currentTimeMillis()) / 86_400_000L).coerceAtLeast(0L)).toString()
        } ?: "14"
        var sName by remember(current) { mutableStateOf(current?.name ?: "") }
        var sCode by remember(current) { mutableStateOf(current?.code ?: "") }
        var sTarget by remember(current) { mutableStateOf((current?.targetHours ?: 16L).toString()) }
        var sCompleted by remember(current) { mutableStateOf((current?.completedHours ?: 0L).toString()) }
        var sDays by remember(current) { mutableStateOf(initialDays) }
        AlertDialog(
            onDismissRequest = { showAddSubject = false; editingSubject = null },
            title = { Text(if (current == null) "Add Subject" else "Edit Subject") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(sName, { sName = it }, label = { Text("Subject Name") }, singleLine = true)
                    OutlinedTextField(sCode, { sCode = it }, label = { Text("Code (optional)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = sTarget,
                            onValueChange = { sTarget = it.filter { c -> c.isDigit() } },
                            label = { Text("Target hrs") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = sCompleted,
                            onValueChange = { sCompleted = it.filter { c -> c.isDigit() } },
                            label = { Text("Done hrs") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    OutlinedTextField(sDays, { sDays = it.filter { c -> c.isDigit() } }, label = { Text("Days until exam") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (sName.isNotBlank()) {
                        val examMillis = sDays.toLongOrNull()?.let { System.currentTimeMillis() + it * 86_400_000L }
                        onAddSubject(
                            sName,
                            sCode,
                            (sTarget.toLongOrNull() ?: 16L).coerceAtLeast(1L),
                            examMillis,
                            current?.id,
                            (sCompleted.toLongOrNull() ?: 0L).coerceAtLeast(0L),
                        )
                        showAddSubject = false
                        editingSubject = null
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddSubject = false; editingSubject = null }) { Text("Cancel") } },
        )
    }

    if (showAddTask) {
        var tTitle by remember { mutableStateOf("") }
        var tSub by remember { mutableStateOf(subjects.firstOrNull()?.name ?: "General") }
        var tCat by remember { mutableStateOf("study") }
        AlertDialog(
            onDismissRequest = { showAddTask = false },
            title = { Text("New Study Task") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(tTitle, { tTitle = it }, label = { Text("Task Title") }, singleLine = true)
                    OutlinedTextField(tSub, { tSub = it }, label = { Text("Subject") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("study" to "Study", "python" to "Python", "notes" to "Notes").forEach { (id, lbl) ->
                            FilterChip(selected = tCat == id, onClick = { tCat = id }, label = { Text(lbl) })
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (tTitle.isNotBlank()) {
                        onAddTask(tTitle, tSub, tCat)
                        showAddTask = false
                    }
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAddTask = false }) { Text("Cancel") } },
        )
    }
}
