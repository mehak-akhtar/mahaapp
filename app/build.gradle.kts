plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.google.gms.google.services)



}

android {
    namespace = "com.maha.zeedonutz"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.maha.zeedonutz"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    kotlinOptions {
        jvmTarget = "11"
    }

    buildFeatures {
        viewBinding = true
    }
    // ✅ FIXED: Added this block to ignore the duplicate JavaMail text files!
    packaging {
        resources {
            excludes += "META-INF/NOTICE.md"
            excludes += "META-INF/LICENSE.md"
            excludes += "META-INF/NOTICE.txt"
            excludes += "META-INF/LICENSE.txt"
        }
    }
}

dependencies {

    // ✅ Core Android (ONLY libs - no duplication)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)

    // Material Design (Required for your UI)
    implementation("com.google.android.material:material:1.11.0")

    // Firebase (Authentication & Database) - Assuming you will connect via Firebase Assistant
    implementation(platform("com.google.firebase:firebase-bom:32.7.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore") // or firebase-database

    // Location Services (For startup and checkout)
    implementation("com.google.android.gms:play-services-location:21.1.0")

    // Image Loading (For Supabase profile pictures & donuts)
    implementation("com.github.bumptech.glide:glide:4.16.0")

    // Coroutines (For background repository tasks)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
    implementation("com.github.bumptech.glide:glide:4.16.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    // JavaMail API for sending background emails
    implementation("com.sun.mail:android-mail:1.6.7")
    implementation("com.sun.mail:android-activation:1.6.7")

    // ADD THIS LINE INSTEAD: OSMDroid dependency:
    implementation("org.osmdroid:osmdroid-android:6.1.18")


    implementation("com.github.PhilJay:MPAndroidChart:v3.1.0") // 🔴 ADD THIS

    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.6.2")



    // Unit Testing
    testImplementation ("junit:junit:4.13.2")

    // Android Testing
    androidTestImplementation ("androidx.test.ext:junit:1.1.5")
    androidTestImplementation ("androidx.test:runner:1.5.2")

    implementation("com.google.ai.client.generativeai:generativeai:0.4.0")



    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("com.google.android.material:material:1.11.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    implementation("com.github.bumptech.glide:glide:4.16.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")


    implementation("com.google.code.gson:gson:2.10.1")
    implementation("androidx.recyclerview:recyclerview:1.3.2")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.7.3")

    implementation("com.google.android.gms:play-services-tasks:18.0.2")








}