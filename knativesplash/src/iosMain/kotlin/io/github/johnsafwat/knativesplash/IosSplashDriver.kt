@file:OptIn(ExperimentalForeignApi::class)

package io.github.johnsafwat.knativesplash

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGAffineTransformMakeScale
import platform.CoreGraphics.CGAffineTransformMakeTranslation
import platform.Foundation.NSBundle
import platform.Foundation.NSThread
import platform.UIKit.NSLayoutConstraint
import platform.UIKit.UIApplication
import platform.UIKit.UIColor
import platform.UIKit.UIImage
import platform.UIKit.UIImageView
import platform.UIKit.UIStoryboard
import platform.UIKit.UIUserInterfaceStyle
import platform.UIKit.UIView
import platform.UIKit.UIViewAnimationOptionCurveEaseInOut
import platform.UIKit.UIViewAutoresizingFlexibleHeight
import platform.UIKit.UIViewAutoresizingFlexibleWidth
import platform.UIKit.UIViewContentMode
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/**
 * Fallback visual style used on iOS when `LaunchScreen.storyboard` cannot be instantiated.
 *
 * @property backgroundColorHex Light mode background hex color (e.g. `"#FFFFFF"`).
 * @property darkBackgroundColorHex Optional dark mode background hex color (e.g. `"#121212"`).
 * @property imageName Optional asset catalog image name (matches the Gradle plugin default
 *   `"KNativeSplashLogo"`).
 */
public data class IosSplashFallbackConfig(
    val backgroundColorHex: String = "#FFFFFF",
    val darkBackgroundColorHex: String? = null,
    val imageName: String? = "KNativeSplashLogo",
)

internal class IosSplashDriver : PlatformSplashDriver {
    private var overlayView: UIView? = null
    private var isClosing: Boolean = false

    fun install(
        window: UIWindow?,
        launchStoryboardName: String,
        fallbackConfig: IosSplashFallbackConfig,
    ) {
        runOnMainThread {
            if (overlayView != null) return@runOnMainThread

            val targetWindow = window ?: findKeyWindow() ?: return@runOnMainThread
            val splashView = instantiateLaunchStoryboardView(launchStoryboardName)
                ?: createFallbackSplashView(targetWindow, fallbackConfig)

            splashView.setFrame(targetWindow.bounds)
            splashView.autoresizingMask =
                UIViewAutoresizingFlexibleWidth or UIViewAutoresizingFlexibleHeight
            targetWindow.addSubview(splashView)
            targetWindow.bringSubviewToFront(splashView)

            overlayView = splashView
            isClosing = false
            KNativeSplash.markVisible()
        }
    }

    override fun preserve() {
        // Holding the overlay subview on the key window keeps the launch screen visible
        // until close() is invoked.
    }

    override fun close(options: CloseOptions, onFinished: () -> Unit) {
        runOnMainThread {
            val splashView = overlayView
            if (splashView == null || isClosing) {
                overlayView = null
                onFinished()
                return@runOnMainThread
            }

            isClosing = true
            val durationMillis = options.effectiveDurationMillis
            if (options.animation == CloseAnimation.NONE || durationMillis <= 0L) {
                splashView.removeFromSuperview()
                overlayView = null
                isClosing = false
                onFinished()
                return@runOnMainThread
            }

            val durationSec = durationMillis.toDouble() / 1_000.0
            val height = splashView.bounds.useContents { size.height }.takeIf { it > 0.0 } ?: 800.0

            UIView.animateWithDuration(
                duration = durationSec,
                delay = 0.0,
                options = UIViewAnimationOptionCurveEaseInOut,
                animations = {
                    when (options.animation) {
                        CloseAnimation.NONE -> splashView.alpha = 0.0
                        CloseAnimation.FADE -> splashView.alpha = 0.0
                        CloseAnimation.SLIDE_UP -> {
                            splashView.transform = CGAffineTransformMakeTranslation(0.0, -height)
                            splashView.alpha = 0.0
                        }

                        CloseAnimation.SLIDE_DOWN -> {
                            splashView.transform = CGAffineTransformMakeTranslation(0.0, height)
                            splashView.alpha = 0.0
                        }

                        CloseAnimation.SCALE_OUT -> {
                            splashView.transform = CGAffineTransformMakeScale(1.15, 1.15)
                            splashView.alpha = 0.0
                        }
                    }
                },
                completion = { _ ->
                    splashView.removeFromSuperview()
                    overlayView = null
                    isClosing = false
                    onFinished()
                },
            )
        }
    }

