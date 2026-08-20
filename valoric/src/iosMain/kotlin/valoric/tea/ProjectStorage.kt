package valoric.tea

/**
 * iOS stub — no persistence. The iOS target is not the focus; this
 * unblocks compilation. Real iOS persistence (Core Data, UserDefaults, or
 * filesystem) is a future concern.
 */
class IosProjectStorage : ProjectStorage {
    override fun save(snapshot: String) { /* no-op */ }
    override fun load(): String? = null
    override fun clear() { /* no-op */ }
}
