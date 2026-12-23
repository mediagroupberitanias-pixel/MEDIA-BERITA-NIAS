package com.example.ai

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

private const val TAG = "BeritaNiasAI"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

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

data class GeneratedArticleDraft(
    val title: String,
    val summary: String,
    val body: String,
    val category: String
)

class BeritaNiasAiRepository {

    private val newsroomSystemInstruction: Content by lazy {
        content {
            text(
                "Anda adalah Asisten Redaksi resmi Media Group Berita Nias di Kepulauan Nias, Sumatera Utara. " +
                    "Tulis dalam Bahasa Indonesia jurnalistik yang ringkas, objektif, berimbang, dan profesional. " +
                    "Jangan mengarang fakta atau angka yang tidak diberikan oleh pengguna."
            )
        }
    }

    private val articleDraftSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "Judul berita jurnalistik ringkas dan informatif (maks 120 karakter)"),
                "summary" to Schema.string(description = "Ringkasan teras berita 1-2 kalimat (maks 250 karakter)"),
                "body" to Schema.string(description = "Isi berita lengkap 2-4 paragraf bergaya jurnalistik dengan dateline huruf kapital"),
                "category" to Schema.enumeration(
                    values = listOf("TERKINI", "NIAS", "PEMERINTAHAN", "EKONOMI", "BUDAYA", "OLAHRAGA", "OPINI"),
                    description = "Kategori berita yang paling sesuai"
                )
            )
        )
    }

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = newsroomSystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun createDraftJsonModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = newsroomSystemInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = articleDraftSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    // Lazy initialization ensures Firebase.ai is only evaluated upon first inference.
    private val primaryTextModel by lazy {
        createTextModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackTextModel by lazy {
        createTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private val primaryDraftModel by lazy {
        createDraftJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackDraftModel by lazy {
        createDraftJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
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
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamArticleSummary(
        title: String,
        body: String,
        onChunkText: (String) -> Unit
    ): String {
        val prompt = """
            Ringkas berita berikut dalam tepat 3 poin singkat yang jelas dalam Bahasa Indonesia:

            Judul: $title
            Isi:
            ${body.take(4000)}
        """.trimIndent()

        return runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunkText(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    suspend fun generateBreakingTicker(
        headlines: List<String>,
        onChunkText: (String) -> Unit
    ): String {
        val listBlock = headlines.take(5).joinToString("\n") { "- $it" }
        val prompt = """
            Buat SATU baris teks running ticker BREAKING NEWS (maksimal 240 karakter, pisahkan poin dengan tanda ' • ', tanpa tanda kutip atau markdown) berdasarkan daftar judul berikut:
            $listBlock
        """.trimIndent()

        return runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunkText(accumulated.toString())
                }
            }
            accumulated.toString().trim().take(280)
        }
    }

    suspend fun generateArticleDraft(notes: String, location: String): GeneratedArticleDraft {
        val prompt = """
            Ubah catatan lapangan berikut menjadi draf berita jurnalistik lengkap dalam format JSON sesuai skema.
            Lokasi liputan: ${location.ifBlank { "Gunungsitoli" }}
            Catatan wartawan:
            ${notes.trim().take(2000)}
        """.trimIndent()

        val rawJson = runWithFallback(primaryDraftModel, fallbackDraftModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("Model mengembalikan respons JSON kosong.")
        }

        // Parse directly without regex or fence stripping.
        val json = JSONObject(rawJson)
        val title = json.getString("title").trim().take(180)
        val summary = json.getString("summary").trim().take(400)
        val body = json.getString("body").trim().take(10000)
        val category = json.optString("category", "NIAS").trim()
        return GeneratedArticleDraft(
            title = title,
            summary = summary,
            body = body,
            category = category
        )
    }
}
