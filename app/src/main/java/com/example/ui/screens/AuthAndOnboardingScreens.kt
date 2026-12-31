package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.core.loginWithEmail
import com.example.core.onGoogleSignInClicked
import com.example.core.registerWithEmail
import com.example.core.signInAsGuest
import com.example.ui.components.PurpleGradientBrush
import kotlinx.coroutines.launch
import com.example.ui.theme.BadgeBlueBg
import com.example.ui.theme.BadgeBlueFg
import com.example.ui.theme.BadgeLavenderBg
import com.example.ui.theme.BadgeLavenderFg
import com.example.ui.theme.BadgeMintBg
import com.example.ui.theme.BadgeMintFg
import com.example.ui.theme.CampusPurple
import com.example.ui.theme.LocalCampusColors

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var authMode by remember { mutableStateOf("quick") } // "quick" | "login" | "register"
    var studentName by remember { mutableStateOf("") }
    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(PurpleGradientBrush),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.School, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                }
                Column {
                    Text(
                        text = "CampusMind",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "AI-Powered Study Assistant",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            val preview = if (LocalInspectionMode.current) painterResource(R.drawable.img_auth_banner) else null
            AsyncImage(
                model = R.drawable.img_auth_banner,
                contentDescription = "University AI study companion illustration",
                placeholder = preview,
                error = preview,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(22.dp)),
                contentScale = ContentScale.Crop,
            )

            Spacer(Modifier.height(24.dp))
            Text(
                text = "Your Smarter University Companion",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Ask lecture PDFs with page citations, learn Python, build study plans, and keep persistent academic memory synced safely to your account.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(22.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FeatureBadgeChip("PDF Q&A", Icons.Rounded.Description, BadgeLavenderBg, BadgeLavenderFg, Modifier.weight(1f))
                FeatureBadgeChip("6 Personas", Icons.Rounded.AutoAwesome, BadgeBlueBg, BadgeBlueFg, Modifier.weight(1f))
                FeatureBadgeChip("Memory", Icons.Rounded.Psychology, BadgeMintBg, BadgeMintFg, Modifier.weight(1f))
            }

            Spacer(Modifier.height(22.dp))
            if (!errorMsg.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                ) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = authMode == "quick",
                    onClick = { authMode = "quick"; errorMsg = null },
                    label = { Text("Instant Start") },
                    modifier = Modifier.weight(1f),
                )
                FilterChip(
                    selected = authMode == "login",
                    onClick = { authMode = "login"; errorMsg = null },
                    label = { Text("Sign In") },
                    modifier = Modifier.weight(1f),
                )
                FilterChip(
                    selected = authMode == "register",
                    onClick = { authMode = "register"; errorMsg = null },
                    label = { Text("Register") },
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(12.dp))

            when (authMode) {
                "quick" -> {
                    OutlinedTextField(
                        value = studentName,
                        onValueChange = { studentName = it },
                        label = { Text("Your Name (optional)") },
                        placeholder = { Text("e.g. Krish") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            errorMsg = null
                            isLoading = true
                            scope.launch {
                                val res = signInAsGuest(context, studentName.ifBlank { "Student" })
                                isLoading = false
                                res.onSuccess { onAuthSuccess() }
                                    .onFailure { errorMsg = it.localizedMessage ?: "Unable to start student session." }
                            }
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CampusPurple),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("guest_sign_in_button"),
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(Modifier.size(22.dp), Color.White, strokeWidth = 2.dp)
                        } else {
                            Text(
                                text = "Continue as Student (Instant)",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                else -> {
                    if (authMode == "register") {
                        OutlinedTextField(
                            value = studentName,
                            onValueChange = { studentName = it },
                            label = { Text("Full Name") },
                            placeholder = { Text("e.g. Krish Patil") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = { emailInput = it },
                        label = { Text("Email") },
                        placeholder = { Text("student@college.edu") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it },
                        label = { Text("Password (min 6 chars)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            if (emailInput.isBlank() || passwordInput.length < 6) {
                                errorMsg = "Enter a valid email and at least 6-character password."
                                return@Button
                            }
                            errorMsg = null
                            isLoading = true
                            scope.launch {
                                val res = if (authMode == "register") {
                                    registerWithEmail(
                                        context = context,
                                        email = emailInput,
                                        password = passwordInput,
                                        displayName = studentName.ifBlank { emailInput.substringBefore("@") },
                                    )
                                } else {
                                    loginWithEmail(context, emailInput, passwordInput)
                                }
                                isLoading = false
                                res.onSuccess { onAuthSuccess() }
                                    .onFailure { errorMsg = it.localizedMessage ?: "Authentication failed." }
                            }
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CampusPurple),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(Modifier.size(22.dp), Color.White, strokeWidth = 2.dp)
                        } else {
                            Text(
                                text = if (authMode == "register") "Create Cloud Account" else "Sign In with Email",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f))
                Text("OR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                HorizontalDivider(modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(14.dp))

            OutlinedButton(
                onClick = {
                    errorMsg = null
                    isLoading = true
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onSuccess = {
                            isLoading = false
                            onAuthSuccess()
                        },
                        onError = { msg ->
                            isLoading = false
                            errorMsg = msg
                        },
                        scope = scope,
                    )
                },
                enabled = !isLoading,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("google_sign_in_button"),
            ) {
                Text(
                    text = "Sign in with Google",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                )
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = "Synced on Cloudflare D1 • Free Workers AI Built-in",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun FeatureBadgeChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, LocalCampusColors.current.cardBorder),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(bg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
            }
            Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), maxLines = 1)
        }
    }
}

@Composable
fun OnboardingScreen(
    initialName: String,
    photoUrl: String,
    onFinish: (
        displayName: String,
        stream: String,
        semester: String,
        language: String,
        level: String,
        subjects: List<String>,
        examDateMillis: Long?,
    ) -> Unit,
) {
    var step by remember { mutableIntStateOf(0) }
    var name by remember { mutableStateOf(initialName.ifBlank { "" }) }
    var stream by remember { mutableStateOf("Computer Engineering") }
    var semester by remember { mutableStateOf("Semester 4") }
    var language by remember { mutableStateOf("en") }
    var level by remember { mutableStateOf("intermediate") }
    var subjectsText by remember { mutableStateOf("Computer Architecture, DBMS, Python Programming") }
    var examDaysText by remember { mutableStateOf("21") }

    val streams = listOf("Computer Engineering", "Information Tech", "Electronics", "Mechanical", "Data Science", "Commerce / BBA")
    val semesters = listOf("Semester 1", "Semester 2", "Semester 3", "Semester 4", "Semester 5", "Semester 6", "Semester 7", "Semester 8")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .padding(20.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, LocalCampusColors.current.cardBorder),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (step > 0) {
                        IconButton(onClick = { step-- }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    }
                    Text(
                        text = "Step ${step + 1} of 3 • Personalize",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = CampusPurple,
                    )
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { (step + 1) / 3f },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                    color = CampusPurple,
                    trackColor = BadgeLavenderBg,
                )
                Spacer(Modifier.height(22.dp))

                when (step) {
                    0 -> {
                        Text("Let's set up your profile", style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "CampusMind adapts explanations and your dashboard to your coursework.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(18.dp))
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Your First Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("onboarding_name_input"),
                        )
                        Spacer(Modifier.height(16.dp))
                        Text("Academic Stream", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(8.dp))
                        FlowChipRow(
                            options = streams,
                            selected = stream,
                            onSelect = { stream = it },
                        )
                        Spacer(Modifier.height(16.dp))
                        Text("Current Semester", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(8.dp))
                        FlowChipRow(
                            options = semesters.take(6),
                            selected = semester,
                            onSelect = { semester = it },
                        )
                    }

                    1 -> {
                        Text("Language & Learning Style", style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Choose how your AI tutors should explain concepts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(18.dp))
                        Text("Preferred Language", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(8.dp))
                        listOf(
                            "en" to "English — crisp & academic",
                            "hinglish" to "Hinglish — friendly Hindi + English mix",
                            "hi" to "Hindi — आसान हिंदी में",
                        ).forEach { (code, label) ->
                            OptionSelectCard(
                                label = label,
                                selected = language == code,
                                onClick = { language = code },
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                        Spacer(Modifier.height(12.dp))
                        Text("Current Knowledge Level", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(8.dp))
                        FlowChipRow(
                            options = listOf("beginner", "intermediate", "advanced"),
                            selected = level,
                            onSelect = { level = it },
                        )
                    }

                    else -> {
                        Text("Your Subjects & Next Exam", style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "We'll populate your Modules counter and Exam Countdown automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(18.dp))
                        OutlinedTextField(
                            value = subjectsText,
                            onValueChange = { subjectsText = it },
                            label = { Text("Subjects (comma-separated)") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth().testTag("onboarding_subjects_input"),
                        )
                        Spacer(Modifier.height(14.dp))
                        OutlinedTextField(
                            value = examDaysText,
                            onValueChange = { examDaysText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Days until next major exam") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = {
                        if (step < 2) {
                            step++
                        } else {
                            val subjects = subjectsText.split(",").map { it.trim() }.filter { it.isNotBlank() }
                            val days = examDaysText.toLongOrNull()
                            val examMillis = days?.let { System.currentTimeMillis() + it * 86_400_000L }
                            onFinish(
                                name.ifBlank { initialName.ifBlank { "Student" } },
                                stream,
                                semester,
                                language,
                                level,
                                subjects,
                                examMillis,
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CampusPurple),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("onboarding_next_button"),
                ) {
                    Text(
                        text = if (step < 2) "Continue" else "Enter CampusMind",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun FlowChipRow(
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.chunked(2).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { opt ->
                    FilterChip(
                        selected = opt == selected,
                        onClick = { onSelect(opt) },
                        label = { Text(opt.replaceFirstChar { it.uppercase() }, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BadgeLavenderBg,
                            selectedLabelColor = CampusPurple,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun OptionSelectCard(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) BadgeLavenderBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, if (selected) CampusPurple else LocalCampusColors.current.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = if (selected) CampusPurple else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            if (selected) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = CampusPurple, modifier = Modifier.size(20.dp))
            }
        }
    }
}
