package com.rafiq.app.data.remote

import android.util.Log
import com.rafiq.app.data.local.ChatMessage
import com.rafiq.app.data.remote.api.AiApi
import com.rafiq.app.data.remote.dto.AiChatRequest
import com.rafiq.app.data.remote.dto.AiHistoryItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Talks to the RAFIQ backend's AI proxy (`POST /api/ai/chat`). The provider keys
 * live on the server, never in the APK. When the server is unreachable, AI is
 * not configured, or the reply is unusable, calls fall back to on-device
 * keyword replies so the assistant still answers basic questions offline.
 */
@Singleton
class AiManager @Inject constructor(
    private val aiApi: AiApi
) {

    suspend fun generateResponse(prompt: String): String =
        requestReply(prompt, emptyList()) ?: accessibilityFallbackReply(prompt)

    suspend fun generateResponseWithHistory(
        prompt: String,
        history: List<ChatMessage>
    ): String = requestReply(prompt, history) ?: accessibilityFallbackReply(prompt)

    suspend fun processVoiceCommand(command: String): String {
        val prompt = """
            The user just said: "$command".
            If it is a command like "where is the hospital", "call for help", or "set medication", return a concise
            action confirmation. If it is a general question, answer helpfully and briefly. Keep it under 3 sentences.
        """.trimIndent()
        return requestReply(prompt, emptyList()) ?: accessibilityFallbackReply(command)
    }

    private suspend fun requestReply(prompt: String, history: List<ChatMessage>): String? =
        withContext(Dispatchers.IO) {
            val historyItems = history
                .sortedBy { it.timestamp }
                .takeLast(MAX_HISTORY_ITEMS)
                .map { msg ->
                    AiHistoryItem(
                        role = if (msg.sender.lowercase() == "user") "user" else "assistant",
                        content = msg.message
                    )
                }

            try {
                val response = aiApi.chat(
                    AiChatRequest(
                        prompt = prompt,
                        history = historyItems.ifEmpty { null }
                    )
                )
                if (response.isSuccessful) {
                    response.body()?.reply?.trim()?.takeIf { it.isNotEmpty() }
                } else {
                    Log.w(TAG, "AI proxy returned HTTP ${response.code()}")
                    null
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "AI proxy request failed: ${e.message}")
                null
            }
        }

    private companion object {
        const val TAG = "AiManager"
        const val MAX_HISTORY_ITEMS = 10
    }
}

internal fun accessibilityFallbackReply(input: String): String {
    val text = input.lowercase().trim()
    return when {
        text.contains("sos") || (text.contains("help") && (text.contains("call") || text.contains("emergency") || text.contains("danger"))) ->
            "In an emergency, tap the red SOS button on the home screen. It immediately alerts your emergency contact and shares your live location."

        text.contains("hospital") || text.contains("clinic") || text.contains("doctor") || text.contains("pharmacy") || text.contains("health center") ->
            "You can view accessible hospitals and clinics near you on the Map screen. Tap on any hospital marker for direct navigation."

        text.contains("medic") || text.contains("pill") || text.contains("dose") || text.contains("remind") ->
            "Manage your daily medications in the Health tab. You can set pill names, dosages, and custom alarm times so you never miss a dose."

        text.contains("sign") || text.contains("gesture") || text.contains("deaf") || text.contains("asl") || text.contains("hand") ->
            "Open the Sign Language tab and point your camera at your hand! RAFIQ detects gestures like Thumbs Up, Victory, Fist, and Open Palm in real time."

        text.contains("eye") || text.contains("see") || text.contains("read") || text.contains("blind") || text.contains("vision") || text.contains("look") ->
            "I can help you understand what is around you. Try asking me to describe an object, a sign, or any text you point your camera at."

        text.contains("glass") || text.contains("bluetooth") || text.contains("hardware") || text.contains("device") || text.contains("headset") ->
            "Smart glasses and accessibility headsets can read text and signs aloud when connected to your device. Check your device's Bluetooth settings to pair compatible hardware with the app."

        text.contains("who are you") || text.contains("what can you do") || text.contains("your name") || text.contains("rafiq") ->
            "I am RAFIQ, your dedicated AI accessibility assistant! I help with sign language detection, medication reminders, accessible location mapping, and emergency SOS."

        text.contains("hello") || text.contains("hi") || text == "hey" || text.startsWith("good morning") || text.startsWith("good evening") ->
            "Hello! Welcome to RAFIQ. How can I help you today?"

        text.contains("thank") ->
            "You're very welcome! I'm always here to assist you."

        else ->
            "I am RAFIQ, your accessibility assistant. I can help with medication reminders, finding accessible places, emergency SOS, and sign language recognition. How can I support you right now?"
    }
}
