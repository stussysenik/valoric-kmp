package valoric.ai

/**
 * JS implementation of the AI client factory. Returns a [CerebrasClient]
 * that resolves its API key from localStorage or env at construction time.
 */
actual fun createAiClient(): AiClient = CerebrasClient()
