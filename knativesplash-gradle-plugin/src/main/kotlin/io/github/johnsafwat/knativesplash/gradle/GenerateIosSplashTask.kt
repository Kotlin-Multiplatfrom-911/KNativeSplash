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
 * Generates iOS native splash assets:
 * - `LaunchScreen.storyboard` with Auto Layout centering constraints
 * - `Assets.xcassets/KNativeSplashBackground.colorset/Contents.json` (light + dark appearance)
 * - `Assets.xcassets/KNativeSplashLogo.imageset/Contents.json` + `@1x`, `@2x`, `@3x` PNGs
 */
public abstract class GenerateIosSplashTask : DefaultTask() {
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
    public abstract val storyboardName: Property<String>

    @get:Input
    public abstract val imageSetName: Property<String>

    @get:Input
    public abstract val colorSetName: Property<String>

    @get:Input
    public abstract val logoWidthPt: Property<Int>

    @get:Input
    public abstract val logoHeightPt: Property<Int>

    @get:OutputDirectory
    public abstract val outputDir: DirectoryProperty

    @TaskAction
    public fun generate() {
        val outDir = outputDir.get().asFile
        outDir.mkdirs()

        val lightBg = ArgbColor.parse(backgroundColor.get())
        val darkBg = darkBackgroundColor.orNull?.takeIf { it.isNotBlank() }?.let(ArgbColor::parse)
        val lightImage = imageFile.orNull?.asFile?.takeIf { it.exists() }
        val darkImage = darkImageFile.orNull?.asFile?.takeIf { it.exists() }

        val assetsDir = File(outDir, "Assets.xcassets")
        assetsDir.mkdirs()
        writeRootAssetsContents(File(assetsDir, "Contents.json"))
        writeColorSet(
            colorSetDir = File(assetsDir, "${colorSetName.get()}.colorset"),
            light = lightBg,
            dark = darkBg,
        )

        val hasLogo = lightImage != null || darkImage != null
        if (hasLogo) {
            writeImageSet(
                imageSetDir = File(assetsDir, "${imageSetName.get()}.imageset"),
                lightFile = lightImage,
                darkFile = darkImage,
                widthPt = logoWidthPt.get(),
                heightPt = logoHeightPt.get(),
            )
        }

        writeStoryboard(
            target = File(outDir, "${storyboardName.get()}.storyboard"),
            colorSetName = colorSetName.get(),
            imageSetName = imageSetName.get(),
            lightFallback = lightBg,
            hasLogo = hasLogo,
            logoWidthPt = logoWidthPt.get(),
            logoHeightPt = logoHeightPt.get(),
        )

        logger.lifecycle("Generated iOS native splash assets in ${outDir.absolutePath}")
    }

    private fun writeRootAssetsContents(target: File) {
        target.writeText(
            """
            {
              "info" : {
                "author" : "KNativeSplash",
                "version" : 1
              }
            }
            """.trimIndent() + "\n",
        )
    }

    private fun writeColorSet(
        colorSetDir: File,
        light: ArgbColor,
        dark: ArgbColor?,
    ) {
        colorSetDir.mkdirs()
        val entries = buildList {
            add(colorEntryJson(light, darkAppearance = false))
            if (dark != null) {
                add(colorEntryJson(dark, darkAppearance = true))
            }
        }
        val json = """
            {
              "colors" : [
            ${entries.joinToString(",\n")}
              ],
              "info" : {
                "author" : "KNativeSplash",
                "version" : 1
              }
            }
        """.trimIndent() + "\n"
        File(colorSetDir, "Contents.json").writeText(json)
    }

    private fun colorEntryJson(color: ArgbColor, darkAppearance: Boolean): String {
        val appearanceBlock = if (darkAppearance) {
            """
                  "appearances" : [
                    {
                      "appearance" : "luminosity",
                      "value" : "dark"
                    }
                  ],
            """.trimEnd() + "\n"
        } else {
            ""
        }
        return """
                {
            $appearanceBlock      "color" : {
                    "color-space" : "srgb",
                    "components" : {
                      "alpha" : "${color.iosAlpha}",
                      "blue" : "${color.iosBlue}",
                      "green" : "${color.iosGreen}",
                      "red" : "${color.iosRed}"
                    }
                  },
                  "idiom" : "universal"
                }
        """.trimEnd()
    }

    private fun writeImageSet(
        imageSetDir: File,
        lightFile: File?,
        darkFile: File?,
        widthPt: Int,
        heightPt: Int,
    ) {
        imageSetDir.mkdirs()
        val entries = mutableListOf<String>()

        if (lightFile != null) {
            val source = ImageIO.read(lightFile)
                ?: error("Could not decode iOS splash image: ${lightFile.absolutePath}")
            for (scale in listOf(1, 2, 3)) {
                val filename = "splash_logo@${scale}x.png"
                ImageScaler.writeScaledPng(
                    source = source,
                    targetFile = File(imageSetDir, filename),
                    maxWidth = widthPt * scale,
                    maxHeight = heightPt * scale,
                )
                entries += imageEntryJson(filename, scale, darkAppearance = false)
            }
        }

        if (darkFile != null) {
            val source = ImageIO.read(darkFile)
                ?: error("Could not decode iOS dark splash image: ${darkFile.absolutePath}")
            for (scale in listOf(1, 2, 3)) {
                val filename = "splash_logo_dark@${scale}x.png"
                ImageScaler.writeScaledPng(
                    source = source,
                    targetFile = File(imageSetDir, filename),
                    maxWidth = widthPt * scale,
                    maxHeight = heightPt * scale,
                )
                entries += imageEntryJson(filename, scale, darkAppearance = true)
            }
        }

        val json = """
            {
              "images" : [
            ${entries.joinToString(",\n")}
              ],
              "info" : {
                "author" : "KNativeSplash",
                "version" : 1
              }
            }
        """.trimIndent() + "\n"
        File(imageSetDir, "Contents.json").writeText(json)
    }

