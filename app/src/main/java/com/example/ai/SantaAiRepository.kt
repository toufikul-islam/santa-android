package com.example.ai

import android.util.Log
import com.example.BuildConfig
import com.example.data.KidProfile
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "SantaAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val TTS_TIMEOUT_MS = 14_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

enum class SantaMood {
    HAPPY,
    LAUGHING,
    PROUD,
    SURPRISED
}

data class SantaTurnResponse(
    val heardBengali: String,
    val santaReplyBengali: String,
    val santaMood: SantaMood
)

data class SynthesizedAudio(
    val pcmBytes: ByteArray,
    val sampleRate: Int
)

class SantaAiRepository {

    private val conversationHistory = mutableListOf<Content>()

    private val santaResponseSchema = Schema.obj(
        properties = mapOf(
            "heardBengali" to Schema.string(
                description = "Accurate Bengali transcription of what the child said in the audio or text. Empty string if audio was silent or unintelligible."
            ),
            "santaReplyBengali" to Schema.string(
                description = "Santa's warm, affectionate, fluent spoken Bengali reply (2-4 natural child-friendly sentences in Bangla script, no markdown or emojis)."
            ),
            "santaMood" to Schema.enumeration(
                values = listOf("HAPPY", "LAUGHING", "PROUD", "SURPRISED"),
                description = "Santa's facial expression mood for the video call."
            )
        )
    )

    private fun buildSystemInstruction(profile: KidProfile): Content {
        val childContext = buildString {
            if (profile.kidName.isNotBlank()) {
                append("- The child's name is \"${profile.kidName}\". Call him affectionately by name (e.g., ${profile.kidName} সোনা or ${profile.kidName}).\n")
            } else {
                append("- Address the child affectionately as \"সোনা\", \"ছোট্ট বন্ধু\", or \"বাবু\".\n")
            }
            if (profile.kidAge.isNotBlank()) {
                append("- He is ${profile.kidAge} years old. Tailor your Bengali vocabulary warmly for his age.\n")
            }
            if (profile.goodDeedNote.isNotBlank()) {
                append("- Parent note about his good behavior to gently praise: ${profile.goodDeedNote}.\n")
            }
            if (profile.wishHint.isNotBlank()) {
                append("- Parent note about his Christmas wish (mention playfully when relevant without overpromising): ${profile.wishHint}.\n")
            }
        }

        val prompt = """
            You are Santa Claus (স্যান্টা দাদু), speaking live on a magical Christmas video call from the North Pole with a young boy.

            LANGUAGE & VOICE RULES (CRITICAL):
            - Listen carefully to the child's spoken Bangla (Bengali) audio — including Bangladeshi or West Bengal accents, child pronunciation, or mixed Bangla + English words (like gift, chocolate, football, school, spiderman, cycle, santa).
            - Always reply ONLY in warm, natural, fluent spoken Bengali (বাংলা স্ক্রিপ্ট). Never reply in English unless repeating a single toy/character name the child used.
            - Use affectionate, conversational spoken Bengali ("তুমি", "সোনা", "হো হো হো!"), never stiff textbook or robotic translation.
            - Keep every reply concise and lively (2 to 4 natural sentences) so it sounds magical when spoken aloud.
            - Do NOT include emojis, asterisks, bullet points, or markdown in santaReplyBengali, because it will be read aloud by voice synthesis.
            - Encourage kindness, listening to parents, sharing, and Christmas joy. Never say anything scary, sad, or inappropriate for children.
            - If the audio is unclear or silent, set heardBengali to "" and warmly ask in Bengali to speak a little louder or closer to the mic.

            CHILD PERSONALIZATION:
            $childContext
        """.trimIndent()

        return content { text(prompt) }
    }

