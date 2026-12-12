plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Ключ подписи берётся из переменных окружения (GitHub Secrets в CI).
// Без них сборка идёт стандартным debug-ключом.
val keystorePath: String? = System.getenv("FLOWKL_KEYSTORE_PATH")?.takeIf { it.isNotBlank() }

android {
    namespace = "com.flowkl"
    compileSdk = 35

    signingConfigs {
        if (keystorePath != null) {
            create("shared") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("FLOWKL_STORE_PASSWORD")
                keyAlias = System.getenv("FLOWKL_KEY_ALIAS")
                keyPassword = System.getenv("FLOWKL_KEY_PASSWORD")
            }
        }
    }

    defaultConfig {
        applicationId = "com.flowkl"
        minSdk = 26
        targetSdk = 35
        // Номер сборки из GitHub Actions: каждая новая сборка выше предыдущей, поэтому ставится как обновление.
        versionCode = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1
        versionName = "0.1.0"
    }

    buildTypes {
        debug {
            if (keystorePath != null) signingConfig = signingConfigs.getByName("shared")
        }
        release {
            isMinifyEnabled = false
            if (keystorePath != null) signingConfig = signingConfigs.getByName("shared")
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

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("com.google.android.material:material:1.12.0")
}
