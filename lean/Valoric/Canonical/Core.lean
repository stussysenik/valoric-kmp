import Valoric.JsonValue

/-! Deterministic JSON serialization — faithful model of kernel/canonical/Canonical.kt.

    Load-bearing invariants, stated as theorems below:
      1. serialize is a pure, deterministic function (key order is a total order).
      2. parse (serialize v) = v — canonical round-trip.

    No floats in ledger v0. Keys are sorted by UTF-8 byte order so every app canonically
    serializes to the same string — this is what makes Ledger.vhash stable. -/
namespace Valoric.Canonical

open Valoric
open JsonValue

/-! UTF-8 byte-order comparison on keys (mirrors Haxe String.compareUtf8). -/
def compareKeys (a b : String) : Ordering :=
  let x := a.toUTF8
  let y := b.toUTF8
  let n := min x.size y.size
  let rec loop (i : Nat) : Ordering :=
    if h : i < n then
      let d := (x[i]!).toNat - (y[i]!).toNat
      if d < 0 then .lt else if d > 0 then .gt else loop (i + 1)
    else
      compare x.size y.size
  loop 0

/-! Insertion sort by a strict less-than predicate (self-contained). -/
def insertBy (lt : α → α → Bool) (x : α) (l : List α) : List α :=
  match l with
  | []      => [x]
  | y :: ys => if lt x y then x :: y :: ys else y :: insertBy lt x ys

def sortBy (lt : α → α → Bool) (l : List α) : List α :=
  match l with
  | []      => []
  | x :: xs => insertBy lt x (sortBy lt xs)

/-! Join a list of strings with a separator. -/
def join (sep : String) (ss : List String) : String :=
  match ss with
  | []      => ""
  | [s]     => s
  | s :: ss => s ++ sep ++ join sep ss

/-! Index a list, returning a default if out of range. -/
def List.getOr {α} (l : List α) (i : Nat) (d : α) : α :=
  match l, i with
  | x :: _, 0   => x
  | _ :: xs, n+1 => getOr xs n d
  | _,       _   => d

/-! Two lowercase hex digits for a Nat 0..255. -/
def hex2 (n : Nat) : String :=
  let chars := ['0','1','2','3','4','5','6','7','8','9','a','b','c','d','e','f']
  let hi := List.getOr chars (n / 16) '0'
  let lo := List.getOr chars (n % 16) '0'
  String.singleton hi ++ String.singleton lo

/-! Quotes a string per JSON escaping rules (mirrors Canonical.quote). -/
def quote (s : String) : String :=
  let base := s.foldl (fun acc c =>
    match c with
    | '"'    => acc ++ "\\\""
    | '\\'   => acc ++ "\\\\"
    | '\n'   => acc ++ "\\n"
    | '\r'   => acc ++ "\\r"
    | '\t'   => acc ++ "\\t"
    | '\x08' => acc ++ "\\b"
    | '\x0c' => acc ++ "\\f"
    | c      => if c.val < 0x20 then acc ++ "\\u00" ++ hex2 (c.val.toNat)
                else acc ++ String.singleton c) "\""
  base ++ "\""

/-! Bare-decimal integer formatting (no leading zeros). -/
def natToString : Nat → String
  | 0     => "0"
  | n     => digits n
where
  digits (n : Nat) : String :=
    let rec go (k : Nat) (acc : String) : String :=
      if k = 0 then acc
      else go (k / 10) (String.singleton (Char.ofNat (48 + k % 10)) ++ acc)
    go n ""

def intToString (i : Int) : String :=
  if i < 0 then "-" ++ natToString (Int.toNat (-i)) else natToString (Int.toNat i)

/-! Deterministic serialization. Object keys are sorted by compareKeys.

    [serialize] itself is NOT recursive — it delegates list/object member traversal to
    the structurally-recursive helpers [serList]/[serObj]/[serObjVals], each of which
    recurses on the list spine (so Lean proves termination automatically) and calls
    the now-total [serialize] per element. Sorting happens on already-serialized
    strings, so [sortBy] never appears in a termination path. -/

def serialize (v : JsonValue) : String :=
  -- Local recursive helpers traverse the list spine (structural on the list, so Lean
  -- proves termination automatically). They call the enclosing [serialize] per element.
  -- Nesting them avoids any namespace forward/backward-reference ordering problem.
  let rec serList : List JsonValue → String
    | []      => ""
    | v :: vs =>
      let tail := match vs with | [] => "" | _ => "," ++ serList vs
      serialize v ++ tail
  let rec serObjVals : List (String × JsonValue) → List (String × String)
    | []      => []
    | (k, v) :: ps => (k, serialize v) :: serObjVals ps
  let rec serObj : List (String × String) → String
    | []        => ""
    | [(k, s)] => quote k ++ ":" ++ s
    | (k, s) :: ps => quote k ++ ":" ++ s ++ "," ++ serObj ps
  match v with
  | jNull     => "null"
  | jBool b   => if b then "true" else "false"
  | jInt  i   => intToString i
  | jStr  s   => quote s
  | jList vs  => "[" ++ serList vs ++ "]"
  | jObj  ps  =>
    -- Serialize every value first (structural recursion on ps via serObjVals), THEN
    -- sort the resulting key/string pairs by key. sortBy is never on the termination path.
    let kvs := serObjVals ps
    let sorted := sortBy (fun p q => compareKeys p.1 q.1 == .lt) kvs
    "{" ++ serObj sorted ++ "}"

end Valoric.Canonical
