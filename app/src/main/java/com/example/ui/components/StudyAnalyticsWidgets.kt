package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.QuizSet
import com.example.core.SubjectItem
import com.example.ui.theme.BadgeAmberBg
import com.example.ui.theme.BadgeAmberFg
import com.example.ui.theme.BadgeLavenderBg
import com.example.ui.theme.BadgeMintBg
import com.example.ui.theme.BadgeMintFg
import com.example.ui.theme.BadgeRedPdfFg
import com.example.ui.theme.CampusPurple
import com.example.ui.theme.SpaceGroteskFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class DailyStudyPoint(
    val shortDay: String,
    val minutes: Int,
)

fun buildLast7DaysFocusData(focusMinutesByDay: Map<String, Int>): List<DailyStudyPoint> {
    val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val dayFmt = SimpleDateFormat("EEE", Locale.US)
    return (6 downTo 0).map { daysAgo ->
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
        val key = keyFmt.format(cal.time)
        DailyStudyPoint(
            shortDay = dayFmt.format(cal.time).take(2),
            minutes = focusMinutesByDay[key] ?: 0,
        )
    }
}

@Composable
fun ExamCountdownBanner(
    subjects: List<SubjectItem>,
    onOpenPlanner: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val upcoming = remember(subjects) {
        val now = System.currentTimeMillis()
        subjects
            .filter { it.examDateMillis != null && it.examDateMillis >= now - 86_400_000L }
            .sortedBy { it.examDateMillis }
            .take(2)
    }
    if (upcoming.isEmpty()) return

    val next = upcoming.first()
    val daysLeft = ((next.examDateMillis ?: 0L) - System.currentTimeMillis())
        .coerceAtLeast(0L) / 86_400_000L
    val progress = if (next.targetHours > 0L) {
        (next.completedHours.toFloat() / next.targetHours.toFloat()).coerceIn(0f, 1f)
    } else 0f

    CampusCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("exam_countdown_banner"),
        shape = RoundedCornerShape(16.dp),
        onClick = onOpenPlanner,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(BadgeAmberBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Event,
                        contentDescription = "Upcoming exam",
                        tint = BadgeAmberFg,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Next Exam: ${next.name}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${next.completedHours}/${next.targetHours}h logged" +
                            if (upcoming.size > 1) " • +${upcoming.size - 1} more upcoming" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (daysLeft <= 3L) Color(0xFFFEE2E2) else BadgeAmberBg,
                ) {
                    Text(
                        text = if (daysLeft == 0L) "Today" else "${daysLeft}d left",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (daysLeft <= 3L) BadgeRedPdfFg else BadgeAmberFg,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    )
                }
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = CampusPurple,
                trackColor = BadgeLavenderBg,
            )
        }
    }
}

