package valoric.kernel.canonical

/**
 * Deterministic JSON (de)serialization. No floats in ledger v0: integers render as bare
 * decimals, decimals/e-notation are rejected on parse. Keys are sorted by UTF-8 byte order
 * (compareUtf8) so every app canonically serializes to the same string — this is what makes
 * [valoric.kernel.ledger.Ledger.vhash] stable across targets.
 */
object Canonical {

    fun serialize(v: JsonValue): String = buildString { write(v) }

    private fun StringBuilder.write(v: JsonValue) {
        when (v) {
            is JsonValue.JNull -> append("null")
            is JsonValue.JBool -> append(v.v.toString())
            is JsonValue.JInt -> append(v.v.toString())
            is JsonValue.JStr -> append(quote(v.v))
            is JsonValue.JList -> {
                append('['); v.v.forEachIndexed { i, e -> if (i > 0) append(','); write(e) }; append(']')
            }
            is JsonValue.JObj -> {
                append('{')
                var first = true
                for ((k, value) in v.v.entries.sortedWith(compareUtf8())) {
                    if (!first) append(','); first = false
                    append(quote(k)); append(':'); write(value)
                }
                append('}')
            }
        }
    }

    private fun quote(s: String): String = buildString(s.length + 2) {
        append('"')
        for (c in s) {
            when (c) {
                '"' -> append("\\\""); '\\' -> append("\\\\"); '\n' -> append("\\n")
                '\r' -> append("\\r"); '\t' -> append("\\t"); '' -> append("\\b")
                '' -> append("\\f")
                else -> if (c.code < 0x20) append("\\u${c.code.toString(16).padStart(4, '0')}") else append(c)
            }
        }
        append('"')
    }

    /** UTF-8 byte-order string comparison (Haxe String.compareUtf8). */
    private fun compareUtf8(): Comparator<Map.Entry<String, JsonValue>> =
        Comparator { a, b ->
            val x = a.key.encodeToByteArray(); val y = b.key.encodeToByteArray()
            val n = minOf(x.size, y.size)
            for (i in 0 until n) {
                val d = (x[i].toInt() and 0xFF) - (y[i].toInt() and 0xFF)
                if (d != 0) return@Comparator d
            }
            x.size - y.size
        }

    /** Parse with float/e-notation rejection. Throws [CanonicalError] on malformed input. */
    fun parse(text: String): JsonValue = Parser(text).readValue("/")

    /** Member functions so recursive references resolve regardless of declaration order. */
    private class Parser(val text: String) {
        var pos = 0
        val len = text.length

        fun skipWs() { while (pos < len && text[pos].isWhitespace()) pos++ }
        fun expect(ch: Char) {
            skipWs()
            if (pos >= len || text[pos] != ch) throw CanonicalError("/pos:$pos", "expected '$ch'")
            pos++
        }

        fun readValue(path: String): JsonValue {
            skipWs()
            if (pos >= len) throw CanonicalError(path, "unexpected end")
            return when (text[pos]) {
                'n' -> { pos++; expect('u'); expect('l'); expect('l'); JsonValue.ofNull() }
                't' -> { pos++; expect('r'); expect('u'); expect('e'); JsonValue.ofBool(true) }
                'f' -> { pos++; expect('a'); expect('l'); expect('s'); expect('e'); JsonValue.ofBool(false) }
                '"' -> readString(path)
                '[' -> { pos++; readList(path) }
                '{' -> { pos++; readObj(path) }
                else -> {
                    val c = text[pos]
                    if (c == '-' || c.isDigit()) readNumber(path)
                    else throw CanonicalError("$path/pos:$pos", "unexpected '$c'")
                }
            }
        }

        fun readString(path: String): JsonValue {
            expect('"')
            val sb = StringBuilder()
            while (pos < len) {
                val c = text[pos++]
                if (c == '"') return JsonValue.ofStr(sb.toString())
                if (c == '\\') {
                    if (pos >= len) throw CanonicalError(path, "bad escape")
                    val e = text[pos++]
                    sb.append(when (e) {
                        '"' -> '"'; '\\' -> '\\'; '/' -> '/'; 'n' -> '\n'; 'r' -> '\r'
                        't' -> '\t'; 'b' -> ''; 'f' -> ''
                        'u' -> {
                            if (pos + 4 > len) throw CanonicalError(path, "short \\u")
                            val hex = text.substring(pos, pos + 4); pos += 4
                            hex.toInt(16).toChar()
                        }
                        else -> throw CanonicalError(path, "bad escape \\$e")
                    })
                } else sb.append(c)
            }
            throw CanonicalError(path, "unterminated string")
        }

        fun readNumber(path: String): JsonValue {
            val start = pos
            if (text[pos] == '-') pos++
            if (pos >= len || !text[pos].isDigit()) throw CanonicalError(path, "bad number")
            while (pos < len && text[pos].isDigit()) pos++
            // Reject floats / scientific notation for ledger v0.
            if (pos < len && (text[pos] == '.' || text[pos] == 'e' || text[pos] == 'E')) {
                throw CanonicalError("$path/pos:$start", "floats not allowed in canonical v0")
            }
            return JsonValue.ofInt(text.substring(start, pos).toLong())
        }

        fun readList(path: String): JsonValue {
            val out = ArrayList<JsonValue>()
            skipWs()
            if (pos < len && text[pos] == ']') { pos++; return JsonValue.JList(out) }
            out.add(readValue("$path/[${out.size}]"))
            while (true) {
                skipWs()
                when {
                    pos < len && text[pos] == ',' -> { pos++; out.add(readValue("$path/[${out.size}]")) }
                    pos < len && text[pos] == ']' -> { pos++; return JsonValue.JList(out) }
                    else -> throw CanonicalError(path, "expected , or ]")
                }
            }
        }

        fun readObj(path: String): JsonValue {
            val out = LinkedHashMap<String, JsonValue>()
            skipWs()
            if (pos < len && text[pos] == '}') { pos++; return JsonValue.JObj(out) }
            while (true) {
                skipWs()
                val key = readString(path).sval
                expect(':')
                out[key] = readValue("$path/$key")
                skipWs()
                when {
                    pos < len && text[pos] == ',' -> { pos++; continue }
                    pos < len && text[pos] == '}' -> { pos++; return JsonValue.JObj(out) }
                    else -> throw CanonicalError(path, "expected , or }")
                }
            }
        }
    }
}