    private fun imageEntryJson(filename: String, scale: Int, darkAppearance: Boolean): String {
        val appearanceBlock = if (darkAppearance) {
            """
                  "appearances" : [
                    {
                      "appearance" : "luminosity",
                      "value" : "dark"
                    }
                  ],
            """.trimEnd() + "\n"
        } else {
            ""
        }
        return """
                {
            $appearanceBlock      "filename" : "$filename",
                  "idiom" : "universal",
                  "scale" : "${scale}x"
                }
        """.trimEnd()
    }

    private fun writeStoryboard(
        target: File,
        colorSetName: String,
        imageSetName: String,
        lightFallback: ArgbColor,
        hasLogo: Boolean,
        logoWidthPt: Int,
        logoHeightPt: Int,
    ) {
        val escapedColorName = XmlEscaper.escape(colorSetName)
        val escapedImageName = XmlEscaper.escape(imageSetName)

        val subviewsSection = if (hasLogo) {
            """
                        <subviews>
                            <imageView clipsSubviews="YES" userInteractionEnabled="NO" contentMode="scaleAspectFit" horizontalHuggingPriority="251" verticalHuggingPriority="251" image="$escapedImageName" translatesAutoresizingMaskIntoConstraints="NO" id="KNS-IM-001">
                                <rect key="frame" x="106.66666666666669" y="336" width="$logoWidthPt" height="$logoHeightPt"/>
                                <constraints>
                                    <constraint firstAttribute="width" constant="$logoWidthPt" id="KNS-CW-001"/>
                                    <constraint firstAttribute="height" constant="$logoHeightPt" id="KNS-CH-001"/>
                                </constraints>
                            </imageView>
                        </subviews>
                        <constraints>
                            <constraint firstItem="KNS-IM-001" firstAttribute="centerX" secondItem="Ze5-6b-2t3" secondAttribute="centerX" id="KNS-CX-001"/>
                            <constraint firstItem="KNS-IM-001" firstAttribute="centerY" secondItem="Ze5-6b-2t3" secondAttribute="centerY" id="KNS-CY-001"/>
                        </constraints>
            """.trimEnd()
        } else {
            ""
        }

        val imageResourceSection = if (hasLogo) {
            """        <image name="$escapedImageName" width="$logoWidthPt" height="$logoHeightPt"/>"""
        } else {
            ""
        }

        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <!-- Generated by KNativeSplash Gradle Plugin. Do not edit manually. -->
            <document type="com.apple.InterfaceBuilder3.CocoaTouch.Storyboard.XIB" version="3.0" toolsVersion="23504" targetRuntime="iOS.CocoaTouch" propertyAccessControl="none" useAutolayout="YES" launchScreen="YES" useTraitCollections="YES" useSafeAreas="YES" colorMatched="YES" initialViewController="01J-lp-oVM">
                <device id="retina6_12" orientation="portrait" appearance="light"/>
                <dependencies>
                    <plugIn identifier="com.apple.InterfaceBuilder.IBCocoaTouchPlugin" version="23504"/>
                    <capability name="Named colors" minToolsVersion="9.0"/>
                    <capability name="Safe area layout guides" minToolsVersion="9.0"/>
                    <capability name="documents saved in the Xcode 8 format" minToolsVersion="8.0"/>
                </dependencies>
                <scenes>
                    <scene sceneID="EHf-IW-A2E">
                        <objects>
                            <viewController id="01J-lp-oVM" sceneMemberID="viewController">
                                <view key="view" contentMode="scaleToFill" id="Ze5-6b-2t3">
                                    <rect key="frame" x="0.0" y="0.0" width="393" height="852"/>
                                    <autoresizingMask key="autoresizingMask" widthSizable="YES" heightSizable="YES"/>
            $subviewsSection
                                    <viewLayoutGuide key="safeArea" id="Bcu-3y-fUS"/>
                                    <color key="backgroundColor" name="$escapedColorName"/>
                                </view>
                            </viewController>
                            <placeholder placeholderIdentifier="IBFirstResponder" id="iYj-Kq-Ea1" userLabel="First Responder" sceneMemberID="firstResponder"/>
                        </objects>
                    </scene>
                </scenes>
                <resources>
            $imageResourceSection
                    <namedColor name="$escapedColorName">
                        <color red="${lightFallback.iosRed}" green="${lightFallback.iosGreen}" blue="${lightFallback.iosBlue}" alpha="${lightFallback.iosAlpha}" colorSpace="custom" customColorSpace="sRGB"/>
                    </namedColor>
                </resources>
            </document>
        """.trimIndent() + "\n"

        target.writeText(xml)
    }
}
