package com.example.core

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val displayName: String = "Student",
    val stream: String = "Computer Science",
    val semester: String = "Semester 1",
    val preferredLanguage: String = "en",
    val knowledgeLevel: String = "intermediate",
    val onboardingCompleted: Boolean = false,
    val studyStreak: Long = 1L,
    val lastActiveDate: String = "",
    val photoUrl: String = "",
    val examFocus: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val title: String = "New Chat",
    val personaId: String = "campus_assistant",
    val summary: String = "",
    val messageCount: Long = 0L,
    val lastMessagePreview: String = "",
    val attachedDocIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val role: String = "user",
    val content: String = "",
    val personaId: String = "campus_assistant",
    val provider: String = "gemini",
    val modelName: String = "",
    val citations: List<String> = emptyList(),
    val feedback: String = "none",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MemoryItem(
    @DocumentId val id: String = "",
    val category: String = "preference",
    val fact: String = "",
    val active: Boolean = true,
    val sourceConvId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PdfDocumentMeta(
    @DocumentId val id: String = "",
    val fileName: String = "",
    val fileSizeBytes: Long = 0L,
    val pageCount: Long = 0L,
    val chunkCount: Long = 0L,
    val status: String = "processing",
    val summary: String = "",
    val importantQuestions: String = "",
    val revisionNotes: String = "",
    val errorMessage: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SubjectItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val code: String = "",
    val targetHours: Long = 10L,
    val completedHours: Long = 0L,
    val examDateMillis: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class StudyTask(
    @DocumentId val id: String = "",
    val title: String = "",
    val subjectName: String = "General",
    val category: String = "study",
    val completed: Boolean = false,
    val scheduledDate: String = "",
    val durationMinutes: Long = 45L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class QuizQuestion(
    val question: String = "",
    val options: List<String> = emptyList(),
    val correctIndex: Int = 0,
    val explanation: String = "",
)

@Keep
@IgnoreExtraProperties
data class QuizSet(
    @DocumentId val id: String = "",
    val title: String = "",
    val sourceLabel: String = "",
    val questionCount: Long = 0L,
    val bestScore: Long = 0L,
    val attempts: Long = 0L,
    val questions: List<Map<String, Any>> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun parsedQuestions(): List<QuizQuestion> = questions.map { raw ->
        val rawOptions = (raw["options"] as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()
        QuizQuestion(
            question = raw["question"]?.toString().orEmpty(),
            options = rawOptions,
            correctIndex = (raw["correctIndex"] as? Number)?.toInt() ?: 0,
            explanation = raw["explanation"]?.toString().orEmpty(),
        )
    }
}

data class Flashcard(
    val front: String = "",
    val back: String = "",
    val confidence: String = "new",
)

@Keep
@IgnoreExtraProperties
data class FlashcardDeck(
    @DocumentId val id: String = "",
    val title: String = "",
    val sourceLabel: String = "",
    val cardCount: Long = 0L,
    val masteredCount: Long = 0L,
    val cards: List<Map<String, Any>> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun parsedCards(): List<Flashcard> = cards.map { raw ->
        Flashcard(
            front = raw["front"]?.toString().orEmpty(),
            back = raw["back"]?.toString().orEmpty(),
            confidence = raw["confidence"]?.toString() ?: "new",
        )
    }
}

@Keep
@IgnoreExtraProperties
data class ActivityItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val type: String = "chat",
    val targetRoute: String = "campus_assistant",
    val targetId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class PdfChunk(
    val docId: String,
    val fileName: String,
    val pageNumber: Int,
    val chunkIndex: Int,
    val text: String,
)

data class GraphPoint(
    val label: String = "",
    val x: Double = 0.0,
    val y: Double = 0.0,
)

data class GraphSpec(
    val title: String = "",
    val xLabel: String = "X",
    val yLabel: String = "Y",
    val chartType: String = "line", // "line" | "bar" | "scatter"
    val keyInsight: String = "",
    val formulaOrSource: String = "",
    val points: List<GraphPoint> = emptyList(),
)

data class ExplainerScene(
    val title: String = "",
    val narration: String = "",
    val visualPrompt: String = "",
    val keyBullet: String = "",
    val durationSeconds: Int = 8,
    val imageBitmap: android.graphics.Bitmap? = null,
)

data class AnswerEvaluation(
    val score: Int = 0,
    val maxMarks: Int = 10,
    val grade: String = "B",
    val strengths: List<String> = emptyList(),
    val missingKeywords: List<String> = emptyList(),
    val feedback: String = "",
    val modelAnswer: String = "",
)

data class NeuralAudioPayload(
    val bytes: ByteArray,
    val mimeType: String,
)