    private fun instantiateLaunchStoryboardView(storyboardName: String): UIView? {
        val bundle = NSBundle.mainBundle
        val compiledPath = bundle.pathForResource(storyboardName, ofType = "storyboardc")
            ?: return null
        if (compiledPath.isEmpty()) return null

        val storyboard = UIStoryboard.storyboardWithName(name = storyboardName, bundle = bundle)
        val initialController = storyboard.instantiateInitialViewController() ?: return null
        return initialController.view
    }

    private fun createFallbackSplashView(
        window: UIWindow,
        config: IosSplashFallbackConfig,
    ): UIView {
        val container = UIView(frame = window.bounds)
        val isDark = window.traitCollection.userInterfaceStyle ==
            UIUserInterfaceStyle.UIUserInterfaceStyleDark
        val colorHex = if (isDark && !config.darkBackgroundColorHex.isNullOrBlank()) {
            config.darkBackgroundColorHex
        } else {
            config.backgroundColorHex
        }
        val color = SplashColor.parseOrDefault(colorHex)
        container.backgroundColor = UIColor.colorWithRed(
            red = color.redFloat,
            green = color.greenFloat,
            blue = color.blueFloat,
            alpha = color.alphaFloat,
        )

        val imageName = config.imageName
        if (!imageName.isNullOrBlank()) {
            val image = UIImage.imageNamed(imageName)
            if (image != null) {
                val imageView = UIImageView(image = image)
                imageView.contentMode = UIViewContentMode.UIViewContentModeScaleAspectFit
                imageView.translatesAutoresizingMaskIntoConstraints = false
                container.addSubview(imageView)
                NSLayoutConstraint.activateConstraints(
                    listOf(
                        imageView.centerXAnchor.constraintEqualToAnchor(container.centerXAnchor),
                        imageView.centerYAnchor.constraintEqualToAnchor(container.centerYAnchor),
                    ),
                )
            }
        }
        return container
    }

    private fun findKeyWindow(): UIWindow? {
        val app = UIApplication.sharedApplication
        val scenes = app.connectedScenes
        for (scene in scenes) {
            val windowScene = scene as? UIWindowScene ?: continue
            val sceneWindows = windowScene.windows
            for (candidate in sceneWindows) {
                val uiWindow = candidate as? UIWindow ?: continue
                if (uiWindow.isKeyWindow()) return uiWindow
            }
            val firstWindow = sceneWindows.firstOrNull() as? UIWindow
            if (firstWindow != null) return firstWindow
        }
        return app.keyWindow
    }

    private fun runOnMainThread(block: () -> Unit) {
        if (NSThread.isMainThread) {
            block()
        } else {
            dispatch_async(dispatch_get_main_queue(), block)
        }
    }
}

internal actual fun createPlatformSplashDriver(): PlatformSplashDriver = IosSplashDriver()

/**
 * Installs `KNativeSplash` on iOS by seamlessly overlaying a matching native view instantiated from
 * [launchStoryboardName] (or [fallbackConfig] if the storyboard is absent) on top of [window] until
 * [KNativeSplash.close] is called.
 *
 * Call this right after making your `UIWindow` key and visible in Swift / Kotlin iOS startup code.
 */
public fun KNativeSplash.install(
    window: UIWindow? = null,
    launchStoryboardName: String = "LaunchScreen",
    fallbackConfig: IosSplashFallbackConfig = IosSplashFallbackConfig(),
) {
    val iosDriver = driver as? IosSplashDriver ?: return
    iosDriver.install(
        window = window,
        launchStoryboardName = launchStoryboardName,
        fallbackConfig = fallbackConfig,
    )
}
