package valoric.tea

/**
 * JS implementation of [ProjectStorage] using localStorage. Serializes the
 * ValoricModel to JSON and persists it under a single key. On load, the
 * JSON is returned as-is — the caller deserializes it into a ValoricModel.
 *
 * Best-effort: if localStorage is unavailable (private mode, quota, etc.)
 * the save/load silently no-ops. The app still works, just without
 * persistence across reloads.
 */
class LocalStorageProjectStorage : ProjectStorage {
    private val key = "valoric.project"

    override fun save(snapshot: String) {
        try {
            localStorage.setItem(key, snapshot)
        } catch (_: Throwable) {
            // localStorage unavailable — silently degrade.
        }
    }

    override fun load(): String? {
        return try {
            localStorage.getItem(key)
        } catch (_: Throwable) {
            null
        }
    }

    override fun clear() {
        try {
            localStorage.removeItem(key)
        } catch (_: Throwable) {
            // ignore
        }
    }
}

private val localStorage: org.w3c.dom.Storage
    get() = js("localStorage") as org.w3c.dom.Storage
