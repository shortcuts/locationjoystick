plugins {
    alias(libs.plugins.locationjoystick.android.feature)
}

android {
    namespace = "com.locationjoystick.feature.widget.impl"

    buildFeatures {
        buildConfig = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
    lint {
        disable += "MultipleAwaitPointerEventScopes"
    }
}

dependencies {
    implementation(project(":feature:joystick:impl"))
    implementation(project(":core:common"))
    implementation(project(":core:data"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:overlay"))
    implementation(project(":core:location"))
    implementation(project(":core:map"))
    implementation(project(":core:routing"))

    implementation(libs.bundles.lifecycle)
    implementation(libs.androidx.compose.material.icons.extended)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.mockk)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.compose.ui.test.manifest)
}

// ReconnectDetectorBench reads the gitignored corpus, so it runs only through `make reconnect-bench`.
tasks.withType<Test>().configureEach {
    val benchRoot = providers.gradleProperty("reconnectBench").orNull
    if (benchRoot == null) exclude("**/ReconnectDetectorBench*") else systemProperty("reconnectBench", benchRoot)
    outputs.upToDateWhen { benchRoot == null }
}
