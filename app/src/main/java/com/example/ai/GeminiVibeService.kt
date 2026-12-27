package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import com.example.data.model.CaptureMode
import com.example.data.model.MoodVibe
import com.example.ui.components.resolveSceneDrawable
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.File

private const val TAG = "GeminiVibeService"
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

data class GeneratedVibeIdea(
  val prompt: String,
  val squadChallenge: String,
  val capsuleIdea: String,
)

sealed interface AiUiState<out T> {
  data object Idle : AiUiState<Nothing>
  data object Loading : AiUiState<Nothing>
  data class Streaming(val partialText: String) : AiUiState<Nothing>
  data class Success<T>(val data: T) : AiUiState<T>
  data class Error(val message: String) : AiUiState<Nothing>
}

class GeminiVibeService {

  private val vibeIdeaSchema = Schema.obj(
    properties = mapOf(
      "realMomentPrompt" to Schema.string(description = "One short, authentic daily camera prompt under 10 words"),
      "squadChallenge" to Schema.string(description = "One fun 24-hour group streak challenge for 3-6 friends under 14 words"),
      "capsuleIdea" to Schema.string(description = "One creative Time-Capsule idea to lock for a future reveal under 14 words"),
    ),
  )

  private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      systemInstruction = content {
        text(
          "You are VibeSnap's playful Gen-Z creative spark. " +
            "Write punchy, authentic, natural copy matching the user's mood vibe. " +
            "No hashtags, no quotation marks, no preamble, and stay strictly concise."
        )
      },
      generationConfig = generationConfig {
        thinkingConfig = thinkingConfig {
          thinkingLevel = level
        }
      },
    )

  private fun createIdeaModel(modelName: String, level: ThinkingLevel): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      systemInstruction = content {
        text(
          "You generate authentic, privacy-friendly social photo prompts for VibeSnap, " +
            "a close-friend app for small squads (3-6 friends). Keep every line crisp and fun."
        )
      },
      generationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = vibeIdeaSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
          thinkingLevel = level
        }
      },
    )

  private val primaryTextModel by lazy {
    // gemini-4-hydrogen rejects MINIMAL with HTTP 400; LOW minimizes latency safely.
    createTextModel(PRIMARY_MODEL, ThinkingLevel.LOW)
  }

  private val fallbackTextModel by lazy {
    createTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
  }

  private val primaryIdeaModel by lazy {
    createIdeaModel(PRIMARY_MODEL, ThinkingLevel.LOW)
  }

  private val fallbackIdeaModel by lazy {
    createIdeaModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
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
    block: suspend (GenerativeModel) -> T,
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

  suspend fun streamSnapCaption(
    context: Context,
    mode: CaptureMode,
    mood: MoodVibe,
    mediaKey: String,
    localImageUri: String?,
    onStreaming: (String) -> Unit,
  ): String {
    val bitmap = loadScaledBitmap(context, mediaKey, localImageUri)
    val taskInstruction = when (mode) {
      CaptureMode.SNAP ->
        "Write one witty, authentic photo snap caption (max 10 words, 0-1 emoji) matching the '${mood.label}' mood (${mood.tagline})."
      CaptureMode.TIME_CAPSULE ->
        "Write a catchy, nostalgic Time-Capsule title (max 6 words) matching this photo and the '${mood.label}' mood."
      CaptureMode.VOICE_MOMENT ->
        "Write a short teaser line (max 9 words) for a disappearing 10-second voice note in '${mood.label}' mood."
    }

    val prompt = content {
      if (bitmap != null && mode != CaptureMode.VOICE_MOMENT) {
        image(bitmap)
      }
      text(taskInstruction)
    }

    return runWithFallback(primaryTextModel, fallbackTextModel) { model ->
      val accumulated = StringBuilder()
      model.generateContentStream(prompt).collect { chunk ->
        val delta = chunk.text
        if (!delta.isNullOrEmpty()) {
          accumulated.append(delta)
          onStreaming(accumulated.toString().trim())
        }
      }
      accumulated.toString().trim()
    }
  }

  suspend fun generateVibeIdeas(mood: MoodVibe): GeneratedVibeIdea {
    val jsonString = runWithFallback(primaryIdeaModel, fallbackIdeaModel) { model ->
      val buffer = StringBuilder()
      val prompt = "Create fresh ideas for a close-friend squad currently in '${mood.label}' mood (${mood.tagline})."
      model.generateContentStream(prompt).collect { chunk ->
        buffer.append(chunk.text.orEmpty())
      }
      buffer.toString()
    }

    if (jsonString.isBlank()) {
      throw IllegalStateException("Gemini returned an empty response.")
    }

    val json = JSONObject(jsonString)
    return GeneratedVibeIdea(
      prompt = json.getString("realMomentPrompt"),
      squadChallenge = json.getString("squadChallenge"),
      capsuleIdea = json.getString("capsuleIdea"),
    )
  }

  private suspend fun loadScaledBitmap(
    context: Context,
    mediaKey: String,
    localImageUri: String?,
  ): Bitmap? = withContext(Dispatchers.IO) {
    runCatching {
      val raw = when {
        !localImageUri.isNullOrBlank() && File(localImageUri).exists() ->
          BitmapFactory.decodeFile(localImageUri)
        else ->
          BitmapFactory.decodeResource(context.resources, resolveSceneDrawable(mediaKey))
      } ?: return@runCatching null

      val maxDim = 768
      val largest = maxOf(raw.width, raw.height)
      if (largest <= maxDim) {
        raw
      } else {
        val ratio = maxDim.toFloat() / largest.toFloat()
        val w = (raw.width * ratio).toInt().coerceAtLeast(1)
        val h = (raw.height * ratio).toInt().coerceAtLeast(1)
        Bitmap.createScaledBitmap(raw, w, h, true).also {
          if (it !== raw) raw.recycle()
        }
      }
    }.getOrNull()
  }
}
