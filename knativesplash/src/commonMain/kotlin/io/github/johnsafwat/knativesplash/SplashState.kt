package io.github.johnsafwat.knativesplash

/**
 * Lifecycle state of the native splash screen managed by [KNativeSplash].
 */
public enum class SplashState {
    /** No splash screen has been attached or preserved yet. */
    INITIAL,

    /** The native splash screen is currently preserved/visible on screen. */
    VISIBLE,

    /** The native splash screen exit animation is currently in progress. */
    CLOSING,

    /** The native splash screen has been dismissed. Subsequent `close()` calls are safe no-ops. */
    CLOSED,
}
