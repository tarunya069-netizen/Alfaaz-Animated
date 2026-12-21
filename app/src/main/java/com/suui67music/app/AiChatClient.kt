package com.suui67music.app

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Calls the secure Floot proxy. The OpenRouter credential stays on the server;
 * this Android client never contains or sends an API key.
 */
object AiChatClient {
    // Preview endpoint for initial device testing. Replace with the stable
    // production Floot URL after the companion backend is published.
    private const val ENDPOINT =
        "https://07889184-3d6f-47fe-9a23-f400d7a360db.sandbox.floot.app/_api/ai-chat"

    data class Message(val role: String, val content: String)

    fun send(messages: List<Message>, onResult: (Result<String>) -> Unit) {
        Thread {
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 15000
                    readTimeout = 60000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    setRequestProperty("Accept", "application/json")
                    useCaches = false
                }

                val messageArray = JSONArray()
                messages.takeLast(12).forEach { message ->
                    messageArray.put(
                        JSONObject()
                            .put("role", message.role)
                            .put("content", message.content.take(4000))
                    )
                }
                val payload = JSONObject().put("messages", messageArray).toString()
                connection.outputStream.bufferedWriter(Charsets.UTF_8).use { it.write(payload) }

                val status = connection.responseCode
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                val json = runCatching { JSONObject(body) }.getOrNull()

                if (status in 200..299) {
                    val reply = json?.optString("reply").orEmpty()
                    if (reply.isBlank()) {
                        onResult(Result.failure(IllegalStateException("The AI returned an empty response. Please try again.")))
                    } else {
                        onResult(Result.success(reply))
                    }
                } else {
                    val message = json?.optString("error")?.takeIf { it.isNotBlank() }
                        ?: "AI request failed (HTTP $status). Please try again."
                    onResult(Result.failure(IllegalStateException(message)))
                }
            } catch (_: Exception) {
                onResult(Result.failure(IllegalStateException("Couldn't reach the AI service. Check your internet connection and try again.")))
            } finally {
                connection?.disconnect()
            }
        }.apply {
            name = "suuui67Music-AI"
            isDaemon = true
            start()
        }
    }
}
