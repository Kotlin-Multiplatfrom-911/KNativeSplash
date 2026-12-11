package io.github.johnsafwat.knativesplash.gradle

import org.gradle.api.Plugin
import org.gradle.api.Project

/**
 * Gradle plugin (`io.github.john-safwat.knativesplash`) that generates native splash screen assets
 * and platform configuration files for Android, iOS, Desktop (JVM), and Web (JS/Wasm).
 *
 * Supports configuration via the `knativeSplash { ... }` Kotlin/Groovy DSL, a `knativesplash.yaml`
 * file, or a combination of both (explicit DSL values take precedence over YAML).
 */
public class KNativeSplashPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        val extension = project.extensions.create(
            "knativeSplash",
            KNativeSplashExtension::class.java,
        )

        val projectDir = project.layout.projectDirectory
        val providers = project.providers

        // Load optional knativesplash.yaml via Gradle's ProviderFactory.fileContents so Gradle
        // tracks it as a configuration-cache input automatically, and apply YAML entries as
        // conventions so explicit DSL values always take precedence.
        project.afterEvaluate {
            val yamlText = providers.fileContents(extension.configFile).asText.orNull
            if (!yamlText.isNullOrBlank()) {
                val yaml = YamlSplashConfig.parse(yamlText)
                applyYamlConventions(extension, yaml, projectDir)
            }
        }

        val overwriteProp = providers.gradleProperty("knativesplash.overwrite")
            .map { it.equals("true", ignoreCase = true) }
            .orElse(false)

        project.tasks.register(
            "initKNativeSplashConfig",
            InitKNativeSplashConfigTask::class.java,
        ) { task ->
            task.group = TASK_GROUP
            task.description = "Generates a starter knativesplash.yaml configuration file."
            task.outputFile.set(extension.configFile)
            task.overwrite.set(overwriteProp)
        }

        val androidEnabled = extension.android.enabled
        val androidTask = project.tasks.register(
            "generateAndroidNativeSplash",
            GenerateAndroidSplashTask::class.java,
        ) { task ->
            task.group = TASK_GROUP
            task.description = "Generates Android SplashScreen XML themes and density drawables."
            task.onlyIf { androidEnabled.get() }
            task.backgroundColor.set(extension.backgroundColor)
            task.darkBackgroundColor.set(extension.darkBackgroundColor)
            task.imageFile.set(extension.image)
            task.darkImageFile.set(extension.darkImage)
            task.themeName.set(extension.android.themeName)
            task.postSplashScreenTheme.set(extension.android.postSplashScreenTheme)
            task.iconBackgroundColor.set(extension.android.iconBackgroundColor)
            task.darkIconBackgroundColor.set(extension.android.darkIconBackgroundColor)
            task.outputResDir.set(extension.android.outputResDir)
        }

        val iosEnabled = extension.ios.enabled
        val iosTask = project.tasks.register(
            "generateIosNativeSplash",
            GenerateIosSplashTask::class.java,
        ) { task ->
            task.group = TASK_GROUP
            task.description = "Generates iOS LaunchScreen.storyboard and Assets.xcassets splash resources."
            task.onlyIf { iosEnabled.get() }
            task.backgroundColor.set(extension.backgroundColor)
            task.darkBackgroundColor.set(extension.darkBackgroundColor)
            task.imageFile.set(extension.image)
            task.darkImageFile.set(extension.darkImage)
            task.storyboardName.set(extension.ios.storyboardName)
            task.imageSetName.set(extension.ios.imageSetName)
            task.colorSetName.set(extension.ios.colorSetName)
            task.logoWidthPt.set(extension.ios.logoWidthPt)
            task.logoHeightPt.set(extension.ios.logoHeightPt)
            task.outputDir.set(extension.ios.outputDir)
        }

        val desktopEnabled = extension.desktop.enabled
        val desktopTask = project.tasks.register(
            "generateDesktopNativeSplash",
            GenerateDesktopSplashTask::class.java,
        ) { task ->
            task.group = TASK_GROUP
            task.description = "Generates Desktop (JVM) splash properties and @1x/@2x Retina logo assets."
            task.onlyIf { desktopEnabled.get() }
            task.backgroundColor.set(extension.backgroundColor)
            task.darkBackgroundColor.set(extension.darkBackgroundColor)
            task.imageFile.set(extension.image)
            task.darkImageFile.set(extension.darkImage)
            task.windowWidth.set(extension.desktop.windowWidth)
            task.windowHeight.set(extension.desktop.windowHeight)
            task.cornerRadius.set(extension.desktop.cornerRadius)
            task.imageWidth.set(extension.imageWidth)
            task.imageHeight.set(extension.imageHeight)
            task.alwaysOnTop.set(extension.desktop.alwaysOnTop)
            task.detectDarkMode.set(extension.desktop.detectDarkMode)
            task.outputResourcesDir.set(extension.desktop.outputResourcesDir)
        }

        val webEnabled = extension.web.enabled
        val webTask = project.tasks.register(
            "generateWebNativeSplash",
            GenerateWebSplashTask::class.java,
        ) { task ->
            task.group = TASK_GROUP
            task.description = "Generates Web (JS/Wasm) CSS/HTML splash overlay and optional index.html patch."
            task.onlyIf { webEnabled.get() }
            task.backgroundColor.set(extension.backgroundColor)
            task.darkBackgroundColor.set(extension.darkBackgroundColor)
            task.imageFile.set(extension.image)
            task.darkImageFile.set(extension.darkImage)
            task.elementId.set(extension.web.elementId)
            task.logoMaxWidthPx.set(extension.web.logoMaxWidthPx)
            task.indexHtmlFile.set(extension.web.indexHtmlFile)
            task.outputDir.set(extension.web.outputDir)
        }

        project.tasks.register("generateNativeSplash") { task ->
            task.group = TASK_GROUP
            task.description = "Generates native splash screen assets for all enabled KMP targets."
            task.dependsOn(androidTask, iosTask, desktopTask, webTask)
        }
    }

    private fun applyYamlConventions(
        extension: KNativeSplashExtension,
        yaml: YamlSplashConfig,
        projectDir: org.gradle.api.file.Directory,
    ) {
        yaml.string("background_color")?.let { extension.backgroundColor.convention(it) }
        yaml.string("dark_background_color")?.let { extension.darkBackgroundColor.convention(it) }
        yaml.string("image")?.let { extension.image.convention(projectDir.file(it)) }
        yaml.string("dark_image")?.let { extension.darkImage.convention(projectDir.file(it)) }
        yaml.int("image_width")?.let { extension.imageWidth.convention(it) }
        yaml.int("image_height")?.let { extension.imageHeight.convention(it) }

        yaml.boolean("enabled", "android")?.let { extension.android.enabled.convention(it) }
        yaml.string("theme_name", "android")?.let { extension.android.themeName.convention(it) }
        yaml.string("post_splash_screen_theme", "android")?.let {
            extension.android.postSplashScreenTheme.convention(it)
        }
        yaml.string("icon_background_color", "android")?.let {
            extension.android.iconBackgroundColor.convention(it)
        }
        yaml.string("dark_icon_background_color", "android")?.let {
            extension.android.darkIconBackgroundColor.convention(it)
        }

        yaml.boolean("enabled", "ios")?.let { extension.ios.enabled.convention(it) }
        yaml.string("storyboard_name", "ios")?.let { extension.ios.storyboardName.convention(it) }
        yaml.string("image_set_name", "ios")?.let { extension.ios.imageSetName.convention(it) }
        yaml.string("color_set_name", "ios")?.let { extension.ios.colorSetName.convention(it) }
        yaml.int("logo_width_pt", "ios")?.let { extension.ios.logoWidthPt.convention(it) }
        yaml.int("logo_height_pt", "ios")?.let { extension.ios.logoHeightPt.convention(it) }

        yaml.boolean("enabled", "desktop")?.let { extension.desktop.enabled.convention(it) }
        yaml.int("window_width", "desktop")?.let { extension.desktop.windowWidth.convention(it) }
        yaml.int("window_height", "desktop")?.let { extension.desktop.windowHeight.convention(it) }
        yaml.int("corner_radius", "desktop")?.let { extension.desktop.cornerRadius.convention(it) }
        yaml.boolean("always_on_top", "desktop")?.let { extension.desktop.alwaysOnTop.convention(it) }
        yaml.boolean("detect_dark_mode", "desktop")?.let {
            extension.desktop.detectDarkMode.convention(it)
        }

        yaml.boolean("enabled", "web")?.let { extension.web.enabled.convention(it) }
        yaml.string("element_id", "web")?.let { extension.web.elementId.convention(it) }
        yaml.int("logo_max_width_px", "web")?.let { extension.web.logoMaxWidthPx.convention(it) }
        yaml.string("index_html", "web")?.let {
            extension.web.indexHtmlFile.convention(projectDir.file(it))
        }
    }

    internal companion object {
        const val TASK_GROUP: String = "knativesplash"
    }
}
