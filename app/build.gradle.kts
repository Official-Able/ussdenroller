plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.company.ussdenroller"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.company.ussdenroller"
        minSdk = 26
        targetSdk = 34
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    flavorDimensions.add("tier")
    productFlavors {
        create("standard") {
            dimension = "tier"
            versionCode = 1
            versionName = "1.1"
            // This flavor starts directly at MainActivity
            manifestPlaceholders["mainActivityName"] = ".MainActivity"
            manifestPlaceholders["loginActivityName"] = ".LoginActivity"
            manifestPlaceholders["isStandard"] = "true"
        }
        create("corporate") {
            dimension = "tier"
            applicationIdSuffix = ".pro"
            versionCode = 2
            versionName = "2.0-alpha"
            // This flavor starts at LoginActivity
            manifestPlaceholders["mainActivityName"] = ".LoginActivity"
            manifestPlaceholders["loginActivityName"] = ".MainActivity"
            manifestPlaceholders["isStandard"] = "false"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        debug {
            applicationVariants.all {
                val variant = this
                variant.outputs.all {
                    val output = this as com.android.build.gradle.internal.api.ApkVariantOutputImpl
                    output.outputFileName = "UssdEnroller-${variant.flavorName}-${variant.versionName}.apk"
                }
            }
        }
    }

    buildFeatures { compose = true }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.14" }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions { jvmTarget = "11" }

    configurations.all {
        resolutionStrategy {
            force("com.microsoft.identity.client:msal:2.0.8")
            exclude(group = "com.microsoft.device.display", module = "display-mask")
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.4")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation(platform("androidx.compose:compose-bom:2024.09.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("com.microsoft.identity.client:msal:2.0.8")
    implementation("com.microsoft.graph:microsoft-graph:5.80.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
