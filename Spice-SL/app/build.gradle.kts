import java.util.Properties

val envProperties = Properties()
val envFile = rootProject.file("environment.properties")
if (envFile.exists()) {
    envFile.inputStream().use { envProperties.load(it) }
}

plugins {
    id("com.android.application")
    // kotlin-android removed: AGP 9 built-in Kotlin — re-adding it fails configure.
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.parcelize")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.dagger.hilt.android")
    id("com.google.gms.google-services")
    id("com.google.firebase.crashlytics")
    id("org.jlleitschuh.gradle.ktlint")
    id("com.google.devtools.ksp")
}

android {

    namespace = "org.medtroniclabs.uhis"
    compileSdk = 37
    ndkVersion = "26.1.10909125"

    defaultConfig {
        applicationId = "org.medtroniclabs.uhis"
        minSdk = 24
        targetSdk = 37
        versionCode = 47
        versionName = "1.10.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        multiDexEnabled = true
        resValue("color", "toolbar_color", "#2514BE")
    }

    lint {
        disable += setOf("NullSafeMutableLiveData")
        // abortOnError = false // <- enable if you need CI to pass while stabilizing
    }

    signingConfigs {
        val prodKeyAlias = envProperties["PROD_JKS_ALIAS"].toString()
        val prodKeyPassword = envProperties["PROD_JKS_KEY_PASSWORD"].toString()
        val prodStorePassword = envProperties["PROD_JKS_STORE_PASSWORD"].toString()

        val stagingKeyAlias = envProperties["STAGE_JKS_ALIAS"].toString()
        val stagingKeyPassword = envProperties["STAGE_JKS_KEY_PASSWORD"].toString()
        val stagingStorePassword = envProperties["STAGE_JKS_STORE_PASSWORD"].toString()

        val nonProdKeyAlias = envProperties["NON_PROD_JKS_ALIAS"].toString()
        val nonProdKeyPassword = envProperties["NON_PROD_JKS_PASSWORD"].toString()
        val nonProdStorePassword = envProperties["NON_PROD_JKS_STORE_PASSWORD"].toString()

        // Signing Key for Prod Release
        create("production") {
            keyAlias = prodKeyAlias
            keyPassword = prodKeyPassword
            storePassword = prodStorePassword
            storeFile = file("keystore/uhis_production.p12")
        }
        // Signing Key for Staging Release
        create("staging") {
            keyAlias = stagingKeyAlias
            keyPassword = stagingKeyPassword
            storePassword = stagingStorePassword
            storeFile = file("keystore/uhis_staging.p12")
        }
        // Signing key for Dev/QA
        create("nonProd") {
            if (envFile.exists()) {
                keyAlias = nonProdKeyAlias
                keyPassword = nonProdKeyPassword
                storePassword = nonProdStorePassword
                storeFile = file("keystore/uhis_non_prod.p12")
            } else {
                // No environment.properties (fresh clone, CI): sign with the default debug key so the APK still builds.
                initWith(signingConfigs.getByName("debug"))
            }
        }
    }

    flavorDimensions += "version"
    productFlavors {
        create("dev") {
            isDefault = true
            dimension = "version"
            applicationIdSuffix = ".dev"
            resValue("string", "app_name", "SPICE Dev")
            signingConfig = signingConfigs.getByName("nonProd")
            // AGP 9: moved from applicationVariants.all (legacy API unavailable). Same env values.
            buildConfigField("String", "API_BASE_URL", "\"${envProperties["UHIS_DEV_API_BASE_URL"]}\"")
            buildConfigField("String", "ADMIN_BASE_URL", "\"${envProperties["UHIS_DEV_ADMIN_BASE_URL"]}\"")
            buildConfigField("String", "SALT", "\"${envProperties["UHIS_DEV_SALT_KEY"]}\"")
            buildConfigField("String", "ROOM_DB_ENCRYPTION_KEY", "\"${envProperties["UHIS_DEV_DB_ENCRYPTION_KEY"]}\"")
        }
        create("qa") {
            dimension = "version"
            applicationIdSuffix = ".dev"
            resValue("string", "app_name", "SPICE QA")
            signingConfig = signingConfigs.getByName("nonProd")
            // AGP 9: moved from applicationVariants.all (legacy API unavailable). Same env values.
            buildConfigField("String", "API_BASE_URL", "\"${envProperties["UHIS_QA_API_BASE_URL"]}\"")
            buildConfigField("String", "ADMIN_BASE_URL", "\"${envProperties["UHIS_QA_ADMIN_BASE_URL"]}\"")
            buildConfigField("String", "SALT", "\"${envProperties["UHIS_QA_SALT_KEY"]}\"")
            buildConfigField("String", "ROOM_DB_ENCRYPTION_KEY", "\"${envProperties["UHIS_QA_DB_ENCRYPTION_KEY"]}\"")
        }
        create("staging") {
            dimension = "version"
            applicationIdSuffix = ".staging"
            signingConfig = signingConfigs.getByName("staging")
            resValue("string", "app_name", "SPICE Training")
            resValue("color", "toolbar_color", "#f1b192")
            // AGP 9: moved from applicationVariants.all (legacy API unavailable). Same env values.
            buildConfigField("String", "API_BASE_URL", "\"${envProperties["UHIS_STAGE_API_BASE_URL"]}\"")
            buildConfigField("String", "ADMIN_BASE_URL", "\"${envProperties["UHIS_STAGE_ADMIN_BASE_URL"]}\"")
            buildConfigField("String", "SALT", "\"${envProperties["UHIS_STAGE_SALT_KEY"]}\"")
            buildConfigField("String", "ROOM_DB_ENCRYPTION_KEY", "\"${envProperties["UHIS_STAGE_DB_ENCRYPTION_KEY"]}\"")
        }
        create("bracStaging") {
            dimension = "version"
            applicationIdSuffix = ".staging"
            signingConfig = signingConfigs.getByName("staging")
            resValue("string", "app_name", "SPICE Training")
            resValue("color", "toolbar_color", "#f1b192")
            // AGP 9: moved from applicationVariants.all (legacy API unavailable). Same env values.
            buildConfigField("String", "API_BASE_URL", "\"${envProperties["UHIS_BRAC_STAGE_API_BASE_URL"]}\"")
            buildConfigField("String", "ADMIN_BASE_URL", "\"${envProperties["UHIS_BRAC_STAGE_ADMIN_BASE_URL"]}\"")
            buildConfigField("String", "SALT", "\"${envProperties["UHIS_BRAC_STAGE_SALT_KEY"]}\"")
            buildConfigField("String", "ROOM_DB_ENCRYPTION_KEY", "\"${envProperties["UHIS_BRAC_STAGE_DB_ENCRYPTION_KEY"]}\"")
        }
        create("production") {
            dimension = "version"
            signingConfig = signingConfigs.getByName("production")
            // AGP 9: moved from applicationVariants.all (legacy API unavailable). Same env values.
            buildConfigField("String", "API_BASE_URL", "\"${envProperties["UHIS_PROD_API_BASE_URL"]}\"")
            buildConfigField("String", "ADMIN_BASE_URL", "\"${envProperties["UHIS_PROD_ADMIN_BASE_URL"]}\"")
            buildConfigField("String", "SALT", "\"${envProperties["UHIS_PROD_SALT_KEY"]}\"")
            buildConfigField("String", "ROOM_DB_ENCRYPTION_KEY", "\"${envProperties["UHIS_PROD_DB_ENCRYPTION_KEY"]}\"")
        }
    }

    // One block after productFlavors so flavor names (qa, bracStaging, …) already exist.
    sourceSets {
        getByName("androidTest") {
            // AGP 9 / Kotlin 2.4 compatibility: replaced deprecated 'assets.srcDir' with 'assets.directories.add()'
            assets.directories.add("$projectDir/schemas")
        }
        maybeCreate("bracStaging").apply {
            res.directories.add("src/staging/res")
        }
        listOf("qa", "staging", "bracStaging", "production").forEach { flavor ->
            getByName(flavor).kotlin.directories.add("src/nonDev/kotlin")
        }
    }

    androidComponents {
        beforeVariants(selector().withBuildType("debug")) { variantBuilder ->
            // If the flavor is 'production/staging', disable the debug variant
            if (variantBuilder.productFlavors.any { it.second == "production" }) {
                variantBuilder.enable = false
            }
        }
    }

    buildTypes {
        debug {
            // This helps to use the signingConfig added for different variants
            // instead of using default android debug keystore
            // AGP 9: applicationVariants.all removed from here — BuildConfig set on flavors above.
            signingConfig = null
            isDebuggable = true
        }
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }
    // kotlinOptions removed: AGP 9 built-in Kotlin — jvmTarget follows compileOptions above.

    buildFeatures {
        viewBinding = true
        buildConfig = true
        compose = true
        // AGP 9 defaults resValues=false; without this, resValue() fails configure.
        resValues = true
    }

    packaging {
        jniLibs {
            // Extract SQLCipher from APK/AAB splits at install time. Zetetic
            // recommends this for intermittent libsqlcipher.so load failures
            // seen while apps packaged as AABs are updated.
            // https://discuss.zetetic.net/t/sqlcipher-for-android-and-unsatisfiedlinkerror/7072
            // Refer SqlCipherLibraryLoader.kt
            useLegacyPackaging = true
        }
    }

    bundle {
        // Disabling splitting the APK based on language
        // as we have dynamic switching of language on runtime
        language {
            enableSplit = false
        }
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {

    implementation(project(":analytics"))

    // Provide Lifecycle lint to avoid detector crashes
    // lintChecks("androidx.lifecycle:lifecycle-runtime-lint:2.8.6")

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")

    implementation("androidx.hilt:hilt-common:1.2.0")
    implementation("androidx.hilt:hilt-navigation-compose:1.2.0")
    implementation("androidx.hilt:hilt-work:1.2.0")

    // Use only the KTX artifact and align to latest you used elsewhere
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("androidx.fragment:fragment-ktx:1.8.4")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")

    // Dagger-Hilt
    // Hilt 2.60.1 required for AGP 9; ≤2.58 fails with "Android BaseExtension not found".
    implementation("com.google.dagger:hilt-android:2.60.1")
    ksp("com.google.dagger:hilt-compiler:2.60.1")
    ksp("androidx.hilt:hilt-compiler:1.2.0")

    // Retrofit & OkHttp
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    // Pin Gson explicitly: converter-gson 2.9.0 resolves 2.8.5, which lacks ToNumberPolicy / JsonParser.parseString
    implementation("com.google.code.gson:gson:2.11.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.11.0")

    // Room
    implementation("androidx.room:room-runtime:2.7.2")
    ksp("androidx.room:room-compiler:2.7.2")
    implementation("androidx.room:room-ktx:2.7.2")
    androidTestImplementation("androidx.room:room-testing:2.7.2")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test:rules:1.6.1")

    // Coroutines & Lifecycle
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.6")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")

    // Glide
    implementation("com.github.bumptech.glide:glide:4.16.0")

    // Flexbox Layout
    implementation("com.google.android.flexbox:flexbox:3.0.0")

    // Lottie
    implementation("com.airbnb.android:lottie:6.5.0")

    implementation("com.jakewharton.timber:timber:5.0.1")
    implementation("joda-time:joda-time:2.12.5")

    // Firebase
    implementation(platform("com.google.firebase:firebase-bom:33.4.0"))
    implementation("com.google.firebase:firebase-analytics")
    implementation("com.google.firebase:firebase-crashlytics")

    implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.1.0")
    implementation("androidx.core:core-splashscreen:1.0.1")

    // Security
    implementation("androidx.security:security-crypto-ktx:1.1.0-alpha06")

    // WorkManager
    // work-runtime-ktx is empty since 2.10; coroutine APIs live in work-runtime
    implementation("androidx.work:work-runtime:2.11.2")

    // Desugaring
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.2")

    implementation("com.google.android.gms:play-services-location:21.3.0")

    // Pagination
    implementation("androidx.paging:paging-runtime-ktx:3.3.2")
    implementation("androidx.paging:paging-compose:3.3.2")

    // SQLCipher & SQLite KTX
    implementation("net.zetetic:sqlcipher-android:4.10.0@aar")
    implementation("androidx.sqlite:sqlite-ktx:2.4.0")

    // In-app update
    implementation("com.google.android.play:app-update:2.1.0")
    implementation("com.google.android.play:app-update-ktx:2.1.0")

    // NCD
    implementation("io.github.mrherintsoahasina:flextools:1.0.3") {
        exclude(group = "com.google.android", module = "flexbox")
    }

    // Charts
    implementation("com.github.PhilJay:MPAndroidChart:v3.1.0")

    // Loading progress
    implementation("com.github.ybq:Android-SpinKit:1.4.0")

    // Compose BOM + libs
    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)
    testImplementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.activity:activity-compose")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose")
    implementation("androidx.compose.runtime:runtime-livedata")

    // Type-safe Navigation Compose (navigation<T>/composable<T>/navigate(T) need Navigation 2.8+,
    // a plain hilt-navigation-compose does not guarantee that) + serialization for the routes.
    implementation("androidx.navigation:navigation-compose:2.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-collections-immutable:0.4.0")

    implementation("io.github.g00fy2.quickie:quickie-bundled:1.11.0")

    implementation("com.google.accompanist:accompanist-themeadapter-material3:0.28.0")

    // Debug / Test for Compose
    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.compose.ui:ui-test")
}
