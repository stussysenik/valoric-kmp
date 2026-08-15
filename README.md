# valoric-kmp

The **web version of Valoric** — a Kotlin Multiplatform port of the Haxe kernel + UI, targeting web (JS/WASM) and iOS via Compose Multiplatform.

Valoric is one typed document edited three ways — by pointing at it (Figma), by wiring it (Origami), and by describing motion over it (Framer) — with a model proposing edits and the type system disposing of them.

## Prerequisites

- **JDK 17+** (required by Kotlin 2.4.10 + Gradle)
- **Node.js 18+** (for Playwright tests and tooling)

## Commands

### Development (hot reload)

```bash
# Start the webpack dev server — opens at http://localhost:8080
# Hot-reloads on every Kotlin/Compose change.
./gradlew :valoric:jsBrowserDevelopmentRun
```

### Production build

```bash
# Compile to optimized JS bundle
# Output: valoric/build/dist/js/productionExecutable/
#   valoric.js      ← the app
#   valoric.js.map  ← source map
#   index.html      ← entry page (SEO meta, JSON-LD, design tokens)
./gradlew :valoric:jsBrowserDistribution
```

### Serve the production build locally

```bash
# Serve the production bundle via webpack dev server
./gradlew :valoric:jsBrowserProductionRun
```

### Tests

```bash
# Run all tests (JS + iOS)
./gradlew :valoric:allTests

# JS tests only (Node)
./gradlew :valoric:jsNodeTest

# JS tests only (browser/Karma)
./gradlew :valoric:jsBrowserTest
```

## Project Structure

```
valoric/
├── build.gradle.kts          # KMP config: JS + iOS targets, Compose, dependencies
└── src/
    ├── commonMain/            # Shared kernel + UI (compiles to JS and native)
    │   └── kotlin/valoric/
    │       ├── kernel/        # IR ADT, Ledger, Canonical, Scale, Eval
    │       │   ├── ir/Ir.kt
    │       │   ├── ledger/Ledger.kt
    │       │   ├── canonical/Canonical.kt
    │       │   ├── scale/Scale.kt
    │       │   └── project/   # Multi-target projection (IR → JS/CSS/WASM/WebGPU/Metal)
    │       ├── tea/           # TEA architecture (The Elm Architecture)
    │       │   ├── Tea.kt         # Pure update loop
    │       │   ├── ValoricApp.kt  # Initial state + root reducer
    │       │   ├── AppModel.kt    # Immutable root model
    │       │   ├── AppUpdate.kt   # Pure reducer (every intent)
    │       │   ├── Msg.kt         # Intent union
    │       │   ├── DiffEngine.kt  # Document diffing
    │       │   └── PromptCompiler.kt  # Prompt → IR pipeline
    │       └── ui/
    │           ├── shell/     # ValoricShell, ChatPanel, Sidebar, ExportPanel, DiffToolsLedger
    │           ├── workspace/ # Workspace canvas + NodeRenderer
    │           ├── components/ # VButton, VLabel, VChip — design system atoms
    │           └── theme/     # Tokens, ValoricTheme, palettes
    ├── jsMain/                # JS-specific entry point
    │   └── kotlin/valoric/main.kt  # renderComposable host
    └── iosMain/               # iOS-specific entry point
        └── kotlin/valoric/Main.kt  # ComposeUIViewController host
```

## Architecture

- **Kernel** (`kernel/`) — the canonical IR document model, event-sourced Ledger, deterministic Canonical serialization, and a multi-target Projector that emits JS, CSS, WASM, WebGPU, and Metal from one IR source.
- **TEA loop** (`tea/`) — pure `update(model, msg) → model` reducer. Every intent is a `Msg`. Every render is `UI = f(model)`. No business logic in composables.
- **UI** (`ui/`) — Compose for Web (DOM mode) + Compose Material3. Three-system navigation: Studio (chat), Workspace (canvas), Export (target projection).

## Targets

| Target | Status | Output |
|--------|--------|--------|
| **JS** (web runtime) | ✅ active | `valoric.js` via Compose for Web |
| **iOS** (native) | ✅ scaffold | `ComposeUIViewController` |
| **WASM** (portable core) | 🔜 next | Skiko WASM |
| **WebGPU** (visual compute) | 🔜 next | Skiko WebGPU backend |
| **Flutter** (mobile + desktop) | 🔜 planned | IR → Dart projection |
| **SwiftUI** (Apple surfaces) | 🔜 planned | IR → Swift projection |

## Relationship to sibling repos

| Repo | Role |
|------|------|
| [`valoric/`](../valoric) | **Canonical GUI authority** (Haxe). Authors the IR, design system, and generation pipeline. |
| [`valoric-typescript/`](../valoric-typescript) | **Rust kernel + Tauri shell**. The original WASM kernel and desktop seam. |
| **`valoric-kmp`** (this repo) | **Web + iOS seam**. Ports the Haxe kernel to Kotlin, renders with Compose for Web. |

## Current bottleneck

`main.kt` uses `CanvasBasedWindow` (canvas-only, no DOM). The fastest unlock is switching to `renderComposable` (DOM mode) — ~30 LOC that gives real HTML elements, SEO, accessibility, and web standards. The existing composables work in DOM mode with zero changes.

See `CLAUDE.md` for the full development guide.