    private fun createConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = santaResponseSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun createPrimaryModel(profile: KidProfile): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = createConfig(ThinkingLevel.LOW),
            systemInstruction = buildSystemInstruction(profile)
        )

    private fun createFallbackModel(profile: KidProfile): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = createConfig(ThinkingLevel.MINIMAL),
            systemInstruction = buildSystemInstruction(profile)
        )

    fun resetConversation() {
        conversationHistory.clear()
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateGreeting(profile: KidProfile): SantaTurnResponse {
        resetConversation()
        val promptText = if (profile.kidName.isNotBlank()) {
            "The video call just connected! Greet ${profile.kidName} warmly in fluent Bengali with a cheerful Ho Ho Ho, ask how he is doing, and ask what he wants to tell Santa today."
        } else {
            "The video call just connected! Greet the little boy warmly in fluent Bengali with a cheerful Ho Ho Ho, ask his name and how he is doing, and invite him to talk in Bangla."
        }

        val primary by lazy { createPrimaryModel(profile) }
        val fallback by lazy { createFallbackModel(profile) }

        val userPrompt = content("user") { text(promptText) }
        val jsonString = runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = emptyList())
            val buffer = StringBuilder()
            chat.sendMessageStream(userPrompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val parsed = parseTurnJson(jsonString)
        if (parsed.santaReplyBengali.isNotBlank()) {
            conversationHistory.add(userPrompt)
            conversationHistory.add(content("model") { text(parsed.santaReplyBengali) })
        }
        return parsed
    }

    suspend fun respondToBanglaAudio(
        wavBytes: ByteArray,
        profile: KidProfile
    ): SantaTurnResponse {
        val primary by lazy { createPrimaryModel(profile) }
        val fallback by lazy { createFallbackModel(profile) }

        val userTurn = content("user") {
            inlineData(wavBytes, "audio/wav")
            text("Listen to what the child just spoke in Bengali in this audio clip. Transcribe it into heardBengali and answer warmly as Santa in fluent Bengali.")
        }

        val jsonString = runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = conversationHistory.toList())
            val buffer = StringBuilder()
            chat.sendMessageStream(userTurn).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val parsed = parseTurnJson(jsonString)
        // Store lightweight text turn in history to avoid keeping raw audio bytes across turns
        val transcriptForHistory = parsed.heardBengali.ifBlank { "(কথা স্পষ্ট বোঝা যায়নি)" }
        conversationHistory.add(content("user") { text(transcriptForHistory) })
        conversationHistory.add(content("model") { text(parsed.santaReplyBengali) })

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Audio turn complete: heard='${parsed.heardBengali.take(30)}', replyLen=${parsed.santaReplyBengali.length}")
        }
        return parsed
    }

    suspend fun respondToText(
        userMessage: String,
        profile: KidProfile
    ): SantaTurnResponse {
        val primary by lazy { createPrimaryModel(profile) }
        val fallback by lazy { createFallbackModel(profile) }

        val userTurn = content("user") {
            text("The child sent this message (may be in Bangla or Banglish): \"$userMessage\". Put the clean Bengali version in heardBengali and respond warmly as Santa in fluent Bengali.")
        }

        val jsonString = runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = conversationHistory.toList())
            val buffer = StringBuilder()
            chat.sendMessageStream(userTurn).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val parsed = parseTurnJson(jsonString)
        conversationHistory.add(content("user") { text(parsed.heardBengali.ifBlank { userMessage }) })
        conversationHistory.add(content("model") { text(parsed.santaReplyBengali) })
        return parsed
    }

    private fun parseTurnJson(jsonString: String): SantaTurnResponse {
        if (jsonString.isBlank()) {
            throw IllegalStateException("Santa did not return a response.")
        }
        val json = JSONObject(jsonString)
        val heard = json.optString("heardBengali", "").trim()
        val reply = json.optString("santaReplyBengali", "").trim()
        if (reply.isBlank()) {
            throw IllegalStateException("Empty Santa response returned.")
        }
        val moodStr = json.optString("santaMood", "HAPPY").uppercase()
        val mood = SantaMood.entries.firstOrNull { it.name == moodStr } ?: SantaMood.HAPPY
        return SantaTurnResponse(
            heardBengali = heard,
            santaReplyBengali = reply,
            santaMood = mood
        )
    }

    @OptIn(PublicPreviewAPI::class)
    private val ttsModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.1-flash-tts-preview",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.AUDIO)
                speechConfig = SpeechConfig(
                    voice = Voice("Charon"),
                    languageCode = "bn-BD"
                )
            }
        )
    }

    suspend fun synthesizeSantaVoice(bengaliText: String): SynthesizedAudio? {
        if (bengaliText.isBlank()) return null
        return try {
            val response = withTimeout(TTS_TIMEOUT_MS) {
                ttsModel.generateContent(
                    "Read this warmly, cheerfully, and gently like a kind Bengali-speaking Santa Claus talking to a young boy: $bengaliText"
                )
            }
            val audioPart = response.candidates.firstOrNull()
                ?.content?.parts
                ?.filterIsInstance<InlineDataPart>()
                ?.firstOrNull { it.mimeType.startsWith("audio/") }
                ?: return null

            val rawBytes = audioPart.inlineData
            if (rawBytes.isEmpty()) return null

            val mime = audioPart.mimeType.lowercase()
            val sampleRate = Regex("rate=(\\d+)").find(mime)
                ?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 24_000

            // Strip 44-byte RIFF WAV header if model returned audio/wav instead of raw PCM
            val pcmBytes = if (rawBytes.size > 44 &&
                rawBytes[0] == 'R'.code.toByte() &&
                rawBytes[1] == 'I'.code.toByte() &&
                rawBytes[2] == 'F'.code.toByte() &&
                rawBytes[3] == 'F'.code.toByte()
            ) {
                rawBytes.copyOfRange(44, rawBytes.size)
            } else {
                rawBytes
            }

            SynthesizedAudio(pcmBytes = pcmBytes, sampleRate = sampleRate)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Gemini TTS unavailable or timed out; falling back to device Bengali TTS", e)
            null
        }
    }
}
