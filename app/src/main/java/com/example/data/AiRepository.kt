package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand",
    "resource exhausted", "resource_exhausted",
    "quota", "rate limit", "too many requests", "deadline exceeded"
)

private val SYSTEM_SAFETY_INSTRUCTION = content {
    text(
        """
        You are LifeSaver Assistant, an educational guide inside the LifeSaver blood donation app.
        Keep answers clear, compassionate, concise, and beginner-friendly.
        CRITICAL SAFETY RULE: Never make medical eligibility decisions, diagnose conditions, or clear anyone to donate or receive blood.
        Always remind users that blood group compatibility, screening, and donor eligibility MUST be confirmed by qualified healthcare professionals and accredited blood banks.
        """.trimIndent()
    )
}

class AiRepository {

    private val chatPrimary by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            systemInstruction = SYSTEM_SAFETY_INSTRUCTION
        )
    }

    private val chatFallback by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            systemInstruction = SYSTEM_SAFETY_INSTRUCTION
        )
    }

    private val assessmentSchema = Schema.obj(
        properties = mapOf(
            "urgencyScore" to Schema.integer(description = "Urgency score from 1 to 100"),
            "recommendedPriority" to Schema.enumeration(
                values = listOf("CRITICAL", "URGENT", "STANDARD"),
                description = "Recommended emergency priority level"
            ),
            "suspiciousFlag" to Schema.boolean(description = "True if request looks duplicate, spammy, or suspicious"),
            "duplicateRiskReason" to Schema.string(description = "Short explanation of duplicate or suspicious risk, or 'None detected'"),
            "summary" to Schema.string(description = "Concise one-sentence triage explanation reminding clinicians confirm eligibility")
        )
    )

    private fun assessmentConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = assessmentSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val assessmentPrimary by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = assessmentConfig(ThinkingLevel.LOW),
            systemInstruction = SYSTEM_SAFETY_INSTRUCTION
        )
    }

    private val assessmentFallback by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = assessmentConfig(ThinkingLevel.MINIMAL),
            systemInstruction = SYSTEM_SAFETY_INSTRUCTION
        )
    }

    private val suggestionsSchema = Schema.obj(
        properties = mapOf(
            "suggestions" to Schema.array(
                items = Schema.string(),
                description = "Up to 4 short search suggestions (blood groups or areas)"
            ),
            "matchAdvice" to Schema.string(
                description = "Short explanation of top compatible donor strategy"
            )
        )
    )

    private fun suggestionsConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = suggestionsSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val suggestionsPrimary by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = suggestionsConfig(ThinkingLevel.LOW),
            systemInstruction = SYSTEM_SAFETY_INSTRUCTION
        )
    }

    private val suggestionsFallback by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = suggestionsConfig(ThinkingLevel.MINIMAL),
            systemInstruction = SYSTEM_SAFETY_INSTRUCTION
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_REGEX.containsMatchIn(message) ||
                TRANSIENT_PHRASES.any { it in message }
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
            Log.w(TAG, "Primary model timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamChatReply(
        history: List<Content>,
        userMessage: String,
        onChunk: (String) -> Unit
    ): String = runWithFallback(chatPrimary, chatFallback) { model ->
        val chat = model.startChat(history = history)
        val buffer = StringBuilder()
        chat.sendMessageStream(userMessage).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
                onChunk(buffer.toString())
            }
        }
        buffer.toString()
    }

    suspend fun analyzeEmergencyRequest(
        patientLabel: String,
        bloodGroup: String,
        unitsNeeded: Int,
        hospitalName: String,
        hospitalArea: String,
        priority: String,
        notes: String,
        existingOpenRequestsSummary: String
    ): AiRequestAssessment {
        val prompt = """
            Assess this emergency blood request for triage prioritization and duplicate/suspicious detection (NOT medical eligibility).
            Incoming Request:
            - Patient label: $patientLabel
            - Blood group: $bloodGroup
            - Units needed: $unitsNeeded
            - Hospital: $hospitalName ($hospitalArea)
            - Selected priority: $priority
            - Notes: ${notes.ifBlank { "None" }}

            Recent open requests in system:
            ${existingOpenRequestsSummary.ifBlank { "No other open requests." }}

            Flag suspiciousFlag=true only if unitsNeeded > 6 with vague hospital details, repeated placeholder text, or near-identical duplicate of an existing request.
        """.trimIndent()

        val rawJson = runWithFallback(assessmentPrimary, assessmentFallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val json = JSONObject(rawJson)
        return AiRequestAssessment(
            urgencyScore = json.optInt("urgencyScore", 70).coerceIn(1, 100),
            recommendedPriority = json.optString("recommendedPriority", priority),
            suspiciousFlag = json.optBoolean("suspiciousFlag", false),
            duplicateRiskReason = json.optString("duplicateRiskReason", "None detected"),
            summary = json.optString("summary", "Prioritized for donor outreach; confirm compatibility at the hospital.")
        )
    }

    suspend fun getSmartSearchInsight(
        selectedBloodGroup: String,
        query: String,
        compatibleDonorCount: Int,
        nearbyAreas: List<String>
    ): Pair<List<String>, String> {
        val prompt = """
            User is searching blood donors.
            - Target recipient blood group: $selectedBloodGroup
            - Search text: "${query.ifBlank { "all areas" }}"
            - Compatible available donors found: $compatibleDonorCount
            - Active areas in directory: ${nearbyAreas.distinct().take(8).joinToString(", ")}

            Return up to 4 concise smart search suggestions and a 1-sentence donor matching recommendation noting clinicians must confirm final compatibility.
        """.trimIndent()

        val rawJson = runWithFallback(suggestionsPrimary, suggestionsFallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val json = JSONObject(rawJson)
        val arr = json.optJSONArray("suggestions")
        val list = mutableListOf<String>()
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val item = arr.optString(i)
                if (item.isNotBlank()) list.add(item)
            }
        }
        val advice = json.optString("matchAdvice", "")
        return Pair(list.take(4), advice)
    }
}
