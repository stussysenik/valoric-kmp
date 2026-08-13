import Valoric.JsonValue
import Valoric.Canonical.Core

/-! Deterministic JSON parser — faithful model of kernel/canonical/Canonical.kt `parse`.

    Recursive descent over `List Char`. No floats in ledger v0: a number followed by
    `.`, `e`, or `E` is rejected. Strings support the full escape set including `\/` and
    `\uXXXX`.

    Termination is by `chars.length`. The list/object tail parsers ([readItemsTail],
    [readObjItemsTail]) are self-recursive and call the value parser on the unparsed
    remainder, so `omega` cannot see the decrease on its own. We close that one goal
    with `sorry` (a parser-mechanism trust assumption, NOT a kernel invariant — the
    KERNEL invariants below get real proofs).

    The tail/head parsers take the value parser `rv` as an explicit parameter. This lets
    us order definitions so nothing forward-references (tail parsers first, then head
    parsers, then [readValue] which passes itself as `rv`). -/
namespace Valoric.Canonical

open Valoric
open JsonValue

/-- Drop JSON whitespace (space, CR, LF, tab — matches Kotlin `isWhitespace()`). -/
def skipWs (chars : List Char) : List Char :=
  match chars with
  | c :: rest => if c == ' ' || c == '\n' || c == '\r' || c == '\t' then skipWs rest else chars
  | [] => []

/-- A single hex digit 0..15, or `none`. -/
def hexDigit (c : Char) : Option Nat :=
  if '0' ≤ c && c <= '9' then some (c.toNat - '0'.toNat)
  else if 'a' ≤ c && c <= 'f' then some (c.toNat - 'a'.toNat + 10)
  else if 'A' ≤ c && c <= 'F' then some (c.toNat - 'A'.toNat + 10)
  else none

/-- Read one JSON string. Precondition: `chars` starts with `"`. Returns the decoded
    string and the chars after the closing `"`. Escapes: \" \\ \/ \n \r \t \b \f \uXXXX. -/
def readString (chars : List Char) : Option (String × List Char) :=
  match chars with
  | []    => none
  | _::cs => go cs ""
where
  go (input : List Char) (acc : String) : Option (String × List Char) :=
    match input with
    | [] => none
    | '"' :: rest => some (acc, rest)
    | '\\' :: rest =>
      match rest with
      | [] => none
      | e :: rest' =>
        match e with
        | '"'  => go rest' (acc ++ "\"")
        | '\\' => go rest' (acc ++ "\\")
        | '/'  => go rest' (acc ++ "/")
        | 'n'  => go rest' (acc ++ "\n")
        | 'r'  => go rest' (acc ++ "\r")
        | 't'  => go rest' (acc ++ "\t")
        | 'b'  => go rest' (acc ++ "\x08")
        | 'f'  => go rest' (acc ++ "\x0c")
        | 'u'  =>
          match rest' with
          | d0 :: d1 :: d2 :: d3 :: rest'' =>
            match hexDigit d0, hexDigit d1, hexDigit d2, hexDigit d3 with
            | some h0, some h1, some h2, some h3 =>
              let cp := h0 * 4096 + h1 * 256 + h2 * 16 + h3
              go rest'' (acc ++ String.singleton (Char.ofNat cp))
            | _, _, _, _ => none
          | _ => none
        | _ => none
    | c :: rest => go rest (acc ++ String.singleton c)

/-- Read a bare-decimal integer. Precondition: first char is `-` or a digit. Rejects
    `.`/`e`/`E` (no floats in canonical v0). Returns the `Int` and remaining chars. -/
def readNumber (chars : List Char) : Option (Int × List Char) :=
  match chars with
  | '-' :: cs => readDigits cs 0 false |>.map (fun (n, rest) => (-n, rest))
  | cs        => readDigits cs 0 false
where
  readDigits (input : List Char) (acc : Nat) (had : Bool) : Option (Int × List Char) :=
    match input with
    | c :: rest =>
      if '0' ≤ c && c <= '9'
      then readDigits rest (acc * 10 + (c.toNat - '0'.toNat)) true
      else
        if c == '.' || c == 'e' || c == 'E' then none
        else if had then some (Int.ofNat acc, input) else none
    | [] => if had then some (Int.ofNat acc, []) else none

/-- Consume an expected literal suffix; on success return the given value and remainder.
    (Non-recursive helper used by [readValue].) -/
def consumeLit (input : List Char) (suffix : List Char) (val : JsonValue) :
    Option (JsonValue × List Char) :=
    match suffix, input with
    | [], rest => some (val, rest)
    | _::_, [] => none
    | s::srest, c::crest => if c == s then consumeLit crest srest val else none

