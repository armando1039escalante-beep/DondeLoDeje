plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.dondelodeje.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.dondelodeje.app"
        minSdk = 24
        targetSdk = 36
        versionCode = 2
        versionName = "1.1.0"
    }

    // Upload key for Google Play. CI decrypts keystore/upload-keystore.jks.enc and sets these variables.
    val uploadStore = System.getenv("DLD_KEYSTORE")
    val uploadPassword = System.getenv("DLD_KEYSTORE_PASSWORD")
    signingConfigs {
        if (uploadStore != null && uploadPassword != null) {
            create("upload") {
                storeFile = file(uploadStore)
                storePassword = uploadPassword
                keyAlias = "upload"
                keyPassword = uploadPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Signed with the upload key when available (Google Play); otherwise with the debug key for testing.
            signingConfig = signingConfigs.findByName("upload") ?: signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        buildConfig = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("androidx.webkit:webkit:1.12.1")
    implementation("androidx.exifinterface:exifinterface:1.3.7")
    implementation("com.android.billingclient:billing:8.0.0")
    // Billing pulls an old Fragment library; the Activity Result APIs need 1.3.0+.
    implementation("androidx.fragment:fragment-ktx:1.8.5")
}
