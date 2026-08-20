# Session

## Intent

Build the Valoric projection pipeline: a multi-target engine that compiles a canonical IR document into real, runnable source (Lit components, nanostores, CSS, vanilla web components, JSON, WebGPU, Metal, WASM) plus an Export surface in the shell to pick target combos and inspect the generated files.

## Changes

- **kernel/project/Targets.kt** — target enum (LIT/NANOSTORE/JS/CSS/JSON/WASM/WEBGPU/METAL) + preset combos (web/web-lite/shader/core/all).
- **kernel/project/Projector.kt** — the engine. Walks IR once into a resolved element model (cells via Eval), then pure per-target emitters. Deterministic.
- **commonTest/.../ProjectorTest.kt** — 8 tests: all-targets, lit/vanilla/nanostore/css/json emitters, determinism, slugging. **All pass.**
- **tea/AppModel.kt** — added `ExportModel` (combo/targets/files/activePath) + `Section.Export`.
- **tea/Msg.kt / tea/AppUpdate.kt** — export intents (SetCombo, ToggleTarget, RunExport, PreviewFile) wired pure through the reducer.
- **ui/shell/ExportPanel.kt** — combo picker, target toggles grouped by seam, file tree + monospace preview pane.
- **ui/shell/ValoricShell.kt** — routes Section.Export → ExportPanel.
- **iosMain/Main.kt** — fixed: hosts `ValoricTEA()` (was calling the TeaApp object).
- **build.gradle.kts** — added `nodejs { testTask { useMocha() } }` so jsNodeTest runs without ChromeHeadless.

## Verification

- `./gradlew :valoric:compileKotlinJs` — SUCCESS.
- `./gradlew :valoric:jsNodeTest` — SUCCESS (15 tests, 0 failures across IrEval/Canonical/Projector).
- `./gradlew :valoric:jsBrowserDistribution` — SUCCESS; valoric.js + skiko.wasm + index.html in `valoric/build/dist/js/productionExecutable/`.

## State

GUI + kernel + TEA shell were already complete. This session added the **delivery seam**: IR now projects to 8 targets, reachable from a new Export tab. The projection is pure and unit-tested; the UI is wired through the existing TEA loop.

## Next

- Wire the TargetRail in ChatPanel to deep-link into Export with a chosen combo (currently cosmetic).
- DOM rendering: switch jsMain `main.kt` from CanvasBasedWindow to `renderComposable` for SEO/accessibility (the CLAUDE.md-named highest-leverage change).
- SSR entry (Ktor) for server-rendered HTML + meta/JSON-LD.
