package io.github.johnsafwat.knativesplash

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.DecelerateInterpolator
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.splashscreen.SplashScreenViewProvider
import java.lang.ref.WeakReference
import java.util.concurrent.atomic.AtomicBoolean

internal class AndroidSplashDriver : PlatformSplashDriver {
    @Volatile
    private var installed: Boolean = false

    @Volatile
    private var keepOnScreen: Boolean = false

    @Volatile
    private var closeOptions: CloseOptions = CloseOptions()

    @Volatile
    private var onFinishedCallback: (() -> Unit)? = null

    @Volatile
    private var activityRef: WeakReference<Activity>? = null

    private val exitAnimationStarted = AtomicBoolean(false)
    private val closeCompleted = AtomicBoolean(false)

    fun install(activity: Activity, preserveOnInstall: Boolean) {
        val splashScreen = activity.installSplashScreen()
        activityRef = WeakReference(activity)
        installed = true
        exitAnimationStarted.set(false)
        closeCompleted.set(false)
        keepOnScreen = preserveOnInstall

        if (preserveOnInstall) {
            KNativeSplash.markVisible()
        }

        splashScreen.setKeepOnScreenCondition { keepOnScreen }

        splashScreen.setOnExitAnimationListener { splashScreenViewProvider ->
            exitAnimationStarted.set(true)
            runExitAnimation(splashScreenViewProvider, closeOptions)
        }
    }

    override fun preserve() {
        keepOnScreen = true
    }

    override fun close(options: CloseOptions, onFinished: () -> Unit) {
        closeOptions = options
        onFinishedCallback = onFinished

        val currentActivity = activityRef?.get()
        if (!installed || currentActivity == null || currentActivity.isFinishing || currentActivity.isDestroyed) {
            keepOnScreen = false
            completeOnce()
            return
        }

        keepOnScreen = false

        // Safety net in case the host Activity didn't use Theme.SplashScreen or the platform
        // already removed the splash screen without invoking the exit animation listener.
        val safetyDelayMs = maxOf(options.effectiveDurationMillis + 1_500L, 1_500L)
        val mainHandler = runCatching { Handler(Looper.getMainLooper()) }.getOrNull()
        if (mainHandler != null) {
            mainHandler.postDelayed(
                {
                    if (!exitAnimationStarted.get()) {
                        completeOnce()
                    }
                },
                safetyDelayMs,
            )
        } else {
            completeOnce()
        }
    }

    private fun runExitAnimation(
        provider: SplashScreenViewProvider,
        options: CloseOptions,
    ) {
        val splashView: View = provider.view
        val duration = options.effectiveDurationMillis

        if (options.animation == CloseAnimation.NONE || duration <= 0L) {
            safeRemove(provider)
            completeOnce()
            return
        }

        val animator: Animator = when (options.animation) {
            CloseAnimation.NONE -> {
                safeRemove(provider)
                completeOnce()
                return
            }

            CloseAnimation.FADE -> {
                ObjectAnimator.ofFloat(splashView, View.ALPHA, 1f, 0f).apply {
                    interpolator = DecelerateInterpolator()
                    this.duration = duration
                }
            }

            CloseAnimation.SLIDE_UP -> {
                val targetY = -(splashView.height.takeIf { it > 0 } ?: 1000).toFloat()
                AnimatorSet().apply {
                    playTogether(
                        ObjectAnimator.ofFloat(splashView, View.TRANSLATION_Y, 0f, targetY),
                        ObjectAnimator.ofFloat(splashView, View.ALPHA, 1f, 0f),
                    )
                    interpolator = AccelerateDecelerateInterpolator()
                    this.duration = duration
                }
            }

            CloseAnimation.SLIDE_DOWN -> {
                val targetY = (splashView.height.takeIf { it > 0 } ?: 1000).toFloat()
                AnimatorSet().apply {
                    playTogether(
                        ObjectAnimator.ofFloat(splashView, View.TRANSLATION_Y, 0f, targetY),
                        ObjectAnimator.ofFloat(splashView, View.ALPHA, 1f, 0f),
                    )
                    interpolator = AccelerateDecelerateInterpolator()
                    this.duration = duration
                }
            }

            CloseAnimation.SCALE_OUT -> {
                AnimatorSet().apply {
                    playTogether(
                        ObjectAnimator.ofFloat(splashView, View.SCALE_X, 1f, 1.15f),
                        ObjectAnimator.ofFloat(splashView, View.SCALE_Y, 1f, 1.15f),
                        ObjectAnimator.ofFloat(splashView, View.ALPHA, 1f, 0f),
                    )
                    interpolator = DecelerateInterpolator()
                    this.duration = duration
                }
            }
        }

        animator.addListener(
            object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    safeRemove(provider)
                    completeOnce()
                }

                override fun onAnimationCancel(animation: Animator) {
                    safeRemove(provider)
                    completeOnce()
                }
            },
        )
        animator.start()
    }

    private fun safeRemove(provider: SplashScreenViewProvider) {
        runCatching { provider.remove() }
    }

    private fun completeOnce() {
        if (closeCompleted.compareAndSet(false, true)) {
            installed = false
            val callback = onFinishedCallback
            onFinishedCallback = null
            callback?.invoke()
        }
    }
}

internal actual fun createPlatformSplashDriver(): PlatformSplashDriver = AndroidSplashDriver()

/**
 * Installs `KNativeSplash` on this Android [Activity] using `androidx.core:core-splashscreen`.
 *
 * Call this in `Activity.onCreate` **before** `super.onCreate(savedInstanceState)`:
 * ```kotlin
 * override fun onCreate(savedInstanceState: Bundle?) {
 *     KNativeSplash.install(this)
 *     super.onCreate(savedInstanceState)
 *     ...
 * }
 * ```
 *
 * @param activity The launcher [Activity] displaying the splash screen.
 * @param preserveOnInstall When `true` (default), keeps the native splash screen on screen until
 *   [KNativeSplash.close] is called.
 */
public fun KNativeSplash.install(
    activity: Activity,
    preserveOnInstall: Boolean = true,
) {
    val androidDriver = driver as? AndroidSplashDriver ?: return
    androidDriver.install(activity = activity, preserveOnInstall = preserveOnInstall)
}

/**
 * Convenience extension for [KNativeSplash.install].
 */
public fun Activity.installKNativeSplash(preserveOnInstall: Boolean = true) {
    KNativeSplash.install(activity = this, preserveOnInstall = preserveOnInstall)
}
