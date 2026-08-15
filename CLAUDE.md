# CLAUDE.md — valoric-kmp law

This project is the **web version of Valoric**. It is a Kotlin Multiplatform port of the Haxe kernel + UI, targeting web (JS/WASM), iOS, and desktop via Compose Multiplatform.

## 1. The Product

Valoric is one typed document edited three ways — by pointing at it, by wiring it, and by describing motion over it. This project renders those documents in a browser with:

- **Good SEO** — server-rendered HTML, meta tags, JSON-LD structured data
- **WebGPU** — Skiko's WebGPU backend for the motion/graphics layer
- **WASM** — Skiko compiles to WASM (`skiko.wasm`)
- **DOM** — Compose for Web DOM mode for content (SEO-friendly)
- **GUI + kernel** — full Kotlin port of the Haxe kernel + Compose UI

## 2. What exists

| Component | Location | State |
|-----------|----------|-------|
| **Kernel** | `kernel/ir/Ir.kt`, `kernel/ledger/Ledger.kt`, `kernel/canonical/Canonical.kt`, `kernel/ops/Ops.kt`, `kernel/eval/Eval.kt`, `kernel/scale/Scale.kt` | Complete Kotlin port of the Haxe kernel |
| **UI** | `ui/workspace/Workspace.kt`, `ui/workspace/NodeRenderer.kt`, `ui/components/Components.kt` | Compose composables, IR-mapped (`UI = f(theme, document)`) |
| **Theme** | `ui/theme/Tokens.kt`, `ui/theme/ValoricTheme.kt` | Full design token system (12 colors, spacing, typography) |
| **Sample** | `sample/SampleApp.kt` | Builds a real IR document (hero, price, list, checkout) |
| **Entry** | `jsMain/kotlin/valoric/main.kt` | Uses `CanvasBasedWindow` — **needs to switch to DOM** |
| **Build** | `build.gradle.kts` | JS + iOS targets, Skiko, `skiko.wasm` in output |

## 3. The web strategy

The current `main.kt` uses `CanvasBasedWindow` (canvas-only, no DOM, no SEO). The fastest path:

1. **Switch to DOM rendering** (~30 LOC) — change `main.kt` to use `renderComposable` (Compose for Web DOM mode). Existing composables work in DOM mode with zero changes. Real HTML → SEO.
2. **Add SSR** (~100 LOC) — Ktor server entry point, render IR → HTML string, add meta tags + JSON-LD.
3. **WebGPU canvas** (~150 LOC) — embed `<canvas>` in DOM, use Skiko's WebGPU context for motion/graphics. DOM = SEO, WebGPU = GPU effects.
4. **WASM** — already there (`skiko.wasm`). Add `wasmJs` target later for the kernel if needed.

## 4. Real inference — the session law

**The session's job is to find the exact logical relationship the user's intention names — not to explore broadly, not to map the whole tree, not to "understand the codebase."**

The NLP intention is the loss function: every read, every grep, every turn is a hypothesis about the shortest path from the question to its answer. A session that reads 600 lines to answer a question a 20-line grep could have settled has burned the user's budget, not been thorough. Size the read to the question, not the question to the read.

### Concrete rules (law, not advice)

- **Read in slices, never whole files.** Use `Read` with `offset`/`limit`. Locate the region (grep), then read ~40 lines around it. If you need the whole file's shape, delegate to a sub-agent and take its summary.
- **Grep first, read once.** After two greps for an identifier, read the top result in a slice. Do not keep grepping, and never re-read the same file in full.
- **Filter every command output.** Pipe through `tail`, `head`, or `grep -E` before it hits context. A 200-line log becomes 8 lines of pass/fail.
- **Verify cheap first, cumulative last.** Run the ONE test for the file you touched before the full suite.
- **One intention, one file read per turn.** One targeted read, one small edit, one cheap verification — then commit or stop.
- **The 150k gut-check.** If you notice you've been reading full files or accumulating logs, STOP. Commit the verified work right now. A committed small slice beats a compacted giant one.

## 5. Session budget — 150k max

150k is the working target, 200k the hard ceiling. Beyond it the session becomes unrecoverable: compaction loses the thread, the handoff cost exceeds the work landed.

- **Optimize L = (tokens × attempts) / units_landed_green.** Fewer attempts first (read the spec), then fewer tokens (grep narrowly, tail output), then larger correct units.
- **Land at a checkbox, never mid-edit.** A unit ends with boxes checked, NOTES.md handoff written, state.json updated, one session.log line.
- **The handoff is the deliverable when the wall is near.** At ~70% of the ceiling (~140k), stop opening new files: finish the proof you have, write the records, name the next task by number.

## 6. Build & verify

```bash
# Build the JS target
./gradlew :valoric:jsBrowserDistribution

# Build output location
valoric/build/dist/js/productionExecutable/
#   valoric.js      ← the app
#   skiko.wasm      ← Skiko rendering engine (WebGPU backend)
#   index.html      ← entry page

# Run tests
./gradlew :valoric:allTests
```

## 7. Key relationships

- **Haxe is the canonical GUI direction** (per VISION-LOCK). This KMP project is the web seam — it ports the Haxe kernel to Kotlin and renders with Compose for Web.
- **The IR is the source of truth.** `kernel/ir/Ir.kt` is a faithful port of `kernel/ir/Ir.hx`. Documents are serialized IR JSON. The `NodeRenderer` maps every `NodeKind` to a Compose composable.
- **Skiko is the rendering engine.** It has a WebGPU backend. The `skiko.wasm` in the build output is Skiko compiled to WASM.
- **Compose for Web has two modes:** `CanvasBasedWindow` (canvas-only, current) and `renderComposable` (DOM mode, target). DOM mode gives real HTML elements for SEO.

## 8. The current bottleneck

**`main.kt` uses `CanvasBasedWindow`** — this renders to a canvas, not the DOM. No SEO, no accessibility, no crawlable content. Switching to `renderComposable` is the single highest-leverage change (~30 LOC) because it unlocks SEO, accessibility, and web standards — with zero changes to the existing Compose composables.
