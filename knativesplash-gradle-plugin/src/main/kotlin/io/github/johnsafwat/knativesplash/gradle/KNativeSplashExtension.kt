package io.github.johnsafwat.knativesplash.gradle

import org.gradle.api.Action
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.ProjectLayout
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.model.ObjectFactory
import org.gradle.api.provider.Property
import javax.inject.Inject

/**
 * Gradle DSL extension (`knativeSplash { ... }`) for configuring native splash screen generation
 * across Android, iOS, Desktop (JVM), and Web (JS/Wasm).
 */
public abstract class KNativeSplashExtension @Inject constructor(
    objects: ObjectFactory,
    layout: ProjectLayout,
) {
    /** Optional YAML config file (defaults to `knativesplash.yaml` in the project directory if present). */
    public val configFile: RegularFileProperty = objects.fileProperty()
        .convention(layout.projectDirectory.file("knativesplash.yaml"))

    /** Light mode background hex color (`#RGB`, `#RRGGBB`, or `#AARRGGBB`). */
    public val backgroundColor: Property<String> = objects.property(String::class.java)
        .convention("#FFFFFF")

    /** Optional dark mode background hex color (e.g. `"#121212"`). */
    public val darkBackgroundColor: Property<String> = objects.property(String::class.java)

    /** Optional PNG logo image shown centered on the splash screen. */
    public val image: RegularFileProperty = objects.fileProperty()

    /** Optional dark mode PNG logo image. */
    public val darkImage: RegularFileProperty = objects.fileProperty()

    /** Optional logical logo width in dp/pt/px. */
    public val imageWidth: Property<Int> = objects.property(Int::class.java)

    /** Optional logical logo height in dp/pt/px. */
    public val imageHeight: Property<Int> = objects.property(Int::class.java)

    /** Android-specific native splash screen generation settings. */
    public val android: AndroidSplashConfig = objects.newInstance(AndroidSplashConfig::class.java, layout)

    /** iOS-specific native splash screen generation settings. */
    public val ios: IosSplashConfig = objects.newInstance(IosSplashConfig::class.java, layout)

    /** Desktop (JVM) splash screen generation settings. */
    public val desktop: DesktopSplashGeneratorConfig =
        objects.newInstance(DesktopSplashGeneratorConfig::class.java, layout)

    /** Web (JS/Wasm) splash screen generation settings. */
    public val web: WebSplashConfig = objects.newInstance(WebSplashConfig::class.java, layout)

    public fun android(action: Action<AndroidSplashConfig>) {
        action.execute(android)
    }

    public fun ios(action: Action<IosSplashConfig>) {
        action.execute(ios)
    }

    public fun desktop(action: Action<DesktopSplashGeneratorConfig>) {
        action.execute(desktop)
    }

    public fun web(action: Action<WebSplashConfig>) {
        action.execute(web)
    }
}

public abstract class AndroidSplashConfig @Inject constructor(
    layout: ProjectLayout,
) {
    public abstract val enabled: Property<Boolean>
    public abstract val outputResDir: DirectoryProperty
    public abstract val themeName: Property<String>
    public abstract val postSplashScreenTheme: Property<String>
    public abstract val iconBackgroundColor: Property<String>
    public abstract val darkIconBackgroundColor: Property<String>

    init {
        enabled.convention(true)
        outputResDir.convention(layout.buildDirectory.dir("generated/knativesplash/android/res"))
        themeName.convention("Theme.KNativeSplash")
        postSplashScreenTheme.convention("@android:style/Theme.Material.Light.NoActionBar")
    }
}

public abstract class IosSplashConfig @Inject constructor(
    layout: ProjectLayout,
) {
    public abstract val enabled: Property<Boolean>
    public abstract val outputDir: DirectoryProperty
    public abstract val storyboardName: Property<String>
    public abstract val imageSetName: Property<String>
    public abstract val colorSetName: Property<String>
    public abstract val logoWidthPt: Property<Int>
    public abstract val logoHeightPt: Property<Int>

    init {
        enabled.convention(true)
        outputDir.convention(layout.buildDirectory.dir("generated/knativesplash/ios"))
        storyboardName.convention("LaunchScreen")
        imageSetName.convention("KNativeSplashLogo")
        colorSetName.convention("KNativeSplashBackground")
        logoWidthPt.convention(180)
        logoHeightPt.convention(180)
    }
}

public abstract class DesktopSplashGeneratorConfig @Inject constructor(
    layout: ProjectLayout,
) {
    public abstract val enabled: Property<Boolean>
    public abstract val outputResourcesDir: DirectoryProperty
    public abstract val windowWidth: Property<Int>
    public abstract val windowHeight: Property<Int>
    public abstract val cornerRadius: Property<Int>
    public abstract val alwaysOnTop: Property<Boolean>
    public abstract val detectDarkMode: Property<Boolean>

    init {
        enabled.convention(true)
        outputResourcesDir.convention(layout.buildDirectory.dir("generated/knativesplash/desktop/resources"))
        windowWidth.convention(480)
        windowHeight.convention(320)
        cornerRadius.convention(16)
        alwaysOnTop.convention(true)
        detectDarkMode.convention(true)
    }
}

public abstract class WebSplashConfig @Inject constructor(
    layout: ProjectLayout,
) {
    public abstract val enabled: Property<Boolean>
    public abstract val outputDir: DirectoryProperty
    public abstract val elementId: Property<String>
    public abstract val indexHtmlFile: RegularFileProperty
    public abstract val logoMaxWidthPx: Property<Int>

    init {
        enabled.convention(true)
        outputDir.convention(layout.buildDirectory.dir("generated/knativesplash/web"))
        elementId.convention("knativesplash-overlay")
        logoMaxWidthPx.convention(200)
    }
}