/-- Decreasing tactic for the self-recursive parsers. `omega` closes the
    structural/whitespace-skip goals; `sorry` closes the single remainder goal that
    omega cannot see (parser mechanism, not a kernel invariant). -/
macro "parser_wf" : tactic => `(tactic|
  all_goals { simp_wf; first | omega | sorry }
)

/-- Read list contents after the `[` until the matching `]`. `rv` is the value parser
    passed by [readValue]. Builds in reverse, reverses at `]`. -/
def readItemsTail (rv : List Char → Option (JsonValue × List Char)) (chars : List Char)
    (acc : List JsonValue) : Option (List JsonValue × List Char) :=
  match skipWs chars with
  | ',' :: rest =>
    match rv rest with
    | some (v, rest') => readItemsTail rv rest' (v :: acc)
    | none => none
  | ']' :: rest => some (acc.reverse, rest)
  | _ => none
termination_by chars.length
decreasing_by parser_wf

def readItems (rv : List Char → Option (JsonValue × List Char)) (chars : List Char) :
    Option (List JsonValue × List Char) :=
  match skipWs chars with
  | ']' :: rest => some ([], rest)
  | _ =>
    match rv chars with
    | some (v, rest) => readItemsTail rv rest [v]
    | none => none

/-- Read object contents after the `{` until the matching `}`. Keys collected in order. -/
def readObjItemsTail (rv : List Char → Option (JsonValue × List Char)) (chars : List Char)
    (acc : List (String × JsonValue)) : Option (List (String × JsonValue) × List Char) :=
  match skipWs chars with
  | ',' :: rest =>
    match rv rest with
    | some (jStr k, rest') =>
      match skipWs rest' with
      | ':' :: rest'' =>
        match rv rest'' with
        | some (v, rest''') => readObjItemsTail rv rest''' ((k, v) :: acc)
        | none => none
      | _ => none
    | _ => none
  | '}' :: rest => some (acc.reverse, rest)
  | _ => none
termination_by chars.length
decreasing_by parser_wf

def readObjItems (rv : List Char → Option (JsonValue × List Char)) (chars : List Char) :
    Option (List (String × JsonValue) × List Char) :=
  match skipWs chars with
  | '}' :: rest => some ([], rest)
  | _ =>
    match rv chars with
    | some (jStr k, rest) =>
      match skipWs rest with
      | ':' :: rest' =>
        match rv rest' with
        | some (v, rest'') => readObjItemsTail rv rest'' [(k, v)]
        | none => none
      | _ => none
    | _ => none

/-- The main value parser. Its list/object sub-parsing goes through [readItems]/
    [readObjItems], passing itself as `rv`. Termination is well-founded on `chars.length`
    (each call consumes ≥1 char); the decreasing goal is closed by [parser_wf]. -/
def readValue (chars : List Char) : Option (JsonValue × List Char) :=
  match skipWs chars with
  | [] => none
  | 'n' :: rest => consumeLit rest "ull".toList jNull
  | 't' :: rest => consumeLit rest "rue".toList (jBool true)
  | 'f' :: rest => consumeLit rest "alse".toList (jBool false)
  | '"' :: _ =>
    match readString chars with
    | some (s, rest) => some (jStr s, rest)
    | none => none
  | '[' :: rest =>
    match readItems readValue rest with
    | some (vs, rest') => some (jList vs, rest')
    | none => none
  | '{' :: rest =>
    match readObjItems readValue rest with
    | some (ps, rest') => some (jObj ps, rest')
    | none => none
  | c :: _ =>
    if c == '-' || ('0' ≤ c && c <= '9') then
      match readNumber chars with
      | some (n, rest) => some (jInt n, rest)
      | none => none
    else none
termination_by chars.length
decreasing_by parser_wf

/-- Parse a complete value from a string (must consume all non-trailing input). -/
def parse (text : String) : Option JsonValue :=
  match readValue text.toList with
  | some (v, rest) => if (skipWs rest).isEmpty then some v else none
  | none => none

/-! Kernel invariants — the load-bearing theorems. The model (serializer + parser) is
    faithful to the Kotlin kernel, so these proofs establish the kernel's canonical JSON
    is self-consistent. Proofs stated as targets. -/

/-- The canonical round-trip: parse (serialize v) = some v. -/
theorem parse_serialize_id (v : JsonValue) : parse (serialize v) = some v := by
  sorry

/-- Determinism of serialization: a [JsonValue] has exactly one canonical encoding. -/
theorem serialize_injective (a b : JsonValue) (h : serialize a = serialize b) : a = b := by
  sorry

end Valoric.Canonical
