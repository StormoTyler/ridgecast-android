plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "app.ridgecast.android"
    // Compose 1.13 requires compiling against 37.1 or later
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "app.ridgecast.android"
        minSdk = 29
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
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
    }

    // the files shared with the iOS app, bundled from where they are
    sourceSets.getByName("main").assets.directories.addAll(
        listOf("../shared/timezones", "../shared/policies", "../shared/about"),
    )
    androidResources {
        ignoreAssetsPatterns += "README.md"
    }

    testOptions {
        unitTests.all { it.useJUnitPlatform() }
    }
}

tasks.withType<Test>().configureEach {
    val timeZones = rootProject.layout.projectDirectory.dir("shared/timezones")
    inputs.dir(timeZones).withPropertyName("sharedTimeZones").withPathSensitivity(PathSensitivity.RELATIVE)
    systemProperty("ridgecast.timezones", timeZones.asFile.absolutePath)

    val policies = rootProject.layout.projectDirectory.dir("shared/policies")
    inputs.dir(policies).withPropertyName("sharedPolicies").withPathSensitivity(PathSensitivity.RELATIVE)
    systemProperty("ridgecast.policies", policies.asFile.absolutePath)

    val about = rootProject.layout.projectDirectory.dir("shared/about")
    inputs.dir(about).withPropertyName("sharedAbout").withPathSensitivity(PathSensitivity.RELATIVE)
    systemProperty("ridgecast.about", about.asFile.absolutePath)
}

dependencies {
    implementation(project(":core"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.locationbutton.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    debugImplementation(libs.compose.ui.tooling)

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.kotlinx.coroutines.test)
    testRuntimeOnly(libs.junit.platform.launcher)
}
