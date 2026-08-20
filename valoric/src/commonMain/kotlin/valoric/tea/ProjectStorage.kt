package valoric.tea

/**
 * Project persistence abstraction. The web target implements this against
 * localStorage; the iOS target stubs it. The TEA loop calls [save] after
 * every state change and [load] on startup. Pure interface — no platform
 * types leak into common code.
 */
interface ProjectStorage {
    /** Persist the serialized model. Best-effort — failure is silent. */
    fun save(snapshot: String)

    /** Load the last-persisted snapshot, or null if none / unreadable. */
    fun load(): String?

    /** Clear all persisted state. */
    fun clear()
}
