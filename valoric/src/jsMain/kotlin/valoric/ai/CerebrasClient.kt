package valoric.ai

import kotlinx.coroutines.await
import kotlinx.coroutines.flow.*
import kotlin.js.Promise

/**
 * Cerebras API client for the JS target. Uses the browser's native fetch API
 * with ReadableStream for reliable SSE streaming — no HTTP library needed.
 *
 * The Cerebras API is OpenAI-compatible: POST to /v1/chat/completions with
 * stream:true, read back text/event-stream. Each event is a JSON object with
 * a delta.content field. The flow emits each content chunk as it arrives.
 *
 * Model: llama3.1-70b — fast inference on Cerebras Wafer Scale Engine.
 * API: https://api.cerebras.ai/v1
 *
 * Credential resolution (in order):
 *   1. Constructor parameter (explicit)
 *   2. localStorage.getItem("cerebras_api_key") — user-set in browser
 *   3. process.env.CEREBRAS_API_KEY — build-time injection
 *   4. Empty — client reports no credentials, pipeline uses fallback
 */
class CerebrasClient(
    private val apiKey: String = resolveApiKey(),
) : AiClient {

    override fun hasCredentials(): Boolean = apiKey.isNotBlank()

    override fun streamChat(messages: List<LlmMessage>): Flow<String> = flow {
        if (!hasCredentials()) {
            emit("⚠ No CEREBRAS_API_KEY.\n\nGet one at cloud.cerebras.ai, then either:\n• Set localStorage.cerebras_api_key in DevTools\n• Or set CEREBRAS_API_KEY in your deploy env\n\nFalling back to built-in compiler.")
            return@flow
        }

        val body = buildRequestBody(messages)

        val response: dynamic = try {
            fetch(
                "https://api.cerebras.ai/v1/chat/completions",
                buildFetchOptions(apiKey, body),
            ).await()
        } catch (e: Throwable) {
            emit("⚠ Network error: ${e.message ?: "failed to reach Cerebras API"}\n\nFalling back to built-in compiler.")
            return@flow
        }

        if (response.status != 200) {
            emit("⚠ Cerebras API error ${response.status}: ${response.statusText}\n\nFalling back to built-in compiler.")
            return@flow
        }

        val reader: dynamic = try {
            response.body!!.getReader()
        } catch (e: Throwable) {
            emit("⚠ Stream error: ${e.message}\n\nFalling back to built-in compiler.")
            return@flow
        }

        val decoder: dynamic = js("new TextDecoder()")
        var buffer = ""

        while (true) {
            val result: dynamic = try {
                reader.read().await()
            } catch (e: Throwable) {
                break
            }
            if (result.done == true) break

            buffer += decoder.decode(result.value)

            // SSE events are separated by double newlines
            val parts = buffer.split("\n\n")
            buffer = parts.last() // keep incomplete event in buffer

            for (event in parts.dropLast(1)) {
                for (line in event.split("\n")) {
                    if (line.startsWith("data: ")) {
                        val data = line.removePrefix("data: ")
                        if (data.trim() == "[DONE]") return@flow
                        val content = parseSseContent(data)
                        if (content != null) emit(content)
                    }
                }
            }
        }
    }

    // --- SSE parsing -------------------------------------------------------

    /**
     * Extract the content token from a single SSE data line.
     * Format: {"choices":[{"delta":{"content":"text"},"index":0,...}]}
     * Uses a simple regex — no JSON parser needed for this fixed shape.
     */
    private fun parseSseContent(data: String): String? {
        // Match "content":"value" inside "delta":{...}
        val regex = Regex("""\{"choices":\[\{"delta":\{"content":"((?:[^"\\]|\\.)*)"""")
        val match = regex.find(data) ?: return null
        return match.groupValues[1]
            .replace("\\n", "\n")
            .replace("\\\"", "\"")
            .replace("\\\\", "\\")
    }

    // --- Request body ------------------------------------------------------

    private fun buildRequestBody(messages: List<LlmMessage>): String {
        val messagesJson = messages.joinToString(",") { msg ->
            """{"role":"${msg.role}","content":"${escapeJson(msg.content)}"}"""
        }
        return """{"model":"llama3.1-70b","stream":true,"messages":[$messagesJson]}"""
    }

    private fun escapeJson(s: String): String =
        s.replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t")
}

// --- JS interop -----------------------------------------------------------

/** Declare the browser's fetch() as an external function. */
@JsName("fetch")
external fun fetch(url: String, options: dynamic): Promise<dynamic>

/** Create a JS object from a lambda. */
private fun jsObject(init: dynamic.() -> Unit): dynamic {
    val obj = js("{}")
    obj.init()
    return obj
}

/** Build a JS object from key-value pairs, handling the body field. */
private fun buildFetchOptions(apiKey: String, body: String): dynamic {
    val obj = js("{}")
    obj.method = "POST"
    obj.headers = jsonObject(
        "Content-Type" to "application/json",
        "Authorization" to "Bearer $apiKey",
    )
    obj.body = body
    return obj
}

/** Create a JS object from key-value pairs. */
private fun jsonObject(vararg pairs: Pair<String, String>): dynamic {
    val obj = js("{}")
    for ((k, v) in pairs) {
        obj[k] = v
    }
    return obj
}

/** Resolve the API key from localStorage, env, or empty string. */
private fun resolveApiKey(): String {
    // localStorage (browser)
    val fromStorage = try {
        js("typeof localStorage !== 'undefined' && localStorage.getItem('cerebras_api_key') || ''") as String
    } catch (_: Throwable) { "" }
    if (fromStorage.isNotBlank()) return fromStorage

    // process.env (Node / build-time)
    val fromEnv = try {
        js("typeof process !== 'undefined' && process.env ? process.env.CEREBRAS_API_KEY || '' : ''") as String
    } catch (_: Throwable) { "" }
    return fromEnv
}
