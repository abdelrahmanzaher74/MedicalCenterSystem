import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// The signing key stays on the developer's computer. Without this file the release build is not signed.
val signing = rootProject.file("keystore.properties").takeIf { it.exists() }
    ?.let { file -> Properties().apply { file.inputStream().use(::load) } }
val server = providers.gradleProperty("server").get()

android {
    namespace = "io.github.abdelrahmanzaher74.medicalcenter"
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.abdelrahmanzaher74.medicalcenter"
        minSdk = 26
        targetSdk = 36
        versionCode = 3
        versionName = "3.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        androidResources.localeFilters += listOf("en", "ar")
        buildConfigField("String", "SERVER", "\"$server\"")
        // Plain http is allowed only in a build made for a server on the developer's computer
        manifestPlaceholders["plainHttp"] = server.startsWith("http://").toString()
    }

    signingConfigs {
        if (signing != null) {
            create("release") {
                storeFile = rootProject.file(signing.getProperty("file"))
                storePassword = signing.getProperty("password")
                keyAlias = signing.getProperty("alias")
                keyPassword = signing.getProperty("password")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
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
    packaging.resources.excludes += setOf("META-INF/versions/**", "META-INF/*.version", "META-INF/LICENSE*", "kotlin/**", "okhttp3/**")
    testOptions.unitTests.isIncludeAndroidResources = true
    lint {
        abortOnError = true
        disable += listOf("GradleDependency", "AndroidGradlePluginVersion", "NewerVersionAvailable")
    }
}

// Robolectric would download its Android in the middle of a test, and the test fails when that does. Gradle tries again and keeps it
val androidForTests: Configuration by configurations.creating { isTransitive = false }
val copyAndroidForTests = tasks.register<Sync>("androidForTests") {
    from(androidForTests)
    into(layout.buildDirectory.dir("android-for-tests"))
}
tasks.withType<Test>().configureEach {
    dependsOn(copyAndroidForTests)
    systemProperty("robolectric.offline", "true")
    systemProperty("robolectric.dependency.dir", layout.buildDirectory.dir("android-for-tests").get().asFile.path)
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.navigation.compose)
    implementation(libs.coroutines.android)
    implementation(libs.serialization.json)
    implementation(libs.okhttp)

    debugImplementation(libs.compose.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    androidForTests(libs.robolectric.android)
    testImplementation(libs.test.junit)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.mockwebserver)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.test.junit4)

    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.test.junit4)
    androidTestImplementation(libs.test.runner)
    androidTestImplementation(libs.test.junit)
}
