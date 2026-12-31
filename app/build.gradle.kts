import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
}

// Enable the Firebase google-services plugin only once google-services.json is
// present, so the build stays green before the user drops the file in.
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

/**
 * Reads a secret from (in order): gradle-secrets.properties (git-ignored),
 * a Gradle project property (-PNAME=value / ~/.gradle/gradle.properties),
 * or the supplied default. Never hard-code real keys in this file.
 */
fun secret(name: String, defaultValue: String = ""): String {
    val secretsFile = rootProject.file("gradle-secrets.properties")
    val fromFile = if (secretsFile.exists()) {
        secretsFile.readLines()
            .map { it.trim() }
            .firstOrNull { it.startsWith("$name=") }
            ?.substringAfter("$name=", "")
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
    } else null
    return fromFile
        ?: (project.findProperty(name) as? String)?.takeIf { it.isNotBlank() }
        ?: defaultValue
}

fun wsUrlFor(apiBaseUrl: String): String {
    val root = apiBaseUrl.trimEnd('/').removeSuffix("/api").trimEnd('/')
    return when {
        root.startsWith("https://") -> "wss://" + root.removePrefix("https://") + "/ws"
        root.startsWith("http://") -> "ws://" + root.removePrefix("http://") + "/ws"
        else -> "$root/ws"
    }
}

// Release signing material lives outside version control (keystore.properties is git-ignored).
val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        keystorePropertiesFile.inputStream().use { load(it) }
    }
}
val hasReleaseKeystore = keystorePropertiesFile.exists() &&
    keystoreProperties.getProperty("storeFile")?.isNotBlank() == true

val geminiApiKey: String = secret("GEMINI_API_KEY", "YOUR_API_KEY_HERE")
val openAiApiKey: String = secret("OPENAI_API_KEY", "")
val openAiBaseUrl: String = secret("OPENAI_BASE_URL", "https://api.openai.com/v1/chat/completions")
val openAiModel: String = secret("OPENAI_MODEL", "gpt-3.5-turbo")
val geminiBaseUrl: String = secret(
    "GEMINI_BASE_URL",
    "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions"
)
val geminiModel: String = secret("GEMINI_MODEL", "gemini-2.5-flash")
// No hard-coded fallback key: a key committed to source control must be treated as leaked.
val mapsApiKey: String = secret("MAPS_API_KEY", "")

// Backend endpoints. Debug defaults to the Android emulator host loopback (10.0.2.2);
// on a physical device set RAFIQ_DEBUG_API_BASE_URL in gradle-secrets.properties to
// http://<your-computer-lan-ip>:3000/api/. Release must be an HTTPS endpoint.
val debugApiBaseUrl: String = secret("RAFIQ_DEBUG_API_BASE_URL", "http://10.0.2.2:3000/api/")
val releaseApiBaseUrl: String = secret("RAFIQ_RELEASE_API_BASE_URL", "https://api.rafiq.app/api/")

android {
    namespace = "com.rafiq.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.rafiq.app"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        manifestPlaceholders["MAPS_API_KEY"] = mapsApiKey

        buildConfigField("String", "GEMINI_API_KEY", "\"$geminiApiKey\"")
        buildConfigField("String", "OPENAI_API_KEY", "\"$openAiApiKey\"")
        buildConfigField("String", "OPENAI_BASE_URL", "\"$openAiBaseUrl\"")
        buildConfigField("String", "OPENAI_MODEL", "\"$openAiModel\"")
        buildConfigField("String", "GEMINI_BASE_URL", "\"$geminiBaseUrl\"")
        buildConfigField("String", "GEMINI_MODEL", "\"$geminiModel\"")
        buildConfigField("String", "MAPS_API_KEY", "\"$mapsApiKey\"")
    }

    signingConfigs {
        if (hasReleaseKeystore) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (hasReleaseKeystore) {
                signingConfig = signingConfigs.getByName("release")
            }
            buildConfigField("String", "API_BASE_URL", "\"$releaseApiBaseUrl\"")
            buildConfigField("String", "WS_URL", "\"${wsUrlFor(releaseApiBaseUrl)}\"")
            buildConfigField("boolean", "IS_DEBUG_BUILD", "false")
        }
        debug {
            buildConfigField("String", "API_BASE_URL", "\"$debugApiBaseUrl\"")
            buildConfigField("String", "WS_URL", "\"${wsUrlFor(debugApiBaseUrl)}\"")
            buildConfigField("boolean", "IS_DEBUG_BUILD", "true")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // Navigation
    implementation(libs.androidx.navigation.compose)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)

    // Room
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    // DataStore
    implementation(libs.androidx.datastore.preferences)

    // Coroutines
    implementation(libs.kotlinx.coroutines.android)

    // Location
    implementation("com.google.android.gms:play-services-location:21.3.0")

    // Firebase
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.database)
    implementation(libs.firebase.messaging)

    // MediaPipe Gesture Recognizer
    implementation(libs.mediapipe.tasks.vision)

    // CameraX
    implementation(libs.camerax.core)
    implementation(libs.camerax.camera2)
    implementation(libs.camerax.lifecycle)
    implementation(libs.camerax.view)

    // osmdroid (OpenStreetMap — no API key required)
    implementation(libs.osmdroid.android)

    // Google Maps SDK — live tracking (key from gradle-secrets.properties / -PMAPS_API_KEY)
    implementation(libs.play.services.maps)

    // Google Pay — sandbox payment scaffold
    implementation(libs.play.services.wallet)

    // Retrofit + OkHttp
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation(libs.okhttp.core)
    implementation(libs.okhttp.logging)
    implementation(libs.gson)

    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
