package io.github.johnsafwat.knativesplash.gradle

import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.io.File
import javax.imageio.ImageIO

/**
 * Generates Android `androidx.core:core-splashscreen` XML themes (`values`, `values-v31`,
 * `values-night`, `values-night-v31`) and density-bucket PNG drawables (`mdpi`..`xxxhdpi`) with
 * Android 12 circular mask safe-zone padding.
 */
public abstract class GenerateAndroidSplashTask : DefaultTask() {
    @get:Input
    public abstract val backgroundColor: Property<String>

    @get:Input
    @get:Optional
    public abstract val darkBackgroundColor: Property<String>

    @get:InputFile
    @get:Optional
    @get:PathSensitive(PathSensitivity.RELATIVE)
    public abstract val imageFile: RegularFileProperty

    @get:InputFile
    @get:Optional
    @get:PathSensitive(PathSensitivity.RELATIVE)
    public abstract val darkImageFile: RegularFileProperty

    @get:Input
    public abstract val themeName: Property<String>

    @get:Input
    public abstract val postSplashScreenTheme: Property<String>

    @get:Input
    @get:Optional
    public abstract val iconBackgroundColor: Property<String>

    @get:Input
    @get:Optional
    public abstract val darkIconBackgroundColor: Property<String>

    @get:OutputDirectory
    public abstract val outputResDir: DirectoryProperty

    @TaskAction
    public fun generate() {
        val outDir = outputResDir.get().asFile
        outDir.mkdirs()

        val lightBg = ArgbColor.parse(backgroundColor.get())
        val darkBg = darkBackgroundColor.orNull?.takeIf { it.isNotBlank() }?.let(ArgbColor::parse)
        val lightIconBg = iconBackgroundColor.orNull?.takeIf { it.isNotBlank() }?.let(ArgbColor::parse)
        val darkIconBg = darkIconBackgroundColor.orNull?.takeIf { it.isNotBlank() }?.let(ArgbColor::parse)

        val lightImage = imageFile.orNull?.asFile?.takeIf { it.exists() }
        val darkImage = darkImageFile.orNull?.asFile?.takeIf { it.exists() }

        if (lightImage != null) {
            generateDensityDrawables(
                sourceFile = lightImage,
                outDir = outDir,
                qualifierPrefix = "drawable",
            )
        }
        if (darkImage != null) {
            generateDensityDrawables(
                sourceFile = darkImage,
                outDir = outDir,
                qualifierPrefix = "drawable-night",
            )
        }

        val hasIcon = lightImage != null || darkImage != null

        writeColorsXml(
            target = File(outDir, "values/knativesplash_colors.xml"),
            bgColor = lightBg,
            iconBgColor = lightIconBg,
        )
        writeThemesXml(
            target = File(outDir, "values/knativesplash_themes.xml"),
            themeName = themeName.get(),
            postSplashTheme = postSplashScreenTheme.get(),
            hasIcon = hasIcon,
            hasIconBackground = lightIconBg != null,
            api31 = false,
        )
        writeThemesXml(
            target = File(outDir, "values-v31/knativesplash_themes.xml"),
            themeName = themeName.get(),
            postSplashTheme = postSplashScreenTheme.get(),
            hasIcon = hasIcon,
            hasIconBackground = lightIconBg != null,
            api31 = true,
        )

        if (darkBg != null || darkIconBg != null) {
            writeColorsXml(
                target = File(outDir, "values-night/knativesplash_colors.xml"),
                bgColor = darkBg ?: lightBg,
                iconBgColor = darkIconBg ?: lightIconBg,
            )
        }

        logger.lifecycle("Generated Android native splash resources in ${outDir.absolutePath}")
    }

