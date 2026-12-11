package io.github.johnsafwat.knativesplash

/**
 * Exit transition animation used when dismissing the native splash screen via [KNativeSplash.close].
 */
public enum class CloseAnimation {
    /** Dismisses the native splash screen immediately with no animation. */
    NONE,

    /** Smoothly fades out the native splash screen opacity to zero. */
    FADE,

    /** Slides the native splash screen upward while fading out. */
    SLIDE_UP,

    /** Slides the native splash screen downward while fading out. */
    SLIDE_DOWN,

    /** Scales the native splash screen outward slightly while fading out. */
    SCALE_OUT,
}
