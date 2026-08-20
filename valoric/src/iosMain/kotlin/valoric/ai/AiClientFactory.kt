package valoric.ai

/**
 * iOS stub — no-op AI client. The iOS target is not the focus; this unblocks
 * compilation so the shared kernel code compiles. Real iOS AI support is a
 * future concern (Ktor client or native URLSession bridge).
 */
actual fun createAiClient(): AiClient = object : AiClient {
    override fun streamChat(messages: List<LlmMessage>) =
        kotlinx.coroutines.flow.emptyFlow<String>()
    override fun hasCredentials() = false
}
