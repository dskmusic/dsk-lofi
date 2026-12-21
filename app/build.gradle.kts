import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

val versionProps = Properties().apply { val f = rootProject.file("version.properties"); if (f.exists()) f.inputStream().use { load(it) } }
val appVersionName = ((findProperty("versionName") as String?) ?: versionProps.getProperty("versionName") ?: "1.61.0").trim()
val appVersionCode = ((findProperty("versionCode") as String?)?.toIntOrNull() ?: versionProps.getProperty("versionCode")?.toIntOrNull() ?: 61)
val releaseKeystore: String? = System.getenv("KEYSTORE_FILE")?.takeIf { it.isNotBlank() }
android {
    namespace = "com.dskmusic.dsklofi"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.dskmusic.dsklofi"
        minSdk = 24
        targetSdk = 36
        versionCode = 61
        versionName = "1.61"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Versión real de NewPipeExtractor (una sola fuente: el version catalog).
        buildConfigField("String", "NEWPIPE_VERSION", "\"${libs.versions.newpipe.get()}\"")
    }

    buildFeatures {
        buildConfig = true
    }

    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = file(releaseKeystore)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        isCoreLibraryDesugaringEnabled = true   // NewPipeExtractor usa java.time/java.nio (minSdk 24)
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_1_8) }
}

// Evita el error "Type androidx.annotation.experimental.R is defined multiple
// times": androidx.media:1.7.0 arrastra una annotation-experimental antigua
// que choca con la que piden material/appcompat. Forzamos una sola versión.
configurations.all {
    resolutionStrategy {
        force("androidx.annotation:annotation-experimental:1.4.1")
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)

    implementation(libs.onnxruntime.android)
    implementation(libs.jtransforms)

    // Notificación de reproducción (MediaSessionCompat + MediaStyle)
    implementation("androidx.media:media:1.7.0") {
        exclude(group = "androidx.annotation", module = "annotation-experimental")
    }

    // Búsqueda/scraping de letras (LRCLIB + Genius) — LyricsBridge
    implementation(libs.jsoup)

    // YouTube en el dispositivo (búsqueda + audio) — YoutubeBridge
    implementation(libs.newpipe)
    implementation(libs.okhttp)
    implementation(libs.jaudiotagger)
    coreLibraryDesugaring(libs.desugar)

    implementation("androidx.annotation:annotation-experimental:1.4.1")

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