@Composable
fun WeeklyFocusBarChartCard(
    focusMinutesByDay: Map<String, Int>,
    modifier: Modifier = Modifier,
) {
    val points = remember(focusMinutesByDay) { buildLast7DaysFocusData(focusMinutesByDay) }
    val totalMinutes = points.sumOf { it.minutes }
    val maxMinutes = points.maxOfOrNull { it.minutes }?.coerceAtLeast(30) ?: 30
    val trackColor = BadgeLavenderBg
    val activeColor = CampusPurple

    CampusCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.BarChart, contentDescription = null, tint = CampusPurple, modifier = Modifier.size(18.dp))
                    Text(
                        text = "7-Day Focus",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                }
                Text(
                    text = if (totalMinutes >= 60) "${totalMinutes / 60}h ${totalMinutes % 60}m" else "${totalMinutes}m",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = CampusPurple,
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp),
            ) {
                val barCount = points.size
                val slotWidth = size.width / barCount
                val barWidth = (slotWidth * 0.48f).coerceAtMost(28.dp.toPx())
                val maxBarHeight = size.height - 6.dp.toPx()

                points.forEachIndexed { idx, pt ->
                    val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                    // Background track bar
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(x, 0f),
                        size = Size(barWidth, maxBarHeight),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                    )
                    if (pt.minutes > 0) {
                        val h = ((pt.minutes.toFloat() / maxMinutes) * maxBarHeight)
                            .coerceAtLeast(8.dp.toPx())
                        drawRoundRect(
                            color = activeColor,
                            topLeft = Offset(x, maxBarHeight - h),
                            size = Size(barWidth, h),
                            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                points.forEach { pt ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = pt.shortDay,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (totalMinutes == 0) {
                Text(
                    text = "Complete a Pomodoro session in Study Planner to track daily focus minutes.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun QuizPerformanceChartCard(
    quizSets: List<QuizSet>,
    modifier: Modifier = Modifier,
) {
    val attempted = remember(quizSets) {
        quizSets.filter { it.attempts > 0L && it.questionCount > 0L }.take(6)
    }
    val avgPercent = if (attempted.isNotEmpty()) {
        attempted.map { ((it.bestScore * 100f) / it.questionCount).coerceIn(0f, 100f) }.average().toInt()
    } else 0

    CampusCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.Quiz, contentDescription = null, tint = CampusPurple, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Quiz Performance",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                }
                if (attempted.isNotEmpty()) {
                    Text(
                        text = "Avg $avgPercent%",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = if (avgPercent >= 75) BadgeMintFg else CampusPurple,
                    )
                }
            }

            if (attempted.isEmpty()) {
                Text(
                    text = "Finish an MCQ quiz in Notes Generator to unlock score analytics.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                attempted.forEach { quiz ->
                    val pct = ((quiz.bestScore.toFloat() / quiz.questionCount.toFloat()).coerceIn(0f, 1f))
                    val pctInt = (pct * 100).toInt()
                    val barColor = when {
                        pctInt >= 75 -> BadgeMintFg
                        pctInt >= 50 -> BadgeAmberFg
                        else -> BadgeRedPdfFg
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = quiz.title,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${quiz.bestScore}/${quiz.questionCount} ($pctInt%)",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = barColor,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { pct },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = barColor,
                            trackColor = BadgeLavenderBg,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PomodoroFocusCard(
    subjects: List<SubjectItem>,
    onSessionComplete: (minutes: Int, subject: SubjectItem?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val presets = listOf(
        "25m Focus" to 25,
        "50m Deep" to 50,
        "5m Break" to 5,
        "15m Break" to 15,
    )
    var selectedPresetIdx by remember { mutableIntStateOf(0) }
    val totalMinutes = presets[selectedPresetIdx].second
    val totalSeconds = totalMinutes * 60

    var secondsLeft by remember(selectedPresetIdx) { mutableIntStateOf(totalSeconds) }
    var isRunning by remember { mutableStateOf(false) }
    var selectedSubjectId by remember(subjects) { mutableStateOf(subjects.firstOrNull()?.id) }

    val selectedSubject = subjects.firstOrNull { it.id == selectedSubjectId }
    val isBreak = totalMinutes <= 15

    LaunchedEffect(isRunning, secondsLeft) {
        if (isRunning && secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
        } else if (isRunning && secondsLeft == 0) {
            isRunning = false
            if (!isBreak) {
                onSessionComplete(totalMinutes, selectedSubject)
            }
            secondsLeft = totalSeconds
        }
    }

    val rawProgress = if (totalSeconds > 0) 1f - (secondsLeft.toFloat() / totalSeconds.toFloat()) else 0f
    val animProgress by animateFloatAsState(
        targetValue = rawProgress.coerceIn(0f, 1f),
        animationSpec = tween(350),
        label = "pomodoro_ring",
    )

    val minsDisplay = secondsLeft / 60
    val secsDisplay = secondsLeft % 60
    val timeText = "%02d:%02d".format(minsDisplay, secsDisplay)

    CampusCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pomodoro_focus_card"),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isBreak) BadgeMintBg else BadgeLavenderBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = "Pomodoro timer",
                            tint = if (isBreak) BadgeMintFg else CampusPurple,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Column {
                        Text(
                            text = "Pomodoro Focus Mode",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = if (isBreak) "Recharge before the next sprint" else "Auto-logs focus minutes & subject hours",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Presets row
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                presets.forEachIndexed { idx, (label, _) ->
                    FilterChip(
                        selected = selectedPresetIdx == idx,
                        onClick = {
                            isRunning = false
                            selectedPresetIdx = idx
                        },
                        label = { Text(label) },
                    )
                }
            }

            // Subject tag selector (for focus sessions)
            if (!isBreak && subjects.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    subjects.forEach { sub ->
                        FilterChip(
                            selected = selectedSubjectId == sub.id,
                            onClick = { selectedSubjectId = sub.id },
                            label = { Text(sub.name.take(18)) },
                        )
                    }
                }
            }

            // Timer ring + controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                val ringColor = if (isBreak) BadgeMintFg else CampusPurple
                val trackColor = BadgeLavenderBg
                Box(
                    modifier = Modifier.size(92.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.size(92.dp)) {
                        val stroke = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = stroke,
                        )
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = 360f * animProgress,
                            useCenter = false,
                            style = stroke,
                        )
                    }
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { isRunning = !isRunning },
                            colors = ButtonDefaults.buttonColors(containerColor = ringColor),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pomodoro_toggle_button"),
                        ) {
                            Icon(
                                imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isRunning) "Pause" else "Start",
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (isRunning) "Pause" else "Start")
                        }
                        IconButton(
                            onClick = {
                                isRunning = false
                                secondsLeft = totalSeconds
                            },
                            modifier = Modifier.testTag("pomodoro_reset_button"),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Reset timer")
                        }
                    }

                    if (!isBreak) {
                        OutlinedButton(
                            onClick = {
                                isRunning = false
                                val elapsedMins = ((totalSeconds - secondsLeft) / 60).coerceAtLeast(1)
                                val logged = if (elapsedMins >= 5) elapsedMins else totalMinutes
                                onSessionComplete(logged, selectedSubject)
                                secondsLeft = totalSeconds
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pomodoro_log_button"),
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp), tint = CampusPurple)
                            Spacer(Modifier.width(6.dp))
                            Text("Complete & Log", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
