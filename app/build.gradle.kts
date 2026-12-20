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
        versionName = "1.0.0"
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

    val licenses = layout.projectDirectory.file("src/main/assets/licenses.md")
    inputs.file(licenses).withPropertyName("licenses").withPathSensitivity(PathSensitivity.RELATIVE)
    systemProperty("ridgecast.licenses", licenses.asFile.absolutePath)

    // the groups of the libraries in the release build, so a test can check that licenses.md lists them
    val libraryGroups = configurations.named("releaseRuntimeClasspath")
        .flatMap { it.incoming.resolutionResult.rootComponent }
        .map { root ->
            // every component that the release build depends on, directly or not
            val components = generateSequence(setOf(root)) { found ->
                val next = found + found.flatMap { component ->
                    component.dependencies.filterIsInstance<ResolvedDependencyResult>().map { it.selected }
                }
                next.takeIf { it.size > found.size }
            }.last()
            components.mapNotNull { (it.id as? ModuleComponentIdentifier)?.group }.sorted().distinct().joinToString(",")
        }
    inputs.property("releaseLibraryGroups", libraryGroups)
    jvmArgumentProviders.add(CommandLineArgumentProvider { listOf("-Dridgecast.libraryGroups=${libraryGroups.get()}") })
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
