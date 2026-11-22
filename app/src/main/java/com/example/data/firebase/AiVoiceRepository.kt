package com.example.data.firebase

import android.util.Log
import com.example.domain.model.AiProvider
import com.example.domain.model.AiRewriteResult
import com.example.domain.model.MotivationMode
import com.example.domain.model.PersonaDraft
import com.example.domain.model.QuoteCategory
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Unified AI inference router supporting:
 * 1. Included Pro AI via Firebase AI Logic (gemini-3.5-flash-lite with response caching,
 *    token limits, and fair-use rate guard to keep maintenance costs predictable).
 * 2. Bring-Your-Own-Key (BYOK) for Gemini, ChatGPT (OpenAI), Claude (Anthropic), and DeepSeek.
 */
class AiVoiceRepository {

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    // Cost-control: cache repeated rewrites & persona drafts in memory + cap per-session Pro calls cleanly
    private val rewriteCache = LinkedHashMap<String, AiRewriteResult>(32, 0.75f, true)
    private val personaCache = LinkedHashMap<String, PersonaDraft>(16, 0.75f, true)
    private var proCallsThisSession = 0

    private val rewriteSchema = Schema.obj(
        properties = mapOf(
            "rewrittenText" to Schema.string(
                description = "The rephrased quote or mantra in the requested Hero or Villain voice, concise and punchy (max 220 chars)."
            ),
            "voiceNotes" to Schema.string(
                description = "A crisp 1-sentence note explaining how the tone was calibrated."
            )
        )
    )

    private val personaSchema = Schema.obj(
        properties = mapOf(
            "toneDescription" to Schema.string(
                description = "2-sentence overview describing the persona philosophy and voice."
            ),
            "systemDirective" to Schema.string(
                description = "Clear behavioral instruction telling the AI how this persona writes quotes and challenges excuses."
            ),
            "signatureStyle" to Schema.string(
                description = "3 concise style descriptors separated by commas (e.g. 'Sparse, architectural, relentless')."
            ),
            "sampleQuote" to Schema.string(
                description = "One signature original quote written in this persona's voice (max 180 chars)."
            ),
            "defaultCategory" to Schema.enumeration(
                values = listOf("Focus", "Mindfulness", "Productivity", "Resilience"),
                description = "Best matching motivation category."
            ),
            "intensity" to Schema.double(
                description = "Recommended voice intensity between 0.35 and 0.95."
            )
        )
    )

