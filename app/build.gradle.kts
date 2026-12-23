import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// Release signing is optional and driven by environment variables (CI secrets) or Gradle
// properties (-PKEYSTORE_FILE=... etc.). Never commit keystores or passwords.
// Without a valid keystore + credentials, assembleRelease produces an unsigned APK so local
// builds and pull-request validation keep working cleanly.
val releaseKeystorePath =
    (System.getenv("KEYSTORE_FILE") ?: (findProperty("KEYSTORE_FILE") as? String))
        ?.takeIf { it.isNotBlank() }
val releaseKeystorePassword =
    (System.getenv("KEYSTORE_PASSWORD") ?: (findProperty("KEYSTORE_PASSWORD") as? String))
        ?.takeIf { it.isNotBlank() }
val releaseKeyAlias =
    (System.getenv("KEY_ALIAS") ?: (findProperty("KEY_ALIAS") as? String))
        ?.takeIf { it.isNotBlank() }
val releaseKeyPassword =
    (System.getenv("KEY_PASSWORD") ?: (findProperty("KEY_PASSWORD") as? String))
        ?.takeIf { it.isNotBlank() }

// Resolve relative paths from the app module first (CI decodes to app/typeway-release.jks and
// passes KEYSTORE_FILE=typeway-release.jks), then fall back to a repository-root-relative path.
val releaseKeystoreFile: File? = releaseKeystorePath?.let { path ->
    listOf(file(path), rootProject.file(path)).firstOrNull { it.isFile }
}
val hasReleaseSigning = releaseKeystoreFile != null &&
    !releaseKeystorePassword.isNullOrBlank() &&
    !releaseKeyAlias.isNullOrBlank() &&
    !releaseKeyPassword.isNullOrBlank()

if (releaseKeystorePath != null && !hasReleaseSigning) {
    logger.warn(
        "Release signing disabled: set KEYSTORE_FILE (existing keystore), KEYSTORE_PASSWORD, " +
            "KEY_ALIAS and KEY_PASSWORD to build a signed release APK.",
    )
}

android {
    namespace = "com.typeway.launcher"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.typeway.launcher"
        minSdk = 26
        targetSdk = 35
        versionCode = 13
        versionName = "1.0.0"
    }

    flavorDimensions += "distribution"
    productFlavors {
        create("github") {
            dimension = "distribution"
            buildConfigField("boolean", "ENABLE_IN_APP_UPDATER", "true")
            buildConfigField("String", "DISTRIBUTION_CHANNEL", "\"github\"")
        }
        create("galaxy") {
            dimension = "distribution"
            buildConfigField("boolean", "ENABLE_IN_APP_UPDATER", "false")
            buildConfigField("String", "DISTRIBUTION_CHANNEL", "\"galaxy\"")
        }
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = releaseKeystoreFile
                storePassword = releaseKeystorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.material.icons.extended)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
}
