package valoric.ai

/**
 * Chat message in OpenAI-compatible format. The Cerebras API speaks this
 * natively, so the client layer is a thin wire — no translation, no mapping.
 */
data class LlmMessage(
    val role: String,
    val content: String,
) {
    companion object {
        fun system(content: String) = LlmMessage("system", content)
        fun user(content: String) = LlmMessage("user", content)
        fun assistant(content: String) = LlmMessage("assistant", content)
    }
}
