package io.github.johnsafwat.knativesplash

/**
 * Configuration for closing the native splash screen.
 *
 * @property animation The exit transition to play when closing. Defaults to [CloseAnimation.FADE].
 * @property durationMillis The animation duration in milliseconds. Ignored when [animation] is
 *   [CloseAnimation.NONE]. Must be non-negative.
 */
public data class CloseOptions(
    val animation: CloseAnimation = CloseAnimation.FADE,
    val durationMillis: Long = DEFAULT_DURATION_MILLIS,
) {
    init {
        require(durationMillis >= 0L) {
            "durationMillis must be non-negative, was $durationMillis"
        }
    }

    /** Effective animation duration, coerced to `0L` when [animation] is [CloseAnimation.NONE]. */
    public val effectiveDurationMillis: Long
        get() = if (animation == CloseAnimation.NONE) 0L else durationMillis

    public companion object {
        public const val DEFAULT_DURATION_MILLIS: Long = 300L
    }
}
