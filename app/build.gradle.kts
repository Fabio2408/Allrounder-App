plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val buildNummer = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()
val keystorePfad: String? = System.getenv("SIGNING_KEYSTORE_PATH")

android {
    namespace = "de.allrounder.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "de.allrounder.app"
        minSdk = 31
        targetSdk = 35
        versionCode = buildNummer
        versionName = "0.1.$buildNummer"
    }

    signingConfigs {
        if (keystorePfad != null) {
            create("stabil") {
                storeFile = file(keystorePfad)
                storePassword = System.getenv("SIGNING_STORE_PASSWORD")
                keyAlias = System.getenv("SIGNING_KEY_ALIAS")
                keyPassword = System.getenv("SIGNING_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            if (keystorePfad != null) {
                signingConfig = signingConfigs.getByName("stabil")
            }
        }
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}
