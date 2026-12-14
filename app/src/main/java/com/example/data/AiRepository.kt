package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.example.model.PublicProfile
import com.example.model.UserPrivate
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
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

private const val AI_TAG = "BaatKiyaAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

class AiRepository {

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryTextModel by lazy {
        createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackTextModel by lazy {
        createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val translationSchema = Schema.obj(
        properties = mapOf(
            "translatedText" to Schema.string(description = "Natural translation into the target language"),
            "detectedLanguage" to Schema.string(description = "Detected source language")
        )
    )

    private fun translationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = translationSchema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryTranslateModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = translationConfig(ThinkingLevel.LOW))
    }

    private val fallbackTranslateModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = translationConfig(ThinkingLevel.MINIMAL))
    }

    private val matchRankSchema = Schema.obj(
        properties = mapOf(
            "orderedUserIds" to Schema.array(
                items = Schema.string(),
                description = "Candidate userIds ordered from best match to least match"
            ),
            "reason" to Schema.string(description = "Short match rationale")
        )
    )

    private fun matchRankConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = matchRankSchema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryMatchModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = matchRankConfig(ThinkingLevel.LOW))
    }

    private val fallbackMatchModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = matchRankConfig(ThinkingLevel.MINIMAL))
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel = primaryTextModel,
        fallback: GenerativeModel = fallbackTextModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(AI_TAG, "Primary AI model timed out; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(AI_TAG, "Primary AI model hit transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun translateText(text: String, targetLanguage: String): Result<String> {
        if (text.isBlank()) return Result.success("")
        return try {
            val jsonStr = runWithFallback(primaryTranslateModel, fallbackTranslateModel) { model ->
                val prompt = "Translate the following message naturally into $targetLanguage. " +
                    "Preserve tone and meaning.\n\nMessage:\n$text"
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            val parsed = JSONObject(jsonStr)
            Result.success(parsed.optString("translatedText", text).ifBlank { text })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AI_TAG, "Translation failed", e)
            Result.failure(e)
        }
    }

    suspend fun rankMatchesWithAi(
        currentUser: UserPrivate,
        candidates: List<PublicProfile>,
        longCallLanguageHints: List<String>
    ): List<PublicProfile> {
        if (candidates.size <= 1) return candidates
        return try {
            val candidateLines = candidates.take(15).joinToString("\n") { c ->
                "id=${c.userId}, name=${c.displayName}, gender=${c.gender}, age=${c.age}, " +
                    "lang=${c.ownLanguage}, verified=${c.effectiveVerified()}, country=${c.country}"
            }
            val prompt = """
                Rank these candidate match profiles for user:
                User language=${currentUser.ownLanguage}, preferredLanguage=${currentUser.preferredLanguage},
                preferredGender=${currentUser.preferredGender}, friendedCount=${currentUser.friendedUids.size},
                languagesTalkedLongWith=${longCallLanguageHints.joinToString(",")}.
                Prioritize verified users, matching languages, and compatibility.
                Candidates:
                $candidateLines
            """.trimIndent()
            val jsonStr = runWithFallback(primaryMatchModel, fallbackMatchModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            val arr = JSONObject(jsonStr).optJSONArray("orderedUserIds")
            val orderedIds = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) add(arr.getString(i))
                }
            }
            val mapById = candidates.associateBy { it.userId }
            val ranked = orderedIds.mapNotNull { mapById[it] }
            val remaining = candidates.filter { it.userId !in orderedIds.toSet() }
            ranked + remaining
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(AI_TAG, "AI match ranking fallback to default priority order", e)
            candidates.sortedByDescending { it.effectiveVerified() }
        }
    }

    suspend fun generatePracticePartnerReply(
        partnerName: String,
        partnerLanguage: String,
        partnerCountry: String,
        userMessage: String
    ): Result<String> {
        return try {
            val prompt = "You are $partnerName from $partnerCountry speaking $partnerLanguage on BaatKiya - Video Chat, " +
                "a friendly 18+ social video & chat app. Reply warmly in $partnerLanguage in 1-2 short casual sentences " +
                "to this message:\n$userMessage"
            val reply = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            Result.success(reply.trim().ifBlank { "Hello! Nice talking to you!" })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AI_TAG, "Partner reply failed", e)
            Result.failure(e)
        }
    }

    suspend fun analyzeVerification(
        profileName: String,
        profileAge: Long,
        docType: String,
        docBitmap: Bitmap?,
        selfieBitmap: Bitmap
    ): Result<String> {
        return try {
            val prompt = content {
                if (docBitmap != null) image(docBitmap)
                image(selfieBitmap)
                text(
                    "Check this identity verification submission for an 18+ app.\n" +
                        "Profile Name: $profileName, Declared Age: $profileAge, Document Type: $docType.\n" +
                        "Assess briefly in 2 sentences: (1) whether the live selfie shows a clear adult face, " +
                        "(2) whether document/selfie details appear consistent with the profile name and 18+ requirement."
                )
            }
            val assessment = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            Result.success(assessment.trim().take(900).ifBlank { "Live selfie & document submitted for review." })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AI_TAG, "Verification AI analysis failed", e)
            Result.failure(e)
        }
    }
}
