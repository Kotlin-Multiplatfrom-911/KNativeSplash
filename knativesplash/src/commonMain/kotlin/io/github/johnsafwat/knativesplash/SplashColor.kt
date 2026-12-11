package io.github.johnsafwat.knativesplash

/**
 * Cross-platform ARGB color parsed from standard CSS/Android hex notation (`#RGB`, `#RRGGBB`, or
 * `#AARRGGBB`).
 */
public data class SplashColor(
    val alpha: Int,
    val red: Int,
    val green: Int,
    val blue: Int,
) {
    init {
        require(alpha in 0..255) { "alpha must be in 0..255, was $alpha" }
        require(red in 0..255) { "red must be in 0..255, was $red" }
        require(green in 0..255) { "green must be in 0..255, was $green" }
        require(blue in 0..255) { "blue must be in 0..255, was $blue" }
    }

    /** Packed 32-bit ARGB integer representation (`0xAARRGGBB`). */
    public val argb: Int
        get() = (alpha shl 24) or (red shl 16) or (green shl 8) or blue

    public val alphaFloat: Double get() = alpha / 255.0
    public val redFloat: Double get() = red / 255.0
    public val greenFloat: Double get() = green / 255.0
    public val blueFloat: Double get() = blue / 255.0

    public companion object {
        public val WHITE: SplashColor = SplashColor(255, 255, 255, 255)
        public val BLACK: SplashColor = SplashColor(255, 0, 0, 0)

        /**
         * Parses `#RGB`, `#RRGGBB`, or `#AARRGGBB` (leading `#` optional).
         *
         * @throws IllegalArgumentException if [hex] is not a valid hex color.
         */
        public fun parse(hex: String): SplashColor {
            val cleaned = hex.trim().removePrefix("#")
            return when (cleaned.length) {
                3 -> {
                    val r = cleaned.substring(0, 1).repeat(2).toInt(16)
                    val g = cleaned.substring(1, 2).repeat(2).toInt(16)
                    val b = cleaned.substring(2, 3).repeat(2).toInt(16)
                    SplashColor(255, r, g, b)
                }

                6 -> {
                    val r = cleaned.substring(0, 2).toInt(16)
                    val g = cleaned.substring(2, 4).toInt(16)
                    val b = cleaned.substring(4, 6).toInt(16)
                    SplashColor(255, r, g, b)
                }

                8 -> {
                    val a = cleaned.substring(0, 2).toInt(16)
                    val r = cleaned.substring(2, 4).toInt(16)
                    val g = cleaned.substring(4, 6).toInt(16)
                    val b = cleaned.substring(6, 8).toInt(16)
                    SplashColor(a, r, g, b)
                }

                else -> throw IllegalArgumentException(
                    "Invalid hex color '$hex'. Expected #RGB, #RRGGBB, or #AARRGGBB.",
                )
            }
        }

        /** Parses [hex] or returns [fallback] if invalid. */
        public fun parseOrDefault(hex: String?, fallback: SplashColor = WHITE): SplashColor {
            if (hex.isNullOrBlank()) return fallback
            return runCatching { parse(hex) }.getOrDefault(fallback)
        }
    }
}
