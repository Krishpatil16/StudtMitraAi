package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.AiEngineConfig
import com.example.core.AiEngineHub
import com.example.core.ActivityItem
import com.example.core.AppPreferences
import com.example.core.CampusRepository
import com.example.core.CampusViewModel
import com.example.core.Conversation
import com.example.core.MemoryItem
import com.example.core.PdfDocumentMeta
import com.example.core.PdfRagEngine
import com.example.core.StudyTask
import com.example.core.SubjectItem
import com.example.core.VoiceAssistantManager
import com.example.core.attemptAutoSignIn
import com.example.core.authStateFlow
import com.example.core.configureAppCheck
import com.example.core.signOutUser
import com.example.ui.components.CampusRoute
import com.example.ui.components.CampusTopBar
import com.example.ui.components.SidebarContent
import com.example.ui.components.VoiceConversationDialog
import com.example.ui.components.formatRelativeTime
import com.example.ui.screens.AiStudioScreen
import com.example.ui.screens.AssistantChatScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.MemoryHubDialog
import com.example.ui.screens.NotesGeneratorScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PdfQaScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudyPlannerScreen
import com.example.ui.theme.CampusMindTheme
import com.example.ui.theme.CampusPurple
import com.example.ui.theme.LocalCampusColors
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        val appPreferences = AppPreferences(applicationContext)

        setContent {
            val appConfig by appPreferences.configFlow.collectAsStateWithLifecycle(
                initialValue = AiEngineConfig()
            )
            CampusMindTheme(darkTheme = appConfig.darkMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    CampusMindRoot(appPreferences = appPreferences)
                }
            }
        }
    }
}

