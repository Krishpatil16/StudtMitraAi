package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.core.FlashcardDeck
import com.example.core.PdfDocumentMeta
import com.example.core.QuizSet
import com.example.ui.components.CampusCard
import com.example.ui.components.MarkdownTextView
import com.example.ui.components.copyTextWithFeedback
import com.example.ui.theme.BadgeBlueBg
import com.example.ui.theme.BadgeBlueFg
import com.example.ui.theme.BadgeLavenderBg
import com.example.ui.theme.BadgeLavenderFg
import com.example.ui.theme.BadgeMintBg
import com.example.ui.theme.BadgeMintFg
import com.example.ui.theme.BadgeRedPdfBg
import com.example.ui.theme.BadgeRedPdfFg
import com.example.ui.theme.CampusPurple
import com.example.ui.theme.LocalCampusColors

@Composable
fun NotesGeneratorScreen(
    documents: List<PdfDocumentMeta>,
    quizSets: List<QuizSet>,
    flashcardDecks: List<FlashcardDeck>,
    isGenerating: Boolean,
    statusText: String,
    onGenerateDocArtifact: (PdfDocumentMeta, String) -> Unit,
    onGenerateQuiz: (String, Boolean, Int) -> Unit,
    onGenerateFlashcards: (String, Boolean, Int) -> Unit,
    onQuizCompleted: (QuizSet, Int) -> Unit,
    onRateFlashcard: (FlashcardDeck, Int, String) -> Unit,
    onDeleteQuiz: (String) -> Unit = {},
    onDeleteDeck: (String) -> Unit = {},
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var topicInput by remember { mutableStateOf("") }
    var quizCount by remember { mutableIntStateOf(5) }
    var flashcardCount by remember { mutableIntStateOf(6) }
    var activeQuiz by remember { mutableStateOf<QuizSet?>(null) }
    var activeDeck by remember { mutableStateOf<FlashcardDeck?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(BadgeLavenderBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.AutoMirrored.Rounded.MenuBook, null, tint = BadgeLavenderFg, modifier = Modifier.size(22.dp))
            }
            Column {
                Text("Notes Generator", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
                Text("Revision notes, important questions, MCQs & flashcards.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Notes & Qs") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("MCQs (${quizSets.size})") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Flashcards (${flashcardDecks.size})") })
        }

        if (isGenerating) {
            CampusCard(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(Modifier.size(20.dp), CampusPurple, strokeWidth = 2.dp)
                    Text(statusText.ifBlank { "Generating study material…" }, style = MaterialTheme.typography.bodyMedium, color = CampusPurple)
                }
            }
        }

        when (selectedTab) {
            0 -> {
                if (documents.isEmpty()) {
                    CampusCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Upload a PDF in the PDF Q&A tab to generate structured revision notes and important exam questions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp),
                        )
                    }
                } else {
                    documents.forEach { doc ->
                        CampusCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(doc.fileName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { onGenerateDocArtifact(doc, "revision_notes") }, enabled = !isGenerating) {
                                        Text("Revision Notes")
                                    }
                                    OutlinedButton(onClick = { onGenerateDocArtifact(doc, "important_questions") }, enabled = !isGenerating) {
                                        Text("Important Qs")
                                    }
                                }
                                if (doc.revisionNotes.isNotBlank()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text("Revision Notes", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = CampusPurple)
                                        Row {
                                            IconButton(onClick = { copyTextWithFeedback(context, doc.revisionNotes, "Revision Notes") }) {
                                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy revision notes", modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(onClick = {
                                                val send = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_SUBJECT, "${doc.fileName} - Revision Notes")
                                                    putExtra(Intent.EXTRA_TEXT, doc.revisionNotes)
                                                }
                                                context.startActivity(Intent.createChooser(send, "Share revision notes"))
                                            }) {
                                                Icon(Icons.Rounded.Share, contentDescription = "Share revision notes", modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                    MarkdownTextView(doc.revisionNotes)
                                }
                                if (doc.importantQuestions.isNotBlank()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text("Important Exam Questions", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = CampusPurple)
                                        Row {
                                            IconButton(onClick = { copyTextWithFeedback(context, doc.importantQuestions, "Important Questions") }) {
                                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy important questions", modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(onClick = {
                                                val send = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_SUBJECT, "${doc.fileName} - Important Questions")
                                                    putExtra(Intent.EXTRA_TEXT, doc.importantQuestions)
                                                }
                                                context.startActivity(Intent.createChooser(send, "Share important questions"))
                                            }) {
                                                Icon(Icons.Rounded.Share, contentDescription = "Share important questions", modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                    MarkdownTextView(doc.importantQuestions)
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                CampusCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Create MCQ Quiz", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        OutlinedTextField(
                            value = topicInput,
                            onValueChange = { topicInput = it },
                            label = { Text("Enter topic (e.g., DBMS Normalization)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Questions:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            listOf(5, 10, 15).forEach { count ->
                                FilterChip(
                                    selected = quizCount == count,
                                    onClick = { quizCount = count },
                                    label = { Text("$count") },
                                )
                            }
                        }
                        Button(
                            onClick = {
                                if (topicInput.isNotBlank()) {
                                    onGenerateQuiz(topicInput, false, quizCount)
                                    topicInput = ""
                                }
                            },
                            enabled = topicInput.isNotBlank() && !isGenerating,
                            colors = ButtonDefaults.buttonColors(containerColor = CampusPurple),
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Generate $quizCount MCQs")
                        }
                        if (documents.any { it.status == "ready" }) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                documents.filter { it.status == "ready" }.forEach { doc ->
                                    FilterChip(
                                        selected = false,
                                        onClick = { onGenerateQuiz(doc.id, true, quizCount) },
                                        label = { Text("From ${doc.fileName.substringBeforeLast(".").take(18)}") },
                                    )
                                }
                            }
                        }
                    }
                }
                quizSets.forEach { quiz ->
                    CampusCard(modifier = Modifier.fillMaxWidth(), onClick = { activeQuiz = quiz }) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(BadgeBlueBg), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Quiz, null, tint = BadgeBlueFg)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(quiz.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text("${quiz.questionCount} questions • Best: ${quiz.bestScore}/${quiz.questionCount} • Attempts: ${quiz.attempts}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("Start →", color = CampusPurple, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                            IconButton(onClick = { onDeleteQuiz(quiz.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete quiz", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            else -> {
                CampusCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Create Flashcard Deck", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        OutlinedTextField(
                            value = topicInput,
                            onValueChange = { topicInput = it },
                            label = { Text("Enter topic (e.g., 8086 Microprocessor)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Cards:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            listOf(6, 10, 12).forEach { count ->
                                FilterChip(
                                    selected = flashcardCount == count,
                                    onClick = { flashcardCount = count },
                                    label = { Text("$count") },
                                )
                            }
                        }
                        Button(
                            onClick = {
                                if (topicInput.isNotBlank()) {
                                    onGenerateFlashcards(topicInput, false, flashcardCount)
                                    topicInput = ""
                                }
                            },
                            enabled = topicInput.isNotBlank() && !isGenerating,
                            colors = ButtonDefaults.buttonColors(containerColor = CampusPurple),
                        ) {
                            Icon(Icons.Rounded.Style, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Generate $flashcardCount Flashcards")
                        }
                        if (documents.any { it.status == "ready" }) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                documents.filter { it.status == "ready" }.forEach { doc ->
                                    FilterChip(
                                        selected = false,
                                        onClick = { onGenerateFlashcards(doc.id, true, flashcardCount) },
                                        enabled = !isGenerating,
                                        label = { Text("From ${doc.fileName.substringBeforeLast(".").take(18)}") },
                                    )
                                }
                            }
                        }
                    }
                }
                flashcardDecks.forEach { deck ->
                    CampusCard(modifier = Modifier.fillMaxWidth(), onClick = { activeDeck = deck }) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(BadgeMintBg), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Style, null, tint = BadgeMintFg)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(deck.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text("${deck.masteredCount}/${deck.cardCount} mastered", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("Practice →", color = CampusPurple, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                            IconButton(onClick = { onDeleteDeck(deck.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete flashcard deck", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    // Interactive Quiz Player Dialog
    activeQuiz?.let { quizSnapshot ->
        val quiz = quizSets.firstOrNull { it.id == quizSnapshot.id } ?: quizSnapshot
        val questions = remember(quiz.id) { quiz.parsedQuestions() }
        var qIdx by remember { mutableIntStateOf(0) }
        var selectedOpt by remember { mutableIntStateOf(-1) }
        var score by remember { mutableIntStateOf(0) }
        var finished by remember { mutableStateOf(false) }

        Dialog(onDismissRequest = { activeQuiz = null }) {
            Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(quiz.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
                        IconButton(onClick = { activeQuiz = null }) { Icon(Icons.Rounded.Close, "Close quiz") }
                    }
                    if (finished || questions.isEmpty()) {
                        Text("Quiz Complete! Score: $score / ${questions.size}", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = CampusPurple)
                        Button(onClick = { activeQuiz = null }, colors = ButtonDefaults.buttonColors(containerColor = CampusPurple), modifier = Modifier.fillMaxWidth()) {
                            Text("Done")
                        }
                    } else {
                        val q = questions[qIdx]
                        val safeCorrectIdx = q.correctIndex.coerceIn(0, (q.options.size - 1).coerceAtLeast(0))
                        Text("Question ${qIdx + 1} of ${questions.size}", style = MaterialTheme.typography.labelMedium, color = CampusPurple)
                        Text(q.question, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold))
                        q.options.forEachIndexed { i, opt ->
                            val answered = selectedOpt >= 0
                            val bg = when {
                                answered && i == safeCorrectIdx -> BadgeMintBg
                                answered && i == selectedOpt && i != safeCorrectIdx -> BadgeRedPdfBg
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            }
                            Surface(
                                onClick = {
                                    if (!answered) {
                                        selectedOpt = i
                                        if (i == safeCorrectIdx) score++
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = bg,
                                border = BorderStroke(1.dp, LocalCampusColors.current.cardBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(opt, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        if (selectedOpt >= 0) {
                            Text(q.explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Button(
                                onClick = {
                                    if (qIdx < questions.lastIndex) {
                                        qIdx++
                                        selectedOpt = -1
                                    } else {
                                        finished = true
                                        onQuizCompleted(quiz, score)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CampusPurple),
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text(if (qIdx < questions.lastIndex) "Next Question" else "Finish Quiz") }
                        }
                    }
                }
            }
        }
    }

    // Interactive Flip-Card Flashcard Player Dialog
    activeDeck?.let { deckSnapshot ->
        val deck = flashcardDecks.firstOrNull { it.id == deckSnapshot.id } ?: deckSnapshot
        val cards = remember(deck.id, deck.masteredCount, deck.cards) { deck.parsedCards() }
        var idx by remember { mutableIntStateOf(0) }
        var flipped by remember { mutableStateOf(false) }

        Dialog(onDismissRequest = { activeDeck = null }) {
            Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${deck.title} (${idx + 1}/${cards.size})", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        IconButton(onClick = { activeDeck = null }) { Icon(Icons.Rounded.Close, "Close flashcards") }
                    }
                    if (cards.isNotEmpty()) {
                        val card = cards[idx.coerceIn(cards.indices)]
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clickable { flipped = !flipped },
                            shape = RoundedCornerShape(18.dp),
                            color = if (flipped) BadgeLavenderBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, CampusPurple.copy(alpha = 0.4f)),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(20.dp)) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = if (flipped) "ANSWER" else "CONCEPT (tap to flip)",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = CampusPurple,
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = if (flipped) card.back else card.front,
                                        style = MaterialTheme.typography.titleMedium,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("again" to "Again", "good" to "Good", "easy" to "Easy").forEach { (conf, lbl) ->
                                val bg = when (conf) {
                                    "again" -> BadgeRedPdfBg
                                    "easy" -> BadgeMintBg
                                    else -> BadgeBlueBg
                                }
                                val fg = when (conf) {
                                    "again" -> BadgeRedPdfFg
                                    "easy" -> BadgeMintFg
                                    else -> BadgeBlueFg
                                }
                                Surface(
                                    onClick = {
                                        onRateFlashcard(deck, idx, conf)
                                        flipped = false
                                        idx = (idx + 1) % cards.size
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = bg,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(lbl, color = fg, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), modifier = Modifier.padding(vertical = 12.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
