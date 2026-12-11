package io.github.johnsafwat.knativesplash.sample

import io.github.johnsafwat.knativesplash.CloseAnimation
import io.github.johnsafwat.knativesplash.DesktopSplashConfig
import io.github.johnsafwat.knativesplash.KNativeSplash
import io.github.johnsafwat.knativesplash.show
import java.awt.BorderLayout
import java.awt.Dimension
import java.awt.Font
import javax.swing.BorderFactory
import javax.swing.JButton
import javax.swing.JFrame
import javax.swing.JLabel
import javax.swing.JPanel
import javax.swing.SwingConstants
import javax.swing.SwingUtilities
import javax.swing.Timer

/**
 * Minimal Desktop (JVM) showcase demonstrating `KNativeSplash.show()` -> async initialization ->
 * `KNativeSplash.close(animation = CloseAnimation.FADE)`.
 *
 * Run via: `./gradlew :sample:run`
 */
fun main() {
    val config = DesktopSplashConfig(
        width = 460,
        height = 280,
        backgroundColorHex = "#0F172A",
        darkBackgroundColorHex = "#020617",
        cornerRadius = 20,
        imageResourcePath = null,
    )

    KNativeSplash.show(config)

    SwingUtilities.invokeLater {
        val frame = JFrame("KNativeSplash Desktop Sample").apply {
            defaultCloseOperation = JFrame.EXIT_ON_CLOSE
            preferredSize = Dimension(520, 320)
            layout = BorderLayout(16, 16)

            val header = JLabel("KNativeSplash Ready!", SwingConstants.CENTER).apply {
                font = Font(Font.SANS_SERIF, Font.BOLD, 22)
                border = BorderFactory.createEmptyBorder(24, 16, 8, 16)
            }
            add(header, BorderLayout.NORTH)

            val statusLabel = JLabel("Splash state: ${KNativeSplash.state}", SwingConstants.CENTER)
            add(statusLabel, BorderLayout.CENTER)

            val closeButton = JButton("Close Splash (if visible)").apply {
                addActionListener {
                    KNativeSplash.close(CloseAnimation.FADE) {
                        SwingUtilities.invokeLater {
                            statusLabel.text = "Splash state: ${KNativeSplash.state}"
                        }
                    }
                }
            }
            val footer = JPanel().apply {
                border = BorderFactory.createEmptyBorder(0, 16, 20, 16)
                add(closeButton)
            }
            add(footer, BorderLayout.SOUTH)

            pack()
            setLocationRelativeTo(null)
            isVisible = true
        }

        // Simulate 1.2s of startup initialization, then dismiss with a smooth fade
        Timer(1_200) {
            KNativeSplash.close(
                animation = CloseAnimation.FADE,
                durationMillis = 350L,
            ) {
                SwingUtilities.invokeLater {
                    frame.toFront()
                }
            }
        }.apply {
            isRepeats = false
            start()
        }
    }
}
