package valoric.kernel.ops

import valoric.kernel.canonical.Canonical
import valoric.kernel.canonical.JsonValue

// ---------------------------------------------------------------- PatchVerb ADT
sealed class PatchVerb {
    data object Set : PatchVerb()
    data object Insert : PatchVerb()
    data object Remove : PatchVerb()
}

// -------------------------------------------------------------------- PatchItem
data class PatchItem(
    val path: String,
    val verb: PatchVerb,
    val oldV: JsonValue?,
    val newV: JsonValue?
)

// --------------------------------------------------------------------------- Op
data class Op(
    val id: String,
    val name: String,
    val fwd: List<PatchItem>,
    val inv: List<PatchItem>,
    val from: String,
    val to: String
)

// --------------------------------------------------------------------- raw Event
data class Event(
    val path: String,
    val verb: PatchVerb,
    val oldV: JsonValue?,
    val newV: JsonValue?,
    val tMs: Long,
    val name: String,
    val nodeId: String = ""
)

// -------------------------------------------------------------------------- Ops
object Ops {

    fun applyOp(state: JsonValue, op: Op): JsonValue {
        var s = deepClone(state)
        if (s is JsonValue.JNull) s = JsonValue.ofObj()
        for (patch in op.fwd) {
            s = when (patch.verb) {
                PatchVerb.Set -> setAt(s, patch.path, patch.newV ?: JsonValue.ofNull())
                PatchVerb.Insert -> insertAt(s, patch.path, patch.newV ?: JsonValue.ofNull())
                PatchVerb.Remove -> removeAt(s, patch.path)
            }
        }
        return s
    }

    fun invert(op: Op): Op =
        Op(op.id, "undo:" + op.name, op.inv.toList(), op.fwd.toList(), op.from, op.to)

    fun opHash(op: Op): String {
        val o = JsonValue.ofObj(
            "name" to JsonValue.ofStr(op.name),
            "fwd" to patchArrayToJson(op.fwd),
            "inv" to patchArrayToJson(op.inv),
            "from" to JsonValue.ofStr(op.from),
            "to" to JsonValue.ofStr(op.to),
            "id" to JsonValue.ofStr("")
        )
        return Sha256.hex(Canonical.serialize(o))
    }

    fun coalesce(events: List<Event>): List<Op> {
        if (events.isEmpty()) return emptyList()
        val ops = mutableListOf<Op>()
        var group = mutableListOf(events[0])
        var prev = events[0]
        for (i in 1 until events.size) {
            val e = events[i]
            val close = e.name != prev.name || e.path != prev.path || (e.tMs - prev.tMs > 12)
            if (close) {
                ops += makeOpFromGroup(group)
                group = mutableListOf(e)
            } else {
                group.add(e)
            }
            prev = e
        }
        if (group.isNotEmpty()) ops += makeOpFromGroup(group)
        return ops
    }

    fun deepClone(v: JsonValue): JsonValue = when (v) {
        is JsonValue.JNull -> JsonValue.ofNull()
        is JsonValue.JBool -> JsonValue.ofBool(v.v)
        is JsonValue.JInt -> JsonValue.ofInt(v.v)
        is JsonValue.JStr -> JsonValue.ofStr(v.v)
        is JsonValue.JList -> JsonValue.JList(v.v.map { deepClone(it) })
        is JsonValue.JObj -> JsonValue.JObj(v.v.mapValues { deepClone(it.value) })
    }

    fun navigate(map: JsonValue, path: String): JsonValue? {
        var cur: JsonValue = map
        for (seg in parsePath(path)) {
            if (cur !is JsonValue.JObj) return null
            var child = cur.v[seg.key] ?: return null
            if (seg.idx != null) {
                if (child !is JsonValue.JList) return null
                child = child.v.getOrNull(seg.idx) ?: return null
            }
            cur = child
        }
        return cur
    }

    fun setAt(map: JsonValue, path: String, v: JsonValue): JsonValue =
        writeAt(map, path, Write.Set(v))

    private fun insertAt(map: JsonValue, path: String, v: JsonValue): JsonValue =
        writeAt(map, path, Write.Insert(v))

    private fun removeAt(map: JsonValue, path: String): JsonValue =
        writeAt(map, path, Write.Remove)

    // ----------------------------------------------------------------- internals
    private data class Seg(val key: String, val idx: Int?)

    private sealed class Write {
        data class Set(val v: JsonValue) : Write()
        data class Insert(val v: JsonValue) : Write()
        object Remove : Write()
    }

