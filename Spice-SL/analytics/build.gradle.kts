plugins {
    id("com.android.library")
    id("org.jlleitschuh.gradle.ktlint")
    id("com.google.devtools.ksp")
    id("com.google.dagger.hilt.android")
}

android {
    namespace = "org.medtroniclabs.uhis.app.analytics"
    compileSdk = 37

    defaultConfig {
        minSdk = 24
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Make exported Room schemas available to androidTest
    sourceSets {
        getByName("androidTest") {
            // AGP 9 / Kotlin 2.4 compatibility: replaced deprecated 'assets.srcDir' with 'assets.directories.add()'.
            assets.directories.add("$projectDir/schemas")
        }
    }

    buildTypes {
        getByName("release") {
            consumerProguardFiles("proguard-rules.pro")
        }
    }

    lint {
        disable += setOf("NullSafeMutableLiveData")
        // abortOnError = false
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        // Event timestamps use java.time. minSdk is 24, so desugaring has to be on in this module.
        isCoreLibraryDesugaringEnabled = true
    }
    // kotlinOptions removed: AGP 9 built-in Kotlin — jvmTarget follows compileOptions above.
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    // Provide Lifecycle lint checks here too (module-level)
    // lintChecks("androidx.lifecycle:lifecycle-runtime-lint:2.8.6")

    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.2")

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")

    val roomVersion = "2.7.2"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")
    androidTestImplementation("androidx.room:room-testing:$roomVersion")

    implementation("com.google.code.gson:gson:2.11.0")

    // Align with app (work-runtime-ktx is empty since 2.10)
    implementation("androidx.work:work-runtime:2.11.2")

    // Retrofit
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.11.0")

    implementation("com.jakewharton.timber:timber:5.0.1")

    // Dagger-Hilt (matches app module's version pin - 2.60.1 required for AGP 9)
    implementation("com.google.dagger:hilt-android:2.60.1")
    ksp("com.google.dagger:hilt-compiler:2.60.1")
    implementation("androidx.hilt:hilt-common:1.2.0")
    implementation("androidx.hilt:hilt-work:1.2.0")
    ksp("androidx.hilt:hilt-compiler:1.2.0")
}
