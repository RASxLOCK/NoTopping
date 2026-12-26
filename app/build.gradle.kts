import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

// AGP 9 has built-in Kotlin support, so no org.jetbrains.kotlin.android plugin is applied.
// The Compose compiler plugin (2.4.0) makes Gradle align the Kotlin Gradle plugin to 2.4.0.

val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystorePropsFile.exists()) {
        keystorePropsFile.inputStream().use(::load)
    }
}
val hasReleaseSigning = keystorePropsFile.exists()

android {
    namespace = "ras.notopping.lock"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "ras.notopping.lock"
        minSdk = 26
        targetSdk = 35
        versionCode = 5
        versionName = "1.0.4"
    }

    buildFeatures {
        compose = true
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            signingConfig = if (hasReleaseSigning) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        resources {
            excludes += setOf("META-INF/AL2.0", "META-INF/LGPL2.1")
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)

    // LSPosed API 101 (legacy libxposed API).
    // api MUST be compileOnly: the framework provides it at runtime.
    // service MUST be implementation: the settings app needs the provider/client.
    compileOnly(libs.libxposed.api)
    implementation(libs.libxposed.service)

    // Miuix settings UI.
    implementation(libs.miuix.ui)
    implementation(libs.miuix.preference)

    testImplementation(libs.junit)
}
