package valoric.kernel.ledger

import valoric.kernel.canonical.Canonical
import valoric.kernel.canonical.JsonValue
import valoric.kernel.ops.Op
import valoric.kernel.ops.Ops

/**
 * Ledger state derived by replaying ops. `rev` counts the ops applied; `state` is the
 * resulting document. Mirrors Ledger.hx Snapshot.
 */
data class Snapshot(val rev: Int, val state: JsonValue)

/**
 * A named point in the version DAG. `v` is the version's own hash (see [Ledger.vhash]);
 * `parents` are ancestor hashes (a single parent in the linear case); `ops` are the op ids
 * applied in this step. Mirrors Ledger.hx Version, including its canonical JSON shape.
 */
data class Version(
    val v: String,
    val parents: List<String>,
    val ops: List<String>,
) {
    fun toJson(): JsonValue = JsonValue.ofObj(
        "v" to JsonValue.ofStr(v),
        "parents" to JsonValue.JList(parents.map { JsonValue.ofStr(it) }),
        "ops" to JsonValue.JList(ops.map { JsonValue.ofStr(it) }),
    )

    override fun toString(): String = Canonical.serialize(toJson())

    companion object {
        fun fromJson(json: JsonValue): Version {
            val m = json.oval
            val v = m["v"]?.sval ?: ""
            val parents = (m["parents"] as? JsonValue.JList)?.v?.map { it.sval } ?: emptyList()
            val ops = (m["ops"] as? JsonValue.JList)?.v?.map { it.sval } ?: emptyList()
            return Version(v, parents, ops)
        }
    }
}

/** Result of [Ledger.commit]: the hashed version and the new head (its hash). */
data class CommitResult(val version: Version, val head: String)

/**
 * Pure ledger logic — fold ops onto genesis, walk the version DAG to a snapshot, derive a
 * version's name by hashing its canonical bytes with `v` emptied, and commit a new version.
 * Mirrors Ledger.hx. No IO here; the `#if !js` file helpers are intentionally omitted (host
 * layers implement storage per target).
 */
object Ledger {

    /** Apply [ops] in order onto [genesis], returning the resulting [Snapshot]. */
    fun fold(genesis: JsonValue, ops: List<Op>): Snapshot {
        var state = genesis
        for (op in ops) state = Ops.applyOp(state, op)
        return Snapshot(ops.size, state)
    }

    /**
     * Walk the version DAG from [head] following `parents[0]` back to the root, collect each
     * version's ops in topological order, then fold them onto [genesis]. This is how a full
     * document is rebuilt from a stored version log.
     */
    fun state(genesis: JsonValue, versions: List<Version>, allOps: List<Op>, head: String): Snapshot {
        val vMap = versions.associateBy { it.v }
        val opMap = allOps.associateBy { it.id }

        val chain = mutableListOf<String>()
        var current = head
        while (current.isNotEmpty()) {
            chain.add(0, current)
            val version = vMap[current] ?: break
            current = version.parents.firstOrNull() ?: ""
        }

        val opsInOrder = mutableListOf<Op>()
        for (vid in chain) {
            val version = vMap[vid] ?: continue
            for (opId in version.ops) {
                val op = opMap[opId] ?: continue
                opsInOrder.add(op)
            }
        }
        return fold(genesis, opsInOrder)
    }

    /**
     * A version is named by its own hash: canonical bytes of its JSON with `v` emptied.
     * Parents carry their own hashes, so the name covers every version reachable from it
     * (LEDGER-FORMAT.md, Hash Recipe).
     */
    fun vhash(v: Version): String =
        Sha256.hash(Canonical.serialize(Version("", v.parents, v.ops).toJson()))

    /**
     * Commit a new version with [head] as its single parent (empty head => genesis, empty
     * parents list). The name is derived, never chosen.
     */
    fun commit(head: String, ops: List<Op>): CommitResult {
        val parents = if (head.isEmpty()) emptyList() else listOf(head)
        val version = Version("", parents, ops.map { it.id })
        val hashed = version.copy(v = vhash(version))
        return CommitResult(hashed, hashed.v)
    }
}

/**
 * Small pure-Kotlin SHA-256 (no external dependencies) — hex string in, hex string out.
 * Used by [Ledger.vhash] so the hash recipe stays identical across all KMP targets without
 * pulling in a crypto library. Implements FIPS 180-4 on the JVM/JS/Native word machine.
 */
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
        0x90befffa.toInt(), 0xa4506ceb.toInt(), 0xbef9a3f7.toInt(), 0xc67178f2.toInt(),
    )

    fun hash(text: String): String = hashBytes(text.encodeToByteArray())

    private fun hashBytes(msg: ByteArray): String {
        val H = intArrayOf(
            0x6a09e667.toInt(), 0xbb67ae85.toInt(), 0x3c6ef372.toInt(), 0xa54ff53a.toInt(),
            0x510e527f.toInt(), 0x9b05688c.toInt(), 0x1f83d9ab.toInt(), 0x5be0cd19.toInt(),
        )
        val bitLen = msg.size.toLong() * 8L
        // Pad: 0x80, then zero bytes, then the 64-bit big-endian length; total is a multiple of 64.
        val blockCount = ((msg.size + 9 + 63) / 64)
        val data = ByteArray(blockCount * 64)
        msg.copyInto(data)
        data[msg.size] = 0x80.toByte()
        for (i in 0 until 8) {
            data[data.size - 1 - i] = ((bitLen ushr (8 * i)) and 0xFF).toByte()
        }

        val w = IntArray(64)
        for (chunk in data.indices step 64) {
            for (i in 0 until 16) {
                val j = chunk + i * 4
                w[i] = ((data[j].toInt() and 0xFF) shl 24) or
                    ((data[j + 1].toInt() and 0xFF) shl 16) or
                    ((data[j + 2].toInt() and 0xFF) shl 8) or
                    (data[j + 3].toInt() and 0xFF)
            }
            for (i in 16 until 64) {
                val s0 = ror(w[i - 15], 7) xor ror(w[i - 15], 18) xor (w[i - 15] ushr 3)
                val s1 = ror(w[i - 2], 17) xor ror(w[i - 2], 19) xor (w[i - 2] ushr 10)
                w[i] = w[i - 16] + s0 + w[i - 7] + s1
            }

            var a = H[0]; var b = H[1]; var c = H[2]; var d = H[3]
            var e = H[4]; var f = H[5]; var g = H[6]; var h = H[7]

            for (i in 0 until 64) {
                val s1 = ror(e, 6) xor ror(e, 11) xor ror(e, 25)
                val ch = (e and f) xor (e.inv() and g)
                val t1 = h + s1 + ch + K[i] + w[i]
                val s0 = ror(a, 2) xor ror(a, 13) xor ror(a, 22)
                val maj = (a and b) xor (a and c) xor (b and c)
                val t2 = s0 + maj
                h = g; g = f; f = e; e = d + t1
                d = c; c = b; b = a; a = t1 + t2
            }

            H[0] += a; H[1] += b; H[2] += c; H[3] += d
            H[4] += e; H[5] += f; H[6] += g; H[7] += h
        }

        return H.joinToString("") { it.toUInt().toString(16).padStart(8, '0') }
    }

    private fun ror(x: Int, n: Int): Int = (x ushr n) or (x shl (32 - n))
}