@Composable
private fun CampusMindRoot(appPreferences: AppPreferences) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val authUser by remember { Firebase.auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
    var autoSignInChecked by remember { mutableStateOf(Firebase.auth.currentUser != null) }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { autoSignInChecked = true },
                onUnauthenticated = { autoSignInChecked = true },
                scope = scope,
            )
        } else {
            autoSignInChecked = true
        }
    }

    val currentUser = authUser
    when {
        currentUser == null && !autoSignInChecked -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(color = CampusPurple)
                    Text(
                        text = "Loading studyMitraAi…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        currentUser == null -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                AuthScreen(onAuthSuccess = { autoSignInChecked = true })
            }
        }

        else -> {
            key(currentUser.uid) {
                val appContext = context.applicationContext
                val vm: CampusViewModel = viewModel(
                    key = currentUser.uid,
                    factory = viewModelFactory {
                        initializer {
                            val repository = CampusRepository(appContext)
                            val aiHub = AiEngineHub()
                            val pdfEngine = PdfRagEngine(appContext, aiHub)
                            CampusViewModel(
                                uid = currentUser.uid,
                                repository = repository,
                                aiHub = aiHub,
                                pdfEngine = pdfEngine,
                                preferences = appPreferences,
                            )
                        }
                    },
                )

                val profileLoaded by vm.profileLoaded.collectAsStateWithLifecycle()
                val profile by vm.profile.collectAsStateWithLifecycle()

                if (!profileLoaded) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = CampusPurple)
                    }
                } else if (profile == null || profile?.onboardingCompleted != true) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing),
                    ) {
                        OnboardingScreen(
                            initialName = currentUser.displayName.orEmpty(),
                            photoUrl = currentUser.photoUrl?.toString().orEmpty(),
                            onFinish = { name, stream, semester, language, level, subjects, examDateMillis ->
                                vm.completeOnboarding(
                                    displayName = name,
                                    stream = stream,
                                    semester = semester,
                                    preferredLanguage = language,
                                    knowledgeLevel = level,
                                    initialSubjects = subjects,
                                    examDateMillis = examDateMillis,
                                    photoUrl = currentUser.photoUrl?.toString().orEmpty(),
                                )
                            },
                        )
                    }
                } else {
                    CampusMindAppShell(
                        vm = vm,
                        fallbackDisplayName = currentUser.displayName ?: "Student",
                        fallbackPhotoUrl = currentUser.photoUrl?.toString().orEmpty(),
                        onSignOut = {
                            signOutUser(
                                credentialManager = credentialManager,
                                scope = scope,
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun CampusMindAppShell(
    vm: CampusViewModel,
    fallbackDisplayName: String,
    fallbackPhotoUrl: String,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val aiConfig by vm.aiConfig.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val conversations by vm.conversations.collectAsStateWithLifecycle()
    val memories by vm.memories.collectAsStateWithLifecycle()
    val documents by vm.documents.collectAsStateWithLifecycle()
    val subjects by vm.subjects.collectAsStateWithLifecycle()
    val studyTasks by vm.studyTasks.collectAsStateWithLifecycle()
    val quizSets by vm.quizSets.collectAsStateWithLifecycle()
    val flashcardDecks by vm.flashcardDecks.collectAsStateWithLifecycle()
    val activityItems by vm.activityItems.collectAsStateWithLifecycle()

    val activeConversationId by vm.activeConversationId.collectAsStateWithLifecycle()
    val selectedPersonaId by vm.selectedPersonaId.collectAsStateWithLifecycle()
    val activePdfDocIds by vm.activePdfDocIds.collectAsStateWithLifecycle()
    val activeMessages by vm.activeMessages.collectAsStateWithLifecycle()
    val activePdfMessages by vm.activePdfMessages.collectAsStateWithLifecycle()

    val isStreaming by vm.isStreaming.collectAsStateWithLifecycle()
    val streamingTarget by vm.streamingTarget.collectAsStateWithLifecycle()
    val streamingText by vm.streamingText.collectAsStateWithLifecycle()
    val streamingCitations by vm.streamingCitations.collectAsStateWithLifecycle()
    val fallbackNotice by vm.fallbackNotice.collectAsStateWithLifecycle()

    val isUploadingPdf by vm.isUploadingPdf.collectAsStateWithLifecycle()
    val pdfStatusText by vm.pdfStatusText.collectAsStateWithLifecycle()
    val isGeneratingArtifact by vm.isGeneratingArtifact.collectAsStateWithLifecycle()
    val artifactStatus by vm.artifactStatus.collectAsStateWithLifecycle()

    val bannerError by vm.bannerError.collectAsStateWithLifecycle()
    val bannerSuccess by vm.bannerSuccess.collectAsStateWithLifecycle()
    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()

    var currentRoute by remember { mutableStateOf(CampusRoute.DASHBOARD) }
    var studioInitialTab by remember { mutableStateOf(0) }
    var showMemoryDialog by remember { mutableStateOf(false) }
    var showNotificationsDialog by remember { mutableStateOf(false) }
    var showVoiceDialog by remember { mutableStateOf(false) }

    val drawerState = rememberDrawerState(DrawerValue.Closed)

    // AI Studio flows
    val isGeneratingImage by vm.isGeneratingImage.collectAsStateWithLifecycle()
    val generatedImage by vm.generatedImage.collectAsStateWithLifecycle()
    val imageError by vm.imageError.collectAsStateWithLifecycle()
    val isGeneratingGraph by vm.isGeneratingGraph.collectAsStateWithLifecycle()
    val graphSpec by vm.graphSpec.collectAsStateWithLifecycle()
    val graphError by vm.graphError.collectAsStateWithLifecycle()
    val isGeneratingExplainer by vm.isGeneratingExplainer.collectAsStateWithLifecycle()
    val explainerTopic by vm.explainerTopic.collectAsStateWithLifecycle()
    val explainerScenes by vm.explainerScenes.collectAsStateWithLifecycle()
    val explainerError by vm.explainerError.collectAsStateWithLifecycle()
    val isGeneratingSceneImage by vm.isGeneratingSceneImage.collectAsStateWithLifecycle()
    val isEvaluatingAnswer by vm.isEvaluatingAnswer.collectAsStateWithLifecycle()
    val answerEvaluation by vm.answerEvaluation.collectAsStateWithLifecycle()
    val evaluationError by vm.evaluationError.collectAsStateWithLifecycle()
    val isGeneratingMindMap by vm.isGeneratingMindMap.collectAsStateWithLifecycle()
    val mindMapMarkdown by vm.mindMapMarkdown.collectAsStateWithLifecycle()
    val mindMapError by vm.mindMapError.collectAsStateWithLifecycle()

    // Voice assistant lifecycle
    val voiceManager = remember(context) { VoiceAssistantManager(context) }
    DisposableEffect(voiceManager) {
        onDispose { voiceManager.release() }
    }
    val isListening by voiceManager.isListening.collectAsStateWithLifecycle()
    val isSpeaking by voiceManager.isSpeaking.collectAsStateWithLifecycle()
    val isSynthesizingVoice by voiceManager.isSynthesizing.collectAsStateWithLifecycle()
    val speakingKey by voiceManager.speakingKey.collectAsStateWithLifecycle()
    val activeVoiceLabel by voiceManager.activeVoiceLabel.collectAsStateWithLifecycle()
    val partialTranscript by voiceManager.partialTranscript.collectAsStateWithLifecycle()
    val rmsLevel by voiceManager.rmsLevel.collectAsStateWithLifecycle()
    val voiceError by voiceManager.voiceError.collectAsStateWithLifecycle()

    val speakWithConfig: (String, String, (() -> Unit)?) -> Unit = { text, key, onDone ->
        voiceManager.speak(
            rawMarkdown = text,
            localeTag = aiConfig.voiceLocale,
            rate = aiConfig.ttsRate,
            pitch = aiConfig.ttsPitch,
            useAiNeuralVoice = aiConfig.aiNeuralVoice,
            key = key,
            onComplete = onDone,
        )
    }

    val sendVoiceTranscript: (String) -> Unit = { spoken ->
        if (spoken.isNotBlank()) {
            val isPdf = currentRoute == CampusRoute.PDF_QA
            val targetPersona = if (currentRoute == CampusRoute.PYTHON_TUTOR) "python_tutor" else selectedPersonaId
            if (!isPdf && currentRoute != CampusRoute.PYTHON_TUTOR && currentRoute != CampusRoute.CAMPUS_ASSISTANT) {
                currentRoute = CampusRoute.CAMPUS_ASSISTANT
            }
            vm.sendChatMessage(
                text = spoken,
                personaId = targetPersona,
                isPdfMode = isPdf,
                onReplyReady = { reply ->
                    speakWithConfig(reply, "voice_dialog", null)
                },
            )
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            voiceManager.startListening(aiConfig.voiceLocale) { spoken ->
                sendVoiceTranscript(spoken)
            }
        }
    }

    val startVoiceCapture: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            voiceManager.startListening(aiConfig.voiceLocale) { spoken ->
                sendVoiceTranscript(spoken)
            }
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // Back navigation from secondary screens returns to Dashboard
    BackHandler(enabled = currentRoute != CampusRoute.DASHBOARD) {
        currentRoute = CampusRoute.DASHBOARD
    }

    val displayName = profile?.displayName?.ifBlank { fallbackDisplayName } ?: fallbackDisplayName
    val photoUrl = profile?.photoUrl?.ifBlank { fallbackPhotoUrl } ?: fallbackPhotoUrl
    val activeModelLabel = if (aiConfig.activeProvider == "openrouter") {
        aiConfig.openRouterModel
    } else {
        aiConfig.primaryGeminiModel
    }
    val upcomingExams = remember(subjects) {
        subjects.filter { it.examDateMillis != null && it.examDateMillis > System.currentTimeMillis() }
            .sortedBy { it.examDateMillis }
    }
    val notificationCount = upcomingExams.size.coerceAtMost(9)

    val navigateTo: (CampusRoute) -> Unit = { route ->
        if (route == CampusRoute.PYTHON_TUTOR) {
            vm.selectPersona("python_tutor")
        }
        currentRoute = route
        scope.launch { drawerState.close() }
    }

    val mainBody: @Composable (Boolean) -> Unit = { showMenuButton ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding(),
        ) {
            CampusTopBar(
                showMenuButton = showMenuButton,
                onMenuClick = { scope.launch { drawerState.open() } },
                searchQuery = searchQuery,
                onSearchChange = { vm.updateSearchQuery(it) },
                userName = displayName,
                photoUrl = photoUrl,
                notificationCount = notificationCount,
                onNotificationClick = { showNotificationsDialog = true },
                onOpenMemory = { showMemoryDialog = true },
                onOpenSettings = { navigateTo(CampusRoute.SETTINGS) },
                onSignOut = onSignOut,
            )

            // Status / Feedback Banners
            if (!bannerError.isNullOrBlank()) {
                FeedbackBanner(
                    text = bannerError.orEmpty(),
                    isError = true,
                    onDismiss = { vm.clearBanners() },
                )
            } else if (!bannerSuccess.isNullOrBlank()) {
                FeedbackBanner(
                    text = bannerSuccess.orEmpty(),
                    isError = false,
                    onDismiss = { vm.clearBanners() },
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                when (currentRoute) {
                    CampusRoute.DASHBOARD -> DashboardScreen(
                        profile = profile,
                        subjects = subjects,
                        documents = documents,
                        studyTasks = studyTasks,
                        activity = activityItems,
                        quizSets = quizSets,
                        focusMinutesByDay = aiConfig.focusMinutesByDay,
                        activeModelLabel = activeModelLabel,
                        memoryCount = memories.size,
                        autoFallbackEnabled = aiConfig.autoFallback,
                        onNavigate = navigateTo,
                        onOpenPersona = { personaId ->
                            vm.selectPersona(personaId)
                            currentRoute = if (personaId == "python_tutor") {
                                CampusRoute.PYTHON_TUTOR
                            } else {
                                CampusRoute.CAMPUS_ASSISTANT
                            }
                        },
                        onOpenStudioTab = { tabIdx ->
                            studioInitialTab = tabIdx
                            currentRoute = CampusRoute.AI_STUDIO
                        },
                        onOpenSettings = { navigateTo(CampusRoute.SETTINGS) },
                    )

                    CampusRoute.PDF_QA -> PdfQaScreen(
                        userName = displayName,
                        photoUrl = photoUrl,
                        documents = documents,
                        selectedDocIds = activePdfDocIds,
                        messages = activePdfMessages,
                        isUploading = isUploadingPdf,
                        uploadStatusText = pdfStatusText,
                        isStreaming = isStreaming && streamingTarget == "pdf",
                        streamingText = if (streamingTarget == "pdf") streamingText else "",
                        streamingCitations = if (streamingTarget == "pdf") streamingCitations else emptyList(),
                        fallbackNotice = fallbackNotice,
                        onUploadPdf = { uri -> vm.uploadPdf(uri) },
                        onSelectDoc = { docId, multi -> vm.togglePdfSelection(docId, multi) },
                        onDeleteDoc = { docId -> vm.deletePdf(docId) },
                        onLoadPages = { docId -> vm.loadPdfPagesForViewer(docId) },
                        onGetLocalPdfFile = { docId -> vm.getLocalPdfFileForViewer(docId) },
                        onAskQuestion = { q ->
                            vm.sendChatMessage(
                                text = q,
                                personaId = "campus_assistant",
                                isPdfMode = true,
                                onReplyReady = if (aiConfig.ttsAutoSpeak) {
                                    { reply -> speakWithConfig(reply, "pdf_auto", null) }
                                } else null,
                            )
                        },
                        onRegenerate = { vm.regenerateLastAssistantMessage(isPdfMode = true) },
                        onFeedback = { msgId, fb -> vm.setMessageFeedback(msgId, fb, isPdfMode = true) },
                        speakingKey = speakingKey,
                        isSynthesizingVoice = isSynthesizingVoice,
                        onSpeak = { text, key -> speakWithConfig(text, key, null) },
                        onStopSpeaking = { voiceManager.stopSpeaking() },
                        onOpenVoice = {
                            showVoiceDialog = true
                            startVoiceCapture()
                        },
                        onGenerateNotes = { doc, mode ->
                            vm.generateDocumentArtifact(doc, mode)
                            currentRoute = CampusRoute.NOTES_GENERATOR
                        },
                        onGenerateMcqs = { doc ->
                            vm.generateQuiz(doc.id, fromPdf = true, questionCount = 5)
                            currentRoute = CampusRoute.NOTES_GENERATOR
                        },
                    )

                    CampusRoute.PYTHON_TUTOR -> AssistantChatScreen(
                        userName = displayName,
                        photoUrl = photoUrl,
                        selectedPersonaId = "python_tutor",
                        isPythonTutorMode = true,
                        conversations = conversations,
                        activeConversationId = activeConversationId,
                        messages = activeMessages,
                        isStreaming = isStreaming && streamingTarget == "chat",
                        streamingText = if (streamingTarget == "chat") streamingText else "",
                        fallbackNotice = fallbackNotice,
                        onSelectPersona = { vm.selectPersona(it) },
                        onSelectConversation = { vm.selectConversation(it) },
                        onNewChat = { vm.startNewConversation("python_tutor") },
                        onRenameConversation = { id, title -> vm.renameConversation(id, title) },
                        onDeleteConversation = { id -> vm.deleteConversation(id) },
                        onClearConversation = { vm.clearActiveConversation(isPdfMode = false) },
                        onExportConversation = { id -> vm.exportConversationMarkdown(id) },
                        onSendMessage = { text, _ ->
                            vm.sendChatMessage(
                                text = text,
                                personaId = "python_tutor",
                                isPdfMode = false,
                                onReplyReady = if (aiConfig.ttsAutoSpeak) {
                                    { reply -> speakWithConfig(reply, "chat_auto", null) }
                                } else null,
                            )
                        },
                        onStopStreaming = { vm.stopStreaming() },
                        onRegenerate = { vm.regenerateLastAssistantMessage(isPdfMode = false) },
                        onEditUserMessage = { msg, newText -> vm.editAndResendUserMessage(msg, newText, isPdfMode = false) },
                        onFeedback = { msgId, fb -> vm.setMessageFeedback(msgId, fb, isPdfMode = false) },
                        memoryCount = memories.size,
                        speakingKey = speakingKey,
                        isSynthesizingVoice = isSynthesizingVoice,
                        onSpeak = { text, key -> speakWithConfig(text, key, null) },
                        onStopSpeaking = { voiceManager.stopSpeaking() },
                        onOpenVoice = {
                            showVoiceDialog = true
                            startVoiceCapture()
                        },
                        onOpenMemory = { showMemoryDialog = true },
                        onOpenStudio = { navigateTo(CampusRoute.AI_STUDIO) },
                    )

                    CampusRoute.CAMPUS_ASSISTANT -> AssistantChatScreen(
                        userName = displayName,
                        photoUrl = photoUrl,
                        selectedPersonaId = selectedPersonaId,
                        isPythonTutorMode = false,
                        conversations = conversations,
                        activeConversationId = activeConversationId,
                        messages = activeMessages,
                        isStreaming = isStreaming && streamingTarget == "chat",
                        streamingText = if (streamingTarget == "chat") streamingText else "",
                        fallbackNotice = fallbackNotice,
                        onSelectPersona = { vm.selectPersona(it) },
                        onSelectConversation = { vm.selectConversation(it) },
                        onNewChat = { personaId -> vm.startNewConversation(personaId) },
                        onRenameConversation = { id, title -> vm.renameConversation(id, title) },
                        onDeleteConversation = { id -> vm.deleteConversation(id) },
                        onClearConversation = { vm.clearActiveConversation(isPdfMode = false) },
                        onExportConversation = { id -> vm.exportConversationMarkdown(id) },
                        onSendMessage = { text, personaId ->
                            vm.sendChatMessage(
                                text = text,
                                personaId = personaId,
                                isPdfMode = false,
                                onReplyReady = if (aiConfig.ttsAutoSpeak) {
                                    { reply -> speakWithConfig(reply, "chat_auto", null) }
                                } else null,
                            )
                        },
                        onStopStreaming = { vm.stopStreaming() },
                        onRegenerate = { vm.regenerateLastAssistantMessage(isPdfMode = false) },
                        onEditUserMessage = { msg, newText -> vm.editAndResendUserMessage(msg, newText, isPdfMode = false) },
                        onFeedback = { msgId, fb -> vm.setMessageFeedback(msgId, fb, isPdfMode = false) },
                        memoryCount = memories.size,
                        speakingKey = speakingKey,
                        isSynthesizingVoice = isSynthesizingVoice,
                        onSpeak = { text, key -> speakWithConfig(text, key, null) },
                        onStopSpeaking = { voiceManager.stopSpeaking() },
                        onOpenVoice = {
                            showVoiceDialog = true
                            startVoiceCapture()
                        },
                        onOpenMemory = { showMemoryDialog = true },
                        onOpenStudio = { navigateTo(CampusRoute.AI_STUDIO) },
                    )

                    CampusRoute.STUDY_PLANNER -> StudyPlannerScreen(
                        subjects = subjects,
                        tasks = studyTasks,
                        isGenerating = isGeneratingArtifact,
                        statusText = artifactStatus,
                        onAddSubject = { name, code, hours, examMillis, existingId, completedHours ->
                            vm.saveSubject(name, code, hours, examMillis, existingId, completedHours)
                        },
                        onLogSubjectHours = { subject, delta ->
                            vm.logSubjectHours(subject, delta)
                        },
                        onDeleteSubject = { id -> vm.deleteSubject(id) },
                        onAddTask = { title, subjectName, cat ->
                            vm.addStudyTask(title, subjectName, cat)
                        },
                        onToggleTask = { task -> vm.toggleStudyTask(task) },
                        onDeleteTask = { id -> vm.deleteStudyTask(id) },
                        onGeneratePlan = { hours -> vm.generateAiStudyPlan(hours) },
                        focusMinutesByDay = aiConfig.focusMinutesByDay,
                        onPomodoroComplete = { mins, sub -> vm.recordPomodoroSession(mins, sub) },
                    )

                    CampusRoute.NOTES_GENERATOR -> NotesGeneratorScreen(
                        documents = documents,
                        quizSets = quizSets,
                        flashcardDecks = flashcardDecks,
                        isGenerating = isGeneratingArtifact,
                        statusText = artifactStatus,
                        onGenerateDocArtifact = { doc, mode -> vm.generateDocumentArtifact(doc, mode) },
                        onGenerateQuiz = { topicOrDocId, fromPdf, count ->
                            vm.generateQuiz(topicOrDocId, fromPdf, count)
                        },
                        onGenerateFlashcards = { topicOrDocId, fromPdf, count ->
                            vm.generateFlashcards(topicOrDocId, fromPdf, count)
                        },
                        onQuizCompleted = { quiz, score -> vm.recordQuizCompletion(quiz, score) },
                        onRateFlashcard = { deck, idx, confidence ->
                            vm.updateFlashcardConfidence(deck, idx, confidence)
                        },
                        onDeleteQuiz = { id -> vm.deleteQuizSet(id) },
                        onDeleteDeck = { id -> vm.deleteFlashcardDeck(id) },
                    )

                    CampusRoute.AI_STUDIO -> AiStudioScreen(
                        initialTab = studioInitialTab,
                        isGeneratingImage = isGeneratingImage,
                        generatedImage = generatedImage,
                        imageError = imageError,
                        onGenerateImage = { prompt, style, landscape ->
                            vm.generateStudyImage(prompt, style, landscape)
                        },
                        isGeneratingGraph = isGeneratingGraph,
                        graphSpec = graphSpec,
                        graphError = graphError,
                        onGenerateGraph = { prompt, type -> vm.generateGraphData(prompt, type) },
                        isGeneratingExplainer = isGeneratingExplainer,
                        explainerTopic = explainerTopic,
                        explainerScenes = explainerScenes,
                        explainerError = explainerError,
                        isGeneratingSceneImage = isGeneratingSceneImage,
                        onGenerateExplainer = { topic -> vm.generateExplainerStoryboard(topic) },
                        onGenerateSceneImage = { idx -> vm.generateExplainerSceneImage(idx) },
                        isEvaluatingAnswer = isEvaluatingAnswer,
                        answerEvaluation = answerEvaluation,
                        evaluationError = evaluationError,
                        onEvaluateAnswer = { q, a, m -> vm.evaluateStudentAnswer(q, a, m) },
                        isGeneratingMindMap = isGeneratingMindMap,
                        mindMapMarkdown = mindMapMarkdown,
                        mindMapError = mindMapError,
                        onGenerateMindMap = { topic -> vm.generateFormulaMindMap(topic) },
                        speakingKey = speakingKey,
                        isSynthesizingVoice = isSynthesizingVoice,
                        activeVoiceLabel = activeVoiceLabel,
                        onSpeakWithKey = speakWithConfig,
                        onStopSpeaking = { voiceManager.stopSpeaking() },
                    )

                    CampusRoute.SETTINGS -> SettingsScreen(
                        config = aiConfig,
                        profile = profile,
                        memoryCount = memories.size,
                        onUpdateConfig = { transform ->
                            scope.launch { vm.preferences.updateConfig(transform) }
                        },
                        onUpdateProfile = { name, stream, sem, lang, level, exam ->
                            vm.updateProfileDetails(name, stream, sem, lang, level, exam)
                        },
                        onOpenMemory = { showMemoryDialog = true },
                        onSignOut = onSignOut,
                        isSpeakingVoice = isSpeaking || isSynthesizingVoice,
                        onTestVoice = { sample -> speakWithConfig(sample, "settings_test", null) },
                        onStopVoice = { voiceManager.stopSpeaking() },
                    )
                }
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 840.dp
        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.navigationBars),
            ) {
                SidebarContent(
                    currentRoute = currentRoute,
                    onNavigate = navigateTo,
                    onOpenMemory = { showMemoryDialog = true },
                    memoryCount = memories.size,
                    activeModelLabel = activeModelLabel,
                    modifier = Modifier.statusBarsPadding(),
                )
                Box(modifier = Modifier.weight(1f)) {
                    mainBody(false)
                }
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(drawerContainerColor = LocalCampusColors.current.sidebar) {
                        SidebarContent(
                            currentRoute = currentRoute,
                            onNavigate = navigateTo,
                            onOpenMemory = {
                                scope.launch { drawerState.close() }
                                showMemoryDialog = true
                            },
                            memoryCount = memories.size,
                            activeModelLabel = activeModelLabel,
                            modifier = Modifier.statusBarsPadding(),
                        )
                    }
                },
            ) {
                Scaffold(
                    contentWindowInsets = WindowInsets.navigationBars,
                    bottomBar = {
                        val compactTabs = listOf(
                            CampusRoute.DASHBOARD,
                            CampusRoute.PDF_QA,
                            CampusRoute.CAMPUS_ASSISTANT,
                            CampusRoute.STUDY_PLANNER,
                            CampusRoute.NOTES_GENERATOR,
                        )
                        // Compact sleek bottom bar with 48dp+ touch targets and crisp labels
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            shadowElevation = 4.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .windowInsetsPadding(WindowInsets.navigationBars)
                                    .height(58.dp)
                                    .padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                compactTabs.forEach { tab ->
                                    val selected = currentRoute == tab ||
                                        (tab == CampusRoute.CAMPUS_ASSISTANT && currentRoute == CampusRoute.PYTHON_TUTOR)
                                    val shortLabel = when (tab) {
                                        CampusRoute.DASHBOARD -> "Home"
                                        CampusRoute.PDF_QA -> "PDFs"
                                        CampusRoute.CAMPUS_ASSISTANT -> "Chat"
                                        CampusRoute.STUDY_PLANNER -> "Plan"
                                        CampusRoute.NOTES_GENERATOR -> "Notes"
                                        else -> tab.label
                                    }
                                    val tint = if (selected) CampusPurple else MaterialTheme.colorScheme.onSurfaceVariant
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(50.dp)
                                            .clickable { navigateTo(tab) }
                                            .testTag("bottom_nav_${tab.route}"),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .background(
                                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                                    shape = RoundedCornerShape(12.dp),
                                                )
                                                .padding(horizontal = 12.dp, vertical = 3.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label,
                                                tint = tint,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                        Text(
                                            text = shortLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            ),
                                            color = tint,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        mainBody(true)
                    }
                }
            }
        }
    }

    // Global Search Results Dialog
    if (searchQuery.isNotBlank()) {
        GlobalSearchDialog(
            query = searchQuery,
            conversations = conversations,
            documents = documents,
            memories = memories,
            subjects = subjects,
            tasks = studyTasks,
            onDismiss = { vm.updateSearchQuery("") },
            onOpenConversation = { conv ->
                vm.updateSearchQuery("")
                vm.selectConversation(conv.id)
                currentRoute = if (conv.personaId == "python_tutor") {
                    CampusRoute.PYTHON_TUTOR
                } else {
                    CampusRoute.CAMPUS_ASSISTANT
                }
            },
            onOpenDocument = { doc ->
                vm.updateSearchQuery("")
                vm.togglePdfSelection(doc.id, multiSelect = false)
                currentRoute = CampusRoute.PDF_QA
            },
            onOpenMemory = {
                vm.updateSearchQuery("")
                showMemoryDialog = true
            },
            onOpenPlanner = {
                vm.updateSearchQuery("")
                currentRoute = CampusRoute.STUDY_PLANNER
            },
        )
    }

    // Notifications Dialog
    if (showNotificationsDialog) {
        NotificationsDialog(
            upcomingExams = upcomingExams,
            activity = activityItems,
            onDismiss = { showNotificationsDialog = false },
            onOpenPlanner = {
                showNotificationsDialog = false
                currentRoute = CampusRoute.STUDY_PLANNER
            },
        )
    }

    // Memory Hub Dialog
    if (showMemoryDialog) {
        MemoryHubDialog(
            memories = memories,
            autoMemoryEnabled = aiConfig.autoMemory,
            onToggleAutoMemory = { enabled ->
                scope.launch { vm.preferences.updateConfig { it.copy(autoMemory = enabled) } }
            },
            onSaveMemory = { cat, fact, active, existingId ->
                vm.addOrUpdateMemory(cat, fact, active, existingId)
            },
            onDeleteMemory = { id -> vm.deleteMemory(id) },
            onDismiss = { showMemoryDialog = false },
        )
    }

    // Voice AI Dialog
    if (showVoiceDialog) {
        VoiceConversationDialog(
            isListening = isListening,
            isSpeaking = isSpeaking,
            isSynthesizing = isSynthesizingVoice,
            activeVoiceLabel = activeVoiceLabel,
            partialTranscript = partialTranscript,
            rmsLevel = rmsLevel,
            voiceError = voiceError,
            localeTag = aiConfig.voiceLocale,
            onToggleLocale = { newLocale ->
                scope.launch { vm.preferences.updateConfig { it.copy(voiceLocale = newLocale) } }
            },
            onStartListening = startVoiceCapture,
            onStopListening = { voiceManager.stopListening() },
            onStopSpeaking = { voiceManager.stopSpeaking() },
            onDismiss = {
                voiceManager.stopListening()
                showVoiceDialog = false
            },
        )
    }
}

@Composable
private fun FeedbackBanner(
    text: String,
    isError: Boolean,
    onDismiss: () -> Unit,
) {
    val bg = if (isError) MaterialTheme.colorScheme.error.copy(alpha = 0.12f) else Color(0xFF16A34A).copy(alpha = 0.12f)
    val fg = if (isError) MaterialTheme.colorScheme.error else Color(0xFF15803D)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = fg,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = fg, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun GlobalSearchDialog(
    query: String,
    conversations: List<Conversation>,
    documents: List<PdfDocumentMeta>,
    memories: List<MemoryItem>,
    subjects: List<SubjectItem>,
    tasks: List<StudyTask>,
    onDismiss: () -> Unit,
    onOpenConversation: (Conversation) -> Unit,
    onOpenDocument: (PdfDocumentMeta) -> Unit,
    onOpenMemory: () -> Unit,
    onOpenPlanner: () -> Unit,
) {
    val q = query.trim()
    val matchedConvs = conversations.filter {
        it.title.contains(q, ignoreCase = true) || it.lastMessagePreview.contains(q, ignoreCase = true)
    }.take(5)
    val matchedDocs = documents.filter {
        it.fileName.contains(q, ignoreCase = true) || it.summary.contains(q, ignoreCase = true)
    }.take(5)
    val matchedMems = memories.filter {
        it.fact.contains(q, ignoreCase = true) || it.category.contains(q, ignoreCase = true)
    }.take(4)
    val matchedSubjects = subjects.filter {
        it.name.contains(q, ignoreCase = true) || it.code.contains(q, ignoreCase = true)
    }.take(4)
    val matchedTasks = tasks.filter {
        it.title.contains(q, ignoreCase = true) || it.subjectName.contains(q, ignoreCase = true)
    }.take(4)

    val nothingFound = matchedConvs.isEmpty() && matchedDocs.isEmpty() &&
        matchedMems.isEmpty() && matchedSubjects.isEmpty() && matchedTasks.isEmpty()

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp),
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = CampusPurple)
                        Text(
                            text = "Results for \"$q\"",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close search")
                    }
                }
                HorizontalDivider(color = LocalCampusColors.current.cardBorder)
                Spacer(Modifier.height(8.dp))

                if (nothingFound) {
                    Text(
                        text = "No matching notes, PDFs, chats, or study tasks found.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(matchedDocs, key = { "doc_${it.id}" }) { doc ->
                            SearchResultRow(
                                icon = Icons.Rounded.Description,
                                title = doc.fileName,
                                subtitle = "PDF • ${doc.pageCount} pages",
                                onClick = { onOpenDocument(doc) },
                            )
                        }
                        items(matchedConvs, key = { "conv_${it.id}" }) { conv ->
                            SearchResultRow(
                                icon = Icons.Rounded.ChatBubbleOutline,
                                title = conv.title,
                                subtitle = conv.lastMessagePreview.ifBlank { "Conversation" },
                                onClick = { onOpenConversation(conv) },
                            )
                        }
                        items(matchedSubjects, key = { "sub_${it.id}" }) { sub ->
                            SearchResultRow(
                                icon = Icons.Rounded.CalendarMonth,
                                title = sub.name,
                                subtitle = "Subject • ${sub.completedHours}/${sub.targetHours}h",
                                onClick = onOpenPlanner,
                            )
                        }
                        items(matchedTasks, key = { "task_${it.id}" }) { task ->
                            SearchResultRow(
                                icon = Icons.Rounded.Event,
                                title = task.title,
                                subtitle = "Study task • ${task.subjectName}",
                                onClick = onOpenPlanner,
                            )
                        }
                        items(matchedMems, key = { "mem_${it.id}" }) { mem ->
                            SearchResultRow(
                                icon = Icons.Rounded.Psychology,
                                title = mem.fact,
                                subtitle = "Memory • ${mem.category}",
                                onClick = onOpenMemory,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResultRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = CampusPurple, modifier = Modifier.size(20.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun NotificationsDialog(
    upcomingExams: List<SubjectItem>,
    activity: List<ActivityItem>,
    onDismiss: () -> Unit,
    onOpenPlanner: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 500.dp),
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Notifications, contentDescription = null, tint = CampusPurple)
                        Text("Alerts & Exam Reminders", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close notifications")
                    }
                }
                HorizontalDivider(color = LocalCampusColors.current.cardBorder)

                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (upcomingExams.isNotEmpty()) {
                        item {
                            Text(
                                text = "Upcoming Exams",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = CampusPurple,
                            )
                        }
                        items(upcomingExams, key = { "exam_${it.id}" }) { sub ->
                            val daysLeft = ((sub.examDateMillis ?: 0L) - System.currentTimeMillis()) / 86_400_000L
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onOpenPlanner)
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Rounded.Event, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(18.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sub.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                    Text(
                                        text = if (daysLeft <= 0) "Exam today" else "In $daysLeft day${if (daysLeft == 1L) "" else "s"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    if (activity.isNotEmpty()) {
                        item {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Recent Activity",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        items(activity.take(6), key = { "act_${it.id}" }) { item ->
                            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Text(item.title, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(formatRelativeTime(item.createdAt?.toDate()?.time), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    if (upcomingExams.isEmpty() && activity.isEmpty()) {
                        item {
                            Text(
                                text = "You're all caught up! Add subjects with exam dates in Study Planner to get reminders here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 16.dp),
                            )
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Close") }
                    Spacer(Modifier.width(4.dp))
                    TextButton(onClick = onOpenPlanner) { Text("Open Planner") }
                }
            }
        }
    }
}
