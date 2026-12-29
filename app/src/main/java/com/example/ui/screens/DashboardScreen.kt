package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.ActivityItem
import com.example.core.PdfDocumentMeta
import com.example.core.QuizSet
import com.example.core.StudyTask
import com.example.core.SubjectItem
import com.example.core.UserProfile
import com.example.ui.components.CampusCard
import com.example.ui.components.CampusRoute
import com.example.ui.components.ExamCountdownBanner
import com.example.ui.components.QuizPerformanceChartCard
import com.example.ui.components.WeeklyFocusBarChartCard
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.BadgeAmberBg
import com.example.ui.theme.BadgeAmberFg
import com.example.ui.theme.BadgeBlueBg
import com.example.ui.theme.BadgeBlueFg
import com.example.ui.theme.BadgeLavenderBg
import com.example.ui.theme.BadgeLavenderFg
import com.example.ui.theme.BadgeMintBg
import com.example.ui.theme.BadgeMintFg
import com.example.ui.theme.BadgePeachBg
import com.example.ui.theme.BadgePeachFg
import com.example.ui.theme.BadgePinkBg
import com.example.ui.theme.BadgePinkFg
import com.example.ui.theme.CampusPurple
import com.example.ui.theme.LocalCampusColors
import com.example.ui.theme.SpaceGroteskFamily

