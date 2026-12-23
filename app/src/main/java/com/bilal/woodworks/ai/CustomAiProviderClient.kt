package com.bilal.woodworks.ai

import com.bilal.woodworks.data.local.prefs.AiModelPreference
import com.bilal.woodworks.data.local.prefs.AiProviderType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetAddress
import java.net.URI
import java.net.URL
import java.net.URLEncoder
import javax.net.ssl.HttpsURLConnection

/**
 * Zero-dependency HTTPS client for user-configured custom AI API providers.
 * Enforces HTTPS-only endpoints and blocks loopback/private/link-local hosts.
 * Never logs API keys or authorization headers.
 */
object CustomAiProviderClient {

    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 45_000
    private val MODEL_ID_REGEX = Regex("^[A-Za-z0-9._:/-]{1,120}$")

    fun resolveBaseUrl(provider: AiProviderType, customBaseUrl: String): String {
        val raw = if (provider == AiProviderType.CUSTOM_OPENAI_COMPATIBLE) {
            customBaseUrl.trim()
        } else {
            provider.defaultBaseUrl
        }
        return raw.trimEnd('/')
    }

    fun resolveModelId(
        provider: AiProviderType,
        customModelId: String,
        modelPreference: AiModelPreference
    ): String {
        val trimmed = customModelId.trim()
        if (trimmed.isNotEmpty()) return trimmed
        return if (modelPreference == AiModelPreference.FAST) {
            provider.defaultFastModel
        } else {
            provider.defaultSmartModel
        }
    }

    /**
     * Validates that a custom endpoint uses HTTPS and does not target private/loopback/metadata hosts.
     */
    fun validateHttpsBaseUrl(baseUrl: String): Result<String> {
        val normalized = baseUrl.trim().trimEnd('/')
        if (normalized.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter an HTTPS base URL."))
        }
        val uri = runCatching { URI(normalized) }.getOrElse {
            return Result.failure(IllegalArgumentException("Base URL is not valid."))
        }
        if (!uri.scheme.equals("https", ignoreCase = true)) {
            return Result.failure(IllegalArgumentException("Custom endpoint must use https://"))
        }
        val host = uri.host?.lowercase()?.trim()
        if (host.isNullOrBlank()) {
            return Result.failure(IllegalArgumentException("Base URL must include a valid host."))
        }
        if (host == "localhost" || host == "127.0.0.1" || host == "::1" || host.endsWith(".local")) {
            return Result.failure(IllegalArgumentException("Private or local host URLs are not allowed."))
        }
        val blockedPrivate = runCatching {
            val addr = InetAddress.getByName(host)
            addr.isLoopbackAddress || addr.isSiteLocalAddress || addr.isLinkLocalAddress || addr.isAnyLocalAddress
        }.getOrDefault(false)
        if (blockedPrivate) {
            return Result.failure(IllegalArgumentException("Private network endpoints are not allowed."))
        }
        return Result.success(normalized)
    }

    private fun validateModelId(modelId: String): String {
        val trimmed = modelId.trim()
        require(trimmed.isNotEmpty()) { "Enter a model ID." }
        require(MODEL_ID_REGEX.matches(trimmed)) { "Model ID contains unsupported characters." }
        return trimmed
    }

    suspend fun streamChatReply(
        provider: AiProviderType,
        apiKey: String,
        customBaseUrl: String,
        customModelId: String,
        modelPreference: AiModelPreference,
        systemInstruction: String,
        history: List<AiChatMessage>,
        userPrompt: String,
        onPartialText: (String) -> Unit
    ): String = withContext(Dispatchers.IO) {
        val key = apiKey.trim()
        require(key.isNotEmpty()) { "API key is missing." }
        val baseUrl = validateHttpsBaseUrl(resolveBaseUrl(provider, customBaseUrl)).getOrThrow()
        val modelId = validateModelId(resolveModelId(provider, customModelId, modelPreference))

        if (provider == AiProviderType.GEMINI_API_KEY) {
            streamGeminiRest(
                baseUrl = baseUrl,
                modelId = modelId,
                apiKey = key,
                systemInstruction = systemInstruction,
                history = history,
                userPrompt = userPrompt,
                onPartialText = onPartialText
            )
        } else {
            streamOpenAiCompatible(
                baseUrl = baseUrl,
                modelId = modelId,
                apiKey = key,
                systemInstruction = systemInstruction,
                history = history,
                userPrompt = userPrompt,
                onPartialText = onPartialText
            )
        }
    }