    private fun parsePath(path: String): List<Seg> {
        if (path.isEmpty()) return emptyList()
        return path.split(".").map { part ->
            val lb = part.indexOf('[')
            if (lb == -1) Seg(part, null)
            else {
                val rb = part.indexOf(']', lb)
                Seg(part.substring(0, lb), part.substring(lb + 1, rb).toInt())
            }
        }
    }

    private fun ensureObj(v: JsonValue): JsonValue =
        if (v is JsonValue.JObj) v else if (v is JsonValue.JNull) JsonValue.ofObj() else v

    private fun writeAt(node: JsonValue, path: String, write: Write): JsonValue {
        val segs = parsePath(path)
        if (segs.isEmpty()) return node
        return writeSeg(ensureObj(node), segs, write)
    }

    private fun writeSeg(node: JsonValue, segs: List<Seg>, write: Write): JsonValue {
        val seg = segs.first()
        val rest = segs.drop(1)
        val map = (node as? JsonValue.JObj)?.v?.toMutableMap() ?: mutableMapOf()
        if (rest.isEmpty()) {
            when (write) {
                is Write.Set -> map[seg.key] = write.v
                is Write.Remove -> if (seg.idx != null) {
                    val arr = (map[seg.key] as? JsonValue.JList)?.v?.toMutableList() ?: mutableListOf()
                    if (seg.idx in arr.indices) arr.removeAt(seg.idx)
                    map[seg.key] = JsonValue.JList(arr)
                } else {
                    map.remove(seg.key)
                }
                is Write.Insert -> {
                    val arr = (map[seg.key] as? JsonValue.JList)?.v?.toMutableList() ?: mutableListOf()
                    val idx = seg.idx ?: arr.size
                    if (idx >= arr.size) arr.add(write.v) else arr.add(idx, write.v)
                    map[seg.key] = JsonValue.JList(arr)
                }
            }
            return JsonValue.JObj(map)
        }
        val child = map[seg.key] ?: JsonValue.ofNull()
        val descended = if (seg.idx != null) {
            val arr = (child as? JsonValue.JList)?.v?.toMutableList() ?: mutableListOf()
            while (arr.size <= seg.idx) arr.add(JsonValue.ofNull())
            arr[seg.idx] = writeSeg(arr[seg.idx], rest, write)
            JsonValue.JList(arr)
        } else {
            writeSeg(ensureObj(child), rest, write)
        }
        map[seg.key] = descended
        return JsonValue.JObj(map)
    }

    private fun makeOpFromGroup(group: List<Event>): Op {
        val first = group.first()
        val last = group.last()
        val path = first.path
        val fwd = mutableListOf<PatchItem>()
        val inv = mutableListOf<PatchItem>()
        if (path.isNotEmpty()) {
            fwd += PatchItem(path, PatchVerb.Set, null, last.newV)
            inv += PatchItem(path, PatchVerb.Set, null, first.oldV)
        }
        val op = Op("", first.name, fwd, inv, first.nodeId, last.nodeId)
        return op.copy(id = opHash(op))
    }

    private fun patchArrayToJson(items: List<PatchItem>): JsonValue =
        JsonValue.JList(items.map { p ->
            JsonValue.ofObj(
                "path" to JsonValue.ofStr(p.path),
                "verb" to JsonValue.ofStr(
                    when (p.verb) {
                        PatchVerb.Set -> "Set"
                        PatchVerb.Insert -> "Insert"
                        PatchVerb.Remove -> "Remove"
                    }
                ),
                "oldV" to (p.oldV ?: JsonValue.ofNull()),
                "newV" to (p.newV ?: JsonValue.ofNull())
            )
        })
}

// -------------------------------------------------------------------- Sha256
private fun Int.ror(n: Int): Int = this ushr n or (this shl (32 - n))