@Composable
fun DashboardScreen(
    profile: UserProfile?,
    subjects: List<SubjectItem>,
    documents: List<PdfDocumentMeta>,
    studyTasks: List<StudyTask>,
    activity: List<ActivityItem>,
    quizSets: List<QuizSet> = emptyList(),
    focusMinutesByDay: Map<String, Int> = emptyMap(),
    activeModelLabel: String = "gemini-4-hydrogen",
    memoryCount: Int = 0,
    autoFallbackEnabled: Boolean = true,
    onNavigate: (CampusRoute) -> Unit,
    onOpenPersona: (String) -> Unit,
    onOpenStudioTab: (Int) -> Unit = { onNavigate(CampusRoute.AI_STUDIO) },
    onOpenSettings: () -> Unit = { onNavigate(CampusRoute.SETTINGS) },
) {
    val firstName = profile?.displayName?.substringBefore(" ")?.ifBlank { "Student" } ?: "Student"
    val moduleCount = subjects.size + documents.count { it.status == "ready" }
    val studyOnly = studyTasks.filter { it.category == "study" }
    val pythonOnly = studyTasks.filter { it.category == "python" }
    val notesOnly = studyTasks.filter { it.category == "notes" }
    val tasksDone = studyTasks.count { it.completed }
    val totalTasks = studyTasks.size
    val overallPercent = if (totalTasks > 0) (tasksDone * 100) / totalTasks else 0
    val streakDays = profile?.studyStreak ?: 1L

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 680.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (isWide) 16.dp else 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(if (isWide) 16.dp else 12.dp),
        ) {
            // 1. WELCOME HERO BANNER (Exact Fig 5.1 Match)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF8C6EFF), Color(0xFF7554F9), Color(0xFF7554F9))
                        )
                    )
                    .padding(
                        start = if (isWide) 22.dp else 16.dp,
                        top = if (isWide) 20.dp else 14.dp,
                        bottom = if (isWide) 20.dp else 14.dp,
                        end = if (isWide) 12.dp else 14.dp,
                    ),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Welcome back, $firstName! 👋",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = Color.White,
                        )
                        Text(
                            text = "Your AI study partner for a smarter and more productive college life.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.92f),
                        )
                        Spacer(Modifier.height(4.dp))
                        Surface(
                            onClick = { onNavigate(CampusRoute.CAMPUS_ASSISTANT) },
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White,
                            modifier = Modifier.testTag("hero_ask_ai_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "Ask AI Anything",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = CampusPurple,
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = CampusPurple,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }

                    if (isWide) {
                        Spacer(Modifier.width(12.dp))
                        val preview = if (LocalInspectionMode.current) painterResource(R.drawable.img_welcome_hero) else null
                        AsyncImage(
                            model = R.drawable.img_welcome_hero,
                            contentDescription = "Graduation cap and textbooks illustration",
                            placeholder = preview,
                            error = preview,
                            modifier = Modifier
                                .size(width = 196.dp, height = 142.dp)
                                .clip(RoundedCornerShape(16.dp)),
                            contentScale = ContentScale.Crop,
                        )
                    }
                }
            }

            // 1b. NEXT EXAM COUNTDOWN BANNER (appears automatically when exams are configured)
            ExamCountdownBanner(
                subjects = subjects,
                onOpenPlanner = { onNavigate(CampusRoute.STUDY_PLANNER) },
            )

            // 1c. AI INTELLIGENCE SNAPSHOT STRIP
            CampusCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                onClick = { onNavigate(CampusRoute.AI_STUDIO) },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(BadgeLavenderBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = CampusPurple, modifier = Modifier.size(20.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "AI Engine Active • ${activeModelLabel.substringAfterLast("/").take(20)}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${documents.count { it.status == "ready" }} PDFs grounded • $memoryCount memories • ${if (autoFallbackEnabled) "Auto-failover ON" else "Single model"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Surface(
                        onClick = onOpenSettings,
                        shape = RoundedCornerShape(10.dp),
                        color = BadgeLavenderBg,
                    ) {
                        Text(
                            text = "Models",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = CampusPurple,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                    Surface(shape = RoundedCornerShape(10.dp), color = BadgeMintBg) {
                        Text(
                            text = "Studio",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = BadgeMintFg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            // 2. 4 KPI STAT CARDS (Exact Fig 5.1 Match)
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    StatKpiCard("$moduleCount", "Modules", Icons.AutoMirrored.Rounded.MenuBook, BadgeLavenderBg, BadgeLavenderFg, Modifier.weight(1f))
                    StatKpiCard("$tasksDone", "Tasks Done", Icons.Rounded.CheckCircle, BadgeMintBg, BadgeMintFg, Modifier.weight(1f))
                    StatKpiCard("$overallPercent%", "Study Progress", Icons.Rounded.BarChart, BadgeLavenderBg, BadgeLavenderFg, Modifier.weight(1f))
                    StatKpiCard("$streakDays ${if (streakDays == 1L) "Day" else "Days"}", "Study Streak", Icons.Rounded.LocalFireDepartment, BadgePeachBg, BadgePeachFg, Modifier.weight(1f))
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatKpiCard("$moduleCount", "Modules", Icons.AutoMirrored.Rounded.MenuBook, BadgeLavenderBg, BadgeLavenderFg, Modifier.weight(1f))
                        StatKpiCard("$tasksDone", "Tasks Done", Icons.Rounded.CheckCircle, BadgeMintBg, BadgeMintFg, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatKpiCard("$overallPercent%", "Study Progress", Icons.Rounded.BarChart, BadgeLavenderBg, BadgeLavenderFg, Modifier.weight(1f))
                        StatKpiCard("$streakDays ${if (streakDays == 1L) "Day" else "Days"}", "Study Streak", Icons.Rounded.LocalFireDepartment, BadgePeachBg, BadgePeachFg, Modifier.weight(1f))
                    }
                }
            }

            // 3. QUICK ACTIONS SECTION (Exact Fig 5.1 Match)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, tint = CampusPurple, modifier = Modifier.size(20.dp))
                    Text(
                        text = "Quick Actions",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }

                if (isWide) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            QuickActionCard("Ask a PDF", "Get answers from your notes", Icons.Rounded.Description, BadgeLavenderBg, BadgeLavenderFg, Modifier.weight(1f)) {
                                onNavigate(CampusRoute.PDF_QA)
                            }
                            QuickActionCard("Code with AI", "Learn & practice Python", Icons.Rounded.Code, BadgeBlueBg, BadgeBlueFg, Modifier.weight(1f)) {
                                onNavigate(CampusRoute.PYTHON_TUTOR)
                            }
                            QuickActionCard("Plan My Study", "Create your study schedule", Icons.Rounded.CalendarMonth, BadgeAmberBg, BadgeAmberFg, Modifier.weight(1f)) {
                                onNavigate(CampusRoute.STUDY_PLANNER)
                            }
                            QuickActionCard("Write with AI", "Improve, summarize or draft", Icons.Rounded.Edit, BadgePinkBg, BadgePinkFg, Modifier.weight(1f)) {
                                onOpenPersona("writing_coach")
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            QuickActionCard("AI Studio", "Photo, graph & explainer video", Icons.Rounded.AutoAwesome, BadgeLavenderBg, BadgeLavenderFg, Modifier.weight(1f)) {
                                onOpenStudioTab(0)
                            }
                            QuickActionCard("Answer Grader", "Score & topper model answer", Icons.Rounded.BarChart, BadgeMintBg, BadgeMintFg, Modifier.weight(1f)) {
                                onOpenStudioTab(3)
                            }
                            QuickActionCard("Notes & Quiz", "Revision notes, MCQs & cards", Icons.AutoMirrored.Rounded.MenuBook, BadgeBlueBg, BadgeBlueFg, Modifier.weight(1f)) {
                                onNavigate(CampusRoute.NOTES_GENERATOR)
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            QuickActionCard("Ask a PDF", "Get answers from notes", Icons.Rounded.Description, BadgeLavenderBg, BadgeLavenderFg, Modifier.weight(1f)) {
                                onNavigate(CampusRoute.PDF_QA)
                            }
                            QuickActionCard("Code with AI", "Learn & practice Python", Icons.Rounded.Code, BadgeBlueBg, BadgeBlueFg, Modifier.weight(1f)) {
                                onNavigate(CampusRoute.PYTHON_TUTOR)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            QuickActionCard("Plan My Study", "Create study schedule", Icons.Rounded.CalendarMonth, BadgeAmberBg, BadgeAmberFg, Modifier.weight(1f)) {
                                onNavigate(CampusRoute.STUDY_PLANNER)
                            }
                            QuickActionCard("Write with AI", "Draft & polish content", Icons.Rounded.Edit, BadgePinkBg, BadgePinkFg, Modifier.weight(1f)) {
                                onOpenPersona("writing_coach")
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            QuickActionCard("AI Studio", "Photo, graph & video", Icons.Rounded.AutoAwesome, BadgeLavenderBg, BadgeLavenderFg, Modifier.weight(1f)) {
                                onOpenStudioTab(0)
                            }
                            QuickActionCard("Answer Grader", "Score & model answer", Icons.Rounded.BarChart, BadgeMintBg, BadgeMintFg, Modifier.weight(1f)) {
                                onOpenStudioTab(3)
                            }
                        }
                    }
                }
            }

            // 4. VISUAL ANALYTICS: 7-Day Focus + Quiz Performance
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    WeeklyFocusBarChartCard(
                        focusMinutesByDay = focusMinutesByDay,
                        modifier = Modifier.weight(1f),
                    )
                    QuizPerformanceChartCard(
                        quizSets = quizSets,
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                WeeklyFocusBarChartCard(focusMinutesByDay = focusMinutesByDay)
                QuizPerformanceChartCard(quizSets = quizSets)
            }

            // 5. BOTTOM ROW: Recent Activity + Your Progress (This Week) Donut (Exact Fig 5.1 Match)
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    RecentActivityCard(activity, onNavigate, Modifier.weight(1.25f))
                    WeeklyProgressDonutCard(
                        overallPercent = overallPercent,
                        studyDone = studyOnly.count { it.completed },
                        studyTotal = studyOnly.size,
                        pythonDone = pythonOnly.count { it.completed },
                        pythonTotal = pythonOnly.size,
                        notesDone = notesOnly.count { it.completed } + documents.count { it.status == "ready" },
                        notesTotal = notesOnly.size + documents.size,
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                RecentActivityCard(activity, onNavigate, Modifier.fillMaxWidth())
                WeeklyProgressDonutCard(
                    overallPercent = overallPercent,
                    studyDone = studyOnly.count { it.completed },
                    studyTotal = studyOnly.size,
                    pythonDone = pythonOnly.count { it.completed },
                    pythonTotal = pythonOnly.size,
                    notesDone = notesOnly.count { it.completed } + documents.count { it.status == "ready" },
                    notesTotal = notesOnly.size + documents.size,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun StatKpiCard(
    value: String,
    label: String,
    icon: ImageVector,
    badgeBg: Color,
    badgeFg: Color,
    modifier: Modifier = Modifier,
) {
    CampusCard(modifier = modifier, shape = RoundedCornerShape(15.dp)) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = badgeFg, modifier = Modifier.size(19.dp))
            }
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun QuickActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    badgeBg: Color,
    badgeFg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    CampusCard(
        modifier = modifier.testTag("quick_action_${title.lowercase().replace(" ", "_")}"),
        shape = RoundedCornerShape(15.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = badgeFg, modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun RecentActivityCard(
    activity: List<ActivityItem>,
    onNavigate: (CampusRoute) -> Unit,
    modifier: Modifier = Modifier,
) {
    val extra = LocalCampusColors.current
    CampusCard(modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = CampusPurple, modifier = Modifier.size(20.dp))
                Text(
                    text = "Recent Activity",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
            Spacer(Modifier.height(10.dp))
            if (activity.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 22.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Your PDF Q&As, Python practice, and study plans will show up here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                activity.take(4).forEachIndexed { idx, item ->
                    if (idx > 0) HorizontalDivider(color = extra.cardBorder, thickness = 0.8.dp)
                    val (icon, bg, fg) = when (item.type) {
                        "pdf" -> Triple(Icons.Rounded.Description, BadgeLavenderBg, BadgeLavenderFg)
                        "python" -> Triple(Icons.Rounded.Code, BadgeBlueBg, BadgeBlueFg)
                        "study" -> Triple(Icons.Rounded.CalendarMonth, BadgeAmberBg, BadgeAmberFg)
                        "notes" -> Triple(Icons.AutoMirrored.Rounded.MenuBook, BadgeMintBg, BadgeMintFg)
                        else -> Triple(Icons.Rounded.AutoAwesome, BadgePinkBg, BadgePinkFg)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val target = CampusRoute.entries.firstOrNull { it.route == item.targetRoute }
                                    ?: CampusRoute.CAMPUS_ASSISTANT
                                onNavigate(target)
                            }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)).background(bg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
                        }
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = formatRelativeTime(item.createdAt?.toDate()?.time),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyProgressDonutCard(
    overallPercent: Int,
    studyDone: Int,
    studyTotal: Int,
    pythonDone: Int,
    pythonTotal: Int,
    notesDone: Int,
    notesTotal: Int,
    modifier: Modifier = Modifier,
) {
    val sweep by animateFloatAsState(
        targetValue = (overallPercent.coerceIn(0, 100) / 100f) * 360f,
        animationSpec = tween(750),
        label = "donut_sweep",
    )
    val trackColor = if (LocalCampusColors.current.isDark) Color(0xFF283457) else Color(0xFFECE9FB)

    CampusCard(modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.TrackChanges, contentDescription = null, tint = CampusPurple, modifier = Modifier.size(20.dp))
                Text(
                    text = "Your Progress (This Week)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Box(
                    modifier = Modifier.size(100.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 12.dp.toPx()
                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                        )
                        drawArc(
                            color = CampusPurple,
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                        )
                    }
                    Text(
                        text = "$overallPercent%",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LegendRow("Study Tasks", "$studyDone / $studyTotal", CampusPurple)
                    LegendRow("Python Practice", "$pythonDone / $pythonTotal", BadgeMintFg)
                    LegendRow("Notes / PDF Q&A", "$notesDone / $notesTotal", BadgeBlueFg)
                }
            }
        }
    }
}

@Composable
private fun LegendRow(label: String, ratio: String, dotColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(dotColor))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
        Text(
            text = ratio,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
