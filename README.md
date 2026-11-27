# valoric-kmp

Kotlin Multiplatform carries the Valoric IR kernel into a browser and an iOS host.

**Reviewed 2026-11-27** · 2026-08-13 → 2026-08-20 · 12 commits

- **What it is** — Shared kernel, TEA reducer, Compose UI, and separate JS and iOS entry points
- **Focus** — Projects one document to web and mobile without a second domain model
- **Learning outcome** — Hot-reload a Compose workspace, run JS tests, and ship an optimized bundle
- **Innovation** — A pure `update(model, msg)` reducer keeps every intent out of composables
- **Build** — 7 days, 12 commits

## Screenshots / evidence

No captured visual surface — the canvas shell was never screenshotted in this repository

## Run

```bash
./gradlew :valoric:jsBrowserDevelopmentRun
./gradlew :valoric:jsBrowserDistribution
./gradlew :valoric:jsBrowserProductionRun
./gradlew :valoric:allTests
./gradlew :valoric:jsNodeTest
./gradlew :valoric:jsBrowserTest
```

## Details

- `CanvasBasedWindow` is the named bottleneck; DOM rendering is the planned route to real HTML and SEO
- A Lean 4 file pins canonical JSON serialization and parsing before the Kotlin port