    private fun generateDensityDrawables(
        sourceFile: File,
        outDir: File,
        qualifierPrefix: String,
    ) {
        val sourceImage = ImageIO.read(sourceFile)
            ?: error("Could not decode Android splash image: ${sourceFile.absolutePath}")

        // Android 12 splash icon spec: 288dp canvas with 160dp inner safe-zone circle (no background)
        val buckets = listOf(
            DensityBucket("mdpi", canvasPx = 288, iconPx = 160),
            DensityBucket("hdpi", canvasPx = 432, iconPx = 240),
            DensityBucket("xhdpi", canvasPx = 576, iconPx = 320),
            DensityBucket("xxhdpi", canvasPx = 864, iconPx = 480),
            DensityBucket("xxxhdpi", canvasPx = 1152, iconPx = 640),
        )

        for (bucket in buckets) {
            val target = File(outDir, "$qualifierPrefix-${bucket.qualifier}/$ICON_RESOURCE_NAME.png")
            ImageScaler.writeScaledPng(
                source = sourceImage,
                targetFile = target,
                maxWidth = bucket.iconPx,
                maxHeight = bucket.iconPx,
                canvasSize = bucket.canvasPx,
            )
        }
    }

    private fun writeColorsXml(
        target: File,
        bgColor: ArgbColor,
        iconBgColor: ArgbColor?,
    ) {
        target.parentFile?.mkdirs()
        val lines = buildString {
            appendLine("""<?xml version="1.0" encoding="utf-8"?>""")
            appendLine("<!-- Generated by KNativeSplash Gradle Plugin. Do not edit manually. -->")
            appendLine("<resources>")
            appendLine("""    <color name="knativesplash_background">${bgColor.androidXmlHex}</color>""")
            if (iconBgColor != null) {
                appendLine("""    <color name="knativesplash_icon_background">${iconBgColor.androidXmlHex}</color>""")
            }
            appendLine("</resources>")
        }
        target.writeText(lines)
    }

    private fun writeThemesXml(
        target: File,
        themeName: String,
        postSplashTheme: String,
        hasIcon: Boolean,
        hasIconBackground: Boolean,
        api31: Boolean,
    ) {
        target.parentFile?.mkdirs()
        val escapedTheme = XmlEscaper.escape(themeName)
        val escapedPostTheme = XmlEscaper.escape(postSplashTheme)
        val parentTheme = if (hasIconBackground) {
            "Theme.SplashScreen.IconBackground"
        } else {
            "Theme.SplashScreen"
        }

        val xml = buildString {
            appendLine("""<?xml version="1.0" encoding="utf-8"?>""")
            appendLine("<!-- Generated by KNativeSplash Gradle Plugin. Do not edit manually. -->")
            appendLine("<resources>")
            appendLine("""    <style name="$escapedTheme" parent="$parentTheme">""")
            appendLine("""        <item name="windowSplashScreenBackground">@color/knativesplash_background</item>""")
            if (hasIcon) {
                appendLine("""        <item name="windowSplashScreenAnimatedIcon">@drawable/$ICON_RESOURCE_NAME</item>""")
            }
            if (hasIconBackground) {
                appendLine("""        <item name="windowSplashScreenIconBackgroundColor">@color/knativesplash_icon_background</item>""")
            }
            appendLine("""        <item name="postSplashScreenTheme">$escapedPostTheme</item>""")
            if (api31) {
                appendLine("""        <item name="android:windowSplashScreenBackground">@color/knativesplash_background</item>""")
                if (hasIcon) {
                    appendLine("""        <item name="android:windowSplashScreenAnimatedIcon">@drawable/$ICON_RESOURCE_NAME</item>""")
                }
                if (hasIconBackground) {
                    appendLine("""        <item name="android:windowSplashScreenIconBackgroundColor">@color/knativesplash_icon_background</item>""")
                }
            }
            appendLine("    </style>")
            appendLine("</resources>")
        }
        target.writeText(xml)
    }

    private data class DensityBucket(
        val qualifier: String,
        val canvasPx: Int,
        val iconPx: Int,
    )

    internal companion object {
        const val ICON_RESOURCE_NAME: String = "ic_knativesplash_logo"
    }
}
