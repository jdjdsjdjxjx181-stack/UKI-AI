package com.nova.browser.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object AiClient {
    suspend fun reply(
        provider: String,
        model: String,
        apiKey: String,
        systemPrompt: String,
        previousMessages: List<Pair<String, String>>,
        userMessage: String
    ): String = withContext(Dispatchers.IO) {
        require(apiKey.isNotBlank()) { "Добавь API-ключ провайдера в настройках NOVA." }
        require(model.isNotBlank()) { "Укажи название модели в настройках." }
        when (provider.lowercase()) {
            "deepseek" -> openAiCompatible(
                endpoint = "https://api.deepseek.com/chat/completions",
                apiKey = apiKey,
                model = model,
                systemPrompt = systemPrompt,
                previousMessages = previousMessages,
                userMessage = userMessage
            )
            "groq" -> openAiCompatible(
                endpoint = "https://api.groq.com/openai/v1/chat/completions",
                apiKey = apiKey,
                model = model,
                systemPrompt = systemPrompt,
                previousMessages = previousMessages,
                userMessage = userMessage
            )
            "google gemini", "gemini" -> gemini(
                apiKey = apiKey,
                model = model,
                systemPrompt = systemPrompt,
                previousMessages = previousMessages,
                userMessage = userMessage
            )
            else -> throw IllegalArgumentException("Неизвестный ИИ-провайдер: $provider")
        }
    }

    private fun openAiCompatible(
        endpoint: String,
        apiKey: String,
        model: String,
        systemPrompt: String,
        previousMessages: List<Pair<String, String>>,
        userMessage: String
    ): String {
        val messages = JSONArray()
            .put(JSONObject().put("role", "system").put("content", systemPrompt))
        previousMessages.takeLast(16).forEach { (role, text) ->
            val apiRole = if (role == "assistant") "assistant" else "user"
            messages.put(JSONObject().put("role", apiRole).put("content", text))
        }
        messages.put(JSONObject().put("role", "user").put("content", userMessage))
        val body = JSONObject()
            .put("model", model)
            .put("messages", messages)
            .put("temperature", 0.75)
        val response = request(
            url = endpoint,
            apiKeyHeader = apiKey,
            body = body
        )
        return response.optJSONArray("choices")
            ?.optJSONObject(0)
            ?.optJSONObject("message")
            ?.optString("content")
            ?.takeIf { it.isNotBlank() }
            ?: response.optJSONObject("error")?.optString("message")?.let { throw IllegalStateException(it) }
            ?: throw IllegalStateException("Провайдер вернул пустой ответ.")
    }

    private fun gemini(
        apiKey: String,
        model: String,
        systemPrompt: String,
        previousMessages: List<Pair<String, String>>,
        userMessage: String
    ): String {
        val contents = JSONArray()
        previousMessages.takeLast(16).forEach { (role, text) ->
            contents.put(
                JSONObject()
                    .put("role", if (role == "assistant") "model" else "user")
                    .put("parts", JSONArray().put(JSONObject().put("text", text)))
            )
        }
        contents.put(
            JSONObject().put("role", "user")
                .put("parts", JSONArray().put(JSONObject().put("text", userMessage)))
        )
        val body = JSONObject()
            .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt))))
            .put("contents", contents)
            .put("generationConfig", JSONObject().put("temperature", 0.75).put("maxOutputTokens", 2048))
        val encodedModel = URLEncoder.encode(model, Charsets.UTF_8.name())
        val encodedKey = URLEncoder.encode(apiKey, Charsets.UTF_8.name())
        val response = request(
            url = "https://generativelanguage.googleapis.com/v1beta/models/$encodedModel:generateContent?key=$encodedKey",
            apiKeyHeader = null,
            body = body
        )
        return response.optJSONArray("candidates")
            ?.optJSONObject(0)
            ?.optJSONObject("content")
            ?.optJSONArray("parts")
            ?.optJSONObject(0)
            ?.optString("text")
            ?.takeIf { it.isNotBlank() }
            ?: response.optJSONObject("error")?.optString("message")?.let { throw IllegalStateException(it) }
            ?: throw IllegalStateException("Gemini вернул пустой ответ. Проверь модель и API-ключ.")
    }

    private fun request(url: String, apiKeyHeader: String?, body: JSONObject): JSONObject {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20_000
            readTimeout = 60_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
            apiKeyHeader?.let { setRequestProperty("Authorization", "Bearer $it") }
        }
        return try {
            connection.outputStream.use { stream ->
                stream.write(body.toString().toByteArray(Charsets.UTF_8))
            }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val responseText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val responseJson = runCatching { JSONObject(responseText) }.getOrNull()
            if (status !in 200..299) {
                val message = responseJson?.optJSONObject("error")?.optString("message")
                    ?.takeIf { it.isNotBlank() }
                    ?: "HTTP $status. Проверь подключение, API-ключ и доступность модели."
                throw IllegalStateException(message)
            }
            responseJson ?: throw IllegalStateException("Сервер вернул некорректный JSON-ответ.")
        } finally {
            connection.disconnect()
        }
    }
}
