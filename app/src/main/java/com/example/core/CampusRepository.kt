package com.example.core

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

fun todayDateKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
    timeZone = TimeZone.getDefault()
}.format(Date())

/**
 * Repository backed by CampusMind's Cloudflare D1 REST backend (`https://campusmind.krishpatil.workers.dev/api/...`).
 * Uses a single `/api/sync` bootstrap per session and maintains reactive `StateFlow` caches across screens.
 */
class CampusRepository(context: Context) {

    private val appContext = context.applicationContext
    private val sessionStore = CloudflareSessionStore(appContext)
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(45, TimeUnit.SECONDS)
            .build()
    }

    private val syncMutex = Mutex()
    @Volatile
    private var syncedUid: String? = null

    private val _profile = MutableStateFlow<UserProfile?>(null)
    private val _conversations = MutableStateFlow<List<Conversation>>(emptyList())
    private val _memories = MutableStateFlow<List<MemoryItem>>(emptyList())
    private val _documents = MutableStateFlow<List<PdfDocumentMeta>>(emptyList())
    private val _subjects = MutableStateFlow<List<SubjectItem>>(emptyList())
    private val _studyTasks = MutableStateFlow<List<StudyTask>>(emptyList())
    private val _quizSets = MutableStateFlow<List<QuizSet>>(emptyList())
    private val _flashcardDecks = MutableStateFlow<List<FlashcardDeck>>(emptyList())
    private val _activity = MutableStateFlow<List<ActivityItem>>(emptyList())
    private val _messagesByConv = ConcurrentHashMap<String, MutableStateFlow<List<ChatMessage>>>()

    private fun messageFlowFor(convId: String): MutableStateFlow<List<ChatMessage>> =
        _messagesByConv.getOrPut(convId) { MutableStateFlow(emptyList()) }

    private suspend fun requireToken(): String {
        val token = sessionStore.getSessionToken()
        if (token.isBlank()) {
            throw CloudApiException(401, "Session missing. Please sign in again.", "/api/auth")
        }
        return token
    }

    private suspend fun ensureInitialSync(uid: String, force: Boolean = false): Result<Unit> =
        syncMutex.withLock {
            if (!force && syncedUid == uid) {
                return@withLock Result.success(Unit)
            }
            val result = apiRequest(method = "GET", path = "/api/sync")
            if (result.isFailure) {
                return@withLock Result.failure(result.exceptionOrNull()!!)
            }
            val root = result.getOrThrow()
            root.optJSONObject("profile")?.let { _profile.value = parseUserProfile(it) }
                ?: run { _profile.value = null }
            _conversations.value = parseArray(root.optJSONArray("conversations"), ::parseConversation)
            _memories.value = parseArray(root.optJSONArray("memories"), ::parseMemoryItem)
            _documents.value = parseArray(root.optJSONArray("documents"), ::parseDocumentMeta)
            _subjects.value = parseArray(root.optJSONArray("subjects"), ::parseSubjectItem)
            _studyTasks.value = parseArray(root.optJSONArray("studyTasks"), ::parseStudyTask)
            _quizSets.value = parseArray(root.optJSONArray("quizSets"), ::parseQuizSet)
            _flashcardDecks.value = parseArray(root.optJSONArray("flashcardDecks"), ::parseFlashcardDeck)
            _activity.value = parseArray(root.optJSONArray("activity"), ::parseActivityItem)
            syncedUid = uid
            Result.success(Unit)
        }

    suspend fun refreshAll(uid: String): Result<Unit> = ensureInitialSync(uid, force = true)

    private suspend fun apiRequest(
        method: String,
        path: String,
        body: JSONObject? = null,
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        try {
            val token = requireToken()
            val reqBuilder = Request.Builder()
                .url("${CloudflareSessionStore.BASE_URL}$path")
                .header("Authorization", "Bearer $token")
            when (method.uppercase(Locale.US)) {
                "GET" -> reqBuilder.get()
                "DELETE" -> reqBuilder.delete(body?.toString()?.toRequestBody(jsonMediaType))
                "POST" -> reqBuilder.post((body?.toString() ?: "{}").toRequestBody(jsonMediaType))
                "PUT" -> reqBuilder.put((body?.toString() ?: "{}").toRequestBody(jsonMediaType))
                "PATCH" -> reqBuilder.patch((body?.toString() ?: "{}").toRequestBody(jsonMediaType))
                else -> reqBuilder.method(method, body?.toString()?.toRequestBody(jsonMediaType))
            }
            httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val json = runCatching { JSONObject(raw) }.getOrNull() ?: JSONObject()
                if (!resp.isSuccessful) {
                    if (resp.code == 401) {
                        runCatching { sessionStore.clearSession() }
                    }
                    val message = json.optString("error")
                        .ifBlank { "Server request failed (HTTP ${resp.code})" }
                    return@withContext Result.failure(CloudApiException(resp.code, message, path))
                }
                Result.success(json)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ───────── User Profile ─────────

    fun observeProfile(uid: String): Flow<UserProfile?> = flow {
        val syncResult = ensureInitialSync(uid)
        if (syncResult.isFailure) {
            handleFirestoreError(syncResult.exceptionOrNull()!!, OperationType.GET, "/api/sync")
        }
        emitAll(_profile)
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
        existingCreatedAtMillis: Long? = null,
        currentStreak: Long = 1L,
    ): Result<Unit> = runCatching {
        val payload = JSONObject()
            .put("displayName", displayName)
            .put("stream", stream)
            .put("semester", semester)
            .put("preferredLanguage", preferredLanguage)
            .put("knowledgeLevel", knowledgeLevel)
            .put("onboardingCompleted", onboardingCompleted)
            .put("studyStreak", currentStreak)
            .put("lastActiveDate", todayDateKey())
            .put("photoUrl", photoUrl)
            .put("examFocus", examFocus)
        val json = apiRequest("PUT", "/api/profile", payload).getOrElse {
            handleFirestoreError(it, OperationType.WRITE, "/api/profile")
        }
        val parsed = json.optJSONObject("profile")?.let(::parseUserProfile) ?: UserProfile(
            id = _profile.value?.id.orEmpty(),
            displayName = displayName,
            stream = stream,
            semester = semester,
            preferredLanguage = preferredLanguage,
            knowledgeLevel = knowledgeLevel,
            onboardingCompleted = onboardingCompleted,
            studyStreak = currentStreak,
            lastActiveDate = todayDateKey(),
            photoUrl = photoUrl,
            examFocus = examFocus,
            createdAtMillis = existingCreatedAtMillis ?: System.currentTimeMillis(),
            updatedAtMillis = System.currentTimeMillis(),
        )
        _profile.value = parsed
        sessionStore.updateSessionProfile(parsed.displayName, parsed.photoUrl)
    }

    suspend fun bumpDailyStreak(profile: UserProfile): Result<Unit> = runCatching {
        val today = todayDateKey()
        if (profile.lastActiveDate == today) return@runCatching
        val payload = JSONObject().put("today", today)
        val json = apiRequest("POST", "/api/profile/streak", payload).getOrElse {
            handleFirestoreError(it, OperationType.UPDATE, "/api/profile/streak")
        }
        val parsed = json.optJSONObject("profile")?.let(::parseUserProfile)
        if (parsed != null) {
            _profile.value = parsed
        } else {
            _profile.value = profile.copy(
                studyStreak = profile.studyStreak + 1L,
                lastActiveDate = today,
                updatedAtMillis = System.currentTimeMillis(),
            )
        }
    }

    // ───────── Conversations & Messages ─────────

    fun observeConversations(uid: String): Flow<List<Conversation>> = flow {
        runCatching { ensureInitialSync(uid) }
        emitAll(_conversations)
    }

    fun observeMessages(uid: String, convId: String): Flow<List<ChatMessage>> = flow {
        val flowState = messageFlowFor(convId)
        val res = apiRequest("GET", "/api/conversations/$convId/messages")
        res.getOrNull()?.let { root ->
            flowState.value = parseArray(root.optJSONArray("messages"), ::parseChatMessage)
        }
        emitAll(flowState)
    }

    suspend fun createConversation(
        title: String,
        personaId: String,
        attachedDocIds: List<String> = emptyList(),
    ): Result<String> = runCatching {
        val payload = JSONObject()
            .put("title", title)
            .put("personaId", personaId)
            .put("attachedDocIds", JSONArray(attachedDocIds))
        val json = apiRequest("POST", "/api/conversations", payload).getOrElse {
            handleFirestoreError(it, OperationType.CREATE, "/api/conversations")
        }
        val created = json.optJSONObject("conversation")?.let(::parseConversation)
        val id = json.optString("id").ifBlank { created?.id.orEmpty() }
        val item = created ?: Conversation(
            id = id,
            title = title,
            personaId = personaId,
            attachedDocIds = attachedDocIds,
            createdAtMillis = System.currentTimeMillis(),
            updatedAtMillis = System.currentTimeMillis(),
        )
        _conversations.value = listOf(item) + _conversations.value.filterNot { it.id == item.id }
        id
    }

    suspend fun updateConversation(
        convId: String,
        title: String? = null,
        personaId: String? = null,
        summary: String? = null,
        attachedDocIds: List<String>? = null,
        lastMessagePreview: String? = null,
        messageCount: Long? = null,
    ): Result<Unit> = runCatching {
        val payload = JSONObject()
        title?.let { payload.put("title", it) }
        personaId?.let { payload.put("personaId", it) }
        summary?.let { payload.put("summary", it) }
        attachedDocIds?.let { payload.put("attachedDocIds", JSONArray(it)) }
        lastMessagePreview?.let { payload.put("lastMessagePreview", it) }
        messageCount?.let { payload.put("messageCount", it) }
        val json = apiRequest("PATCH", "/api/conversations/$convId", payload).getOrElse {
            handleFirestoreError(it, OperationType.UPDATE, "/api/conversations/$convId")
        }
        val updated = json.optJSONObject("conversation")?.let(::parseConversation)
        _conversations.value = _conversations.value.map { existing ->
            if (existing.id != convId) existing
            else updated ?: existing.copy(
                title = title ?: existing.title,
                personaId = personaId ?: existing.personaId,
                summary = summary ?: existing.summary,
                attachedDocIds = attachedDocIds ?: existing.attachedDocIds,
                lastMessagePreview = lastMessagePreview ?: existing.lastMessagePreview,
                messageCount = messageCount ?: existing.messageCount,
                updatedAtMillis = System.currentTimeMillis(),
            )
        }
    }

    suspend fun deleteConversation(convId: String): Result<Unit> = runCatching {
        apiRequest("DELETE", "/api/conversations/$convId").getOrElse {
            handleFirestoreError(it, OperationType.DELETE, "/api/conversations/$convId")
        }
        _conversations.value = _conversations.value.filterNot { it.id == convId }
        _messagesByConv.remove(convId)
    }

    suspend fun clearConversationMessages(convId: String): Result<Unit> = runCatching {
        apiRequest("POST", "/api/conversations/$convId/clear").getOrElse {
            handleFirestoreError(it, OperationType.DELETE, "/api/conversations/$convId/clear")
        }
        messageFlowFor(convId).value = emptyList()
        _conversations.value = _conversations.value.map {
            if (it.id == convId) it.copy(lastMessagePreview = "", messageCount = 0L, summary = "")
            else it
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
    ): Result<String> = runCatching {
        val payload = JSONObject()
            .put("role", role)
            .put("content", content)
            .put("personaId", personaId)
            .put("provider", provider)
            .put("modelName", modelName)
            .put("citations", JSONArray(citations))
        val json = apiRequest("POST", "/api/conversations/$convId/messages", payload).getOrElse {
            handleFirestoreError(it, OperationType.CREATE, "/api/conversations/$convId/messages")
        }
        val created = json.optJSONObject("message")?.let(::parseChatMessage)
        val id = json.optString("id").ifBlank { created?.id.orEmpty() }
        val msg = created ?: ChatMessage(
            id = id,
            role = role,
            content = content,
            personaId = personaId,
            provider = provider,
            modelName = modelName,
            citations = citations,
            createdAtMillis = System.currentTimeMillis(),
        )
        val flowState = messageFlowFor(convId)
        flowState.value = flowState.value.filterNot { it.id == msg.id } + msg
        id
    }

    suspend fun updateMessageFeedback(
        convId: String,
        msgId: String,
        feedback: String,
    ): Result<Unit> = runCatching {
        val payload = JSONObject().put("feedback", feedback)
        val json = apiRequest("PATCH", "/api/conversations/$convId/messages/$msgId", payload).getOrElse {
            handleFirestoreError(it, OperationType.UPDATE, "/api/conversations/$convId/messages/$msgId")
        }
        val updated = json.optJSONObject("message")?.let(::parseChatMessage)
        val flowState = messageFlowFor(convId)
        flowState.value = flowState.value.map { existing ->
            if (existing.id != msgId) existing else updated ?: existing.copy(feedback = feedback)
        }
    }

    suspend fun updateMessageContent(
        convId: String,
        msgId: String,
        content: String,
        provider: String? = null,
        modelName: String? = null,
        citations: List<String>? = null,
    ): Result<Unit> = runCatching {
        val payload = JSONObject().put("content", content)
        provider?.let { payload.put("provider", it) }
        modelName?.let { payload.put("modelName", it) }
        citations?.let { payload.put("citations", JSONArray(it)) }
        val json = apiRequest("PATCH", "/api/conversations/$convId/messages/$msgId", payload).getOrElse {
            handleFirestoreError(it, OperationType.UPDATE, "/api/conversations/$convId/messages/$msgId")
        }
        val updated = json.optJSONObject("message")?.let(::parseChatMessage)
        val flowState = messageFlowFor(convId)
        flowState.value = flowState.value.map { existing ->
            if (existing.id != msgId) existing
            else updated ?: existing.copy(
                content = content,
                provider = provider ?: existing.provider,
                modelName = modelName ?: existing.modelName,
                citations = citations ?: existing.citations,
            )
        }
    }

    suspend fun deleteMessagesAfter(
        convId: String,
        messageIdsToDelete: List<String>,
    ): Result<Unit> = runCatching {
        if (messageIdsToDelete.isEmpty()) return@runCatching
        val payload = JSONObject().put("ids", JSONArray(messageIdsToDelete))
        apiRequest("POST", "/api/conversations/$convId/messages/delete-batch", payload).getOrElse {
            handleFirestoreError(it, OperationType.DELETE, "/api/conversations/$convId/messages/delete-batch")
        }
        val toRemove = messageIdsToDelete.toSet()
        val flowState = messageFlowFor(convId)
        flowState.value = flowState.value.filterNot { it.id in toRemove }
    }

    // ───────── Long-Term Student Memory ─────────

    fun observeMemories(uid: String): Flow<List<MemoryItem>> = flow {
        runCatching { ensureInitialSync(uid) }
        emitAll(_memories)
    }

    suspend fun saveMemory(
        category: String,
        fact: String,
        active: Boolean = true,
        sourceConvId: String = "",
        existingId: String? = null,
    ): Result<String> = runCatching {
        if (existingId != null) {
            val payload = JSONObject()
                .put("category", category)
                .put("fact", fact)
                .put("active", active)
            val json = apiRequest("PATCH", "/api/memories/$existingId", payload).getOrElse {
                handleFirestoreError(it, OperationType.UPDATE, "/api/memories/$existingId")
            }
            val updated = json.optJSONObject("memory")?.let(::parseMemoryItem)
            _memories.value = _memories.value.map {
                if (it.id == existingId) updated ?: it.copy(category = category, fact = fact, active = active)
                else it
            }
            existingId
        } else {
            val payload = JSONObject()
                .put("category", category)
                .put("fact", fact)
                .put("active", active)
                .put("sourceConvId", sourceConvId)
            val json = apiRequest("POST", "/api/memories", payload).getOrElse {
                handleFirestoreError(it, OperationType.CREATE, "/api/memories")
            }
            val created = json.optJSONObject("memory")?.let(::parseMemoryItem)
            val id = json.optString("id").ifBlank { created?.id.orEmpty() }
            val item = created ?: MemoryItem(
                id = id,
                category = category,
                fact = fact,
                active = active,
                sourceConvId = sourceConvId,
                createdAtMillis = System.currentTimeMillis(),
                updatedAtMillis = System.currentTimeMillis(),
            )
            _memories.value = listOf(item) + _memories.value.filterNot { it.id == item.id }
            id
        }
    }

    suspend fun deleteMemory(memId: String): Result<Unit> = runCatching {
        apiRequest("DELETE", "/api/memories/$memId").getOrElse {
            handleFirestoreError(it, OperationType.DELETE, "/api/memories/$memId")
        }
        _memories.value = _memories.value.filterNot { it.id == memId }
    }

    // ───────── Study PDF Documents ─────────

    fun observeDocuments(uid: String): Flow<List<PdfDocumentMeta>> = flow {
        runCatching { ensureInitialSync(uid) }
        emitAll(_documents)
    }

    suspend fun createDocumentMeta(
        fileName: String,
        fileSizeBytes: Long,
        status: String = "processing",
    ): Result<String> = runCatching {
        val payload = JSONObject()
            .put("fileName", fileName)
            .put("fileSizeBytes", fileSizeBytes)
            .put("status", status)
        val json = apiRequest("POST", "/api/documents", payload).getOrElse {
            handleFirestoreError(it, OperationType.CREATE, "/api/documents")
        }
        val created = json.optJSONObject("document")?.let(::parseDocumentMeta)
        val id = json.optString("id").ifBlank { created?.id.orEmpty() }
        val item = created ?: PdfDocumentMeta(
            id = id,
            fileName = fileName,
            fileSizeBytes = fileSizeBytes,
            status = status,
            createdAtMillis = System.currentTimeMillis(),
            updatedAtMillis = System.currentTimeMillis(),
        )
        _documents.value = listOf(item) + _documents.value.filterNot { it.id == item.id }
        id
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
    ): Result<Unit> = runCatching {
        val payload = JSONObject()
        pageCount?.let { payload.put("pageCount", it) }
        chunkCount?.let { payload.put("chunkCount", it) }
        status?.let { payload.put("status", it) }
        summary?.let { payload.put("summary", it) }
        importantQuestions?.let { payload.put("importantQuestions", it) }
        revisionNotes?.let { payload.put("revisionNotes", it) }
        errorMessage?.let { payload.put("errorMessage", it) }
        val json = apiRequest("PATCH", "/api/documents/$docId", payload).getOrElse {
            handleFirestoreError(it, OperationType.UPDATE, "/api/documents/$docId")
        }
        val updated = json.optJSONObject("document")?.let(::parseDocumentMeta)
        _documents.value = _documents.value.map { existing ->
            if (existing.id != docId) existing
            else updated ?: existing.copy(
                pageCount = pageCount ?: existing.pageCount,
                chunkCount = chunkCount ?: existing.chunkCount,
                status = status ?: existing.status,
                summary = summary ?: existing.summary,
                importantQuestions = importantQuestions ?: existing.importantQuestions,
                revisionNotes = revisionNotes ?: existing.revisionNotes,
                errorMessage = errorMessage ?: existing.errorMessage,
                updatedAtMillis = System.currentTimeMillis(),
            )
        }
    }

    suspend fun deleteDocumentMeta(docId: String): Result<Unit> = runCatching {
        apiRequest("DELETE", "/api/documents/$docId").getOrElse {
            handleFirestoreError(it, OperationType.DELETE, "/api/documents/$docId")
        }
        _documents.value = _documents.value.filterNot { it.id == docId }
    }

    // ───────── Subjects & Study Planner ─────────

    fun observeSubjects(uid: String): Flow<List<SubjectItem>> = flow {
        runCatching { ensureInitialSync(uid) }
        emitAll(_subjects)
    }

    suspend fun saveSubject(
        name: String,
        code: String = "",
        targetHours: Long = 12L,
        completedHours: Long = 0L,
        examDateMillis: Long? = null,
        existingId: String? = null,
    ): Result<String> = runCatching {
        val payload = JSONObject()
            .put("name", name)
            .put("code", code)
            .put("targetHours", targetHours)
            .put("completedHours", completedHours)
        if (examDateMillis != null) {
            payload.put("examDateMillis", examDateMillis)
        } else {
            payload.put("examDateMillis", JSONObject.NULL)
        }

        if (existingId != null) {
            val json = apiRequest("PATCH", "/api/subjects/$existingId", payload).getOrElse {
                handleFirestoreError(it, OperationType.UPDATE, "/api/subjects/$existingId")
            }
            val updated = json.optJSONObject("subject")?.let(::parseSubjectItem)
            _subjects.value = _subjects.value.map {
                if (it.id == existingId) updated ?: it.copy(
                    name = name,
                    code = code,
                    targetHours = targetHours,
                    completedHours = completedHours,
                    examDateMillis = examDateMillis,
                    updatedAtMillis = System.currentTimeMillis(),
                ) else it
            }
            existingId
        } else {
            val json = apiRequest("POST", "/api/subjects", payload).getOrElse {
                handleFirestoreError(it, OperationType.CREATE, "/api/subjects")
            }
            val created = json.optJSONObject("subject")?.let(::parseSubjectItem)
            val id = json.optString("id").ifBlank { created?.id.orEmpty() }
            val item = created ?: SubjectItem(
                id = id,
                name = name,
                code = code,
                targetHours = targetHours,
                completedHours = completedHours,
                examDateMillis = examDateMillis,
                createdAtMillis = System.currentTimeMillis(),
                updatedAtMillis = System.currentTimeMillis(),
            )
            _subjects.value = listOf(item) + _subjects.value.filterNot { it.id == item.id }
            id
        }
    }

    suspend fun deleteSubject(subjectId: String): Result<Unit> = runCatching {
        apiRequest("DELETE", "/api/subjects/$subjectId").getOrElse {
            handleFirestoreError(it, OperationType.DELETE, "/api/subjects/$subjectId")
        }
        _subjects.value = _subjects.value.filterNot { it.id == subjectId }
    }

    fun observeStudyTasks(uid: String): Flow<List<StudyTask>> = flow {
        runCatching { ensureInitialSync(uid) }
        emitAll(_studyTasks)
    }

    suspend fun addStudyTask(
        title: String,
        subjectName: String,
        category: String = "study",
        scheduledDate: String = todayDateKey(),
        durationMinutes: Long = 45L,
    ): Result<String> = runCatching {
        val payload = JSONObject()
            .put("title", title)
            .put("subjectName", subjectName)
            .put("category", category)
            .put("scheduledDate", scheduledDate)
            .put("durationMinutes", durationMinutes)
        val json = apiRequest("POST", "/api/tasks", payload).getOrElse {
            handleFirestoreError(it, OperationType.CREATE, "/api/tasks")
        }
        val created = json.optJSONObject("task")?.let(::parseStudyTask)
        val id = json.optString("id").ifBlank { created?.id.orEmpty() }
        val item = created ?: StudyTask(
            id = id,
            title = title,
            subjectName = subjectName,
            category = category,
            scheduledDate = scheduledDate,
            durationMinutes = durationMinutes,
            completed = false,
            createdAtMillis = System.currentTimeMillis(),
            updatedAtMillis = System.currentTimeMillis(),
        )
        _studyTasks.value = _studyTasks.value + item
        id
    }

    suspend fun toggleStudyTask(taskId: String, completed: Boolean): Result<Unit> = runCatching {
        val payload = JSONObject().put("completed", completed)
        val json = apiRequest("PATCH", "/api/tasks/$taskId", payload).getOrElse {
            handleFirestoreError(it, OperationType.UPDATE, "/api/tasks/$taskId")
        }
        val updated = json.optJSONObject("task")?.let(::parseStudyTask)
        _studyTasks.value = _studyTasks.value.map {
            if (it.id == taskId) updated ?: it.copy(completed = completed, updatedAtMillis = System.currentTimeMillis())
            else it
        }
    }

    suspend fun deleteStudyTask(taskId: String): Result<Unit> = runCatching {
        apiRequest("DELETE", "/api/tasks/$taskId").getOrElse {
            handleFirestoreError(it, OperationType.DELETE, "/api/tasks/$taskId")
        }
        _studyTasks.value = _studyTasks.value.filterNot { it.id == taskId }
    }

    // ───────── Quiz Sets & Flashcard Decks ─────────

    fun observeQuizSets(uid: String): Flow<List<QuizSet>> = flow {
        runCatching { ensureInitialSync(uid) }
        emitAll(_quizSets)
    }

    suspend fun saveQuizSet(
        title: String,
        sourceLabel: String,
        questions: List<QuizQuestion>,
    ): Result<String> = runCatching {
        val qMaps = questions.map { q ->
            mapOf(
                "question" to q.question,
                "options" to q.options,
                "correctIndex" to q.correctIndex,
                "explanation" to q.explanation,
            )
        }
        val qArray = JSONArray().apply {
            questions.forEach { q ->
                put(
                    JSONObject()
                        .put("question", q.question)
                        .put("options", JSONArray(q.options))
                        .put("correctIndex", q.correctIndex)
                        .put("explanation", q.explanation)
                )
            }
        }
        val payload = JSONObject()
            .put("title", title)
            .put("sourceLabel", sourceLabel)
            .put("questions", qArray)
        val json = apiRequest("POST", "/api/quizzes", payload).getOrElse {
            handleFirestoreError(it, OperationType.CREATE, "/api/quizzes")
        }
        val created = json.optJSONObject("quiz")?.let(::parseQuizSet)
        val id = json.optString("id").ifBlank { created?.id.orEmpty() }
        val item = created ?: QuizSet(
            id = id,
            title = title,
            sourceLabel = sourceLabel,
            questions = qMaps,
            createdAtMillis = System.currentTimeMillis(),
            updatedAtMillis = System.currentTimeMillis(),
        )
        _quizSets.value = listOf(item) + _quizSets.value.filterNot { it.id == item.id }
        id
    }

    suspend fun recordQuizScore(
        quizId: String,
        score: Long,
        previousBest: Long,
        attempts: Long,
    ): Result<Unit> = runCatching {
        val payload = JSONObject()
            .put("score", score)
            .put("bestScore", maxOf(previousBest, score))
            .put("attempts", attempts + 1L)
        val json = apiRequest("PATCH", "/api/quizzes/$quizId", payload).getOrElse {
            handleFirestoreError(it, OperationType.UPDATE, "/api/quizzes/$quizId")
        }
        val updated = json.optJSONObject("quiz")?.let(::parseQuizSet)
        _quizSets.value = _quizSets.value.map {
            if (it.id == quizId) updated ?: it.copy(
                bestScore = maxOf(previousBest, score),
                attempts = attempts + 1L,
                updatedAtMillis = System.currentTimeMillis(),
            ) else it
        }
    }

    suspend fun deleteQuizSet(quizId: String): Result<Unit> = runCatching {
        apiRequest("DELETE", "/api/quizzes/$quizId").getOrElse {
            handleFirestoreError(it, OperationType.DELETE, "/api/quizzes/$quizId")
        }
        _quizSets.value = _quizSets.value.filterNot { it.id == quizId }
    }

    fun observeFlashcardDecks(uid: String): Flow<List<FlashcardDeck>> = flow {
        runCatching { ensureInitialSync(uid) }
        emitAll(_flashcardDecks)
    }

    suspend fun saveFlashcardDeck(
        title: String,
        sourceLabel: String,
        cards: List<Flashcard>,
    ): Result<String> = runCatching {
        val cMaps = cards.map { c ->
            mapOf(
                "front" to c.front,
                "back" to c.back,
                "confidence" to c.confidence,
            )
        }
        val cArray = JSONArray().apply {
            cards.forEach { c ->
                put(
                    JSONObject()
                        .put("front", c.front)
                        .put("back", c.back)
                        .put("confidence", c.confidence)
                )
            }
        }
        val payload = JSONObject()
            .put("title", title)
            .put("sourceLabel", sourceLabel)
            .put("cards", cArray)
        val json = apiRequest("POST", "/api/decks", payload).getOrElse {
            handleFirestoreError(it, OperationType.CREATE, "/api/decks")
        }
        val created = json.optJSONObject("deck")?.let(::parseFlashcardDeck)
        val id = json.optString("id").ifBlank { created?.id.orEmpty() }
        val item = created ?: FlashcardDeck(
            id = id,
            title = title,
            sourceLabel = sourceLabel,
            cards = cMaps,
            createdAtMillis = System.currentTimeMillis(),
            updatedAtMillis = System.currentTimeMillis(),
        )
        _flashcardDecks.value = listOf(item) + _flashcardDecks.value.filterNot { it.id == item.id }
        id
    }

    suspend fun updateFlashcardDeck(deckId: String, cards: List<Flashcard>): Result<Unit> = runCatching {
        val cMaps = cards.map { c ->
            mapOf(
                "front" to c.front,
                "back" to c.back,
                "confidence" to c.confidence,
            )
        }
        val cArray = JSONArray().apply {
            cards.forEach { c ->
                put(
                    JSONObject()
                        .put("front", c.front)
                        .put("back", c.back)
                        .put("confidence", c.confidence)
                )
            }
        }
        val payload = JSONObject().put("cards", cArray)
        val json = apiRequest("PATCH", "/api/decks/$deckId", payload).getOrElse {
            handleFirestoreError(it, OperationType.UPDATE, "/api/decks/$deckId")
        }
        val updated = json.optJSONObject("deck")?.let(::parseFlashcardDeck)
        _flashcardDecks.value = _flashcardDecks.value.map {
            if (it.id == deckId) updated ?: it.copy(
                cards = cMaps,
                updatedAtMillis = System.currentTimeMillis(),
            ) else it
        }
    }

    suspend fun deleteFlashcardDeck(deckId: String): Result<Unit> = runCatching {
        apiRequest("DELETE", "/api/decks/$deckId").getOrElse {
            handleFirestoreError(it, OperationType.DELETE, "/api/decks/$deckId")
        }
        _flashcardDecks.value = _flashcardDecks.value.filterNot { it.id == deckId }
    }

    // ───────── Recent Activity Feed ─────────

    fun observeActivity(uid: String): Flow<List<ActivityItem>> = flow {
        runCatching { ensureInitialSync(uid) }
        emitAll(_activity)
    }

    suspend fun logActivity(
        title: String,
        type: String,
        targetRoute: String,
        targetId: String = "",
    ): Result<Unit> = runCatching {
        val payload = JSONObject()
            .put("title", title)
            .put("type", type)
            .put("targetRoute", targetRoute)
            .put("targetId", targetId)
        val json = apiRequest("POST", "/api/activity", payload).getOrElse {
            handleFirestoreError(it, OperationType.CREATE, "/api/activity")
        }
        val created = json.optJSONObject("activity")?.let(::parseActivityItem)
        val id = json.optString("id").ifBlank { created?.id.orEmpty() }
        val item = created ?: ActivityItem(
            id = id,
            title = title,
            type = type,
            targetRoute = targetRoute,
            targetId = targetId,
            createdAtMillis = System.currentTimeMillis(),
        )
        _activity.value = (listOf(item) + _activity.value.filterNot { it.id == item.id }).take(40)
    }

    // ───────── JSON Parsers ─────────

    private fun <T> parseArray(arr: JSONArray?, mapper: (JSONObject) -> T): List<T> {
        if (arr == null) return emptyList()
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { add(mapper(it)) }
            }
        }
    }

    private fun parseStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                arr.optString(i).takeIf { it.isNotBlank() }?.let { add(it) }
            }
        }
    }

    private fun JSONObject.optCleanString(key: String, fallback: String = ""): String =
        if (isNull(key)) fallback else optString(key, fallback)

    private fun JSONObject.optMillis(vararg keys: String): Long? {
        for (key in keys) {
            if (!isNull(key)) {
                val v = optLong(key, -1L)
                if (v > 0L) return v
            }
        }
        return null
    }

    private fun parseUserProfile(obj: JSONObject): UserProfile = UserProfile(
        id = obj.optCleanString("id").ifBlank { obj.optCleanString("uid") },
        displayName = obj.optCleanString("displayName", "Student").ifBlank { "Student" },
        stream = obj.optCleanString("stream", "Engineering (B.Tech)").ifBlank { "Engineering (B.Tech)" },
        semester = obj.optCleanString("semester", "Semester 4").ifBlank { "Semester 4" },
        preferredLanguage = obj.optCleanString("preferredLanguage", "English").ifBlank { "English" },
        knowledgeLevel = obj.optCleanString("knowledgeLevel", "Intermediate").ifBlank { "Intermediate" },
        onboardingCompleted = obj.optBoolean("onboardingCompleted", false) ||
            obj.optInt("onboarding_completed", 0) == 1,
        studyStreak = obj.optLong("studyStreak", 1L),
        lastActiveDate = obj.optCleanString("lastActiveDate"),
        photoUrl = obj.optCleanString("photoUrl"),
        examFocus = obj.optCleanString("examFocus"),
        createdAtMillis = obj.optMillis("createdAtMillis", "createdAt", "created_at"),
        updatedAtMillis = obj.optMillis("updatedAtMillis", "updatedAt", "updated_at"),
    )

    private fun parseConversation(obj: JSONObject): Conversation = Conversation(
        id = obj.optCleanString("id"),
        title = obj.optCleanString("title", "New Study Session"),
        personaId = obj.optCleanString("personaId", "tutor"),
        summary = obj.optCleanString("summary"),
        attachedDocIds = parseStringList(obj.optJSONArray("attachedDocIds")),
        lastMessagePreview = obj.optCleanString("lastMessagePreview"),
        messageCount = obj.optLong("messageCount", 0L),
        createdAtMillis = obj.optMillis("createdAtMillis", "createdAt", "created_at"),
        updatedAtMillis = obj.optMillis("updatedAtMillis", "updatedAt", "updated_at"),
    )

    private fun parseChatMessage(obj: JSONObject): ChatMessage = ChatMessage(
        id = obj.optCleanString("id"),
        role = obj.optCleanString("role", "user"),
        content = obj.optCleanString("content"),
        personaId = obj.optCleanString("personaId", "tutor"),
        provider = obj.optCleanString("provider", "cloudflare"),
        modelName = obj.optCleanString("modelName"),
        citations = parseStringList(obj.optJSONArray("citations")),
        feedback = obj.optCleanString("feedback"),
        createdAtMillis = obj.optMillis("createdAtMillis", "createdAt", "created_at"),
    )

    private fun parseMemoryItem(obj: JSONObject): MemoryItem = MemoryItem(
        id = obj.optCleanString("id"),
        category = obj.optCleanString("category", "weakness"),
        fact = obj.optCleanString("fact"),
        active = obj.optBoolean("active", true),
        sourceConvId = obj.optCleanString("sourceConvId"),
        createdAtMillis = obj.optMillis("createdAtMillis", "createdAt", "created_at"),
        updatedAtMillis = obj.optMillis("updatedAtMillis", "updatedAt", "updated_at"),
    )

    private fun parseDocumentMeta(obj: JSONObject): PdfDocumentMeta = PdfDocumentMeta(
        id = obj.optCleanString("id"),
        fileName = obj.optCleanString("fileName"),
        fileSizeBytes = obj.optLong("fileSizeBytes", 0L),
        pageCount = obj.optLong("pageCount", 0L),
        chunkCount = obj.optLong("chunkCount", 0L),
        status = obj.optCleanString("status", "ready"),
        summary = obj.optCleanString("summary"),
        importantQuestions = obj.optCleanString("importantQuestions"),
        revisionNotes = obj.optCleanString("revisionNotes"),
        errorMessage = obj.optCleanString("errorMessage"),
        createdAtMillis = obj.optMillis("createdAtMillis", "createdAt", "created_at"),
        updatedAtMillis = obj.optMillis("updatedAtMillis", "updatedAt", "updated_at"),
    )

    private fun parseSubjectItem(obj: JSONObject): SubjectItem = SubjectItem(
        id = obj.optCleanString("id"),
        name = obj.optCleanString("name"),
        code = obj.optCleanString("code"),
        targetHours = obj.optLong("targetHours", 12L),
        completedHours = obj.optLong("completedHours", 0L),
        examDateMillis = obj.optMillis("examDateMillis"),
        createdAtMillis = obj.optMillis("createdAtMillis", "createdAt", "created_at"),
        updatedAtMillis = obj.optMillis("updatedAtMillis", "updatedAt", "updated_at"),
    )

    private fun parseStudyTask(obj: JSONObject): StudyTask = StudyTask(
        id = obj.optCleanString("id"),
        title = obj.optCleanString("title"),
        subjectName = obj.optCleanString("subjectName"),
        category = obj.optCleanString("category", "study"),
        scheduledDate = obj.optCleanString("scheduledDate", todayDateKey()),
        durationMinutes = obj.optLong("durationMinutes", 45L),
        completed = obj.optBoolean("completed", false) || obj.optInt("completed", 0) == 1,
        createdAtMillis = obj.optMillis("createdAtMillis", "createdAt", "created_at"),
        updatedAtMillis = obj.optMillis("updatedAtMillis", "updatedAt", "updated_at"),
    )

    private fun jsonArrayToMapList(arr: JSONArray?): List<Map<String, Any>> {
        if (arr == null) return emptyList()
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val map = linkedMapOf<String, Any>()
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val value = obj.opt(key)
                    if (value == null || value == JSONObject.NULL) continue
                    map[key] = if (value is JSONArray) {
                        (0 until value.length()).mapNotNull { j -> value.opt(j) }
                    } else {
                        value
                    }
                }
                add(map)
            }
        }
    }

    private fun parseQuizSet(obj: JSONObject): QuizSet {
        val arr = obj.optJSONArray("questions")
            ?: obj.optCleanString("questionsJson").takeIf { it.startsWith("[") }?.let { runCatching { JSONArray(it) }.getOrNull() }
        return QuizSet(
            id = obj.optCleanString("id"),
            title = obj.optCleanString("title"),
            sourceLabel = obj.optCleanString("sourceLabel"),
            questions = jsonArrayToMapList(arr),
            bestScore = obj.optLong("bestScore", 0L),
            attempts = obj.optLong("attempts", 0L),
            createdAtMillis = obj.optMillis("createdAtMillis", "createdAt", "created_at"),
            updatedAtMillis = obj.optMillis("updatedAtMillis", "updatedAt", "updated_at"),
        )
    }

    private fun parseFlashcardDeck(obj: JSONObject): FlashcardDeck {
        val arr = obj.optJSONArray("cards")
            ?: obj.optCleanString("cardsJson").takeIf { it.startsWith("[") }?.let { runCatching { JSONArray(it) }.getOrNull() }
        return FlashcardDeck(
            id = obj.optCleanString("id"),
            title = obj.optCleanString("title"),
            sourceLabel = obj.optCleanString("sourceLabel"),
            cards = jsonArrayToMapList(arr),
            createdAtMillis = obj.optMillis("createdAtMillis", "createdAt", "created_at"),
            updatedAtMillis = obj.optMillis("updatedAtMillis", "updatedAt", "updated_at"),
        )
    }

    private fun parseActivityItem(obj: JSONObject): ActivityItem = ActivityItem(
        id = obj.optCleanString("id"),
        title = obj.optCleanString("title"),
        type = obj.optCleanString("type"),
        targetRoute = obj.optCleanString("targetRoute"),
        targetId = obj.optCleanString("targetId"),
        createdAtMillis = obj.optMillis("createdAtMillis", "createdAt", "created_at"),
    )
}
