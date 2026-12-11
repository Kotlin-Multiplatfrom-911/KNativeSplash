package io.github.johnsafwat.knativesplash

/**
 * Platform-specific splash screen controller bridge.
 */
internal interface PlatformSplashDriver {
    /**
     * Requests that the native splash screen remain visible until [close] is called.
     */
    fun preserve()

    /**
     * Dismisses the native splash screen with [options] and invokes [onFinished] once the exit
     * animation completes (or immediately if no splash is active).
     */
    fun close(options: CloseOptions, onFinished: () -> Unit)
}

internal expect fun createPlatformSplashDriver(): PlatformSplashDriver
