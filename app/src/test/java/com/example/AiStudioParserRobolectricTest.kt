package com.example

import com.example.core.parseAnswerEvaluation
import com.example.core.parseCloudflareJsonResponse
import com.example.core.parseCloudflareSseLine
import com.example.core.parseExplainerScenes
import com.example.core.parseGraphSpec
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AiStudioParserRobolectricTest {

    @Test
    fun parseGraphSpec_parsesPointsAndClampsInvalidType() {
        val json = """{"title":"Parabola","xLabel":"x","yLabel":"y","chartType":"pie","keyInsight":"U-shape","formulaOrSource":"y=x^2","points":[{"label":"-2","x":-2,"y":4},{"label":"0","x":0,"y":0},{"label":"2","x":2,"y":4}]}"""
        val spec = parseGraphSpec(json)
        assertEquals("Parabola", spec.title)
        assertEquals("line", spec.chartType)
        assertEquals(3, spec.points.size)
        assertEquals(4.0, spec.points.first().y, 0.001)
    }

    @Test
    fun parseExplainerScenes_clampsDuration() {
        val json = """{"scenes":[{"title":"Intro","narration":"Hello students","visualPrompt":"Diagram","keyBullet":"Core idea","durationSeconds":99}]}"""
        val scenes = parseExplainerScenes(json)
        assertEquals(1, scenes.size)
        assertEquals(20, scenes.first().durationSeconds)
        assertEquals("Intro", scenes.first().title)
    }

    @Test
    fun parseAnswerEvaluation_clampsScoreWithinMaxMarks() {
        val json = """{"score":14,"grade":"A+","strengths":["Clear"],"missingKeywords":["Example"],"feedback":"Good","modelAnswer":"Model"}"""
        val eval = parseAnswerEvaluation(json, maxMarks = 10)
        assertEquals(10, eval.score)
        assertEquals(10, eval.maxMarks)
        assertEquals(listOf("Example"), eval.missingKeywords)
    }

    @Test
    fun cloudflareAiParsers_extractSseAndJsonTokensCleanly() {
        assertEquals("Hello", parseCloudflareSseLine("""data: {"response":"Hello"}"""))
        assertEquals(" world", parseCloudflareSseLine("""data: {"choices":[{"delta":{"content":" world"}}]}"""))
        assertEquals(null, parseCloudflareSseLine("data: [DONE]"))
        assertEquals(null, parseCloudflareSseLine("event: ping"))
        assertEquals("Done text", parseCloudflareJsonResponse("""{"text":"Done text","model":"@cf/google/gemma-4-26b-a4b-it"}"""))
        assertEquals("Nested", parseCloudflareJsonResponse("""{"result":{"response":"Nested"}}"""))
    }
}
