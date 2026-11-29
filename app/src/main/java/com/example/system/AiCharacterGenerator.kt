package com.example.system

import android.util.Log
import com.example.domain.CharacterPack
import com.example.domain.LocalCharacterTemplates
import com.example.domain.MonologueEngine
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

class AiCharacterGenerator {

    private val requiredKeys = LocalCharacterTemplates.allRequiredKeys()

    private val responseSchema by lazy {
        val lineProperties = requiredKeys.associateWith { key ->
            Schema.array(
                items = Schema.string(),
                description = "8 first-person monologue lines for trigger '$key'. 1-3 sentences, max 40 words each, no emojis, no body-shaming, no medical advice. May use placeholders {task}, {streak}, {level}, {hp}, {sp}."
            )
        }
        Schema.obj(
            properties = mapOf(
                "name" to Schema.string(description = "Character name, 1-3 words"),
                "tagline" to Schema.string(description = "Short personal motto, under 12 words, no emojis"),
                "avatar_style" to Schema.integer(description = "Integer from 0 to 7 selecting preset avatar silhouette"),
                "palette_id" to Schema.integer(description = "Integer from 0 to 7 selecting color palette"),
                "voice_notes" to Schema.string(description = "Brief summary of the character's tone and speech cadence"),
                "lines" to Schema.obj(properties = lineProperties)
            )
        )
    }

    private val model by lazy {
        val config = generationConfig {
            responseMimeType = "application/json"
            responseSchema = this@AiCharacterGenerator.responseSchema
            temperature = 0.85f
        }
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = config
        )
    }

    suspend fun generateFromPersona(personaPrompt: String): Result<CharacterPack> {
        return try {
            val cleanPersona = personaPrompt.trim().take(500)
            val prompt = buildPrompt(cleanPersona)
            val response = withTimeout(60_000L) {
                model.generateContent(prompt)
            }
            val jsonText = response.text
                ?: return Result.failure(IllegalStateException("Gemini returned an empty response."))
            val parsed = parseCharacterJson(jsonText, cleanPersona)
            Result.success(parsed)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Character generation timed out", e)
            Result.failure(IllegalStateException("Character generation timed out after 60 seconds. Check connection and try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Character generation failed", e)
            Result.failure(e)
        }
    }

    private fun buildPrompt(persona: String): String {
        return """
            Create a complete companion character pack for Stride, a daily activity and habit tracking app.
            User persona description: "$persona"

            Requirements:
            - Generate an original character matching the user's persona tone, background, and speech style.
            - avatar_style: integer 0..7.
            - palette_id: integer 0..7.
            - For EVERY key in "lines", generate EXACTLY 8 distinct first-person monologue lines.
            - Every line MUST be 1-3 sentences, maximum 40 words, NO emojis anywhere, NO body-shaming, and NO medical advice.
            - Encourage consistency, discipline, reflection, and progress over perfection.
            - You may naturally embed placeholders {task}, {streak}, {level}, {hp}, and {sp} where relevant.
        """.trimIndent()
    }

    private fun parseCharacterJson(jsonText: String, personaPrompt: String): CharacterPack {
        val root = JSONObject(jsonText)
        val name = MonologueEngine.sanitizeLine(root.optString("name", "Stride Companion"))
            .ifBlank { "Stride Companion" }
        val tagline = MonologueEngine.sanitizeLine(root.optString("tagline", "Steady cadence every day."))
        val avatarStyle = root.optInt("avatar_style", 0).coerceIn(0, 7)
        val paletteId = root.optInt("palette_id", 0).coerceIn(0, 7)
        val voiceNotes = MonologueEngine.sanitizeLine(root.optString("voice_notes", personaPrompt))
        val linesObj = root.optJSONObject("lines") ?: JSONObject()

        val fallbackPack = LocalCharacterTemplates.buildCompleteLinePack(name)
        val parsedLines = mutableMapOf<String, List<String>>()

        for (key in requiredKeys) {
            val arr = linesObj.optJSONArray(key)
            val cleaned = if (arr != null) {
                (0 until arr.length())
                    .mapNotNull { idx -> MonologueEngine.sanitizeLine(arr.optString(idx)).takeIf { it.isNotBlank() } }
            } else emptyList()

            val fallbackForKey = fallbackPack[key].orEmpty()
            val merged = (cleaned + fallbackForKey).distinct().take(8)
            parsedLines[key] = merged
        }

        return CharacterPack(
            id = "ai_${UUID.randomUUID().toString().take(8)}",
            name = name,
            tagline = tagline,
            avatarStyleId = avatarStyle,
            paletteId = paletteId,
            voiceNotes = voiceNotes,
            personaPrompt = personaPrompt,
            isAiGenerated = true,
            lines = parsedLines,
            createdAtUtc = System.currentTimeMillis()
        )
    }

    companion object {
        private const val TAG = "AiCharacterGenerator"
    }
}