    suspend fun generateJsonPlan(
        provider: AiProviderType,
        apiKey: String,
        customBaseUrl: String,
        customModelId: String,
        modelPreference: AiModelPreference,
        systemInstruction: String,
        userPrompt: String
    ): String = withContext(Dispatchers.IO) {
        val key = apiKey.trim()
        require(key.isNotEmpty()) { "API key is missing." }
        val baseUrl = validateHttpsBaseUrl(resolveBaseUrl(provider, customBaseUrl)).getOrThrow()
        val modelId = validateModelId(resolveModelId(provider, customModelId, modelPreference))

        if (provider == AiProviderType.GEMINI_API_KEY) {
            callGeminiRestJson(
                baseUrl = baseUrl,
                modelId = modelId,
                apiKey = key,
                systemInstruction = systemInstruction,
                userPrompt = userPrompt
            )
        } else {
            callOpenAiCompatibleJson(
                baseUrl = baseUrl,
                modelId = modelId,
                apiKey = key,
                systemInstruction = systemInstruction,
                userPrompt = userPrompt
            )
        }
    }

    suspend fun testConnection(
        provider: AiProviderType,
        apiKey: String,
        customBaseUrl: String,
        customModelId: String,
        modelPreference: AiModelPreference
    ): Result<String> = runCatching {
        val resolvedModel = resolveModelId(provider, customModelId, modelPreference)
        val reply = streamChatReply(
            provider = provider,
            apiKey = apiKey,
            customBaseUrl = customBaseUrl,
            customModelId = customModelId,
            modelPreference = modelPreference,
            systemInstruction = "Reply with OK only.",
            history = emptyList(),
            userPrompt = "Ping",
            onPartialText = {}
        )
        if (reply.isBlank()) {
            throw IllegalStateException("Connected, but model returned an empty reply.")
        }
        resolvedModel
    }