object Sha256 {
    private val K = intArrayOf(
        0x428a2f98.toInt(), 0x71374491.toInt(), 0xb5c0fbcf.toInt(), 0xe9b5dba5.toInt(),
        0x3956c25b.toInt(), 0x59f111f1.toInt(), 0x923f82a4.toInt(), 0xab1c5ed5.toInt(),
        0xd807aa98.toInt(), 0x12835b01.toInt(), 0x243185be.toInt(), 0x550c7dc3.toInt(),
        0x72be5d74.toInt(), 0x80deb1fe.toInt(), 0x9bdc06a7.toInt(), 0xc19bf174.toInt(),
        0xe49b69c1.toInt(), 0xefbe4786.toInt(), 0x0fc19dc6.toInt(), 0x240ca1cc.toInt(),
        0x2de92c6f.toInt(), 0x4a7484aa.toInt(), 0x5cb0a9dc.toInt(), 0x76f988da.toInt(),
        0x983e5152.toInt(), 0xa831c66d.toInt(), 0xb00327c8.toInt(), 0xbf597fc7.toInt(),
        0xc6e00bf3.toInt(), 0xd5a79147.toInt(), 0x06ca6351.toInt(), 0x14292967.toInt(),
        0x27b70a85.toInt(), 0x2e1b2138.toInt(), 0x4d2c6dfc.toInt(), 0x53380d13.toInt(),
        0x650a7354.toInt(), 0x766a0abb.toInt(), 0x81c2c92e.toInt(), 0x92722c85.toInt(),
        0xa2bfe8a1.toInt(), 0xa81a664b.toInt(), 0xc24b8b70.toInt(), 0xc76c51a3.toInt(),
        0xd192e819.toInt(), 0xd6990624.toInt(), 0xf40e3585.toInt(), 0x106aa070.toInt(),
        0x19a4c116.toInt(), 0x1e376c08.toInt(), 0x2748774c.toInt(), 0x34b0bcb5.toInt(),
        0x391c0cb3.toInt(), 0x4ed8aa4a.toInt(), 0x5b9cca4f.toInt(), 0x682e6ff3.toInt(),
        0x748f82ee.toInt(), 0x78a5636f.toInt(), 0x84c87814.toInt(), 0x8cc70208.toInt(),
        0x90befffa.toInt(), 0xa4506ceb.toInt(), 0xbef9a3f7.toInt(), 0xc67178f2.toInt()
    )

    fun hex(input: String): String = digest(input.encodeToByteArray())

    private fun digest(data: ByteArray): String {
        var h0 = 0x6a09e667.toInt()
        var h1 = 0xbb67ae85.toInt()
        var h2 = 0x3c6ef372.toInt()
        var h3 = 0xa54ff53a.toInt()
        var h4 = 0x510e527f.toInt()
        var h5 = 0x9b05688c.toInt()
        var h6 = 0x1f83d9ab.toInt()
        var h7 = 0x5be0cd19.toInt()

        val bitLen = data.size.toLong() * 8L
        val padLen = ((56 - (data.size + 1) % 64) + 64) % 64
        val total = data.size + 1 + padLen + 8
        val out = ByteArray(total)
        data.copyInto(out)
        var p = data.size
        out[p++] = 0x80.toByte()
        for (i in 0 until padLen) out[p++] = 0
        for (i in 7 downTo 0) out[p++] = ((bitLen ushr (i * 8)) and 0xff).toByte()

        val w = IntArray(64)
        var offset = 0
        while (offset < out.size) {
            for (i in 0 until 16) {
                val j = offset + i * 4
                w[i] = ((out[j].toInt() and 0xFF) shl 24) or
                    ((out[j + 1].toInt() and 0xFF) shl 16) or
                    ((out[j + 2].toInt() and 0xFF) shl 8) or
                    (out[j + 3].toInt() and 0xFF)
            }
            for (i in 16 until 64) {
                val s0 = w[i - 15].ror(7) xor w[i - 15].ror(18) xor (w[i - 15] ushr 3)
                val s1 = w[i - 2].ror(17) xor w[i - 2].ror(19) xor (w[i - 2] ushr 10)
                w[i] = w[i - 16] + s0 + w[i - 7] + s1
            }

            var a = h0; var b = h1; var c = h2; var d = h3
            var e = h4; var f = h5; var g = h6; var hh = h7

            for (i in 0 until 64) {
                val s1 = e.ror(6) xor e.ror(11) xor e.ror(25)
                val ch = (e and f) xor (e.inv() and g)
                val t1 = hh + s1 + ch + K[i] + w[i]
                val s0 = a.ror(2) xor a.ror(13) xor a.ror(22)
                val maj = (a and b) xor (a and c) xor (b and c)
                val t2 = s0 + maj

                hh = g; g = f; f = e; e = d + t1
                d = c; c = b; b = a; a = t1 + t2
            }

            h0 += a; h1 += b; h2 += c; h3 += d
            h4 += e; h5 += f; h6 += g; h7 += hh
            offset += 64
        }

        return buildString {
            for (h in intArrayOf(h0, h1, h2, h3, h4, h5, h6, h7)) {
                append((h.toLong() and 0xffffffffL).toString(16).padStart(8, '0'))
            }
        }
    }
}
