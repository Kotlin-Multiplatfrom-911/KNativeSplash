package io.github.johnsafwat.knativesplash.gradle

import java.awt.Color
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.roundToInt

internal data class ArgbColor(
    val alpha: Int,
    val red: Int,
    val green: Int,
    val blue: Int,
) {
    val cssHex: String
        get() = if (alpha == 255) {
            "#%02X%02X%02X".format(red, green, blue)
        } else {
            "#%02X%02X%02X%02X".format(red, green, blue, alpha)
        }

    val androidXmlHex: String
        get() = if (alpha == 255) {
            "#%02X%02X%02X".format(red, green, blue)
        } else {
            "#%02X%02X%02X%02X".format(alpha, red, green, blue)
        }

    val iosRed: String get() = "%.4f".format(red / 255.0)
    val iosGreen: String get() = "%.4f".format(green / 255.0)
    val iosBlue: String get() = "%.4f".format(blue / 255.0)
    val iosAlpha: String get() = "%.4f".format(alpha / 255.0)

    companion object {
        fun parse(hex: String): ArgbColor {
            val cleaned = hex.trim().removePrefix("#")
            return when (cleaned.length) {
                3 -> ArgbColor(
                    alpha = 255,
                    red = cleaned.substring(0, 1).repeat(2).toInt(16),
                    green = cleaned.substring(1, 2).repeat(2).toInt(16),
                    blue = cleaned.substring(2, 3).repeat(2).toInt(16),
                )

                6 -> ArgbColor(
                    alpha = 255,
                    red = cleaned.substring(0, 2).toInt(16),
                    green = cleaned.substring(2, 4).toInt(16),
                    blue = cleaned.substring(4, 6).toInt(16),
                )

                8 -> ArgbColor(
                    alpha = cleaned.substring(0, 2).toInt(16),
                    red = cleaned.substring(2, 4).toInt(16),
                    green = cleaned.substring(4, 6).toInt(16),
                    blue = cleaned.substring(6, 8).toInt(16),
                )

                else -> throw IllegalArgumentException(
                    "Invalid hex color '$hex'. Expected #RGB, #RRGGBB, or #AARRGGBB.",
                )
            }
        }
    }
}

internal object ImageScaler {
    /**
     * Scales [source] proportionally to fit inside [maxWidth] x [maxHeight] with optional padding
     * inside a fixed [canvasSize] square (used for Android 12 circular icon safe-zone masking).
     */
    fun writeScaledPng(
        source: BufferedImage,
        targetFile: File,
        maxWidth: Int,
        maxHeight: Int,
        canvasSize: Int? = null,
    ) {
        val scale = minOf(
            maxWidth.toDouble() / source.width.toDouble(),
            maxHeight.toDouble() / source.height.toDouble(),
        )
        val drawW = (source.width * scale).roundToInt().coerceAtLeast(1)
        val drawH = (source.height * scale).roundToInt().coerceAtLeast(1)

        val outW = canvasSize ?: drawW
        val outH = canvasSize ?: drawH
        val offsetX = (outW - drawW) / 2
        val offsetY = (outH - drawH) / 2

        val output = BufferedImage(outW, outH, BufferedImage.TYPE_INT_ARGB)
        val g2: Graphics2D = output.createGraphics()
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
            g2.background = Color(0, 0, 0, 0)
            g2.clearRect(0, 0, outW, outH)
            g2.drawImage(source, offsetX, offsetY, drawW, drawH, null)
        } finally {
            g2.dispose()
        }

        targetFile.parentFile?.mkdirs()
        ImageIO.write(output, "png", targetFile)
    }
}

internal object XmlEscaper {
    fun escape(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
