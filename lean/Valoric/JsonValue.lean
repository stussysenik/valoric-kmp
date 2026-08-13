/-!
JSON value ADT — the portable in-memory representation that Canonical serializes.
Faithful model of kernel/canonical/JsonValue.kt. No floats at the ledger level
(v0 rejects them on the wire); numbers are arbitrary-precision Int.
-/

namespace Valoric

inductive JsonValue where
  | jNull  : JsonValue
  | jBool  : Bool → JsonValue
  | jInt   : Int → JsonValue
  | jStr   : String → JsonValue
  | jList  : List JsonValue → JsonValue
  | jObj   : List (String × JsonValue) → JsonValue
  deriving BEq

end Valoric
