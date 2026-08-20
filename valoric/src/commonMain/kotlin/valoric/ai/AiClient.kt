package valoric.ai

import kotlinx.coroutines.flow.Flow

/**
 * The AI client interface — a pure declaration of what AI operations look
 * like. This is the "effect" in the effect.ts pattern: a description of a
 * computation, not the computation itself. Platform implementations
 * (Cerebras on JS, future clients on iOS/desktop) interpret these
 * declarations into real network calls.
 *
 * Keeping this as an interface means the pipeline is testable: you can
 * inject a fake client that emits canned tokens, and the entire generation
 * flow runs without a network. The UI, the parser, the compiler, the
 * projector — all exercise against a mock.
 */
interface AiClient {
    /**
     * Stream a chat completion. Emits incremental text chunks as they arrive
     * from the server. The flow completes when the response is done.
     *
     * The flow can throw — the caller wraps it in [AiEvent.Error].
     */
    fun streamChat(messages: List<LlmMessage>): Flow<String>

    /** Whether this client has credentials to make real calls. */
    fun hasCredentials(): Boolean
}
