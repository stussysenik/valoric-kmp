package valoric.tea

/**
 * iOS factory — returns a no-op [ProjectStorage].
 */
actual fun createProjectStorage(): ProjectStorage = IosProjectStorage()
