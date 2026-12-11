# KNativeSplash

A lightweight, zero-bloat **native splash screen** runtime and **Gradle asset generator** for **Kotlin Multiplatform** — supporting **Android, iOS, Desktop (macOS, Windows, Linux via JVM), and Web (JS & Wasm)**.

Inspired by Flutter's [`native_splash_screen`](https://pub.dev/packages/native_splash_screen), `KNativeSplash` pairs compile-time native resource generation (via Gradle DSL or `knativesplash.yaml`) with a unified, idempotent runtime API (`preserve()` / `close(animation = CloseAnimation.FADE)`) and smooth native exit animations.

---

## Features

| Platform | Native Runtime Implementation | Gradle Plugin Generator Output |
| --- | --- | --- |
| **Android** | `androidx.core:core-splashscreen` (`setKeepOnScreenCondition` + `setOnExitAnimationListener`) | `values` / `values-v31` / `values-night` XML themes + `mdpi`–`xxxhdpi` icons with Android 12 circular safe-zone padding |
| **iOS** | `UIKit` launch storyboard overlay (`LaunchScreen.storyboard`) + `UIView.animateWithDuration` | `LaunchScreen.storyboard` + `Assets.xcassets` light/dark color set + `@1x`/`@2x`/`@3x` image set |
| **Desktop (JVM)** | Borderless native `JWindow` with rounded corners, HiDPI `@2x`, dark mode detection, `-splash:` handover & 60fps exit animations | `knativesplash/knativesplash.properties` + `@1x` and `@2x` Retina logo PNGs |
| **Web (JS / Wasm)** | Native DOM + GPU-accelerated CSS transitions on `#knativesplash-overlay` with DOM cleanup | `knativesplash.css`, `knativesplash-overlay.html`, logo assets, and optional marker-based `index.html` patching |

- **Zero Compose dependency required:** Works with Compose Multiplatform, SwiftUI, Jetpack Compose, Android Views, Swing, and Web HTML/JS/Wasm.
- **Idempotent `close()`:** Safe to call multiple times from anywhere.
- **Built-in exit animations:** `CloseAnimation.NONE`, `FADE`, `SLIDE_UP`, `SLIDE_DOWN`, and `SCALE_OUT`.

---

## Installation

### 1. Runtime Library

Add the runtime dependency to `commonMain` in your `build.gradle.kts`:

```kotlin
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation("io.github.john-safwat:knativesplash:0.1.0")
        }
    }
}
```

### 2. Gradle Plugin (Optional Native Asset Generator)

Apply the Gradle plugin to generate native splash themes, storyboards, desktop Retina assets, and web overlays from a single config:

```kotlin
plugins {
    id("io.github.john-safwat.knativesplash") version "0.1.0"
}
```

*(Ensure `mavenCentral()` is included in `pluginManagement.repositories` in `settings.gradle.kts`.)*

---

## Configuring Native Splash Assets

### Option A: Kotlin Gradle DSL

```kotlin
knativeSplash {
    backgroundColor.set("#FFFFFF")
    darkBackgroundColor.set("#121212")
    image.set(layout.projectDirectory.file("assets/splash_logo.png"))
    darkImage.set(layout.projectDirectory.file("assets/splash_logo_dark.png"))

    android {
        themeName.set("Theme.MyApp.Splash")
        postSplashScreenTheme.set("@style/Theme.MyApp")
    }
    ios {
        storyboardName.set("LaunchScreen")
        logoWidthPt.set(180)
        logoHeightPt.set(180)
    }
    desktop {
        windowWidth.set(480)
        windowHeight.set(320)
        cornerRadius.set(16)
    }
    web {
        elementId.set("knativesplash-overlay")
        indexHtmlFile.set(layout.projectDirectory.file("src/webMain/resources/index.html"))
    }
}
```

### Option B: YAML (`knativesplash.yaml`)

Generate a starter YAML config (just like `native_splash_screen_cli init`):

```bash
./gradlew initKNativeSplashConfig
```

Then run asset generation for all enabled platforms (or target a single platform):

```bash
./gradlew generateNativeSplash
# Or individually:
# ./gradlew generateAndroidNativeSplash
# ./gradlew generateIosNativeSplash
# ./gradlew generateDesktopNativeSplash
# ./gradlew generateWebNativeSplash
```

---

## Runtime Usage

### Common Code

Dismiss the native splash screen from shared Kotlin code once startup initialization or the first frame is ready:

```kotlin
import io.github.johnsafwat.knativesplash.CloseAnimation
import io.github.johnsafwat.knativesplash.KNativeSplash

// Optional: explicitly preserve splash screen while async work runs
KNativeSplash.preserve()

// Dismiss smoothly once ready
KNativeSplash.close(
    animation = CloseAnimation.FADE,
    durationMillis = 300L,
) {
    // Runs after the native exit animation completes
}
```

### Platform Entry Points

#### Android (`MainActivity.kt`)
Apply your generated `Theme.KNativeSplash` to the launcher `<activity>` in `AndroidManifest.xml`, then install before `super.onCreate`:

```kotlin
import io.github.johnsafwat.knativesplash.KNativeSplash
import io.github.johnsafwat.knativesplash.install

override fun onCreate(savedInstanceState: Bundle?) {
    KNativeSplash.install(this)
    super.onCreate(savedInstanceState)
    setContent { App() }
}
```

#### iOS (`AppDelegate` / `MainViewController`)
Right after making your `UIWindow` key and visible, call:

```kotlin
import io.github.johnsafwat.knativesplash.KNativeSplash
import io.github.johnsafwat.knativesplash.install

KNativeSplash.install(
    window = uiWindow,
    launchStoryboardName = "LaunchScreen",
)
```

#### Desktop JVM (`main.kt`)
Call `show()` at the top of `main()` — it automatically reads `knativesplash/knativesplash.properties` and `@2x` Retina assets generated by the Gradle plugin:

```kotlin
import io.github.johnsafwat.knativesplash.CloseAnimation
import io.github.johnsafwat.knativesplash.KNativeSplash
import io.github.johnsafwat.knativesplash.show

fun main() {
    KNativeSplash.show()
    // ... start Desktop app & call KNativeSplash.close(CloseAnimation.FADE) on first frame ...
}
```

#### Web (JS / Wasm)
Include the generated `knativesplash.css` and `#knativesplash-overlay` snippet in `index.html` (or configure `web.indexHtmlFile` to auto-inject it), then call `KNativeSplash.close(CloseAnimation.FADE)` from Kotlin when your app mounts.

---

## Development & Verification

```bash
# Run tests across JVM, Android host, iOS Simulator, and Gradle Plugin TestKit
./gradlew :knativesplash:jvmTest :knativesplash:testAndroidHostTest :knativesplash:iosSimulatorArm64Test :knativesplash-gradle-plugin:test

# Verify JS, WasmJs, and all iOS targets compile
./gradlew :knativesplash:compileKotlinJs :knativesplash:compileKotlinWasmJs :knativesplash:compileKotlinIosArm64 :knativesplash:compileKotlinIosX64

# Run the Desktop sample showcase
./gradlew :sample:run

# Verify Maven Local publications
./gradlew :knativesplash:publishToMavenLocal :knativesplash-gradle-plugin:publishToMavenLocal
```

See [PUBLISHING.md](./PUBLISHING.md) for Maven Central and **klibs.io** publishing instructions.

## License

Licensed under the [Apache License, Version 2.0](./LICENSE).
