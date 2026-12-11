import com.vanniktech.maven.publish.SonatypeHost
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    `java-gradle-plugin`
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.mavenPublish)
}

val libraryGroup: String by project
val libraryVersion: String by project
val githubRepoUrl: String by project
val developerId: String by project
val developerName: String by project
val developerUrl: String by project

group = libraryGroup
version = libraryVersion

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}

gradlePlugin {
    plugins {
        create("knativeSplash") {
            id = "io.github.john-safwat.knativesplash"
            implementationClass = "io.github.johnsafwat.knativesplash.gradle.KNativeSplashPlugin"
            displayName = "KNativeSplash Gradle Plugin"
            description =
                "Generates native splash screen resources and configs for Android, iOS, Desktop (JVM), and Web (JS/Wasm)."
        }
    }
}

dependencies {
    testImplementation(libs.kotlin.test.junit)
    testImplementation(gradleTestKit())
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

    coordinates(libraryGroup, "knativesplash-gradle-plugin", libraryVersion)

    pom {
        name.set("KNativeSplash Gradle Plugin")
        description.set(
            "Gradle plugin that generates native splash screen resources, storyboards, XML themes, " +
                "Retina desktop assets, and HTML/CSS overlays for Kotlin Multiplatform projects.",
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
