package io.github.johnsafwat.knativesplash.gradle

import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KNativeSplashPluginTest {
    @Test
    fun yamlParserReadsRootAndSectionProperties() {
        val yaml = YamlSplashConfig.parse(
            """
            # Comment line
            background_color: "#0F172A"
            dark_background_color: '#020617' # inline comment
            image: assets/logo.png

            desktop:
              window_width: 520
              corner_radius: 20
              always_on_top: false
            """.trimIndent(),
        )

        assertEquals("#0F172A", yaml.string("background_color"))
        assertEquals("#020617", yaml.string("dark_background_color"))
        assertEquals("assets/logo.png", yaml.string("image"))
        assertEquals(520, yaml.int("window_width", "desktop"))
        assertEquals(20, yaml.int("corner_radius", "desktop"))
        assertEquals(false, yaml.boolean("always_on_top", "desktop"))
    }

    @Test
    fun generatesAllPlatformSplashAssetsWithDslAndConfigurationCache() {
        val projectDir = createTempDirectory("knativesplash-dsl-test").toFile()
        try {
            val logoFile = createTestPng(File(projectDir, "assets/logo.png"), 512, 512, Color(0x25, 0x63, 0xEB))
            val darkLogoFile = createTestPng(File(projectDir, "assets/logo_dark.png"), 512, 512, Color(0x60, 0xA5, 0xFA))
            val indexHtml = File(projectDir, "web/index.html").apply {
                parentFile.mkdirs()
                writeText("<!doctype html><html><body><div id=\"root\"></div></body></html>")
            }

            File(projectDir, "settings.gradle.kts").writeText("""rootProject.name = "test-app"""")
            File(projectDir, "build.gradle.kts").writeText(
                """
                plugins {
                    id("io.github.john-safwat.knativesplash")
                }

                knativeSplash {
                    backgroundColor.set("#F8FAFC")
                    darkBackgroundColor.set("#0F172A")
                    image.set(layout.projectDirectory.file("assets/logo.png"))
                    darkImage.set(layout.projectDirectory.file("assets/logo_dark.png"))

                    android {
                        themeName.set("Theme.MyApp.Splash")
                        postSplashScreenTheme.set("@style/Theme.MyApp")
                        iconBackgroundColor.set("#FFFFFF")
                    }
                    ios {
                        logoWidthPt.set(160)
                        logoHeightPt.set(160)
                    }
                    desktop {
                        windowWidth.set(500)
                        windowHeight.set(340)
                        cornerRadius.set(20)
                    }
                    web {
                        indexHtmlFile.set(layout.projectDirectory.file("web/index.html"))
                    }
                }
                """.trimIndent(),
            )

            assertTrue(logoFile.exists() && darkLogoFile.exists())

            val result = GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("generateNativeSplash", "--configuration-cache", "--stacktrace")
                .build()

            assertEquals(TaskOutcome.SUCCESS, result.task(":generateAndroidNativeSplash")?.outcome)
            assertEquals(TaskOutcome.SUCCESS, result.task(":generateIosNativeSplash")?.outcome)
            assertEquals(TaskOutcome.SUCCESS, result.task(":generateDesktopNativeSplash")?.outcome)
            assertEquals(TaskOutcome.SUCCESS, result.task(":generateWebNativeSplash")?.outcome)

            // Android outputs
            val androidRes = File(projectDir, "build/generated/knativesplash/android/res")
            val androidThemes = File(androidRes, "values/knativesplash_themes.xml")
            val androidV31Themes = File(androidRes, "values-v31/knativesplash_themes.xml")
            val androidNightColors = File(androidRes, "values-night/knativesplash_colors.xml")
            val androidXxhdpi = File(androidRes, "drawable-xxhdpi/ic_knativesplash_logo.png")
            val androidNightXxhdpi = File(androidRes, "drawable-night-xxhdpi/ic_knativesplash_logo.png")
            assertTrue(androidThemes.readText().contains("Theme.MyApp.Splash"))
            assertTrue(androidV31Themes.readText().contains("android:windowSplashScreenAnimatedIcon"))
            assertTrue(androidNightColors.readText().contains("#0F172A"))
            assertTrue(androidXxhdpi.exists())
            assertTrue(androidNightXxhdpi.exists())
            val androidImg = ImageIO.read(androidXxhdpi)
            assertEquals(864, androidImg.width)
            assertEquals(864, androidImg.height)

            // iOS outputs
            val iosOut = File(projectDir, "build/generated/knativesplash/ios")
            val storyboard = File(iosOut, "LaunchScreen.storyboard")
            val colorSet = File(iosOut, "Assets.xcassets/KNativeSplashBackground.colorset/Contents.json")
            val imageSet = File(iosOut, "Assets.xcassets/KNativeSplashLogo.imageset/Contents.json")
            val iosLogo3x = File(iosOut, "Assets.xcassets/KNativeSplashLogo.imageset/splash_logo@3x.png")
            assertTrue(storyboard.readText().contains("KNativeSplashBackground"))
            assertTrue(colorSet.readText().contains("dark"))
            assertTrue(imageSet.readText().contains("splash_logo_dark@3x.png"))
            assertTrue(iosLogo3x.exists())
            assertEquals(480, ImageIO.read(iosLogo3x).width)

            // Desktop outputs
            val desktopOut = File(projectDir, "build/generated/knativesplash/desktop/resources/knativesplash")
            val propsFile = File(desktopOut, "knativesplash.properties")
            val retinaLogo = File(desktopOut, "knativesplash_logo@2x.png")
            assertTrue(propsFile.readText().contains("width=500"))
            assertTrue(propsFile.readText().contains("darkBackgroundColor=#0F172A"))
            assertTrue(retinaLogo.exists())

            // Web outputs + index.html patch
            val webOut = File(projectDir, "build/generated/knativesplash/web")
            val cssFile = File(webOut, "knativesplash.css")
            val snippetFile = File(webOut, "knativesplash-overlay.html")
            assertTrue(cssFile.readText().contains("prefers-color-scheme: dark"))
            assertTrue(snippetFile.readText().contains("knativesplash_logo_dark.png"))
            assertTrue(indexHtml.readText().contains("KNATIVE_SPLASH_START"))
            assertTrue(indexHtml.readText().contains("knativesplash-overlay"))

            // Second run should hit configuration cache and UP-TO-DATE
            val secondRun = GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("generateNativeSplash", "--configuration-cache")
                .build()
            assertEquals(TaskOutcome.UP_TO_DATE, secondRun.task(":generateDesktopNativeSplash")?.outcome)
        } finally {
            projectDir.deleteRecursively()
        }
    }

    @Test
    fun initTaskAndYamlConfigurationWorkTogether() {
        val projectDir = createTempDirectory("knativesplash-yaml-test").toFile()
        try {
            File(projectDir, "settings.gradle.kts").writeText("""rootProject.name = "yaml-app"""")
            File(projectDir, "build.gradle.kts").writeText(
                """
                plugins {
                    id("io.github.john-safwat.knativesplash")
                }
                """.trimIndent(),
            )

            val initResult = GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("initKNativeSplashConfig", "--stacktrace")
                .build()
            assertEquals(TaskOutcome.SUCCESS, initResult.task(":initKNativeSplashConfig")?.outcome)

            val yamlFile = File(projectDir, "knativesplash.yaml")
            assertTrue(yamlFile.exists())

            yamlFile.writeText(
                """
                background_color: "#112233"
                desktop:
                  window_width: 640
                  window_height: 400
                """.trimIndent(),
            )

            val genResult = GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("generateDesktopNativeSplash", "--stacktrace")
                .build()
            assertEquals(TaskOutcome.SUCCESS, genResult.task(":generateDesktopNativeSplash")?.outcome)

            val props = File(
                projectDir,
                "build/generated/knativesplash/desktop/resources/knativesplash/knativesplash.properties",
            ).readText()
            assertTrue(props.contains("backgroundColor=#112233"))
            assertTrue(props.contains("width=640"))
            assertTrue(props.contains("height=400"))
        } finally {
            projectDir.deleteRecursively()
        }
    }

    private fun createTestPng(file: File, width: Int, height: Int, color: Color): File {
        file.parentFile.mkdirs()
        val img = BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB)
        val g = img.createGraphics()
        g.color = color
        g.fillOval(width / 8, height / 8, (width * 3) / 4, (height * 3) / 4)
        g.dispose()
        ImageIO.write(img, "png", file)
        return file
    }
}
