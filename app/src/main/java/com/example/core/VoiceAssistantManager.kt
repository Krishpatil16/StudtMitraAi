package com.example.core

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.util.Locale
import java.util.UUID

private const val VOICE_TAG = "VoiceAssistant"
private const val GEMINI_TTS_MODEL = "gemini-3.1-flash-tts-preview"

class VoiceAssistantManager(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var mediaPlayer: MediaPlayer? = null
    private var audioTrack: AudioTrack? = null
    private var playbackJob: Job? = null
    private var pendingCompleteCallback: (() -> Unit)? = null
    private var activeUtteranceId: String? = null

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isSynthesizing = MutableStateFlow(false)
    val isSynthesizing: StateFlow<Boolean> = _isSynthesizing.asStateFlow()

    private val _speakingKey = MutableStateFlow<String?>(null)
    val speakingKey: StateFlow<String?> = _speakingKey.asStateFlow()

    private val _activeVoiceLabel = MutableStateFlow("")
    val activeVoiceLabel: StateFlow<String> = _activeVoiceLabel.asStateFlow()

    private val _voiceError = MutableStateFlow<String?>(null)
    val voiceError: StateFlow<String?> = _voiceError.asStateFlow()

    init {
        initTts()
    }

    private fun initTts() {
        tts = TextToSpeech(context.applicationContext) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
            if (ttsReady) {
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        if (utteranceId != null && utteranceId == activeUtteranceId) {
                            _isSpeaking.value = true
                            _isSynthesizing.value = false
                        }
                    }

                    override fun onDone(utteranceId: String?) {
                        if (utteranceId == null || utteranceId == activeUtteranceId) {
                            val cb = pendingCompleteCallback
                            pendingCompleteCallback = null
                            activeUtteranceId = null
                            _isSpeaking.value = false
                            _isSynthesizing.value = false
                            _speakingKey.value = null
                            _activeVoiceLabel.value = ""
                            if (cb != null) scope.launch { cb() }
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        if (utteranceId == null || utteranceId == activeUtteranceId) {
                            pendingCompleteCallback = null
                            activeUtteranceId = null
                            _isSpeaking.value = false
                            _isSynthesizing.value = false
                            _speakingKey.value = null
                            _activeVoiceLabel.value = ""
                        }
                    }
                })
            }
        }
    }

    fun startListening(localeTag: String, onFinalResult: (String) -> Unit) {
        _voiceError.value = null
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _voiceError.value = "Speech recognition is unavailable on this device."
            return
        }
        stopSpeaking()
        stopListening()

        val sr = SpeechRecognizer.createSpeechRecognizer(context)
        recognizer = sr
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _isListening.value = true
                _partialTranscript.value = ""
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {
                _rmsLevel.value = ((rmsdB + 2f) / 12f).coerceIn(0.08f, 1f)
            }

            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                _isListening.value = false
                _rmsLevel.value = 0f
            }

            override fun onError(error: Int) {
                _isListening.value = false
                _rmsLevel.value = 0f
                _voiceError.value = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that — tap mic to try again."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
                    SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
                    else -> "Voice input ended. Tap mic to speak again."
                }
            }

            override fun onResults(results: Bundle?) {
                _isListening.value = false
                _rmsLevel.value = 0f
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull().orEmpty().trim()
                if (text.isNotBlank()) {
                    _partialTranscript.value = text
                    onFinalResult(text)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val text = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull().orEmpty()
                if (text.isNotBlank()) _partialTranscript.value = text
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        sr.startListening(intent)
    }

    fun stopListening() {
        runCatching { recognizer?.stopListening() }
        runCatching { recognizer?.destroy() }
        recognizer = null
        _isListening.value = false
        _rmsLevel.value = 0f
    }

    fun speak(
        rawMarkdown: String,
        localeTag: String = "en-IN",
        rate: Float = 0.96f,
        pitch: Float = 0.98f,
        useAiNeuralVoice: Boolean = true,
        key: String = "global",
        onComplete: (() -> Unit)? = null,
    ) {
        val clean = stripMarkdownForSpeech(rawMarkdown).take(2200)
        if (clean.isBlank()) return

        stopSpeaking()
        _speakingKey.value = key
        _voiceError.value = null
        pendingCompleteCallback = onComplete

        if (useAiNeuralVoice && clean.length <= 1600) {
            _isSynthesizing.value = true
            _isSpeaking.value = false
            _activeVoiceLabel.value = "Preparing human voice…"
            playbackJob = scope.launch {
                val played = try {
                    val payload = withContext(Dispatchers.IO) {
                        withTimeout(18_000L) {
                            synthesizeHumanVoiceWithGemini(clean, localeTag)
                        }
                    }
                    if (payload != null && payload.bytes.isNotEmpty()) {
                        _isSynthesizing.value = false
                        _isSpeaking.value = true
                        _activeVoiceLabel.value = "Gemini Human Voice"
                        playAudioPayload(payload, rate)
                        true
                    } else {
                        false
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(VOICE_TAG, "Gemini neural TTS unavailable, falling back to best local voice: ${e.message}")
                    false
                }

                if (played) {
                    val cb = pendingCompleteCallback
                    pendingCompleteCallback = null
                    _isSpeaking.value = false
                    _isSynthesizing.value = false
                    _speakingKey.value = null
                    _activeVoiceLabel.value = ""
                    cb?.invoke()
                } else {
                    speakWithBestLocalVoice(clean, localeTag, rate, pitch, key)
                }
            }
        } else {
            speakWithBestLocalVoice(clean, localeTag, rate, pitch, key)
        }
    }

    private suspend fun synthesizeHumanVoiceWithGemini(
        cleanText: String,
        localeTag: String,
    ): NeuralAudioPayload? {
        val languageHint = when (localeTag) {
            "hi-IN" -> "natural warm Indian Hindi/Hinglish"
            "en-US" -> "warm natural conversational American English"
            else -> "warm natural friendly Indian English (smooth Hinglish if Hindi words appear)"
        }
        val model = Firebase.ai.generativeModel(
            modelName = GEMINI_TTS_MODEL,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.AUDIO)
            },
        )
        val prompt = "Read this aloud in a warm, natural, human, clear teacher tone using $languageHint. Pause naturally at punctuation. Do not add intro commentary:\n\n$cleanText"
        val response = model.generateContent(prompt)
        val parts = response.candidates.firstOrNull()?.content?.parts ?: return null
        val audioPart = parts.filterIsInstance<InlineDataPart>().firstOrNull {
            it.mimeType.startsWith("audio/")
        } ?: return null
        return NeuralAudioPayload(bytes = audioPart.inlineData, mimeType = audioPart.mimeType)
    }

    private suspend fun playAudioPayload(payload: NeuralAudioPayload, rate: Float) = withContext(Dispatchers.IO) {
        val mime = payload.mimeType.lowercase(Locale.US)
        if ("l16" in mime || "pcm" in mime) {
            val sampleRate = Regex("rate=(\\d+)").find(mime)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 24000
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(4096)
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf.coerceAtLeast(payload.bytes.size.coerceAtMost(32768)))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
            audioTrack = track
            try {
                track.play()
                var offset = 0
                val chunkSize = 4096
                while (offset < payload.bytes.size) {
                    val count = (payload.bytes.size - offset).coerceAtMost(chunkSize)
                    val written = track.write(payload.bytes, offset, count)
                    if (written <= 0) break
                    offset += written
                }
                val durationMs = ((payload.bytes.size / 2L) * 1000L / sampleRate).coerceIn(200L, 60_000L)
                delay(durationMs.coerceAtMost(1500L))
            } finally {
                runCatching { track.stop() }
                runCatching { track.release() }
                if (audioTrack === track) audioTrack = null
            }
        } else {
            val ext = when {
                "mp3" in mime || "mpeg" in mime -> "mp3"
                "ogg" in mime -> "ogg"
                "aac" in mime -> "aac"
                else -> "wav"
            }
            val tmpFile = File(context.cacheDir, "tts_${System.currentTimeMillis()}.$ext")
            tmpFile.writeBytes(payload.bytes)
            val done = kotlinx.coroutines.CompletableDeferred<Unit>()
            withContext(Dispatchers.Main.immediate) {
                val player = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    setDataSource(tmpFile.absolutePath)
                    setOnCompletionListener { done.complete(Unit) }
                    setOnErrorListener { _, _, _ -> done.complete(Unit); true }
                    prepare()
                    runCatching {
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                            playbackParams = playbackParams.setSpeed(rate.coerceIn(0.75f, 1.4f))
                        }
                    }
                    start()
                }
                mediaPlayer = player
            }
            try {
                done.await()
            } finally {
                releaseMediaPlayer()
                runCatching { tmpFile.delete() }
            }
        }
    }

    private fun speakWithBestLocalVoice(
        cleanText: String,
        localeTag: String,
        rate: Float,
        pitch: Float,
        key: String,
    ) {
        if (!ttsReady) {
            _isSynthesizing.value = false
            _isSpeaking.value = false
            _speakingKey.value = null
            _voiceError.value = "Voice engine is initializing. Tap Listen again in a moment."
            return
        }
        val engine = tts ?: return
        val locale = Locale.forLanguageTag(localeTag)
        engine.language = locale
        val bestVoice = selectBestNaturalVoice(engine, locale)
        if (bestVoice != null) {
            runCatching { engine.voice = bestVoice }
        }
        engine.setPitch(pitch.coerceIn(0.75f, 1.25f))
        engine.setSpeechRate(rate.coerceIn(0.65f, 1.45f))
        val id = UUID.randomUUID().toString()
        activeUtteranceId = id
        _speakingKey.value = key
        _isSynthesizing.value = false
        _isSpeaking.value = true
        _activeVoiceLabel.value = if (bestVoice != null && bestVoice.quality >= Voice.QUALITY_HIGH) {
            "Neural Local Voice"
        } else {
            "Natural Voice"
        }
        engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, id)
    }

    private fun selectBestNaturalVoice(engine: TextToSpeech, targetLocale: Locale): Voice? {
        val voices = runCatching { engine.voices }.getOrNull() ?: return null
        val targetLang = targetLocale.language.lowercase(Locale.US)
        val targetCountry = targetLocale.country.lowercase(Locale.US)
        return voices
            .filter { it.locale != null && it.locale.language.lowercase(Locale.US) == targetLang }
            .maxByOrNull { v ->
                var score = v.quality * 10
                val n = v.name.lowercase(Locale.US)
                if (v.locale.country.lowercase(Locale.US) == targetCountry) score += 250
                if ("neural" in n || "wavenet" in n || "natural" in n) score += 220
                if ("enhanced" in n || "high" in n || "premium" in n) score += 160
                if ("network" in n || v.isNetworkConnectionRequired) score += 90
                if ("female" in n || "sfg" in n || "ind" in n || "hie" in n) score += 20
                score
            }
    }

    private fun releaseMediaPlayer() {
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
    }

    fun stopSpeaking() {
        pendingCompleteCallback = null
        activeUtteranceId = null
        playbackJob?.cancel()
        playbackJob = null
        releaseMediaPlayer()
        runCatching { audioTrack?.stop() }
        runCatching { audioTrack?.release() }
        audioTrack = null
        runCatching { tts?.stop() }
        _isSpeaking.value = false
        _isSynthesizing.value = false
        _speakingKey.value = null
        _activeVoiceLabel.value = ""
    }

    fun release() {
        stopListening()
        stopSpeaking()
        runCatching { tts?.shutdown() }
        tts = null
        scope.cancel()
    }
}

internal fun stripMarkdownForSpeech(md: String): String =
    md.replace(Regex("```[\\s\\S]*?```"), " code example shown on screen. ")
        .replace(Regex("https?://\\S+"), "")
        .replace(Regex("\\[(?:Page\\s+)?(\\d+)\\]", RegexOption.IGNORE_CASE), " page $1 ")
        .replace(Regex("\\bp\\.\\s*(\\d+)", RegexOption.IGNORE_CASE), " page $1 ")
        .replace(Regex("\\|?\\s*-{3,}\\s*\\|?"), " ")
        .replace(Regex("^#{1,6}\\s*", RegexOption.MULTILINE), "")
        .replace(Regex("[|#*_`>~\\[\\]]"), " ")
        .replace(Regex("\\be\\.g\\.(?=\\s|$|,)", RegexOption.IGNORE_CASE), "for example")
        .replace(Regex("\\bi\\.e\\.(?=\\s|$|,)", RegexOption.IGNORE_CASE), "that is")
        .replace(Regex("\\s+"), " ")
        .trim()
