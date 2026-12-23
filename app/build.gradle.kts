plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "io.github.srobs_dev.namey"
    compileSdk = 37

    defaultConfig {
        applicationId = "io.github.srobs_dev.namey"
        minSdk = 26
        targetSdk = 37
        versionCode = 5
        versionName = "0.4.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            // The same code has to give the same APK everywhere, so that F-Droid can confirm our signed one.
            vcsInfo.include = false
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

    androidResources {
        // Lets Android 13 and newer offer the app's languages in the phone's settings.
        generateLocaleConfig = true
    }

    packaging {
        // Stripping depends on whether the NDK is installed, so the libraries stay as they come.
        jniLibs.keepDebugSymbols += "**/*.so"
    }

    // F-Droid rejects the encrypted dependency block that AGP adds for Google Play.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.tooling.preview)
    // Draws the QR codes of the donation addresses, offline.
    implementation(libs.zxing.core)
    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    // Local tests only get stubs of Android's built-in org.json.
    testImplementation(libs.org.json)
}

// Fixed versions of libraries that Android Lint uses, see libs.versions.toml.
configurations.matching { it.name == "androidLintTool" }.configureEach {
    libs.bundles.toolFixes.get().forEach { dependencyConstraints.add(project.dependencies.constraints.create(it)) }
}

tasks.withType<Test>().configureEach {
    // The tests read the calendars straight from disk.
    inputs.dir("src/main/assets/calendars").withPathSensitivity(PathSensitivity.RELATIVE)
}
