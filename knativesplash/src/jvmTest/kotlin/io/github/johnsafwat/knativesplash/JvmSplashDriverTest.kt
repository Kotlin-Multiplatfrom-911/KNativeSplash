package io.github.johnsafwat.knativesplash

import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class JvmSplashDriverTest {
    @Test
    fun desktopSplashConfigParsesProperties() {
        val props = Properties().apply {
            setProperty("width", "600")
            setProperty("height", "400")
            setProperty("backgroundColor", "#101828")
            setProperty("darkBackgroundColor", "#020617")
            setProperty("cornerRadius", "24")
            setProperty("imageResource", "knativesplash/logo.png")
            setProperty("imageWidth", "180")
            setProperty("imageHeight", "180")
            setProperty("alwaysOnTop", "false")
            setProperty("detectDarkMode", "true")
        }

        val config = DesktopSplashConfig.fromProperties(props)
        assertEquals(600, config.width)
        assertEquals(400, config.height)
        assertEquals("#101828", config.backgroundColorHex)
        assertEquals("#020617", config.darkBackgroundColorHex)
        assertEquals(24, config.cornerRadius)
        assertEquals("knativesplash/logo.png", config.imageResourcePath)
        assertEquals(180, config.imageWidth)
        assertEquals(180, config.imageHeight)
        assertFalse(config.alwaysOnTop)
    }

    @Test
    fun desktopSplashConfigFallsBackGracefullyOnEmptyProperties() {
        val config = DesktopSplashConfig.fromProperties(Properties())
        assertEquals(DesktopSplashConfig.DEFAULT_WIDTH, config.width)
        assertEquals(DesktopSplashConfig.DEFAULT_HEIGHT, config.height)
        assertEquals("#FFFFFF", config.backgroundColorHex)
        assertNull(config.darkBackgroundColorHex)
    }

    @Test
    fun retinaSuffixInsertsBeforeExtension() {
        assertEquals(
            "knativesplash/knativesplash_logo@2x.png",
            JvmSplashDriver.insertRetinaSuffix("knativesplash/knativesplash_logo.png"),
        )
        assertEquals(
            "logo@2x",
            JvmSplashDriver.insertRetinaSuffix("logo"),
        )
    }
}
