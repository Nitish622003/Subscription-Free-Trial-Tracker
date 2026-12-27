import java.util.Properties
import org.gradle.api.tasks.testing.Test

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.roborazzi)
}

val keystorePropsFile = rootProject.file("key.properties")
val keystoreProps = Properties().apply {
    if (keystorePropsFile.exists()) keystorePropsFile.inputStream().use { load(it) }
}

android {
    namespace = "com.app.myapplication"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.nitish.renewals"
        minSdk = 24
        targetSdk = 37
        versionCode = 2
        versionName = "1.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // Google Sign-In server (web) client id: set from your Firebase project's
        // OAuth 2.0 Web client id once google-services.json lands (see README).
        // Empty = Google button hidden; email/guest flows keep working.
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"\"" )
    }

    signingConfigs {
        create("release") {
            if (keystorePropsFile.exists()) {
                storeFile = file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // Local builds without key.properties fall back to the debug key so the
            // minified APK can be sideloaded over an existing debug install. Add
            // key.properties with a real release key before publishing.
            signingConfig = if (keystorePropsFile.exists()) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            optimization {
                enable = true
                // Full R8 optimization (the default "**" scope). The previous
                // androidx/kotlin/kotlinx-only scope produced an IllegalAccessError at
                // launch (kotlin.sequences class extending an inaccessible package-private
                // superclass); keep rules cover the reflection surfaces instead.
                packageScope = setOf("**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
        // java.time (LocalDate) on API 24-25 via desugaring
        isCoreLibraryDesugaringEnabled = true
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    androidResources {
        // Ship only the four maintained locales; drops translations bundled by
        // Play Services / AndroidX / Firebase for other languages.
        localeFilters += listOf("en", "es", "hi", "pt-rBR")
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
}

// Robolectric native-graphics rendering for Roborazzi JVM screenshot tests.
// JDK 17+ strongly encapsulates internals Robolectric reflects into, on every test JVM.
// Heavy Roborazzi snapshot suites are skipped on quick local `:app:testDebugUnitTest` runs
// unless `-PrunSnapshots=true`, a Roborazzi task/property, `CI=true`, or an explicit
// Snapshot `--tests` filter is requested.
val runSnapshots = providers.gradleProperty("runSnapshots").orNull?.toBooleanStrictOrNull() == true ||
    providers.environmentVariable("CI").orNull?.toBooleanStrictOrNull() == true ||
    gradle.startParameter.taskNames.any { it.contains("Roborazzi", ignoreCase = true) } ||
    listOf("roborazzi.test.record", "roborazzi.test.verify", "roborazzi.test.compare").any {
        providers.gradleProperty(it).orNull?.toBooleanStrictOrNull() == true
    } ||
    gradle.startParameter.taskRequests.any { req ->
        req.args.any { arg -> arg.contains("SnapshotTest") }
    }

tasks.withType<Test>().configureEach {
    if (!runSnapshots) {
        filter {
            excludeTestsMatching("com.app.myapplication.*SnapshotTest")
        }
    }
    systemProperty("robolectric.pixelCopyRenderMode", "hardware")
    maxHeapSize = "1536m"
    jvmArgs(
        "--add-opens", "java.base/java.lang=ALL-UNNAMED",
        "--add-opens", "java.base/java.lang.reflect=ALL-UNNAMED",
        "--add-opens", "java.base/java.io=ALL-UNNAMED",
        "--add-opens", "java.base/java.nio=ALL-UNNAMED",
        "--add-opens", "java.base/java.nio.charset=ALL-UNNAMED",
        "--add-opens", "java.base/java.util=ALL-UNNAMED",
        "--add-opens", "java.base/java.util.concurrent=ALL-UNNAMED",
        "--add-opens", "java.base/java.util.concurrent.atomic=ALL-UNNAMED",
        "--add-opens", "java.base/jdk.internal.util=ALL-UNNAMED",
        "--add-opens", "java.base/sun.nio.ch=ALL-UNNAMED",
        "--add-opens", "java.base/sun.nio.cs=ALL-UNNAMED",
        "--add-opens", "java.base/sun.security.ssl=ALL-UNNAMED",
        "--add-opens", "java.base/sun.security.util=ALL-UNNAMED",
        "--add-opens", "java.desktop/java.awt.font=ALL-UNNAMED",
        "--add-opens", "java.desktop/java.awt.image=ALL-UNNAMED"
    )
}

ksp {
    // Exported Room schemas are committed under app/schemas for migration review/tests.
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    // Expressive tonal color engine + squircle geometry for the 3-layer Home.
    implementation(libs.materialKolor)
    implementation(libs.squircleShape)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    // App dependencies (Renewal Tracker MVP)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    // v1.1 backend: Firebase Auth (auth only, no google-services plugin yet) + ML Kit OCR
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    // Play Services variant of ML Kit text recognition: same on-device model and
    // accuracy, but the ~39 MB of per-ABI OCR native libs live in Play Services
    // instead of the APK. Falls back to the localized scan error if unavailable.
    implementation(libs.play.services.mlkit.text.recognition)
    implementation(libs.androidx.biometric)
    implementation(libs.billingclient)
    implementation(libs.glance.appwidget)
    implementation(libs.glance.material3)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    // googleid catalogued but deliberately NOT wired: 1.2.1 ships Kotlin 2.4 metadata
    // which the project's Kotlin 2.2.10 compiler rejects at compile time. The
    // play-services-auth provider supplies the Google credential at runtime;
    // re-add `implementation(libs.googleid)` after a Kotlin 2.4 upgrade.
    coreLibraryDesugaring(libs.desugar.jdk.libs)
    testImplementation(libs.junit)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}