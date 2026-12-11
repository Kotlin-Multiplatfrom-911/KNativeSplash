package io.github.johnsafwat.knativesplash.gradle

import org.gradle.api.DefaultTask
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction

/**
 * Generates a starter `knativesplash.yaml` configuration file (mirroring `native_splash_screen_cli init`).
 */
public abstract class InitKNativeSplashConfigTask : DefaultTask() {
    @get:OutputFile
    public abstract val outputFile: RegularFileProperty

    @get:Input
    public abstract val overwrite: Property<Boolean>

    @TaskAction
    public fun generateTemplate() {
        val target = outputFile.get().asFile
        if (target.exists() && !overwrite.get()) {
            logger.lifecycle(
                "KNativeSplash config already exists at ${target.absolutePath}. " +
                    "Pass -Pknativesplash.overwrite=true to replace it.",
            )
            return
        }

        target.parentFile?.mkdirs()
        target.writeText(TEMPLATE_YAML)
        logger.lifecycle("Created starter KNativeSplash config at ${target.absolutePath}")
    }

    internal companion object {
        val TEMPLATE_YAML: String = """
            # KNativeSplash configuration (inspired by native_splash_screen.yaml)
            # Run `./gradlew generateNativeSplash` after updating this file.

            background_color: "#FFFFFF"
            dark_background_color: "#121212"
            # image: "assets/splash_logo.png"
            # dark_image: "assets/splash_logo_dark.png"

            android:
              enabled: true
              theme_name: "Theme.KNativeSplash"
              post_splash_screen_theme: "@android:style/Theme.Material.Light.NoActionBar"
              # icon_background_color: "#FFFFFF"

            ios:
              enabled: true
              storyboard_name: "LaunchScreen"
              logo_width_pt: 180
              logo_height_pt: 180

            desktop:
              enabled: true
              window_width: 480
              window_height: 320
              corner_radius: 16
              always_on_top: true
              detect_dark_mode: true

            web:
              enabled: true
              element_id: "knativesplash-overlay"
              logo_max_width_px: 200
        """.trimIndent() + "\n"
    }
}
