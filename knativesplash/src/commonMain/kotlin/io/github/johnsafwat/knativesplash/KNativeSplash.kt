package io.github.johnsafwat.knativesplash

/**
 * Cross-platform controller for native startup splash screens on Android, iOS, Desktop (JVM), and
 * Web (JS/Wasm).
 *
 * Typical usage:
 * 1. Perform platform-specific attachment at startup (`KNativeSplash.install(activity)` on Android,
 *    `KNativeSplash.install(window)` on iOS, `KNativeSplash.show()` on Desktop, or automatic DOM
 *    attachment on Web).
 * 2. Optionally call [preserve] to keep the native splash visible while async initialization runs.
 * 3. Call [close] once the first frame or startup work is ready:
 *    ```kotlin
 *    KNativeSplash.close(animation = CloseAnimation.FADE)
 *    ```
 *
 * Calling [close] multiple times is completely safe and idempotent.
 */
public object KNativeSplash {
    internal var driver: PlatformSplashDriver = createPlatformSplashDriver()
        private set

    private var _state: SplashState = SplashState.INITIAL
    private val pendingClosedListeners: MutableList<() -> Unit> = mutableListOf()

    /** Current lifecycle state of the native splash screen. */
    public val state: SplashState
        get() = _state

    /** Returns `true` while the native splash screen is being preserved/shown. */
    public val isVisible: Boolean
        get() = _state == SplashState.VISIBLE

    /**
     * Keeps the native splash screen visible until [close] is called.
     *
     * Safe to call multiple times; if the splash screen has already been closed or is currently
     * closing, this call is a no-op.
     */
    public fun preserve() {
        if (_state == SplashState.CLOSING || _state == SplashState.CLOSED) return
        _state = SplashState.VISIBLE
        driver.preserve()
    }

    /**
     * Dismisses the native splash screen using the specified [animation] and [durationMillis].
     *
     * Safe to call multiple times:
     * - If the splash screen is already [SplashState.CLOSED], [onClosed] is invoked immediately.
     * - If an exit animation is already in progress ([SplashState.CLOSING]), [onClosed] is queued
     *   and invoked once the active animation finishes.
     */
    public fun close(
        animation: CloseAnimation = CloseAnimation.FADE,
        durationMillis: Long = CloseOptions.DEFAULT_DURATION_MILLIS,
        onClosed: (() -> Unit)? = null,
    ) {
        close(
            options = CloseOptions(animation = animation, durationMillis = durationMillis),
            onClosed = onClosed,
        )
    }

    /**
     * Dismisses the native splash screen using the given [options].
     *
     * See [close] for idempotency guarantees.
     */
    public fun close(
        options: CloseOptions,
        onClosed: (() -> Unit)? = null,
    ) {
        when (_state) {
            SplashState.CLOSED -> {
                onClosed?.invoke()
                return
            }

            SplashState.CLOSING -> {
                if (onClosed != null) {
                    pendingClosedListeners += onClosed
                }
                return
            }

            SplashState.INITIAL,
            SplashState.VISIBLE,
            -> {
                _state = SplashState.CLOSING
                if (onClosed != null) {
                    pendingClosedListeners += onClosed
                }
                driver.close(options) {
                    markClosed()
                }
            }
        }
    }

    /**
     * Registers a callback to be invoked once the native splash screen has finished closing.
     * If it is already closed, [listener] is invoked immediately.
     */
    public fun addOnClosedListener(listener: () -> Unit) {
        if (_state == SplashState.CLOSED) {
            listener()
        } else {
            pendingClosedListeners += listener
        }
    }

    internal fun markVisible() {
        if (_state == SplashState.INITIAL) {
            _state = SplashState.VISIBLE
        }
    }

    internal fun markClosed() {
        _state = SplashState.CLOSED
        val listeners = pendingClosedListeners.toList()
        pendingClosedListeners.clear()
        listeners.forEach { it() }
    }

    internal fun setDriverForTesting(testDriver: PlatformSplashDriver) {
        driver = testDriver
        _state = SplashState.INITIAL
        pendingClosedListeners.clear()
    }

    internal fun resetForTesting() {
        driver = createPlatformSplashDriver()
        _state = SplashState.INITIAL
        pendingClosedListeners.clear()
    }
}
