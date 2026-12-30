package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.rounded.Grading
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.core.AnswerEvaluation
import com.example.core.ExplainerScene
import com.example.core.GraphSpec
import com.example.ui.components.AiGraphCanvasCard
import com.example.ui.components.CampusCard
import com.example.ui.components.ExplainerPlayerCard
import com.example.ui.components.MarkdownTextView
import com.example.ui.components.copyTextWithFeedback
import com.example.ui.theme.BadgeLavenderBg
import com.example.ui.theme.BadgeLavenderFg
import com.example.ui.theme.BadgeMintBg
import com.example.ui.theme.BadgeMintFg
import com.example.ui.theme.BadgePeachBg
import com.example.ui.theme.BadgePeachFg
import com.example.ui.theme.CampusPurple
import com.example.ui.theme.SpaceGroteskFamily
import java.io.File
import java.io.FileOutputStream

@Composable
fun AiStudioScreen(
    initialTab: Int = 0,
    // Image generation state
    isGeneratingImage: Boolean,
    generatedImage: Bitmap?,
    imageError: String?,
    onGenerateImage: (String, String, Boolean) -> Unit,
    // Graph plotter state
    isGeneratingGraph: Boolean,
    graphSpec: GraphSpec?,
    graphError: String?,
    onGenerateGraph: (String, String) -> Unit,
    // Video / Animated Explainer state
    isGeneratingExplainer: Boolean,
    explainerTopic: String,
    explainerScenes: List<ExplainerScene>,
    explainerError: String?,
    isGeneratingSceneImage: Boolean,
    onGenerateExplainer: (String) -> Unit,
    onGenerateSceneImage: (Int) -> Unit,
    // Academic Answer Evaluator state
    isEvaluatingAnswer: Boolean,
    answerEvaluation: AnswerEvaluation?,
    evaluationError: String?,
    onEvaluateAnswer: (String, String, Int) -> Unit,
    // Formula Mind-Map state
    isGeneratingMindMap: Boolean,
    mindMapMarkdown: String,
    mindMapError: String?,
    onGenerateMindMap: (String) -> Unit,
    // Voice controls
    speakingKey: String?,
    isSynthesizingVoice: Boolean,
    activeVoiceLabel: String,
    onSpeakWithKey: (text: String, key: String, onComplete: (() -> Unit)?) -> Unit,
    onStopSpeaking: () -> Unit,
) {
    val context = LocalContext.current
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 4)) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(BadgeLavenderBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = BadgeLavenderFg, modifier = Modifier.size(22.dp))
            }
            Column {
                Text(
                    "AI Studio",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                Text(
                    "Photo/diagrams, graphs, explainer videos, grader & formula maps.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Mode Tabs
        val tabs = listOf(
            "Photo" to Icons.Rounded.Image,
            "Graph" to Icons.Rounded.BarChart,
            "Video" to Icons.Rounded.MovieCreation,
            "Grader" to Icons.AutoMirrored.Rounded.Grading,
            "Mind Map" to Icons.Rounded.AutoAwesome,
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            tabs.forEachIndexed { idx, (label, icon) ->
                FilterChip(
                    selected = activeTab == idx,
                    onClick = { activeTab = idx },
                    leadingIcon = { Icon(icon, null, modifier = Modifier.size(16.dp)) },
                    label = { Text(label, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BadgeLavenderBg,
                        selectedLabelColor = CampusPurple,
                        selectedLeadingIconColor = CampusPurple,
                    ),
                    modifier = Modifier.testTag("studio_tab_${label.lowercase().replace(" ", "_")}"),
                )
            }
        }

        when (activeTab) {
            0 -> PhotoGeneratorTab(
                isLoading = isGeneratingImage,
                bitmap = generatedImage,
                error = imageError,
                onGenerate = onGenerateImage,
                onShare = { bmp -> shareBitmap(context, bmp) },
            )

            1 -> GraphPlotterTab(
                isLoading = isGeneratingGraph,
                spec = graphSpec,
                error = graphError,
                onGenerate = onGenerateGraph,
            )

            2 -> VideoExplainerTab(
                isLoading = isGeneratingExplainer,
                topicTitle = explainerTopic,
                scenes = explainerScenes,
                error = explainerError,
                isGeneratingSceneImage = isGeneratingSceneImage,
                speakingKey = speakingKey,
                isSynthesizingVoice = isSynthesizingVoice,
                activeVoiceLabel = activeVoiceLabel,
                onGenerate = onGenerateExplainer,
                onGenerateSceneImage = onGenerateSceneImage,
                onSpeakWithKey = onSpeakWithKey,
                onStopSpeaking = onStopSpeaking,
            )

            3 -> AnswerGraderTab(
                isLoading = isEvaluatingAnswer,
                evaluation = answerEvaluation,
                error = evaluationError,
                isSpeakingModel = speakingKey == "studio_grader",
                isSynthesizingModel = isSynthesizingVoice && speakingKey == "studio_grader",
                onEvaluate = onEvaluateAnswer,
                onCopy = { copyTextWithFeedback(context, it, "Model answer") },
                onSpeak = { onSpeakWithKey(it, "studio_grader", null) },
                onStopSpeaking = onStopSpeaking,
            )

            4 -> MindMapTab(
                isLoading = isGeneratingMindMap,
                markdown = mindMapMarkdown,
                error = mindMapError,
                isSpeakingThis = speakingKey == "studio_mindmap",
                isSynthesizingThis = isSynthesizingVoice && speakingKey == "studio_mindmap",
                onGenerate = onGenerateMindMap,
                onCopy = { copyTextWithFeedback(context, it, "Formula & mind map") },
                onSpeak = { onSpeakWithKey(it, "studio_mindmap", null) },
                onStopSpeaking = onStopSpeaking,
            )
        }

        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun PhotoGeneratorTab(
    isLoading: Boolean,
    bitmap: Bitmap?,
    error: String?,
    onGenerate: (String, String, Boolean) -> Unit,
    onShare: (Bitmap) -> Unit,
) {
    var prompt by remember { mutableStateOf("") }
    var style by remember { mutableStateOf("Labeled Diagram") }
    var landscape by remember { mutableStateOf(true) }

    CampusCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Study Photo & Diagram Generator", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            Text(
                "Powered by gemini-nano-banana-2.1 (real runtime image generation; requires Firebase Blaze plan).",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                label = { Text("Describe diagram or study image") },
                placeholder = { Text("e.g. Labeled structure of Human Neuron or OSI 7-layer model") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth().testTag("studio_image_prompt"),
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("Labeled Diagram", "Infographic", "Concept Art", "Photo Realistic").forEach { s ->
                    FilterChip(selected = style == s, onClick = { style = s }, label = { Text(s) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = landscape, onClick = { landscape = true }, label = { Text("16:9 Wide") })
                FilterChip(selected = !landscape, onClick = { landscape = false }, label = { Text("1:1 Square") })
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(
                    "8086 Microprocessor Architecture",
                    "Plant Cell Cross Section",
                    "TCP 3-Way Handshake",
                ).forEach { preset ->
                    Surface(
                        onClick = { prompt = preset },
                        shape = RoundedCornerShape(14.dp),
                        color = BadgeLavenderBg,
                    ) {
                        Text(preset, style = MaterialTheme.typography.labelSmall, color = CampusPurple, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                    }
                }
            }
            Button(
                onClick = { if (prompt.isNotBlank()) onGenerate(prompt.trim(), style, landscape) },
                enabled = !isLoading && prompt.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = CampusPurple),
                modifier = Modifier.fillMaxWidth().testTag("studio_generate_image_button"),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(Modifier.size(18.dp), Color.White, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Generating image (30–60s)…")
                } else {
                    Icon(Icons.Rounded.Image, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Generate Study Image")
                }
            }
        }
    }

    if (!error.isNullOrBlank()) {
        StudioErrorCard(error)
    }

    if (bitmap != null) {
        CampusCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Generated study image",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(if (bitmap.width >= bitmap.height) 16f / 10f else 1f)
                        .clip(RoundedCornerShape(12.dp)),
                )
                OutlinedButton(
                    onClick = { onShare(bitmap) },
                    modifier = Modifier.fillMaxWidth().testTag("studio_share_image_button"),
                ) {
                    Icon(Icons.Rounded.Share, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share PNG Image")
                }
            }
        }
    }
}

@Composable
private fun GraphPlotterTab(
    isLoading: Boolean,
    spec: GraphSpec?,
    error: String?,
    onGenerate: (String, String) -> Unit,
) {
    var prompt by remember { mutableStateOf("") }
    var chartType by remember { mutableStateOf("auto") }

    CampusCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("AI Graph & Function Plotter", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            Text(
                "Plot math equations, physics curves, or academic comparison datasets interactively.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                label = { Text("Equation or data prompt") },
                placeholder = { Text("e.g. y = x^2 - 4 from -4 to 4") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth().testTag("studio_graph_prompt"),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("auto" to "Auto", "line" to "Line", "bar" to "Bar", "scatter" to "Scatter").forEach { (id, lbl) ->
                    FilterChip(selected = chartType == id, onClick = { chartType = id }, label = { Text(lbl) })
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(
                    "y = sin(x) from 0 to 360 deg",
                    "Sorting Big-O n log n vs n^2 for n=10..100",
                    "Ohm's Law V=IR for R=5 ohms",
                ).forEach { preset ->
                    Surface(onClick = { prompt = preset }, shape = RoundedCornerShape(14.dp), color = BadgeLavenderBg) {
                        Text(preset, style = MaterialTheme.typography.labelSmall, color = CampusPurple, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                    }
                }
            }
            Button(
                onClick = { if (prompt.isNotBlank()) onGenerate(prompt.trim(), chartType) },
                enabled = !isLoading && prompt.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = CampusPurple),
                modifier = Modifier.fillMaxWidth().testTag("studio_generate_graph_button"),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(Modifier.size(18.dp), Color.White, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Plotting graph…")
                } else {
                    Icon(Icons.Rounded.BarChart, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Plot Interactive Graph")
                }
            }
        }
    }

    if (!error.isNullOrBlank()) StudioErrorCard(error)
    if (spec != null) AiGraphCanvasCard(spec = spec, chartTypeOverride = chartType)
}

@Composable
private fun VideoExplainerTab(
    isLoading: Boolean,
    topicTitle: String,
    scenes: List<ExplainerScene>,
    error: String?,
    isGeneratingSceneImage: Boolean,
    speakingKey: String?,
    isSynthesizingVoice: Boolean,
    activeVoiceLabel: String,
    onGenerate: (String) -> Unit,
    onGenerateSceneImage: (Int) -> Unit,
    onSpeakWithKey: (text: String, key: String, onComplete: (() -> Unit)?) -> Unit,
    onStopSpeaking: () -> Unit,
) {
    var topic by remember { mutableStateOf("") }
    var activeSceneIdx by remember(scenes.size, topicTitle) { mutableIntStateOf(0) }
    var isPlaying by remember(topicTitle) { mutableStateOf(false) }

    LaunchedEffect(scenes.size) {
        if (scenes.isEmpty()) isPlaying = false
    }

    val playScene: (Int) -> Unit = { idx ->
        val scene = scenes.getOrNull(idx)
        if (scene != null) {
            activeSceneIdx = idx
            isPlaying = true
            onSpeakWithKey(
                scene.narration,
                "explainer_scene_$idx",
            ) {
                if (idx + 1 < scenes.size) {
                    activeSceneIdx = idx + 1
                    val next = scenes[idx + 1]
                    onSpeakWithKey(next.narration, "explainer_scene_${idx + 1}") {
                        isPlaying = false
                    }
                } else {
                    isPlaying = false
                }
            }
        }
    }

    CampusCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Animated AI Explainer Video Studio", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            Text(
                "Generates a 5-scene narrated storyboard with Ken Burns animation, synced human-like voiceover, and optional AI scene visuals.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = topic,
                onValueChange = { topic = it },
                label = { Text("Video topic") },
                placeholder = { Text("e.g. Deadlocks in Operating Systems") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("studio_video_topic"),
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf("Deadlocks in OS", "Recursion in Python", "Photosynthesis Light Reaction").forEach { preset ->
                    Surface(onClick = { topic = preset }, shape = RoundedCornerShape(14.dp), color = BadgeLavenderBg) {
                        Text(preset, style = MaterialTheme.typography.labelSmall, color = CampusPurple, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                    }
                }
            }
            Button(
                onClick = {
                    if (topic.isNotBlank()) {
                        onStopSpeaking()
                        isPlaying = false
                        onGenerate(topic.trim())
                    }
                },
                enabled = !isLoading && topic.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = CampusPurple),
                modifier = Modifier.fillMaxWidth().testTag("studio_generate_video_button"),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(Modifier.size(18.dp), Color.White, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Directing 5-scene script…")
                } else {
                    Icon(Icons.Rounded.MovieCreation, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Create Explainer Video")
                }
            }
        }
    }

    if (!error.isNullOrBlank()) StudioErrorCard(error)

    if (scenes.isNotEmpty()) {
        ExplainerPlayerCard(
            topic = topicTitle.ifBlank { topic },
            scenes = scenes,
            currentIndex = activeSceneIdx,
            isPlaying = isPlaying,
            isSpeakingThis = speakingKey?.startsWith("explainer_scene_") == true,
            isSynthesizingThis = isSynthesizingVoice && speakingKey?.startsWith("explainer_scene_") == true,
            voiceLabel = activeVoiceLabel,
            isGeneratingSceneImage = isGeneratingSceneImage,
            onSelectIndex = { idx ->
                onStopSpeaking()
                activeSceneIdx = idx
                if (isPlaying) playScene(idx)
            },
            onTogglePlay = {
                if (isPlaying) {
                    onStopSpeaking()
                    isPlaying = false
                } else {
                    playScene(activeSceneIdx)
                }
            },
            onStop = {
                onStopSpeaking()
                isPlaying = false
            },
            onGenerateSceneVisual = onGenerateSceneImage,
        )
    }
}

@Composable
private fun AnswerGraderTab(
    isLoading: Boolean,
    evaluation: AnswerEvaluation?,
    error: String?,
    isSpeakingModel: Boolean,
    isSynthesizingModel: Boolean,
    onEvaluate: (String, String, Int) -> Unit,
    onCopy: (String) -> Unit,
    onSpeak: (String) -> Unit,
    onStopSpeaking: () -> Unit,
) {
    var question by remember { mutableStateOf("") }
    var studentAnswer by remember { mutableStateOf("") }
    var maxMarks by remember { mutableIntStateOf(10) }

    CampusCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Academic Answer Evaluator", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            Text(
                "Get an AI examiner score, missing keywords, feedback, and a topper-level model answer.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = question,
                onValueChange = { question = it },
                label = { Text("Exam Question") },
                placeholder = { Text("e.g. Differentiate between Process and Thread") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth().testTag("grader_question_input"),
            )
            OutlinedTextField(
                value = studentAnswer,
                onValueChange = { studentAnswer = it },
                label = { Text("Your Answer") },
                placeholder = { Text("Paste or write your answer here...") },
                minLines = 4,
                modifier = Modifier.fillMaxWidth().testTag("grader_answer_input"),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Marks:", style = MaterialTheme.typography.labelLarge)
                listOf(5, 10, 15).forEach { m ->
                    FilterChip(selected = maxMarks == m, onClick = { maxMarks = m }, label = { Text("$m Marks") })
                }
            }
            Button(
                onClick = {
                    if (question.isNotBlank() && studentAnswer.isNotBlank()) {
                        onEvaluate(question.trim(), studentAnswer.trim(), maxMarks)
                    }
                },
                enabled = !isLoading && question.isNotBlank() && studentAnswer.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = CampusPurple),
                modifier = Modifier.fillMaxWidth().testTag("grader_submit_button"),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(Modifier.size(18.dp), Color.White, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Evaluating answer…")
                } else {
                    Icon(Icons.AutoMirrored.Rounded.Grading, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Evaluate & Grade Answer")
                }
            }
        }
    }

    if (!error.isNullOrBlank()) StudioErrorCard(error)

    if (evaluation != null) {
        val ratio = evaluation.score.toFloat() / evaluation.maxMarks.coerceAtLeast(1).toFloat()
        CampusCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("Examiner Score", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "${evaluation.score} / ${evaluation.maxMarks}",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = CampusPurple,
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (ratio >= 0.7f) BadgeMintBg else BadgePeachBg,
                    ) {
                        Text(
                            text = "Grade ${evaluation.grade}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (ratio >= 0.7f) BadgeMintFg else BadgePeachFg,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }

                if (evaluation.strengths.isNotEmpty()) {
                    Text("Strengths", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    evaluation.strengths.forEach { s ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = BadgeMintFg, modifier = Modifier.size(16.dp))
                            Text(s, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                if (evaluation.missingKeywords.isNotEmpty()) {
                    Text("Missing Key Terms", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        evaluation.missingKeywords.forEach { kw ->
                            Surface(shape = RoundedCornerShape(10.dp), color = BadgePeachBg) {
                                Text(kw, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = BadgePeachFg, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                            }
                        }
                    }
                }

                if (evaluation.feedback.isNotBlank()) {
                    Surface(shape = RoundedCornerShape(12.dp), color = BadgeLavenderBg, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Actionable Feedback", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = CampusPurple)
                            Text(evaluation.feedback, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                if (evaluation.modelAnswer.isNotBlank()) {
                    Text("Topper Model Answer", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    MarkdownTextView(markdown = evaluation.modelAnswer)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onCopy(evaluation.modelAnswer) }) {
                            Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copy")
                        }
                        if (isSpeakingModel || isSynthesizingModel) {
                            Button(
                                onClick = onStopSpeaking,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            ) {
                                Icon(Icons.Rounded.Stop, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isSynthesizingModel) "Stop…" else "Stop")
                            }
                        } else {
                            OutlinedButton(onClick = { onSpeak(evaluation.modelAnswer) }) {
                                Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Listen")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MindMapTab(
    isLoading: Boolean,
    markdown: String,
    error: String?,
    isSpeakingThis: Boolean,
    isSynthesizingThis: Boolean,
    onGenerate: (String) -> Unit,
    onCopy: (String) -> Unit,
    onSpeak: (String) -> Unit,
    onStopSpeaking: () -> Unit,
) {
    var topic by remember { mutableStateOf("") }
    CampusCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Formula Sheet & Concept Mind-Map", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            OutlinedTextField(
                value = topic,
                onValueChange = { topic = it },
                label = { Text("Chapter or exam topic") },
                placeholder = { Text("e.g. Thermodynamics Laws, DBMS Normalization, Electrostatics") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("studio_mindmap_input"),
            )
            Button(
                onClick = { if (topic.isNotBlank()) onGenerate(topic.trim()) },
                enabled = !isLoading && topic.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = CampusPurple),
                modifier = Modifier.fillMaxWidth().testTag("studio_generate_mindmap_button"),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(Modifier.size(18.dp), Color.White, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Building concept map…")
                } else {
                    Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Generate Formula & Mind Map")
                }
            }
        }
    }

    if (!error.isNullOrBlank()) StudioErrorCard(error)

    if (markdown.isNotBlank()) {
        CampusCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MarkdownTextView(markdown = markdown)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onCopy(markdown) }) {
                        Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy")
                    }
                    if (isSpeakingThis || isSynthesizingThis) {
                        Button(
                            onClick = onStopSpeaking,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        ) {
                            Icon(Icons.Rounded.Stop, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isSynthesizingThis) "Stop…" else "Stop")
                        }
                    } else {
                        OutlinedButton(onClick = { onSpeak(markdown) }) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Listen")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioErrorCard(message: String) {
    val isBilling = "billing" in message.lowercase() || "blaze" in message.lowercase() || "quota" in message.lowercase() || "429" in message
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.error.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = if (isBilling) Icons.Rounded.WarningAmber else Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
                if (isBilling) {
                    Text(
                        text = "Tip: Runtime AI image generation (gemini-nano-banana-2.1) requires the Firebase Blaze pay-as-you-go plan on your project.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private fun shareBitmap(context: android.content.Context, bitmap: Bitmap) {
    runCatching {
        val dir = File(context.cacheDir, "shared_images").apply { mkdirs() }
        val file = File(dir, "campusmind_diagram_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Study Diagram"))
    }
}
