import com.vanniktech.maven.publish.SonatypeHost
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.mavenPublish)
    alias(libs.plugins.klibsIoNotifier)
}

val libraryGroup: String by project
val libraryVersion: String by project
val githubRepoUrl: String by project
val developerId: String by project
val developerName: String by project
val developerUrl: String by project

kotlin {
    applyDefaultHierarchyTemplate()

    iosArm64()
    iosSimulatorArm64()
    iosX64()

    jvm {
        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
    }

    js {
        browser()
    }

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
    }

    androidLibrary {
        namespace = "io.github.johnsafwat.knativesplash"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()

        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }

        withHostTest {}
    }

    sourceSets {
        commonMain.dependencies {
            // Pure Kotlin Multiplatform runtime — zero heavy dependencies
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        androidMain.dependencies {
            implementation(libs.androidx.core.splashscreen)
        }
        webMain.dependencies {
            implementation(libs.kotlinx.browser)
        }
        jvmTest.dependencies {
            implementation(libs.kotlin.test.junit)
        }
    }
}

mavenPublishing {
    publishToMavenCentral(SonatypeHost.CENTRAL_PORTAL)

    val hasSigningConfig = providers.gradleProperty("signingInMemoryKey").isPresent ||
        providers.gradleProperty("signing.keyId").isPresent ||
        providers.gradleProperty("signing.gnupg.keyName").isPresent ||
        providers.environmentVariable("ORG_GRADLE_PROJECT_signingInMemoryKey").isPresent
    val isCentralPublish = gradle.startParameter.taskNames.any {
        it.contains("MavenCentral", ignoreCase = true) || it.contains("Release", ignoreCase = true)
    }
    if (hasSigningConfig || isCentralPublish) {
        signAllPublications()
    }

    coordinates(libraryGroup, "knativesplash", libraryVersion)

    pom {
        name.set("KNativeSplash")
        description.set(
            "Native splash screen runtime and exit animations for Kotlin Multiplatform " +
                "(Android, iOS, Desktop JVM, and Web JS/Wasm).",
        )
        inceptionYear.set("2026")
        url.set(githubRepoUrl)
        licenses {
            license {
                name.set("The Apache License, Version 2.0")
                url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                distribution.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
            }
        }
        developers {
            developer {
                id.set(developerId)
                name.set(developerName)
                url.set(developerUrl)
            }
        }
        scm {
            url.set(githubRepoUrl)
            connection.set("scm:git:${githubRepoUrl.replace("https://", "git://")}.git")
            developerConnection.set("scm:git:ssh://git@${githubRepoUrl.removePrefix("https://")}.git")
        }
    }
}
