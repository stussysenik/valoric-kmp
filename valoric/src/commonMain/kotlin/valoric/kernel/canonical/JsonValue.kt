package valoric.kernel.canonical

/**
 * JSON value ADT — the portable in-memory representation that [Canonical] serializes.
 * Mirrors the reference JsonValue.hx. No floats at the ledger level (v0 rejects them on
 * the wire); numbers are Int; the raw string form is validated by [Canonical] on parse.
 */
sealed class JsonValue {
    data object JNull : JsonValue()
    data class JBool(val v: Boolean) : JsonValue()
    data class JInt(val v: Long) : JsonValue()
    data class JStr(val v: String) : JsonValue()
    data class JList(val v: List<JsonValue>) : JsonValue()
    data class JObj(val v: Map<String, JsonValue>) : JsonValue()

    val bval: Boolean get() = (this as? JBool)?.v ?: false
    val ival: Long get() = (this as? JInt)?.v ?: 0L
    val sval: String get() = (this as? JStr)?.v ?: ""
    val aval: List<JsonValue> get() = (this as? JList)?.v ?: emptyList()
    val oval: Map<String, JsonValue> get() = (this as? JObj)?.v ?: emptyMap()

    companion object {
        fun ofNull() = JNull
        fun ofBool(v: Boolean) = JBool(v)
        fun ofInt(v: Long) = JInt(v)
        fun ofStr(v: String) = JStr(v)
        fun ofList(vararg items: JsonValue) = JList(items.toList())
        fun ofObj(vararg pairs: Pair<String, JsonValue>) = JObj(pairs.toMap())
    }
}

class CanonicalError(val path: String, val msg: String) : Exception("$path: $msg")
