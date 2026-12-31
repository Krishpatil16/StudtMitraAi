package com.example

import com.example.core.AiEngineConfig
import com.example.core.AiModelPresets
import com.example.core.CampusPersonas
import com.example.core.CloudApiException
import com.example.core.FlashcardDeck
import com.example.core.QuizSet
import com.example.core.cleanJsonObject
import com.example.core.isCloudflareFallbackEligible
import com.example.core.isFallbackEligibleFailure
import com.example.core.isFirebaseTokenOrAuthFailure
import com.example.core.isTransientFailure
import com.example.ui.components.buildLast7DaysFocusData
import com.example.ui.components.formatBytes
import com.example.ui.components.formatRelativeTime
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CampusMindUnitTest {

    @Test
    fun personas_containsAllSixSpecializedAssistants() {
        val ids = CampusPersonas.all.map { it.id }.toSet()
        assertEquals(6, ids.size)
        assertTrue(ids.contains("campus_assistant"))
        assertTrue(ids.contains("python_tutor"))
        assertTrue(ids.contains("writing_coach"))
        assertTrue(ids.contains("study_planner"))
        assertTrue(ids.contains("research_assistant"))
        assertTrue(ids.contains("coding_assistant"))
        assertTrue(CampusPersonas.all.all { it.systemInstruction.isNotBlank() })
    }

    @Test
    fun personaLookup_fallsBackToCampusAssistant() {
        assertEquals("campus_assistant", CampusPersonas.byId("nonexistent_id").id)
        assertEquals("python_tutor", CampusPersonas.byId("python_tutor").id)
    }

    @Test
    fun cleanJsonObject_stripsMarkdownFencesAndExtraText() {
        val wrapped = """
            Here is your JSON:
            ```json
            {"tasks":[{"title":"Revise DBMS","subjectName":"DBMS","category":"study"}]}
            ```
            Good luck!
        """.trimIndent()
        val cleaned = cleanJsonObject(wrapped)
        assertTrue(cleaned.startsWith("{"))
        assertTrue(cleaned.endsWith("}"))
        assertTrue(cleaned.contains("\"Revise DBMS\""))
    }

    @Test
    fun isTransientFailure_classifiesCorrectly() {
        assertTrue(isTransientFailure(RuntimeException("HTTP 429 rate limit exceeded")))
        assertTrue(isTransientFailure(RuntimeException("Service temporarily unavailable (503)")))
        assertFalse(isTransientFailure(RuntimeException("HTTP 403 app check attestation failed")))
        assertFalse(isTransientFailure(RuntimeException("HTTP 401 unauthorized api key")))
    }

    @Test
    fun isFallbackEligibleFailure_allowsModel404ButBlocksAuthAndAppCheck() {
        assertTrue(isFallbackEligibleFailure(RuntimeException("HTTP 404 model not found")))
        assertTrue(isFallbackEligibleFailure(RuntimeException("Model is not supported for generateContent")))
        assertTrue(isFallbackEligibleFailure(RuntimeException("HTTP 429 quota exceeded")))
        assertFalse(isFallbackEligibleFailure(RuntimeException("HTTP 403 app check token invalid")))
        assertFalse(isFallbackEligibleFailure(RuntimeException("HTTP 401 unauthorized")))
    }

    @Test
    fun aiModelPresets_containsExpectedNonEmptyDefaults() {
        assertTrue(AiModelPresets.geminiPrimary.contains("gemini-4-hydrogen"))
        assertTrue(AiModelPresets.geminiPrimary.contains("gemini-2.5-flash"))
        assertTrue(AiModelPresets.geminiFallback.contains("gemini-3.5-flash-lite"))
        assertTrue(AiModelPresets.openRouterFree.all { it.endsWith(":free") })
        assertTrue(AiModelPresets.cloudflareFree.contains("@cf/google/gemma-4-26b-a4b-it"))
        assertTrue(AiModelPresets.cloudflareFree.contains("@cf/zai-org/glm-4.7-flash"))
    }

    @Test
    fun aiEngineConfig_defaultsToCloudflareModel() {
        val cfg = AiEngineConfig()
        assertEquals("cloudflare", cfg.activeProvider)
        assertEquals(AiModelPresets.CLOUDFLARE_DEFAULT_MODEL, cfg.cloudflareModel)
    }

    @Test
    fun cloudflareFallback_handlesFirebaseTokenInvalidWhenSessionPresent() {
        val tokenErr = CloudApiException(403, "Firebase App Check token is invalid")
        val noTokenConfig = com.example.core.AiEngineConfig(cloudflareSessionToken = "")
        val activeSessionConfig = com.example.core.AiEngineConfig(cloudflareSessionToken = "tok_abc")
        assertTrue(isFirebaseTokenOrAuthFailure(tokenErr))
        assertFalse(isCloudflareFallbackEligible(tokenErr, noTokenConfig))
        assertTrue(isCloudflareFallbackEligible(tokenErr, activeSessionConfig))
    }

    @Test
    fun quizAndFlashcardModels_parseNativeMapsCorrectly() {
        val quiz = QuizSet(
            title = "8086 Quiz",
            questions = listOf(
                mapOf(
                    "question" to "Which mode supports multi-processor systems?",
                    "options" to listOf("Minimum Mode", "Maximum Mode", "Real Mode", "Idle Mode"),
                    "correctIndex" to 1L,
                    "explanation" to "Maximum mode uses an external 8288 bus controller.",
                )
            ),
        )
        val parsedQ = quiz.parsedQuestions()
        assertEquals(1, parsedQ.size)
        assertEquals(1, parsedQ.first().correctIndex)
        assertEquals(4, parsedQ.first().options.size)

        val deck = FlashcardDeck(
            title = "8086 Cards",
            cards = listOf(
                mapOf("front" to "MN/MX pin", "back" to "Selects Minimum or Maximum mode", "confidence" to "easy")
            ),
        )
        val parsedCards = deck.parsedCards()
        assertEquals(1, parsedCards.size)
        assertEquals("easy", parsedCards.first().confidence)
    }

    @Test
    fun formattingHelpers_returnReadableStrings() {
        assertEquals("PDF", formatBytes(0L))
        assertEquals("512 B", formatBytes(512L))
        assertEquals("2 KB", formatBytes(2048L))
        assertEquals("1.0 MB", formatBytes(1024L * 1024L))
        assertEquals("Just now", formatRelativeTime(null))
        assertEquals("Just now", formatRelativeTime(System.currentTimeMillis() - 10_000L))
        assertEquals("Yesterday", formatRelativeTime(System.currentTimeMillis() - 25L * 3600L * 1000L))
    }

    @Test
    fun buildLast7DaysFocusData_returnsSevenDaysAndMapsToday() {
        val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val points = buildLast7DaysFocusData(mapOf(todayKey to 50))
        assertEquals(7, points.size)
        assertEquals(50, points.last().minutes)
        assertTrue(points.all { it.shortDay.isNotBlank() })
    }

    @Test
    fun stripMarkdownForSpeech_cleansSyntaxForNaturalVoice() {
        val raw = "## Title\nUse **TCP** e.g. [Page 4] `code` https://example.com ```print(1)```"
        val clean = com.example.core.stripMarkdownForSpeech(raw)
        assertFalse(clean.contains("#"))
        assertFalse(clean.contains("**"))
        assertFalse(clean.contains("https://"))
        assertTrue(clean.contains("for example"))
        assertTrue(clean.contains("page 4"))
    }
}

