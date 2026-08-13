import Lake
open Lake DSL

package «valoric-lean» {
  -- Lean4 formal specification of the Valoric kernel.
  -- Proves the load-bearing invariants the Kotlin kernel implements:
  --   canonical JSON round-trip + deterministic serialization,
  --   ops invertibility (apply then invert is identity),
  --   ledger hash recipe stability.
  -- Pure Lean4 core — no mathlib, so `lake build` is fast.
}

lean_lib «Valoric» {
  -- root library. The `Valoric.lean` file is the default root module; it imports the
  -- three spec modules below it.
}