    private suspend fun streamGeminiRest(
        baseUrl: String,
        modelId: String,
        apiKey: String,
        systemInstruction: String,
        history: List<AiChatMessage>,
        userPrompt: String,
        onPartialText: (String) -> Unit
    ): String {
        val encodedModel = URLEncoder.encode(modelId, "UTF-8").replace("%2F", "/")
        val url = URL("$baseUrl/v1beta/models/$encodedModel:streamGenerateContent?alt=sse")
        val body = JSONObject().apply {
            put("systemInstruction", JSONObject().apply {
                put("parts", JSONArray().put(JSONObject().put("text", systemInstruction)))
            })
            val contents = JSONArray()
            history
                .filter { !it.isStreaming && it.errorText == null && it.text.isNotBlank() }
                .takeLast(8)
                .forEach { msg ->
                    contents.put(JSONObject().apply {
                        put("role", if (msg.isUser) "user" else "model")
                        put("parts", JSONArray().put(JSONObject().put("text", msg.text)))
                    })
                }
            contents.put(JSONObject().apply {
                put("role", "user")
                put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
            })
            put("contents", contents)
        }

        val conn = openPostConnection(url, body.toString()) {
            setRequestProperty("x-goog-api-key", apiKey)
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException(formatHttpError(code, readErrorBody(conn)))
            }
            val buffer = StringBuilder()
            BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    currentCoroutineContext().ensureActive()
                    val l = line?.trim().orEmpty()
                    if (!l.startsWith("data:")) continue
                    val data = l.removePrefix("data:").trim()
                    if (data.isEmpty() || data == "[DONE]") continue
                    val chunk = runCatching { JSONObject(data) }.getOrNull() ?: continue
                    val text = extractGeminiText(chunk)
                    if (text.isNotEmpty()) {
                        buffer.append(text)
                        onPartialText(buffer.toString())
                    }
                }
            }
            return buffer.toString()
        } finally {
            conn.disconnect()
        }
    }

    private fun callGeminiRestJson(
        baseUrl: String,
        modelId: String,
        apiKey: String,
        systemInstruction: String,
        userPrompt: String
    ): String {
        val encodedModel = URLEncoder.encode(modelId, "UTF-8").replace("%2F", "/")
        val url = URL("$baseUrl/v1beta/models/$encodedModel:generateContent")
        val body = JSONObject().apply {
            put("systemInstruction", JSONObject().apply {
                put("parts", JSONArray().put(JSONObject().put("text", systemInstruction)))
            })
            put("contents", JSONArray().put(JSONObject().apply {
                put("role", "user")
                put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
            }))
            put("generationConfig", JSONObject().apply {
                put("responseMimeType", "application/json")
                put("maxOutputTokens", 4096)
            })
        }

        val conn = openPostConnection(url, body.toString()) {
            setRequestProperty("x-goog-api-key", apiKey)
        }
        try {
            val code = conn.responseCode
            val raw = if (code in 200..299) {
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else {
                throw IllegalStateException(formatHttpError(code, readErrorBody(conn)))
            }
            val json = JSONObject(raw)
            return extractGeminiText(json)
        } finally {
            conn.disconnect()
        }
    }

    private suspend fun streamOpenAiCompatible(
        baseUrl: String,
        modelId: String,
        apiKey: String,
        systemInstruction: String,
        history: List<AiChatMessage>,
        userPrompt: String,
        onPartialText: (String) -> Unit
    ): String {
        val endpoint = if (baseUrl.endsWith("/chat/completions")) baseUrl else "$baseUrl/chat/completions"
        val messages = JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", systemInstruction))
            history
                .filter { !it.isStreaming && it.errorText == null && it.text.isNotBlank() }
                .takeLast(8)
                .forEach { msg ->
                    put(
                        JSONObject()
                            .put("role", if (msg.isUser) "user" else "assistant")
                            .put("content", msg.text)
                    )
                }
            put(JSONObject().put("role", "user").put("content", userPrompt))
        }
        val body = JSONObject().apply {
            put("model", modelId)
            put("messages", messages)
            put("stream", true)
        }

        val conn = openPostConnection(URL(endpoint), body.toString()) {
            setRequestProperty("Authorization", "Bearer $apiKey")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException(formatHttpError(code, readErrorBody(conn)))
            }
            val buffer = StringBuilder()
            BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    currentCoroutineContext().ensureActive()
                    val l = line?.trim().orEmpty()
                    if (!l.startsWith("data:")) continue
                    val data = l.removePrefix("data:").trim()
                    if (data.isEmpty() || data == "[DONE]") continue
                    val chunk = runCatching { JSONObject(data) }.getOrNull() ?: continue
                    val delta = chunk.optJSONArray("choices")
                        ?.optJSONObject(0)
                        ?.optJSONObject("delta")
                        ?.optString("content", "")
                        .orEmpty()
                    if (delta.isNotEmpty()) {
                        buffer.append(delta)
                        onPartialText(buffer.toString())
                    }
                }
            }
            return buffer.toString()
        } finally {
            conn.disconnect()
        }
    }

    private fun callOpenAiCompatibleJson(
        baseUrl: String,
        modelId: String,
        apiKey: String,
        systemInstruction: String,
        userPrompt: String
    ): String {
        val endpoint = if (baseUrl.endsWith("/chat/completions")) baseUrl else "$baseUrl/chat/completions"
        val messages = JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", systemInstruction))
            put(JSONObject().put("role", "user").put("content", userPrompt))
        }
        val body = JSONObject().apply {
            put("model", modelId)
            put("messages", messages)
            put("response_format", JSONObject().put("type", "json_object"))
            put("stream", false)
        }

        val conn = openPostConnection(URL(endpoint), body.toString()) {
            setRequestProperty("Authorization", "Bearer $apiKey")
        }
        try {
            val code = conn.responseCode
            val raw = if (code in 200..299) {
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else {
                throw IllegalStateException(formatHttpError(code, readErrorBody(conn)))
            }
            val json = JSONObject(raw)
            return json.optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content", "")
                .orEmpty()
        } finally {
            conn.disconnect()
        }
    }

    private fun openPostConnection(
        url: URL,
        jsonBody: String,
        headers: HttpsURLConnection.() -> Unit
    ): HttpsURLConnection {
        val conn = (url.openConnection() as? HttpsURLConnection)
            ?: throw IllegalArgumentException("HTTPS connection required.")
        conn.requestMethod = "POST"
        conn.connectTimeout = CONNECT_TIMEOUT_MS
        conn.readTimeout = READ_TIMEOUT_MS
        conn.doOutput = true
        conn.instanceFollowRedirects = false
        conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        conn.setRequestProperty("Accept", "text/event-stream, application/json")
        conn.headers()
        conn.outputStream.use { out ->
            out.write(jsonBody.toByteArray(Charsets.UTF_8))
        }
        return conn
    }

    private fun extractGeminiText(json: JSONObject): String {
        val parts = json.optJSONArray("candidates")
            ?.optJSONObject(0)
            ?.optJSONObject("content")
            ?.optJSONArray("parts") ?: return ""
        val sb = StringBuilder()
        for (i in 0 until parts.length()) {
            sb.append(parts.optJSONObject(i)?.optString("text", "").orEmpty())
        }
        return sb.toString()
    }

    private fun readErrorBody(conn: HttpsURLConnection): String {
        return runCatching {
            conn.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        }.getOrDefault("")
    }

    private fun formatHttpError(statusCode: Int, rawBody: String): String {
        val parsedMsg = runCatching {
            val obj = JSONObject(rawBody)
            when (val err = obj.opt("error")) {
                is JSONObject -> err.optString("message", "")
                is String -> err
                else -> obj.optString("message", "")
            }
        }.getOrDefault("").trim().take(180)

        return when (statusCode) {
            401, 403 -> "Invalid or unauthorized API key (HTTP $statusCode)." +
                if (parsedMsg.isNotEmpty()) " $parsedMsg" else ""
            404 -> "Model or endpoint not found (HTTP 404). Check Model ID / Base URL."
            429 -> "Rate limit or quota reached (HTTP 429)." +
                if (parsedMsg.isNotEmpty()) " $parsedMsg" else ""
            else -> if (parsedMsg.isNotEmpty()) "HTTP $statusCode: $parsedMsg"
            else "Provider returned HTTP $statusCode."
        }
    }
}
