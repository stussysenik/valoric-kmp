package valoric.tea

/**
 * Platform factory for [ProjectStorage]. Each target provides its own
 * implementation via `expect/actual`:
 *
 *   - JS     → [LocalStorageProjectStorage] (localStorage-backed)
 *   - iOS    → [IosProjectStorage] (no-op stub)
 */
expect fun createProjectStorage(): ProjectStorage
