plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val buildNummer = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()

// Wie bei HG6 Puls: Der Workflow legt die Schlüsseldatei aus dem Secret ALLROUNDER_KEYSTORE hier ab.
// Geheim ist die Datei selbst, das Passwort schützt nur das Dateiformat.
val schluessel = rootProject.file("signing.jks")

android {
    namespace = "de.allrounder.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "de.allrounder.app"
        minSdk = 31
        targetSdk = 35
        versionCode = buildNummer
        versionName = "0.2.$buildNummer"
    }

    signingConfigs {
        create("stabil") {
            storeFile = schluessel
            storePassword = "allrounder"
            keyAlias = "allrounder"
            keyPassword = "allrounder"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = if (schluessel.exists()) {
                signingConfigs.getByName("stabil")
            } else {
                signingConfigs.getByName("debug")
            }
        }
    }

    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}
