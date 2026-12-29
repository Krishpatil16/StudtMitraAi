package com.example.core

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CampusRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to access your data.")

    private fun todayDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> Flow<T>.logFirestoreErrors(
        uid: String,
        op: OperationType,
        path: String,
    ): Flow<T> = catch { error ->
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        val target = fsError ?: (error as? Exception)
        if (target != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(target, op, path)
        }
        throw error
    }

    private suspend inline fun <T> safeCall(
        op: OperationType,
        path: String,
        block: () -> T,
    ): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }

    // --- Profile ---
    fun observeProfile(uid: String): Flow<UserProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    suspend fun saveProfile(
        displayName: String,
        stream: String,
        semester: String,
        preferredLanguage: String,
        knowledgeLevel: String,
        onboardingCompleted: Boolean,
        photoUrl: String = "",
        examFocus: String = "",
        existingCreatedAt: Timestamp? = null,
        currentStreak: Long = 1L,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return safeCall(OperationType.WRITE, path) {
            val cleanName = displayName.trim().take(100).ifBlank { "Student" }
            val lang = if (preferredLanguage in listOf("en", "hinglish", "hi")) preferredLanguage else "en"
            val level = if (knowledgeLevel in listOf("beginner", "intermediate", "advanced")) knowledgeLevel else "intermediate"
            if (existingCreatedAt == null) {
                val payload = mutableMapOf<String, Any>(
                    "displayName" to cleanName,
                    "stream" to stream.trim().take(100),
                    "semester" to semester.trim().take(60),
                    "preferredLanguage" to lang,
                    "knowledgeLevel" to level,
                    "onboardingCompleted" to onboardingCompleted,
                    "studyStreak" to currentStreak.coerceAtLeast(1L),
                    "lastActiveDate" to todayDateKey(),
                    "photoUrl" to photoUrl.take(1000),
                    "examFocus" to examFocus.trim().take(120),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                userDoc(uid).set(payload).await()
            } else {
                val updates = mapOf(
                    "displayName" to cleanName,
                    "stream" to stream.trim().take(100),
                    "semester" to semester.trim().take(60),
                    "preferredLanguage" to lang,
                    "knowledgeLevel" to level,
                    "onboardingCompleted" to onboardingCompleted,
                    "examFocus" to examFocus.trim().take(120),
                    "lastActiveDate" to todayDateKey(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                userDoc(uid).update(updates).await()
            }
        }
    }

    suspend fun bumpDailyStreak(profile: UserProfile): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val today = todayDateKey()
        if (profile.lastActiveDate == today) return Result.success(Unit)
        return safeCall(OperationType.UPDATE, "users/$uid") {
            val nextStreak = if (profile.lastActiveDate.isBlank()) {
                profile.studyStreak.coerceAtLeast(1L)
            } else {
                (profile.studyStreak + 1L).coerceAtMost(10000L)
            }
            userDoc(uid).update(
                mapOf(
                    "studyStreak" to nextStreak,
                    "lastActiveDate" to today,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }

    // --- Conversations & Messages ---
    fun observeConversations(uid: String): Flow<List<Conversation>> = flow {
        val path = "users/$uid/conversations"
        emitAll(
            userDoc(uid).collection("conversations")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeMessages(uid: String, convId: String): Flow<List<ChatMessage>> = flow {
        val path = "users/$uid/conversations/$convId/messages"
        emitAll(
            userDoc(uid).collection("conversations").document(convId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { it.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun createConversation(
        title: String,
        personaId: String,
        attachedDocIds: List<String> = emptyList(),
    ): Result<String> {
        val uid = requireUserId()
        val ref = userDoc(uid).collection("conversations").document()
        return safeCall(OperationType.CREATE, ref.path) {
            ref.set(
                mapOf(
                    "title" to title.trim().take(160).ifBlank { "New Chat" },
                    "personaId" to personaId.take(50).ifBlank { "campus_assistant" },
                    "summary" to "",
                    "messageCount" to 0L,
                    "lastMessagePreview" to "",
                    "attachedDocIds" to attachedDocIds.take(20),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            ref.id
        }
    }

    suspend fun updateConversation(
        convId: String,
        title: String? = null,
        personaId: String? = null,
        summary: String? = null,
        attachedDocIds: List<String>? = null,
        lastMessagePreview: String? = null,
        messageCount: Long? = null,
    ): Result<Unit> {
        val uid = requireUserId()
        val ref = userDoc(uid).collection("conversations").document(convId)
        return safeCall(OperationType.UPDATE, ref.path) {
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            title?.let { updates["title"] = it.trim().take(160).ifBlank { "Chat" } }
            personaId?.let { updates["personaId"] = it.take(50) }
            summary?.let { updates["summary"] = it.take(12000) }
            attachedDocIds?.let { updates["attachedDocIds"] = it.take(20) }
            lastMessagePreview?.let { updates["lastMessagePreview"] = it.take(400) }
            messageCount?.let { updates["messageCount"] = it.coerceAtLeast(0L) }
            ref.update(updates).await()
        }
    }

    suspend fun deleteConversation(convId: String): Result<Unit> {
        val uid = requireUserId()
        val convRef = userDoc(uid).collection("conversations").document(convId)
        return safeCall(OperationType.DELETE, convRef.path) {
            val msgs = convRef.collection("messages").get().await()
            for (doc in msgs.documents) {
                doc.reference.delete().await()
            }
            convRef.delete().await()
        }
    }

    suspend fun clearConversationMessages(convId: String): Result<Unit> {
        val uid = requireUserId()
        val convRef = userDoc(uid).collection("conversations").document(convId)
        return safeCall(OperationType.DELETE, convRef.path) {
            val msgs = convRef.collection("messages").get().await()
            for (doc in msgs.documents) {
                doc.reference.delete().await()
            }
            convRef.update(
                mapOf(
                    "summary" to "",
                    "messageCount" to 0L,
                    "lastMessagePreview" to "",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }

    suspend fun addMessage(
        convId: String,
        role: String,
        content: String,
        personaId: String,
        provider: String,
        modelName: String,
        citations: List<String> = emptyList(),
    ): Result<String> {
        val uid = requireUserId()
        val ref = userDoc(uid).collection("conversations").document(convId)
            .collection("messages").document()
        return safeCall(OperationType.CREATE, ref.path) {
            val safeRole = if (role == "assistant") "assistant" else "user"
            ref.set(
                mapOf(
                    "role" to safeRole,
                    "content" to content.take(100000),
                    "personaId" to personaId.take(50),
                    "provider" to provider.take(60),
                    "modelName" to modelName.take(120),
                    "citations" to citations.take(30),
                    "feedback" to "none",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            ref.id
        }
    }

    suspend fun updateMessageFeedback(
        convId: String,
        msgId: String,
        feedback: String,
    ): Result<Unit> {
        val uid = requireUserId()
        val ref = userDoc(uid).collection("conversations").document(convId)
            .collection("messages").document(msgId)
        return safeCall(OperationType.UPDATE, ref.path) {
            val safeFb = if (feedback in listOf("none", "up", "down")) feedback else "none"
            ref.update(
                mapOf(
                    "feedback" to safeFb,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }

    suspend fun updateMessageContent(
        convId: String,
        msgId: String,
        content: String,
        provider: String? = null,
        modelName: String? = null,
        citations: List<String>? = null,
    ): Result<Unit> {
        val uid = requireUserId()
        val ref = userDoc(uid).collection("conversations").document(convId)
            .collection("messages").document(msgId)
        return safeCall(OperationType.UPDATE, ref.path) {
            val updates = mutableMapOf<String, Any>(
                "content" to content.take(100000),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            provider?.let { updates["provider"] = it.take(60) }
            modelName?.let { updates["modelName"] = it.take(120) }
            citations?.let { updates["citations"] = it.take(30) }
            ref.update(updates).await()
        }
    }

    suspend fun deleteMessagesAfter(convId: String, messageIdsToDelete: List<String>): Result<Unit> {
        val uid = requireUserId()
        val col = userDoc(uid).collection("conversations").document(convId).collection("messages")
        return safeCall(OperationType.DELETE, col.path) {
            for (id in messageIdsToDelete) {
                col.document(id).delete().await()
            }
        }
    }

    // --- Memories ---
    fun observeMemories(uid: String): Flow<List<MemoryItem>> = flow {
        val path = "users/$uid/memories"
        emitAll(
            userDoc(uid).collection("memories")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(MemoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun saveMemory(
        category: String,
        fact: String,
        active: Boolean = true,
        sourceConvId: String = "",
        existingId: String? = null,
    ): Result<String> {
        val uid = requireUserId()
        val safeCat = if (category in listOf("background", "learning_style", "project", "goal", "preference")) {
            category
        } else {
            "preference"
        }
        val cleanFact = fact.trim().take(1000)
        if (cleanFact.isBlank()) return Result.failure(IllegalArgumentException("Memory cannot be blank"))
        val col = userDoc(uid).collection("memories")
        return if (existingId.isNullOrBlank()) {
            val ref = col.document()
            safeCall(OperationType.CREATE, ref.path) {
                val payload = mutableMapOf<String, Any>(
                    "category" to safeCat,
                    "fact" to cleanFact,
                    "active" to active,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (sourceConvId.isNotBlank()) payload["sourceConvId"] = sourceConvId.take(128)
                ref.set(payload).await()
                ref.id
            }
        } else {
            val ref = col.document(existingId)
            safeCall(OperationType.UPDATE, ref.path) {
                val updates = mutableMapOf<String, Any>(
                    "category" to safeCat,
                    "fact" to cleanFact,
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (sourceConvId.isNotBlank()) updates["sourceConvId"] = sourceConvId.take(128)
                ref.update(updates).await()
                existingId
            }
        }
    }

    suspend fun deleteMemory(memId: String): Result<Unit> {
        val uid = requireUserId()
        val ref = userDoc(uid).collection("memories").document(memId)
        return safeCall(OperationType.DELETE, ref.path) { ref.delete().await() }
    }

    // --- PDF Documents ---
    fun observeDocuments(uid: String): Flow<List<PdfDocumentMeta>> = flow {
        val path = "users/$uid/documents"
        emitAll(
            userDoc(uid).collection("documents")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(PdfDocumentMeta::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun createDocumentMeta(
        fileName: String,
        fileSizeBytes: Long,
        status: String = "processing",
    ): Result<String> {
        val uid = requireUserId()
        val ref = userDoc(uid).collection("documents").document()
        return safeCall(OperationType.CREATE, ref.path) {
            ref.set(
                mapOf(
                    "fileName" to fileName.trim().take(260).ifBlank { "Document.pdf" },
                    "fileSizeBytes" to fileSizeBytes.coerceIn(0L, 200_000_000L),
                    "pageCount" to 0L,
                    "chunkCount" to 0L,
                    "status" to status,
                    "summary" to "",
                    "importantQuestions" to "",
                    "revisionNotes" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            ref.id
        }
    }

    suspend fun updateDocumentMeta(
        docId: String,
        pageCount: Long? = null,
        chunkCount: Long? = null,
        status: String? = null,
        summary: String? = null,
        importantQuestions: String? = null,
        revisionNotes: String? = null,
        errorMessage: String? = null,
    ): Result<Unit> {
        val uid = requireUserId()
        val ref = userDoc(uid).collection("documents").document(docId)
        return safeCall(OperationType.UPDATE, ref.path) {
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            pageCount?.let { updates["pageCount"] = it.coerceIn(0L, 5000L) }
            chunkCount?.let { updates["chunkCount"] = it.coerceIn(0L, 50000L) }
            status?.let { updates["status"] = if (it in listOf("processing", "ready", "error")) it else "error" }
            summary?.let { updates["summary"] = it.take(20000) }
            importantQuestions?.let { updates["importantQuestions"] = it.take(40000) }
            revisionNotes?.let { updates["revisionNotes"] = it.take(60000) }
            errorMessage?.let { updates["errorMessage"] = it.take(1000) }
            ref.update(updates).await()
        }
    }

    suspend fun deleteDocumentMeta(docId: String): Result<Unit> {
        val uid = requireUserId()
        val ref = userDoc(uid).collection("documents").document(docId)
        return safeCall(OperationType.DELETE, ref.path) { ref.delete().await() }
    }

    // --- Subjects ---
    fun observeSubjects(uid: String): Flow<List<SubjectItem>> = flow {
        val path = "users/$uid/subjects"
        emitAll(
            userDoc(uid).collection("subjects")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { it.toObjects(SubjectItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun saveSubject(
        name: String,
        code: String = "",
        targetHours: Long = 12L,
        completedHours: Long = 0L,
        examDateMillis: Long? = null,
        existingId: String? = null,
    ): Result<String> {
        val uid = requireUserId()
        val cleanName = name.trim().take(120)
        if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("Subject name required"))
        val col = userDoc(uid).collection("subjects")
        return if (existingId.isNullOrBlank()) {
            val ref = col.document()
            safeCall(OperationType.CREATE, ref.path) {
                val payload = mutableMapOf<String, Any>(
                    "name" to cleanName,
                    "code" to code.trim().take(40),
                    "targetHours" to targetHours.coerceIn(0L, 2000L),
                    "completedHours" to completedHours.coerceIn(0L, 2000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                examDateMillis?.let { payload["examDateMillis"] = it }
                ref.set(payload).await()
                ref.id
            }
        } else {
            val ref = col.document(existingId)
            safeCall(OperationType.UPDATE, ref.path) {
                val updates = mutableMapOf<String, Any>(
                    "name" to cleanName,
                    "code" to code.trim().take(40),
                    "targetHours" to targetHours.coerceIn(0L, 2000L),
                    "completedHours" to completedHours.coerceIn(0L, 2000L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                examDateMillis?.let { updates["examDateMillis"] = it }
                ref.update(updates).await()
                existingId
            }
        }
    }

    suspend fun deleteSubject(subjectId: String): Result<Unit> {
        val uid = requireUserId()
        val ref = userDoc(uid).collection("subjects").document(subjectId)
        return safeCall(OperationType.DELETE, ref.path) { ref.delete().await() }
    }

    // --- Study Tasks ---
    fun observeStudyTasks(uid: String): Flow<List<StudyTask>> = flow {
        val path = "users/$uid/studyTasks"
        emitAll(
            userDoc(uid).collection("studyTasks")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(StudyTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun addStudyTask(
        title: String,
        subjectName: String,
        category: String = "study",
        scheduledDate: String = todayDateKey(),
        durationMinutes: Long = 45L,
    ): Result<String> {
        val uid = requireUserId()
        val cleanTitle = title.trim().take(200)
        if (cleanTitle.isBlank()) return Result.failure(IllegalArgumentException("Task title required"))
        val safeCat = if (category in listOf("study", "python", "notes")) category else "study"
        val ref = userDoc(uid).collection("studyTasks").document()
        return safeCall(OperationType.CREATE, ref.path) {
            ref.set(
                mapOf(
                    "title" to cleanTitle,
                    "subjectName" to subjectName.trim().take(120).ifBlank { "General" },
                    "category" to safeCat,
                    "completed" to false,
                    "scheduledDate" to scheduledDate.take(30),
                    "durationMinutes" to durationMinutes.coerceIn(0L, 1440L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            ref.id
        }
    }

    suspend fun toggleStudyTask(taskId: String, completed: Boolean): Result<Unit> {
        val uid = requireUserId()
        val ref = userDoc(uid).collection("studyTasks").document(taskId)
        return safeCall(OperationType.UPDATE, ref.path) {
            ref.update(
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }

    suspend fun deleteStudyTask(taskId: String): Result<Unit> {
        val uid = requireUserId()
        val ref = userDoc(uid).collection("studyTasks").document(taskId)
        return safeCall(OperationType.DELETE, ref.path) { ref.delete().await() }
    }

    // --- Quiz Sets ---
    fun observeQuizSets(uid: String): Flow<List<QuizSet>> = flow {
        val path = "users/$uid/quizSets"
        emitAll(
            userDoc(uid).collection("quizSets")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(QuizSet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun saveQuizSet(
        title: String,
        sourceLabel: String,
        questions: List<QuizQuestion>,
    ): Result<String> {
        val uid = requireUserId()
        val ref = userDoc(uid).collection("quizSets").document()
        val mapped = questions.take(40).map { q ->
            mapOf(
                "question" to q.question.take(500),
                "options" to q.options.take(6).map { it.take(300) },
                "correctIndex" to q.correctIndex.coerceIn(0, (q.options.size - 1).coerceAtLeast(0)),
                "explanation" to q.explanation.take(600),
            )
        }
        return safeCall(OperationType.CREATE, ref.path) {
            ref.set(
                mapOf(
                    "title" to title.trim().take(200).ifBlank { "Quiz" },
                    "sourceLabel" to sourceLabel.trim().take(200),
                    "questionCount" to mapped.size.toLong(),
                    "bestScore" to 0L,
                    "attempts" to 0L,
                    "questions" to mapped,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            ref.id
        }
    }

    suspend fun recordQuizScore(quizId: String, score: Long, previousBest: Long, attempts: Long): Result<Unit> {
        val uid = requireUserId()
        val ref = userDoc(uid).collection("quizSets").document(quizId)
        return safeCall(OperationType.UPDATE, ref.path) {
            ref.update(
                mapOf(
                    "bestScore" to maxOf(score, previousBest).coerceIn(0L, 40L),
                    "attempts" to (attempts + 1L).coerceAtMost(10000L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }

    suspend fun deleteQuizSet(quizId: String): Result<Unit> {
        val uid = requireUserId()
        val ref = userDoc(uid).collection("quizSets").document(quizId)
        return safeCall(OperationType.DELETE, ref.path) { ref.delete().await() }
    }

    // --- Flashcards ---
    fun observeFlashcardDecks(uid: String): Flow<List<FlashcardDeck>> = flow {
        val path = "users/$uid/flashcardDecks"
        emitAll(
            userDoc(uid).collection("flashcardDecks")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(FlashcardDeck::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun saveFlashcardDeck(
        title: String,
        sourceLabel: String,
        cards: List<Flashcard>,
    ): Result<String> {
        val uid = requireUserId()
        val ref = userDoc(uid).collection("flashcardDecks").document()
        val mapped = cards.take(60).map { c ->
            mapOf(
                "front" to c.front.take(400),
                "back" to c.back.take(800),
                "confidence" to c.confidence.ifBlank { "new" },
            )
        }
        return safeCall(OperationType.CREATE, ref.path) {
            ref.set(
                mapOf(
                    "title" to title.trim().take(200).ifBlank { "Flashcards" },
                    "sourceLabel" to sourceLabel.trim().take(200),
                    "cardCount" to mapped.size.toLong(),
                    "masteredCount" to mapped.count { it["confidence"] == "easy" }.toLong(),
                    "cards" to mapped,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            ref.id
        }
    }

    suspend fun updateFlashcardDeck(deckId: String, cards: List<Flashcard>): Result<Unit> {
        val uid = requireUserId()
        val ref = userDoc(uid).collection("flashcardDecks").document(deckId)
        val mapped = cards.take(60).map { c ->
            mapOf(
                "front" to c.front.take(400),
                "back" to c.back.take(800),
                "confidence" to c.confidence.ifBlank { "new" },
            )
        }
        return safeCall(OperationType.UPDATE, ref.path) {
            ref.update(
                mapOf(
                    "cards" to mapped,
                    "masteredCount" to mapped.count { it["confidence"] == "easy" }.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }

    suspend fun deleteFlashcardDeck(deckId: String): Result<Unit> {
        val uid = requireUserId()
        val ref = userDoc(uid).collection("flashcardDecks").document(deckId)
        return safeCall(OperationType.DELETE, ref.path) { ref.delete().await() }
    }

    // --- Activity Feed ---
    fun observeActivity(uid: String): Flow<List<ActivityItem>> = flow {
        val path = "users/$uid/activity"
        emitAll(
            userDoc(uid).collection("activity")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(12)
                .snapshots()
                .map { it.toObjects(ActivityItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun logActivity(
        title: String,
        type: String,
        targetRoute: String,
        targetId: String = "",
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeType = if (type in listOf("pdf", "python", "study", "chat", "notes")) type else "chat"
        val ref = userDoc(uid).collection("activity").document()
        return safeCall(OperationType.CREATE, ref.path) {
            ref.set(
                mapOf(
                    "title" to title.trim().take(240),
                    "type" to safeType,
                    "targetRoute" to targetRoute.take(60),
                    "targetId" to targetId.take(128),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }
}