    // Ultra cost-efficient Gemini 3.5 Flash-Lite with strict maxOutputTokens for Pro subscribers
    private val includedRewriteModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = rewriteSchema
                temperature = 0.7f
                maxOutputTokens = 260
            }
        )
    }

    private val includedPersonaModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = personaSchema
                temperature = 0.75f
                maxOutputTokens = 360
            }
        )
    }

    suspend fun validateApiKey(provider: AiProvider, apiKey: String): Result<Unit> {
        val cleanKey = apiKey.trim()
        if (cleanKey.length < 16) {
            return Result.failure(IllegalArgumentException("API key is too short to be valid."))
        }
        return when (provider) {
            AiProvider.INCLUDED_PRO -> Result.success(Unit)
            AiProvider.GEMINI -> {
                if (!cleanKey.startsWith("AIza")) {
                    return Result.failure(IllegalArgumentException("Gemini keys typically start with 'AIza'."))
                }
                val prompt = "Reply with JSON: {\"ok\": true}"
                callGeminiByok(cleanKey, prompt, jsonOutput = true)
                    .map { Unit }
            }
            AiProvider.OPENAI -> {
                if (!cleanKey.startsWith("sk-")) {
                    return Result.failure(IllegalArgumentException("OpenAI keys start with 'sk-'."))
                }
                callOpenAiCompatible(
                    url = "https://api.openai.com/v1/chat/completions",
                    model = "gpt-4o-mini",
                    apiKey = cleanKey,
                    prompt = "Reply with valid JSON: {\"ok\": true}"
                ).map { Unit }
            }
            AiProvider.CLAUDE -> {
                if (!cleanKey.startsWith("sk-ant-")) {
                    return Result.failure(IllegalArgumentException("Claude keys start with 'sk-ant-'."))
                }
                callClaude(
                    apiKey = cleanKey,
                    prompt = "Reply only with valid JSON: {\"ok\": true}"
                ).map { Unit }
            }
            AiProvider.DEEPSEEK -> {
                if (!cleanKey.startsWith("sk-")) {
                    return Result.failure(IllegalArgumentException("DeepSeek keys start with 'sk-'."))
                }
                callOpenAiCompatible(
                    url = "https://api.deepseek.com/chat/completions",
                    model = "deepseek-chat",
                    apiKey = cleanKey,
                    prompt = "Reply with valid JSON: {\"ok\": true}"
                ).map { Unit }
            }
        }
    }

    suspend fun rewriteQuoteInVoice(
        originalText: String,
        author: String,
        targetMode: MotivationMode,
        personaTitle: String,
        personaDescription: String,
        personaStyle: String,
        systemDirective: String,
        intensity: Float,
        provider: AiProvider,
        userApiKey: String?
    ): Result<AiRewriteResult> {
        val cacheKey = "${provider.name}|${targetMode.name}|$personaTitle|${(intensity * 10).toInt()}|$originalText"
        rewriteCache[cacheKey]?.let { return Result.success(it) }

        if (provider == AiProvider.INCLUDED_PRO && proCallsThisSession >= MAX_PRO_CALLS_PER_SESSION) {
            return Result.failure(
                IllegalStateException("Pro fair-use session limit reached ($MAX_PRO_CALLS_PER_SESSION). Wait a moment or use your own API key.")
            )
        }

        val intensityPct = (intensity.coerceIn(0f, 1f) * 100).toInt()
        val prompt = """
            Rephrase this quote into the "$personaTitle" (${targetMode.label} side) persona voice.
            Overview: $personaDescription
            Directive: $systemDirective
            Intensity: $intensityPct% (0=calm understatement, 100=razor-sharp).
            Preserve the core idea. Keep it 1-2 sentences under 220 chars, no surrounding quotes.
            Respond strictly in raw JSON with keys "rewrittenText" and "voiceNotes".
            Original: "$originalText" — $author
        """.trimIndent()

        return try {
            val jsonString = when (provider) {
                AiProvider.INCLUDED_PRO -> {
                    val response = withTimeout(45_000L) {
                        includedRewriteModel.generateContent(prompt)
                    }
                    proCallsThisSession++
                    response.text ?: throw IllegalStateException("Included AI returned empty text.")
                }
                AiProvider.GEMINI -> {
                    val key = userApiKey ?: throw IllegalStateException("Missing Gemini API key.")
                    callGeminiByok(key, prompt, jsonOutput = true).getOrThrow()
                }
                AiProvider.OPENAI -> {
                    val key = userApiKey ?: throw IllegalStateException("Missing OpenAI API key.")
                    callOpenAiCompatible("https://api.openai.com/v1/chat/completions", "gpt-4o-mini", key, prompt).getOrThrow()
                }
                AiProvider.CLAUDE -> {
                    val key = userApiKey ?: throw IllegalStateException("Missing Claude API key.")
                    callClaude(key, prompt).getOrThrow()
                }
                AiProvider.DEEPSEEK -> {
                    val key = userApiKey ?: throw IllegalStateException("Missing DeepSeek API key.")
                    callOpenAiCompatible("https://api.deepseek.com/chat/completions", "deepseek-chat", key, prompt).getOrThrow()
                }
            }

            val cleanedJson = extractJsonObject(jsonString)
            val json = JSONObject(cleanedJson)
            val rewritten = json.getString("rewrittenText").trim().trim('"')
            val notes = json.optString("voiceNotes", "Calibrated for $personaTitle.")
            if (rewritten.isBlank()) return Result.failure(IllegalStateException("Rewritten quote was empty."))

            val result = AiRewriteResult(
                rewrittenText = rewritten.take(240),
                voiceNotes = notes.take(180),
                mode = targetMode,
                personaTitle = personaTitle,
                personaDescription = personaDescription,
                personaStyle = personaStyle,
                providerUsed = provider
            )
            if (rewriteCache.size >= 30) {
                rewriteCache.remove(rewriteCache.keys.first())
            }
            rewriteCache[cacheKey] = result
            Result.success(result)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI voice rewrite timed out", e)
            Result.failure(Exception("AI request timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI voice rewrite failed (${provider.name})", e)
            Result.failure(e)
        }
    }

    suspend fun autogeneratePersona(
        title: String,
        mode: MotivationMode,
        provider: AiProvider,
        userApiKey: String?
    ): Result<PersonaDraft> {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("Enter a persona title first."))

        val cacheKey = "${provider.name}|${mode.name}|$cleanTitle"
        personaCache[cacheKey]?.let { return Result.success(it) }

        if (provider == AiProvider.INCLUDED_PRO && proCallsThisSession >= MAX_PRO_CALLS_PER_SESSION) {
            return Result.failure(
                IllegalStateException("Pro fair-use session limit reached. Use a BYOK key or fill manually.")
            )
        }

        val prompt = """
            Design a distinct motivational quote persona named "$cleanTitle" for the ${mode.label} side of Duality.
            ${if (mode == MotivationMode.HERO) "Hero side embodies disciplined duty, calm clarity, stoic mentorship, and resilience."
            else "Villain side embodies ruthless execution, zero-excuse pragmatism, competitive drive, and anti-hero solitude."}
            Return strictly valid JSON with keys:
            - "toneDescription": 2 concise sentences describing this persona (max 280 chars)
            - "systemDirective": instruction guiding how AI writes in this voice (max 400 chars)
            - "signatureStyle": 3 comma-separated style adjectives (max 90 chars)
            - "sampleQuote": 1 original quote in this voice (max 180 chars, no outer quotes)
            - "defaultCategory": one of "Focus", "Mindfulness", "Productivity", "Resilience"
            - "intensity": float between 0.4 and 0.95
        """.trimIndent()

        return try {
            val jsonString = when (provider) {
                AiProvider.INCLUDED_PRO -> {
                    val response = withTimeout(45_000L) {
                        includedPersonaModel.generateContent(prompt)
                    }
                    proCallsThisSession++
                    response.text ?: throw IllegalStateException("Included AI returned empty text.")
                }
                AiProvider.GEMINI -> {
                    val key = userApiKey ?: throw IllegalStateException("Missing Gemini API key.")
                    callGeminiByok(key, prompt, jsonOutput = true).getOrThrow()
                }
                AiProvider.OPENAI -> {
                    val key = userApiKey ?: throw IllegalStateException("Missing OpenAI API key.")
                    callOpenAiCompatible("https://api.openai.com/v1/chat/completions", "gpt-4o-mini", key, prompt).getOrThrow()
                }
                AiProvider.CLAUDE -> {
                    val key = userApiKey ?: throw IllegalStateException("Missing Claude API key.")
                    callClaude(key, prompt).getOrThrow()
                }
                AiProvider.DEEPSEEK -> {
                    val key = userApiKey ?: throw IllegalStateException("Missing DeepSeek API key.")
                    callOpenAiCompatible("https://api.deepseek.com/chat/completions", "deepseek-chat", key, prompt).getOrThrow()
                }
            }

            val obj = JSONObject(extractJsonObject(jsonString))
            val draft = PersonaDraft(
                title = cleanTitle.take(60),
                mode = mode,
                toneDescription = obj.optString("toneDescription", "Disciplined voice tuned for ${mode.label} focus.").take(380),
                systemDirective = obj.optString("systemDirective", "Speak concisely with authority and zero fluff.").take(550),
                signatureStyle = obj.optString("signatureStyle", "Focused, crisp, intentional").take(150),
                sampleQuote = obj.optString("sampleQuote", "Commit to the craft before the room wakes up.").trim().trim('"').take(360),
                defaultCategory = QuoteCategory.fromRaw(obj.optString("defaultCategory", "Focus")),
                intensity = obj.optDouble("intensity", 0.72).toFloat().coerceIn(0.2f, 1.0f),
                aiGenerated = true
            )
            personaCache[cacheKey] = draft
            Result.success(draft)
        } catch (e: TimeoutCancellationException) {
            Result.failure(Exception("Persona generation timed out. Try again or fill manually."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Persona autogenerate failed (${provider.name})", e)
            Result.failure(e)
        }
    }

    private suspend fun callGeminiByok(
        apiKey: String,
        prompt: String,
        jsonOutput: Boolean
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val genConfig = JSONObject().apply {
                put("temperature", 0.7)
                put("maxOutputTokens", 380)
                if (jsonOutput) put("responseMimeType", "application/json")
            }
            val bodyJson = JSONObject().apply {
                put("contents", JSONArray().put(
                    JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                ))
                put("generationConfig", genConfig)
            }
            val req = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey")
                .post(bodyJson.toString().toRequestBody(JSON_MEDIA))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException(parseHttpError("Gemini", resp.code, raw)))
                }
                val root = JSONObject(raw)
                val text = root.getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")
                Result.success(text)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun callOpenAiCompatible(
        url: String,
        model: String,
        apiKey: String,
        prompt: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val bodyJson = JSONObject().apply {
                put("model", model)
                put("max_tokens", 360)
                put("temperature", 0.7)
                put("response_format", JSONObject().put("type", "json_object"))
                put("messages", JSONArray().put(
                    JSONObject().apply {
                        put("role", "user")
                        put("content", prompt)
                    }
                ))
            }
            val req = Request.Builder()
                .url(url)
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .post(bodyJson.toString().toRequestBody(JSON_MEDIA))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException(parseHttpError(model, resp.code, raw)))
                }
                val text = JSONObject(raw)
                    .getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getString("content")
                Result.success(text)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun callClaude(
        apiKey: String,
        prompt: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val bodyJson = JSONObject().apply {
                put("model", "claude-3-5-haiku-latest")
                put("max_tokens", 360)
                put("messages", JSONArray().put(
                    JSONObject().apply {
                        put("role", "user")
                        put("content", prompt)
                    }
                ))
            }
            val req = Request.Builder()
                .url("https://api.anthropic.com/v1/messages")
                .addHeader("x-api-key", apiKey)
                .addHeader("anthropic-version", "2023-06-01")
                .addHeader("Content-Type", "application/json")
                .post(bodyJson.toString().toRequestBody(JSON_MEDIA))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException(parseHttpError("Claude", resp.code, raw)))
                }
                val text = JSONObject(raw)
                    .getJSONArray("content")
                    .getJSONObject(0)
                    .getString("text")
                Result.success(text)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseHttpError(providerLabel: String, code: Int, body: String): String {
        val detail = try {
            val j = JSONObject(body)
            j.optJSONObject("error")?.optString("message") ?: j.optString("message")
        } catch (_: Exception) {
            ""
        }
        return when (code) {
            401, 403 -> "$providerLabel rejected your API key (HTTP $code)."
            429 -> "$providerLabel rate limit or quota exceeded (HTTP 429)."
            else -> "$providerLabel error (HTTP $code)${if (detail.isNotBlank()) ": $detail" else ""}"
        }
    }

    private fun extractJsonObject(raw: String): String {
        val trimmed = raw.trim()
        val start = trimmed.indexOf('{')
        val end = trimmed.lastIndexOf('}')
        return if (start >= 0 && end > start) trimmed.substring(start, end + 1) else trimmed
    }

    private companion object {
        const val TAG = "AiVoiceRepo"
        const val MAX_PRO_CALLS_PER_SESSION = 30
        val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    }
}
