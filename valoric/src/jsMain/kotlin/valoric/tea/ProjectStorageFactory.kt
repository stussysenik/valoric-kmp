package valoric.tea

/**
 * JS factory — returns a localStorage-backed [ProjectStorage].
 */
actual fun createProjectStorage(): ProjectStorage = LocalStorageProjectStorage()
