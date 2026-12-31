package com.example.core

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "CampusViewModel"
private const val STOP_TIMEOUT_MS = 5000L

@OptIn(ExperimentalCoroutinesApi::class)
class CampusViewModel(
    val uid: String,
    private val repository: CampusRepository,
    private val aiHub: AiEngineHub,
    private val pdfEngine: PdfRagEngine,
    val preferences: AppPreferences,
    private val sessionStore: CloudflareSessionStore,
) : ViewModel() {

    val aiConfig: StateFlow<AiEngineConfig> = combine(
        preferences.configFlow,
        sessionStore.sessionFlow,
    ) { cfg, sess ->
        cfg.copy(cloudflareSessionToken = sess?.token.orEmpty())
    }.stateIn(viewModelScope, SharingStarted.Eagerly, AiEngineConfig())

    private suspend fun resolveAiConfig(): AiEngineConfig {
        val cfg = aiConfig.value
        return if (cfg.cloudflareSessionToken.isBlank()) {
            cfg.copy(cloudflareSessionToken = sessionStore.getSessionToken())
        } else {
            cfg
        }
    }

    private fun <T> Flow<T>.safeState(default: T): StateFlow<T> =
        this.catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Stream error", error)
            _bannerError.value = error.localizedMessage ?: "Sync error occurred."
            emit(default)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), default)

    val profile: StateFlow<UserProfile?> = repository.observeProfile(uid).safeState(null)
    val conversations: StateFlow<List<Conversation>> = repository.observeConversations(uid).safeState(emptyList())
    val memories: StateFlow<List<MemoryItem>> = repository.observeMemories(uid).safeState(emptyList())
    val documents: StateFlow<List<PdfDocumentMeta>> = repository.observeDocuments(uid).safeState(emptyList())
    val subjects: StateFlow<List<SubjectItem>> = repository.observeSubjects(uid).safeState(emptyList())
    val studyTasks: StateFlow<List<StudyTask>> = repository.observeStudyTasks(uid).safeState(emptyList())
    val quizSets: StateFlow<List<QuizSet>> = repository.observeQuizSets(uid).safeState(emptyList())
    val flashcardDecks: StateFlow<List<FlashcardDeck>> = repository.observeFlashcardDecks(uid).safeState(emptyList())
    val activityItems: StateFlow<List<ActivityItem>> = repository.observeActivity(uid).safeState(emptyList())

    private val _profileLoaded = MutableStateFlow(false)
    val profileLoaded: StateFlow<Boolean> = _profileLoaded.asStateFlow()

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    private val _activePdfConvId = MutableStateFlow<String?>(null)
    val activePdfConvId: StateFlow<String?> = _activePdfConvId.asStateFlow()

    private val _selectedPersonaId = MutableStateFlow("campus_assistant")
    val selectedPersonaId: StateFlow<String> = _selectedPersonaId.asStateFlow()

    private val _activePdfDocIds = MutableStateFlow<List<String>>(emptyList())
    val activePdfDocIds: StateFlow<List<String>> = _activePdfDocIds.asStateFlow()

    val activeMessages: StateFlow<List<ChatMessage>> = _activeConversationId
        .flatMapLatest { convId ->
            if (convId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeMessages(uid, convId)
        }
        .safeState(emptyList())

    val activePdfMessages: StateFlow<List<ChatMessage>> = _activePdfConvId
        .flatMapLatest { convId ->
            if (convId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeMessages(uid, convId)
        }
        .safeState(emptyList())

    // Streaming state
    private val _isStreaming = MutableStateFlow(false)
    val isStreaming: StateFlow<Boolean> = _isStreaming.asStateFlow()

    private val _streamingTarget = MutableStateFlow("chat") // "chat" | "pdf"
    val streamingTarget: StateFlow<String> = _streamingTarget.asStateFlow()

    private val _streamingText = MutableStateFlow("")
    val streamingText: StateFlow<String> = _streamingText.asStateFlow()

    private val _streamingModel = MutableStateFlow("")
    val streamingModel: StateFlow<String> = _streamingModel.asStateFlow()

    private val _fallbackNotice = MutableStateFlow<String?>(null)
    val fallbackNotice: StateFlow<String?> = _fallbackNotice.asStateFlow()

    private val _streamingCitations = MutableStateFlow<List<String>>(emptyList())
    val streamingCitations: StateFlow<List<String>> = _streamingCitations.asStateFlow()

    // PDF ingestion state
    private val _isUploadingPdf = MutableStateFlow(false)
    val isUploadingPdf: StateFlow<Boolean> = _isUploadingPdf.asStateFlow()

    private val _pdfStatusText = MutableStateFlow("")
    val pdfStatusText: StateFlow<String> = _pdfStatusText.asStateFlow()

    // Study / Notes artifact state
    private val _isGeneratingArtifact = MutableStateFlow(false)
    val isGeneratingArtifact: StateFlow<Boolean> = _isGeneratingArtifact.asStateFlow()

    private val _artifactStatus = MutableStateFlow("")
    val artifactStatus: StateFlow<String> = _artifactStatus.asStateFlow()

    // AI Studio state
    private val _isGeneratingImage = MutableStateFlow(false)
    val isGeneratingImage: StateFlow<Boolean> = _isGeneratingImage.asStateFlow()
    private val _generatedImage = MutableStateFlow<android.graphics.Bitmap?>(null)
    val generatedImage: StateFlow<android.graphics.Bitmap?> = _generatedImage.asStateFlow()
    private val _imageError = MutableStateFlow<String?>(null)
    val imageError: StateFlow<String?> = _imageError.asStateFlow()

    private val _isGeneratingGraph = MutableStateFlow(false)
    val isGeneratingGraph: StateFlow<Boolean> = _isGeneratingGraph.asStateFlow()
    private val _graphSpec = MutableStateFlow<GraphSpec?>(null)
    val graphSpec: StateFlow<GraphSpec?> = _graphSpec.asStateFlow()
    private val _graphError = MutableStateFlow<String?>(null)
    val graphError: StateFlow<String?> = _graphError.asStateFlow()

    private val _isGeneratingExplainer = MutableStateFlow(false)
    val isGeneratingExplainer: StateFlow<Boolean> = _isGeneratingExplainer.asStateFlow()
    private val _explainerTopic = MutableStateFlow("")
    val explainerTopic: StateFlow<String> = _explainerTopic.asStateFlow()
    private val _explainerScenes = MutableStateFlow<List<ExplainerScene>>(emptyList())
    val explainerScenes: StateFlow<List<ExplainerScene>> = _explainerScenes.asStateFlow()
    private val _explainerError = MutableStateFlow<String?>(null)
    val explainerError: StateFlow<String?> = _explainerError.asStateFlow()
    private val _isGeneratingSceneImage = MutableStateFlow(false)
    val isGeneratingSceneImage: StateFlow<Boolean> = _isGeneratingSceneImage.asStateFlow()

    private val _isEvaluatingAnswer = MutableStateFlow(false)
    val isEvaluatingAnswer: StateFlow<Boolean> = _isEvaluatingAnswer.asStateFlow()
    private val _answerEvaluation = MutableStateFlow<AnswerEvaluation?>(null)
    val answerEvaluation: StateFlow<AnswerEvaluation?> = _answerEvaluation.asStateFlow()
    private val _evaluationError = MutableStateFlow<String?>(null)
    val evaluationError: StateFlow<String?> = _evaluationError.asStateFlow()

    private val _isGeneratingMindMap = MutableStateFlow(false)
    val isGeneratingMindMap: StateFlow<Boolean> = _isGeneratingMindMap.asStateFlow()
    private val _mindMapMarkdown = MutableStateFlow("")
    val mindMapMarkdown: StateFlow<String> = _mindMapMarkdown.asStateFlow()
    private val _mindMapError = MutableStateFlow<String?>(null)
    val mindMapError: StateFlow<String?> = _mindMapError.asStateFlow()

    // Global banners
    private val _bannerError = MutableStateFlow<String?>(null)
    val bannerError: StateFlow<String?> = _bannerError.asStateFlow()

    private val _bannerSuccess = MutableStateFlow<String?>(null)
    val bannerSuccess: StateFlow<String?> = _bannerSuccess.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private var streamJob: Job? = null

    init {
        viewModelScope.launch {
            repository.observeProfile(uid)
                .catch { error ->
                    if (error is CancellationException) throw error
                    _profileLoaded.value = true
                }
                .collect { loaded ->
                    _profileLoaded.value = true
                    if (loaded != null) {
                        repository.bumpDailyStreak(loaded)
                    }
                }
        }
        viewModelScope.launch {
            combine(documents, _activePdfDocIds) { docs, selected -> docs to selected }
                .collect { (docs, selected) ->
                    val readyDocs = docs.filter { it.status == "ready" }
                    if (readyDocs.isNotEmpty() && selected.none { id -> readyDocs.any { it.id == id } }) {
                        _activePdfDocIds.value = listOf(readyDocs.first().id)
                    }
                }
        }
    }

    fun clearBanners() {
        _bannerError.value = null
        _bannerSuccess.value = null
        _fallbackNotice.value = null
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectPersona(personaId: String) {
        _selectedPersonaId.value = personaId
    }

    fun selectConversation(convId: String?) {
        _activeConversationId.value = convId
        if (convId != null) {
            conversations.value.firstOrNull { it.id == convId }?.let {
                _selectedPersonaId.value = it.personaId
            }
        }
    }

    fun startNewConversation(personaId: String = _selectedPersonaId.value) {
        _selectedPersonaId.value = personaId
        _activeConversationId.value = null
        _streamingText.value = ""
        _fallbackNotice.value = null
    }

    fun togglePdfSelection(docId: String, multiSelect: Boolean = false) {
        val current = _activePdfDocIds.value.toMutableList()
        if (multiSelect) {
            if (docId in current) current.remove(docId) else current.add(docId)
            _activePdfDocIds.value = current
        } else {
            _activePdfDocIds.value = listOf(docId)
            _activePdfConvId.value = null
        }
    }

    fun loadPdfPagesForViewer(docId: String): List<Pair<Int, String>> =
        pdfEngine.loadDocumentPages(uid, docId)

    fun getLocalPdfFileForViewer(docId: String): java.io.File? =
        pdfEngine.getLocalPdfFile(uid, docId)

    // --- Onboarding & Profile ---
    fun completeOnboarding(
        displayName: String,
        stream: String,
        semester: String,
        preferredLanguage: String,
        knowledgeLevel: String,
        initialSubjects: List<String>,
        examDateMillis: Long?,
        photoUrl: String = "",
    ) {
        viewModelScope.launch {
            val res = repository.saveProfile(
                displayName = displayName,
                stream = stream,
                semester = semester,
                preferredLanguage = preferredLanguage,
                knowledgeLevel = knowledgeLevel,
                onboardingCompleted = true,
                photoUrl = photoUrl,
                examFocus = initialSubjects.firstOrNull().orEmpty(),
                existingCreatedAtMillis = profile.value?.createdAtMillis,
                currentStreak = profile.value?.studyStreak ?: 1L,
            )
            if (res.isFailure) {
                _bannerError.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to save profile."
                return@launch
            }
            initialSubjects.filter { it.isNotBlank() }.take(5).forEach { subject ->
                repository.saveSubject(
                    name = subject.trim(),
                    code = "",
                    targetHours = 12L,
                    completedHours = 0L,
                    examDateMillis = examDateMillis,
                )
            }
            if (stream.isNotBlank()) {
                repository.saveMemory(
                    category = "background",
                    fact = "Studying $stream ($semester), prefers ${languageLabel(preferredLanguage)} at $knowledgeLevel level.",
                )
            }
            preferences.updateConfig {
                it.copy(
                    voiceLocale = when (preferredLanguage) {
                        "hi" -> "hi-IN"
                        "hinglish" -> "en-IN"
                        else -> "en-IN"
                    }
                )
            }
            repository.logActivity(
                title = "Personalized CampusMind for $stream",
                type = "study",
                targetRoute = "dashboard",
            )
        }
    }

    fun updateProfileDetails(
        displayName: String,
        stream: String,
        semester: String,
        preferredLanguage: String,
        knowledgeLevel: String,
        examFocus: String,
    ) {
        viewModelScope.launch {
            val res = repository.saveProfile(
                displayName = displayName,
                stream = stream,
                semester = semester,
                preferredLanguage = preferredLanguage,
                knowledgeLevel = knowledgeLevel,
                onboardingCompleted = true,
                photoUrl = profile.value?.photoUrl.orEmpty(),
                examFocus = examFocus,
                existingCreatedAtMillis = profile.value?.createdAtMillis,
                currentStreak = profile.value?.studyStreak ?: 1L,
            )
            if (res.isSuccess) {
                _bannerSuccess.value = "Profile updated."
            } else {
                _bannerError.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to update profile."
            }
        }
    }

    // --- Chat & PDF Q&A Sending ---
    fun sendChatMessage(
        text: String,
        personaId: String = _selectedPersonaId.value,
        isPdfMode: Boolean = false,
        attachedDocIdsOverride: List<String>? = null,
        onReplyReady: ((String) -> Unit)? = null,
    ) {
        val cleanText = text.trim()
        if (cleanText.isBlank() || _isStreaming.value) return
        val docIds = attachedDocIdsOverride ?: if (isPdfMode) _activePdfDocIds.value else emptyList()

        streamJob?.cancel()
        streamJob = viewModelScope.launch {
            _bannerError.value = null
            _fallbackNotice.value = null
            _streamingTarget.value = if (isPdfMode) "pdf" else "chat"
            _streamingText.value = ""
            _streamingCitations.value = emptyList()
            _isStreaming.value = true

            try {
                // Ensure conversation exists
                val currentConvId = if (isPdfMode) _activePdfConvId.value else _activeConversationId.value
                val convId = if (currentConvId.isNullOrBlank()) {
                    val createdId = repository.createConversation(
                        title = cleanText.take(60),
                        personaId = if (isPdfMode) "campus_assistant" else personaId,
                        attachedDocIds = docIds,
                    ).getOrThrow()
                    if (isPdfMode) _activePdfConvId.value = createdId else _activeConversationId.value = createdId
                    createdId
                } else {
                    currentConvId
                }

                val existingTurns = if (isPdfMode) activePdfMessages.value else activeMessages.value
                val cfg = resolveAiConfig()

                repository.addMessage(
                    convId = convId,
                    role = "user",
                    content = cleanText,
                    personaId = personaId,
                    provider = "user",
                    modelName = "",
                ).getOrThrow()

                // Retrieve RAG chunks if PDFs attached
                val retrievedChunks = if (docIds.isNotEmpty()) {
                    pdfEngine.retrieveTopChunks(uid, docIds, cleanText, topK = 6)
                } else {
                    emptyList()
                }
                val citationLabels = retrievedChunks
                    .map { "${it.fileName.substringBeforeLast(".")} p.${it.pageNumber}" }
                    .distinct()
                    .take(8)
                _streamingCitations.value = citationLabels

                // Build rolling summary if history exceeds threshold
                var rollingSummary = conversations.value.firstOrNull { it.id == convId }?.summary.orEmpty()
                val recentHistoryTurns = if (existingTurns.size > cfg.summaryThreshold) {
                    val older = existingTurns.dropLast(6).map { AiTurn(it.role, it.content) }
                    rollingSummary = runCatching {
                        aiHub.summarizeHistory(rollingSummary, older, cfg)
                    }.getOrDefault(rollingSummary)
                    if (rollingSummary.isNotBlank()) {
                        repository.updateConversation(convId = convId, summary = rollingSummary)
                    }
                    existingTurns.takeLast(6).map { AiTurn(it.role, it.content) }
                } else {
                    existingTurns.map { AiTurn(it.role, it.content) }
                }

                val systemInstruction = buildSystemPrompt(
                    personaId = personaId,
                    isPdfMode = isPdfMode,
                    rollingSummary = rollingSummary,
                    retrievedChunks = retrievedChunks,
                )

                var finalText = ""
                var usedProvider = cfg.activeProvider
                var usedModel = when (cfg.activeProvider) {
                    "cloudflare" -> cfg.cloudflareModel
                    "openrouter" -> cfg.openRouterModel
                    else -> cfg.primaryGeminiModel
                }

                aiHub.streamLive(
                    AiRequest(
                        systemInstruction = systemInstruction,
                        history = recentHistoryTurns,
                        userPrompt = cleanText,
                        config = cfg,
                        useCache = false,
                    )
                ).collect { event ->
                    when (event) {
                        is AiStreamEvent.Delta -> {
                            _streamingText.value += event.text
                            _streamingModel.value = event.modelName
                            usedProvider = event.provider
                            usedModel = event.modelName
                        }
                        is AiStreamEvent.FallbackNotice -> {
                            _fallbackNotice.value = event.message
                        }
                        is AiStreamEvent.Done -> {
                            finalText = event.fullText
                            usedProvider = event.provider
                            usedModel = event.modelName
                        }
                    }
                }

                if (finalText.isBlank()) finalText = _streamingText.value
                if (finalText.isNotBlank()) {
                    repository.addMessage(
                        convId = convId,
                        role = "assistant",
                        content = finalText,
                        personaId = personaId,
                        provider = usedProvider,
                        modelName = usedModel,
                        citations = citationLabels,
                    )
                    repository.updateConversation(
                        convId = convId,
                        personaId = personaId,
                        lastMessagePreview = finalText.replace("\n", " ").take(140),
                        messageCount = (existingTurns.size + 2).toLong(),
                        attachedDocIds = docIds,
                    )
                    val actType = when {
                        isPdfMode -> "pdf"
                        personaId == "python_tutor" || personaId == "coding_assistant" -> "python"
                        personaId == "study_planner" -> "study"
                        else -> "chat"
                    }
                    repository.logActivity(
                        title = if (isPdfMode) "PDF Q&A: ${cleanText.take(48)}" else cleanText.take(56),
                        type = actType,
                        targetRoute = if (isPdfMode) "pdf_qa" else "campus_assistant",
                        targetId = convId,
                    )
                    onReplyReady?.invoke(finalText)

                    // Background automatic memory extraction when enabled
                    if (cfg.autoMemory && !isPdfMode) {
                        launch {
                            val currentFacts = memories.value.map { it.fact }
                            val extracted = aiHub.extractMemories(cleanText, currentFacts, cfg)
                            extracted.forEach { (cat, fact) ->
                                repository.saveMemory(
                                    category = cat,
                                    fact = fact,
                                    active = true,
                                    sourceConvId = convId,
                                )
                            }
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat generation failed", e)
                _bannerError.value = e.localizedMessage ?: "AI generation failed. Please try again."
            } finally {
                _isStreaming.value = false
                _streamingText.value = ""
            }
        }
    }

    fun stopStreaming() {
        streamJob?.cancel()
        _isStreaming.value = false
        _streamingText.value = ""
    }

    fun regenerateLastAssistantMessage(isPdfMode: Boolean = false) {
        val convId = (if (isPdfMode) _activePdfConvId.value else _activeConversationId.value) ?: return
        val msgs = if (isPdfMode) activePdfMessages.value else activeMessages.value
        val lastUserIdx = msgs.indexOfLast { it.role == "user" }
        if (lastUserIdx < 0) return
        val prompt = msgs[lastUserIdx].content
        val toDelete = msgs.drop(lastUserIdx).map { it.id }
        viewModelScope.launch {
            repository.deleteMessagesAfter(convId, toDelete)
            sendChatMessage(
                text = prompt,
                personaId = msgs[lastUserIdx].personaId,
                isPdfMode = isPdfMode,
            )
        }
    }

    fun editAndResendUserMessage(msg: ChatMessage, newText: String, isPdfMode: Boolean = false) {
        val convId = (if (isPdfMode) _activePdfConvId.value else _activeConversationId.value) ?: return
        val msgs = if (isPdfMode) activePdfMessages.value else activeMessages.value
        val idx = msgs.indexOfFirst { it.id == msg.id }
        if (idx < 0 || newText.isBlank()) return
        val toDelete = msgs.drop(idx).map { it.id }
        viewModelScope.launch {
            repository.deleteMessagesAfter(convId, toDelete)
            sendChatMessage(
                text = newText,
                personaId = msg.personaId,
                isPdfMode = isPdfMode,
            )
        }
    }

    fun setMessageFeedback(msgId: String, feedback: String, isPdfMode: Boolean = false) {
        val convId = (if (isPdfMode) _activePdfConvId.value else _activeConversationId.value) ?: return
        viewModelScope.launch {
            repository.updateMessageFeedback(convId, msgId, feedback)
        }
    }

    fun renameConversation(convId: String, newTitle: String) {
        viewModelScope.launch {
            repository.updateConversation(convId = convId, title = newTitle)
        }
    }

    fun deleteConversation(convId: String) {
        viewModelScope.launch {
            repository.deleteConversation(convId)
            if (_activeConversationId.value == convId) _activeConversationId.value = null
            if (_activePdfConvId.value == convId) _activePdfConvId.value = null
        }
    }

    fun clearActiveConversation(isPdfMode: Boolean = false) {
        val convId = (if (isPdfMode) _activePdfConvId.value else _activeConversationId.value) ?: return
        viewModelScope.launch {
            repository.clearConversationMessages(convId)
        }
    }

    fun exportConversationMarkdown(convId: String): String {
        val conv = conversations.value.firstOrNull { it.id == convId }
        val msgs = if (convId == _activePdfConvId.value) activePdfMessages.value else activeMessages.value
        return buildString {
            appendLine("# ${conv?.title ?: "CampusMind Chat"}")
            appendLine()
            msgs.forEach { m ->
                val sender = if (m.role == "user") "Student" else CampusPersonas.byId(m.personaId).name
                appendLine("### $sender")
                appendLine(m.content)
                if (m.citations.isNotEmpty()) appendLine("*Sources: ${m.citations.joinToString(", ")}*")
                appendLine()
            }
        }
    }

    // --- PDF Ingestion & Grounded Artifacts ---
    fun uploadPdf(uri: Uri) {
        viewModelScope.launch {
            _isUploadingPdf.value = true
            _pdfStatusText.value = "Preparing document…"
            _bannerError.value = null
            val (name, size) = pdfEngine.readFileMeta(uri)
            val docIdResult = repository.createDocumentMeta(fileName = name, fileSizeBytes = size, status = "processing")
            val docId = docIdResult.getOrNull()
            if (docId == null) {
                _isUploadingPdf.value = false
                _bannerError.value = docIdResult.exceptionOrNull()?.localizedMessage ?: "Could not create document entry."
                return@launch
            }
            try {
                val cfg = resolveAiConfig()
                val ingested = pdfEngine.ingestPdf(
                    uid = uid,
                    docId = docId,
                    uri = uri,
                    config = cfg,
                    onProgress = { _pdfStatusText.value = it },
                )
                _pdfStatusText.value = "Generating AI summary…"
                val sampleContext = ingested.chunks.take(10).joinToString("\n\n") {
                    "[Page ${it.pageNumber}] ${it.text}"
                }
                val summaryBuilder = StringBuilder()
                aiHub.stream(
                    AiRequest(
                        systemInstruction = "Summarize the uploaded academic PDF concisely in 3-4 crisp sentences highlighting key topics, units, and concepts covered. Never invent topics not present in the excerpts.",
                        history = emptyList(),
                        userPrompt = "PDF: ${ingested.fileName}\n\nExcerpts:\n$sampleContext",
                        config = cfg.copy(temperature = 0.25f, maxOutputTokens = 512),
                        useCache = true,
                    )
                ).collect { ev ->
                    if (ev is AiStreamEvent.Done) summaryBuilder.append(ev.fullText)
                }

                repository.updateDocumentMeta(
                    docId = docId,
                    pageCount = ingested.pageCount.toLong(),
                    chunkCount = ingested.chunks.size.toLong(),
                    status = "ready",
                    summary = summaryBuilder.toString().ifBlank { "Indexed ${ingested.pageCount} pages ready for Q&A." },
                )
                _activePdfDocIds.value = listOf(docId)
                _activePdfConvId.value = null
                repository.logActivity(
                    title = "Uploaded ${ingested.fileName}",
                    type = "pdf",
                    targetRoute = "pdf_qa",
                    targetId = docId,
                )
                _bannerSuccess.value = "Indexed ${ingested.fileName} (${ingested.pageCount} pages)."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "PDF upload failed", e)
                repository.updateDocumentMeta(
                    docId = docId,
                    status = "error",
                    errorMessage = e.localizedMessage ?: "Extraction failed",
                )
                _bannerError.value = e.localizedMessage ?: "Failed to process PDF."
            } finally {
                _isUploadingPdf.value = false
                _pdfStatusText.value = ""
            }
        }
    }

    fun deletePdf(docId: String) {
        viewModelScope.launch {
            pdfEngine.deleteLocalIndex(uid, docId)
            repository.deleteDocumentMeta(docId)
            _activePdfDocIds.value = _activePdfDocIds.value.filterNot { it == docId }
        }
    }

    fun generateDocumentArtifact(doc: PdfDocumentMeta, mode: String) {
        // mode: "important_questions" | "revision_notes"
        viewModelScope.launch {
            _isGeneratingArtifact.value = true
            _artifactStatus.value = if (mode == "important_questions") {
                "Extracting important exam questions…"
            } else {
                "Writing crisp revision notes…"
            }
            try {
                val chunks = pdfEngine.loadChunks(uid, doc.id).take(14)
                val context = chunks.joinToString("\n\n") { "[Page ${it.pageNumber}] ${it.text}" }
                val prompt = if (mode == "important_questions") {
                    "Based strictly on '${doc.fileName}', extract 10 high-yield university exam questions (grouped by Short Answer & Long Answer) with brief page hints like [Page X].\n\n$context"
                } else {
                    "Create well-structured Markdown revision notes for '${doc.fileName}' with bold key terms, bullet lists, and a summary comparison table where relevant.\n\n$context"
                }
                var output = ""
                aiHub.stream(
                    AiRequest(
                        systemInstruction = "Never fabricate facts outside the provided document excerpts.",
                        history = emptyList(),
                        userPrompt = prompt,
                        config = resolveAiConfig().copy(temperature = 0.3f, maxOutputTokens = 2048),
                        useCache = true,
                    )
                ).collect { if (it is AiStreamEvent.Done) output = it.fullText }

                if (mode == "important_questions") {
                    repository.updateDocumentMeta(docId = doc.id, importantQuestions = output)
                } else {
                    repository.updateDocumentMeta(docId = doc.id, revisionNotes = output)
                }
                repository.logActivity(
                    title = "Generated notes from ${doc.fileName}",
                    type = "notes",
                    targetRoute = "notes_generator",
                    targetId = doc.id,
                )
                _bannerSuccess.value = "Saved to ${doc.fileName}."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _bannerError.value = e.localizedMessage ?: "Generation failed."
            } finally {
                _isGeneratingArtifact.value = false
                _artifactStatus.value = ""
            }
        }
    }

    fun generateQuiz(topicOrDocId: String, fromPdf: Boolean, questionCount: Int = 5) {
        viewModelScope.launch {
            _isGeneratingArtifact.value = true
            _artifactStatus.value = "Generating $questionCount MCQs…"
            try {
                val (label, contextText) = if (fromPdf) {
                    val doc = documents.value.firstOrNull { it.id == topicOrDocId }
                        ?: throw IllegalStateException("Select a processed PDF first.")
                    val excerpts = pdfEngine.loadChunks(uid, doc.id).take(12)
                        .joinToString("\n\n") { "[Page ${it.pageNumber}] ${it.text}" }
                    doc.fileName to "Document: ${doc.fileName}\n$excerpts"
                } else {
                    topicOrDocId.trim() to "University Topic: ${topicOrDocId.trim()}"
                }
                val questions = aiHub.generateQuizQuestions(contextText, questionCount, resolveAiConfig())
                repository.saveQuizSet(
                    title = "${label.substringBeforeLast(".")} Quiz",
                    sourceLabel = label,
                    questions = questions,
                )
                repository.logActivity("Created MCQ quiz: ${label.take(36)}", "notes", "notes_generator")
                _bannerSuccess.value = "MCQ quiz ready!"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _bannerError.value = e.localizedMessage ?: "Failed to generate quiz."
            } finally {
                _isGeneratingArtifact.value = false
                _artifactStatus.value = ""
            }
        }
    }

    fun generateFlashcards(topicOrDocId: String, fromPdf: Boolean, count: Int = 6) {
        viewModelScope.launch {
            _isGeneratingArtifact.value = true
            _artifactStatus.value = "Building $count flashcards…"
            try {
                val (label, contextText) = if (fromPdf) {
                    val doc = documents.value.firstOrNull { it.id == topicOrDocId }
                        ?: throw IllegalStateException("Select a processed PDF first.")
                    val excerpts = pdfEngine.loadChunks(uid, doc.id).take(12)
                        .joinToString("\n\n") { "[Page ${it.pageNumber}] ${it.text}" }
                    doc.fileName to "Document: ${doc.fileName}\n$excerpts"
                } else {
                    topicOrDocId.trim() to "University Topic: ${topicOrDocId.trim()}"
                }
                val cards = aiHub.generateFlashcards(contextText, count, resolveAiConfig())
                repository.saveFlashcardDeck(
                    title = "${label.substringBeforeLast(".")} Cards",
                    sourceLabel = label,
                    cards = cards,
                )
                repository.logActivity("Created flashcards: ${label.take(36)}", "notes", "notes_generator")
                _bannerSuccess.value = "Flashcard deck created!"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _bannerError.value = e.localizedMessage ?: "Failed to create flashcards."
            } finally {
                _isGeneratingArtifact.value = false
                _artifactStatus.value = ""
            }
        }
    }

    fun recordQuizCompletion(quiz: QuizSet, score: Int) {
        viewModelScope.launch {
            repository.recordQuizScore(quiz.id, score.toLong(), quiz.bestScore, quiz.attempts)
            repository.logActivity("Scored $score/${quiz.questionCount} on ${quiz.title}", "study", "notes_generator")
        }
    }

    fun updateFlashcardConfidence(deck: FlashcardDeck, index: Int, confidence: String) {
        viewModelScope.launch {
            val updated = deck.parsedCards().toMutableList()
            if (index in updated.indices) {
                updated[index] = updated[index].copy(confidence = confidence)
                repository.updateFlashcardDeck(deck.id, updated)
            }
        }
    }

    fun deleteQuizSet(quizId: String) {
        viewModelScope.launch { repository.deleteQuizSet(quizId) }
    }

    fun deleteFlashcardDeck(deckId: String) {
        viewModelScope.launch { repository.deleteFlashcardDeck(deckId) }
    }

    // --- Memories CRUD ---
    fun addOrUpdateMemory(category: String, fact: String, active: Boolean = true, existingId: String? = null) {
        viewModelScope.launch {
            val res = repository.saveMemory(category, fact, active, existingId = existingId)
            if (res.isSuccess) _bannerSuccess.value = "Memory saved."
            else _bannerError.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to save memory."
        }
    }

    fun deleteMemory(memId: String) {
        viewModelScope.launch { repository.deleteMemory(memId) }
    }

    // --- Subjects & Study Tasks CRUD ---
    fun saveSubject(
        name: String,
        code: String,
        targetHours: Long,
        examDateMillis: Long?,
        existingId: String? = null,
        completedHoursOverride: Long? = null,
    ) {
        viewModelScope.launch {
            val existing = subjects.value.firstOrNull { it.id == existingId }
            val res = repository.saveSubject(
                name = name,
                code = code,
                targetHours = targetHours.coerceAtLeast(1L),
                completedHours = (completedHoursOverride ?: existing?.completedHours ?: 0L).coerceAtLeast(0L),
                examDateMillis = examDateMillis,
                existingId = existingId,
            )
            if (res.isSuccess) _bannerSuccess.value = "Subject saved."
            else _bannerError.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to save subject."
        }
    }

    fun logSubjectHours(subject: SubjectItem, deltaHours: Long) {
        viewModelScope.launch {
            val next = (subject.completedHours + deltaHours).coerceAtLeast(0L)
            repository.saveSubject(
                name = subject.name,
                code = subject.code,
                targetHours = subject.targetHours.coerceAtLeast(1L),
                completedHours = next,
                examDateMillis = subject.examDateMillis,
                existingId = subject.id,
            )
        }
    }

    fun recordPomodoroSession(minutes: Int, subject: SubjectItem?) {
        viewModelScope.launch {
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val hoursEarned = preferences.recordFocusMinutes(
                dateKey = today,
                minutes = minutes,
                subjectId = subject?.id,
            )
            if (subject != null && hoursEarned > 0L) {
                logSubjectHours(subject, hoursEarned)
            }
            val label = subject?.name ?: "Deep Focus"
            repository.logActivity(
                title = "Completed ${minutes}m focus session: $label",
                type = "study",
                targetRoute = "study_planner",
            )
            _bannerSuccess.value = if (hoursEarned > 0L && subject != null) {
                "Logged ${minutes}m focus (+${hoursEarned}h to ${subject.name})!"
            } else {
                "Logged ${minutes}m focus session!"
            }
        }
    }

    fun deleteSubject(subjectId: String) {
        viewModelScope.launch { repository.deleteSubject(subjectId) }
    }

    fun addStudyTask(title: String, subjectName: String, category: String, durationMinutes: Long = 45L) {
        viewModelScope.launch {
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val res = repository.addStudyTask(title, subjectName, category, today, durationMinutes)
            if (res.isSuccess) {
                repository.logActivity("Added task: ${title.take(40)}", "study", "study_planner")
            } else {
                _bannerError.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to add task."
            }
        }
    }

    fun toggleStudyTask(task: StudyTask) {
        viewModelScope.launch {
            val next = !task.completed
            repository.toggleStudyTask(task.id, next)
            if (next) {
                repository.logActivity("Completed: ${task.title.take(42)}", task.category, "study_planner")
            }
        }
    }

    fun deleteStudyTask(taskId: String) {
        viewModelScope.launch { repository.deleteStudyTask(taskId) }
    }

    fun generateAiStudyPlan(dailyHours: Int = 3) {
        viewModelScope.launch {
            _isGeneratingArtifact.value = true
            _artifactStatus.value = "Crafting your personalized study plan…"
            try {
                val subList = subjects.value
                val summary = if (subList.isEmpty()) {
                    "Stream: ${profile.value?.stream ?: "University Studies"}, General Exam Prep & Python Practice"
                } else {
                    subList.joinToString("\n") { s ->
                        val daysLeft = s.examDateMillis?.let {
                            ((it - System.currentTimeMillis()) / 86_400_000L).coerceAtLeast(0L)
                        }
                        "- ${s.name} (${s.completedHours}/${s.targetHours}h done${if (daysLeft != null) ", exam in $daysLeft days" else ""})"
                    }
                }
                val generated = aiHub.generateStudyPlanTasks(summary, dailyHours, resolveAiConfig())
                val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                generated.forEach { (title, sub, cat) ->
                    repository.addStudyTask(title, sub, cat, today, 45L)
                }
                repository.logActivity("Created AI study plan for this week", "study", "study_planner")
                _bannerSuccess.value = "Added ${generated.size} AI study tasks!"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _bannerError.value = e.localizedMessage ?: "Could not generate study plan."
            } finally {
                _isGeneratingArtifact.value = false
                _artifactStatus.value = ""
            }
        }
    }

    // --- AI Studio Actions (Real Firebase AI Logic) ---
    fun generateStudyImage(prompt: String, style: String, landscape: Boolean) {
        viewModelScope.launch {
            _isGeneratingImage.value = true
            _imageError.value = null
            try {
                val bmp = aiHub.generateStudyImage(prompt, style, landscape)
                _generatedImage.value = bmp
                repository.logActivity("Generated image: ${prompt.take(36)}", "notes", "ai_studio")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Study image generation failed", e)
                _imageError.value = e.localizedMessage ?: "Image generation failed."
            } finally {
                _isGeneratingImage.value = false
            }
        }
    }

    fun generateGraphData(prompt: String, preferredChartType: String) {
        viewModelScope.launch {
            _isGeneratingGraph.value = true
            _graphError.value = null
            try {
                val spec = aiHub.generateGraphData(prompt, preferredChartType, resolveAiConfig())
                _graphSpec.value = spec
                repository.logActivity("Plotted graph: ${spec.title.take(34)}", "study", "ai_studio")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Graph plotting failed", e)
                _graphError.value = e.localizedMessage ?: "Could not generate graph data."
            } finally {
                _isGeneratingGraph.value = false
            }
        }
    }

    fun generateExplainerStoryboard(topic: String) {
        viewModelScope.launch {
            _isGeneratingExplainer.value = true
            _explainerError.value = null
            _explainerTopic.value = topic
            try {
                val lang = languageLabel(profile.value?.preferredLanguage ?: "hinglish")
                val scenes = aiHub.generateExplainerStoryboard(topic, lang, resolveAiConfig())
                _explainerScenes.value = scenes
                repository.logActivity("Created explainer: ${topic.take(32)}", "notes", "ai_studio")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Explainer generation failed", e)
                _explainerError.value = e.localizedMessage ?: "Could not create explainer storyboard."
            } finally {
                _isGeneratingExplainer.value = false
            }
        }
    }

    fun generateExplainerSceneImage(sceneIndex: Int) {
        val scenes = _explainerScenes.value
        val target = scenes.getOrNull(sceneIndex) ?: return
        viewModelScope.launch {
            _isGeneratingSceneImage.value = true
            _explainerError.value = null
            try {
                val bmp = aiHub.generateStudyImage(target.visualPrompt, "Concept Art", landscape = true)
                _explainerScenes.value = _explainerScenes.value.mapIndexed { idx, s ->
                    if (idx == sceneIndex) s.copy(imageBitmap = bmp) else s
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Scene visual generation failed", e)
                _explainerError.value = e.localizedMessage ?: "Scene visual failed."
            } finally {
                _isGeneratingSceneImage.value = false
            }
        }
    }

    fun evaluateStudentAnswer(question: String, studentAnswer: String, maxMarks: Int) {
        viewModelScope.launch {
            _isEvaluatingAnswer.value = true
            _evaluationError.value = null
            try {
                val eval = aiHub.evaluateStudentAnswer(question, studentAnswer, maxMarks, resolveAiConfig())
                _answerEvaluation.value = eval
                repository.logActivity("Graded answer: ${eval.score}/${eval.maxMarks}", "study", "ai_studio")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Answer evaluation failed", e)
                _evaluationError.value = e.localizedMessage ?: "Could not evaluate answer."
            } finally {
                _isEvaluatingAnswer.value = false
            }
        }
    }

    fun generateFormulaMindMap(topic: String) {
        viewModelScope.launch {
            _isGeneratingMindMap.value = true
            _mindMapError.value = null
            try {
                val md = aiHub.generateFormulaMindMap(topic, resolveAiConfig())
                _mindMapMarkdown.value = md
                repository.logActivity("Formula map: ${topic.take(36)}", "notes", "ai_studio")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Mind-map generation failed", e)
                _mindMapError.value = e.localizedMessage ?: "Could not generate formula sheet."
            } finally {
                _isGeneratingMindMap.value = false
            }
        }
    }

    // --- System Prompt Composer ---
    private fun buildSystemPrompt(
        personaId: String,
        isPdfMode: Boolean,
        rollingSummary: String,
        retrievedChunks: List<PdfChunk>,
    ): String = buildString {
        val persona = CampusPersonas.byId(personaId)
        appendLine(persona.systemInstruction)
        appendLine()

        profile.value?.let { p ->
            appendLine("STUDENT PROFILE:")
            appendLine("- Name: ${p.displayName}")
            appendLine("- Stream: ${p.stream} (${p.semester})")
            appendLine("- Knowledge Level: ${p.knowledgeLevel}")
            appendLine("- Preferred Language: ${languageLabel(p.preferredLanguage)} (match English, Hinglish, or Hindi naturally as the student writes!)")
            appendLine()
        }

        val activeMemories = memories.value.filter { it.active }.take(15)
        if (activeMemories.isNotEmpty()) {
            appendLine("REMEMBERED CONTEXT ABOUT THIS STUDENT:")
            activeMemories.forEach { m -> appendLine("- [${m.category}] ${m.fact}") }
            appendLine("Use these naturally without creepily reciting them unless relevant.")
            appendLine()
        }

        if (rollingSummary.isNotBlank()) {
            appendLine("EARLIER CONVERSATION SUMMARY:")
            appendLine(rollingSummary)
            appendLine()
        }

        if (isPdfMode || retrievedChunks.isNotEmpty()) {
            appendLine("GROUNDED DOCUMENT RULES (STRICT):")
            appendLine("- Answer strictly using the retrieved PDF passages below.")
            appendLine("- Cite exact page references inline like [Page 12].")
            appendLine("- If the answer is NOT present in the provided passages, clearly say: 'I could not find this answer in the uploaded PDF(s).' Do NOT fabricate facts.")
            appendLine("- When comparing two concepts or modes, include a crisp Markdown comparison table (`| Feature | ... | ... |`).")
            appendLine()
            appendLine("RETRIEVED PDF PASSAGES:")
            if (retrievedChunks.isEmpty()) {
                appendLine("(No PDF passages available yet.)")
            } else {
                retrievedChunks.forEach { chunk ->
                    appendLine("[${chunk.fileName} - Page ${chunk.pageNumber}]: ${chunk.text}")
                }
            }
        }
    }

    private fun languageLabel(code: String): String = when (code) {
        "hi" -> "Hindi"
        "hinglish" -> "Hinglish (Hindi written in English script mixed with English)"
        else -> "English"
    }
}
