import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.google.gms.google.services)
    alias(libs.plugins.google.firebase.crashlytics)
    alias(libs.plugins.compose.compiler)
    id("com.google.devtools.ksp")
}

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.isFile) {
        file.inputStream().use { load(it) }
    }
}

fun signingProperty(name: String): String? =
    providers.environmentVariable(name).orNull?.takeIf { it.isNotBlank() }
        ?: localProperties.getProperty(name)?.takeIf { it.isNotBlank() }

android {
    namespace = "com.vivek.pokidex"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.vivek.pokidex"
        minSdk = 24
        targetSdk = 36
        versionCode = 5
        versionName = "1.2.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    val releaseStoreFilePath = signingProperty("KEYSTORE_FILE")
    val releaseStoreFile = releaseStoreFilePath?.let { rootProject.file(it) }
    val releaseStorePassword = signingProperty("KEYSTORE_PASSWORD")
    val releaseKeyAlias = signingProperty("KEY_ALIAS")
    val releaseKeyPassword = signingProperty("KEY_PASSWORD")

    signingConfigs {
        if (
            releaseStoreFile != null &&
            releaseStoreFile.isFile &&
            releaseStorePassword != null &&
            releaseKeyAlias != null &&
            releaseKeyPassword != null
        ) {
            create("release") {
                storeFile = releaseStoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        } else if (
            listOf(releaseStoreFilePath, releaseStorePassword, releaseKeyAlias, releaseKeyPassword)
                .any { it != null }
        ) {
            logger.warn(
                "Release signing is partially configured or KEYSTORE_FILE does not exist; " +
                    "release builds will be unsigned."
            )
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.findByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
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

dependencies {

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.core)
    implementation(libs.androidx.palette)


    // Coroutines
    implementation (libs.kotlinx.coroutines.core)
    implementation (libs.kotlinx.coroutines.android)


    //Serializer
    implementation(libs.moshi.kotlin)
    implementation(libs.firebase.crashlytics)
    ksp(libs.moshi.codegen)


    //NETWORKING
    implementation(libs.retrofit)
    implementation(libs.retrofit.moshi)

    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)



    //PAGING
    implementation(libs.paging.runtime)
    implementation(libs.paging.compose)



    //Image Loading
    implementation(libs.coil.compose)



    //DI
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)

    //Navigation
    implementation(libs.androidx.navigation.compose)



    //LOGGER
    implementation(libs.timber)

    //Database
//    implementation(libs.androidx.room.ktx)
//    implementation( libs.androidx.room.paging)
//    kapt(libs.androidx.room.compiler)







    //Testing Libs
    testImplementation(libs.junit)
    // shortcut: literal coordinate (kept in :app scope); move to libs.versions.toml next to coroutinesVersion.
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}
