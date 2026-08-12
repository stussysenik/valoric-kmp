package valoric.kernel

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import valoric.kernel.canonical.Canonical
import valoric.kernel.canonical.JsonValue

class CanonicalTest {

    @Test fun roundTripsPrimitives() {
        val v = JsonValue.ofObj(
            "a" to JsonValue.ofInt(1),
            "b" to JsonValue.ofStr("hi"),
            "c" to JsonValue.ofBool(false),
            "d" to JsonValue.ofNull()
        )
        val s = Canonical.serialize(v)
        assertEquals("{\"a\":1,\"b\":\"hi\",\"c\":false,\"d\":null}", s)
        assertEquals(s, Canonical.serialize(Canonical.parse(s)))
    }

    @Test fun keysSortedByUtf8Bytes() {
        val v = JsonValue.ofObj("B" to JsonValue.ofInt(1), "a" to JsonValue.ofInt(2))
        assertEquals("{\"B\":1,\"a\":2}", Canonical.serialize(v))
    }

    @Test fun rejectsFloats() {
        assertFailsWith<Exception> { Canonical.parse("1.5") }
        assertFailsWith<Exception> { Canonical.parse("1e3") }
    }

    @Test fun escapesControlChars() {
        val s = Canonical.serialize(JsonValue.ofStr("a\tb\"c"))
        assertTrue(s.contains("\\t") && s.contains("\\\""))
    }
}
