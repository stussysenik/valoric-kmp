package valoric.ai

/**
 * Platform-specific AI client factory. Each target provides its own
 * implementation via `expect/actual`:
 *
 *   - JS → [CerebrasClient] (fetch + ReadableStream SSE)
 *   - iOS → future: Ktor-based client or native URLSession bridge
 *
 * This is the "effect provider" — the pipeline declares what it needs
 * (an [AiClient]), and each platform provides the concrete implementation.
 * The common code never imports platform specifics.
 */
expect fun createAiClient(): AiClient
