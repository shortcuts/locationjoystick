plugins {
    alias(libs.plugins.locationjoystick.android.application)
    alias(libs.plugins.locationjoystick.hilt)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.locationjoystick.app"
    buildFeatures {
        compose = true
        buildConfig = true
    }
    defaultConfig {
        applicationId = "com.locationjoystick.app"
        testInstrumentationRunner = "com.locationjoystick.app.HiltTestRunner"
    }
    flavorDimensions += "distribution"
    productFlavors {
        // Flavors differ by app/src/github and app/src/play; Play must never gain the github set.
        create("github") { dimension = "distribution" }
        create("play") { dimension = "distribution" }
    }
    packaging.resources.pickFirsts += "META-INF/LICENSE.md" // bcpkix, bcutil and bcprov each ship one
    androidResources {
        generateLocaleConfig = true
    }
    bundle {
        language {
            enableSplit = false
        }
    }
    // The API smoke test diffs the live routes against the public reference, so ship that page (only) to the test APK.
    sourceSets.getByName("androidTest").assets.directories.add(
        layout.buildDirectory
            .get()
            .dir("generated/docsAssets")
            .asFile.path,
    )
}

val copyApiDocs =
    tasks.register<Copy>("copyApiDocs") {
        from(rootProject.file("docs/wiki/control-api.html"))
        into(layout.buildDirectory.dir("generated/docsAssets"))
    }
tasks.matching { it.name.endsWith("AndroidTestAssets") }.configureEach { dependsOn(copyApiDocs) }

// AGP names these per flavor; the unqualified names stay the contract for make and CI.
tasks.register("testRelease") { dependsOn("testGithubReleaseUnitTest", "testPlayReleaseUnitTest") }
tasks.register("lintRelease") { dependsOn("lintGithubRelease", "lintPlayRelease") }

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(platform(libs.androidx.compose.bom))

    implementation(project(":core:common"))
    implementation(project(":core:data"))
    implementation(project(":core:database"))
    implementation(project(":core:datastore"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:location"))
    implementation(project(":core:map"))
    implementation(project(":core:model"))
    implementation(project(":core:overlay"))
    implementation(project(":core:routing"))

    implementation(project(":feature:onboarding:api"))
    implementation(project(":feature:onboarding:impl"))
    implementation(project(":feature:map:api"))
    implementation(project(":feature:map:impl"))
    implementation(project(":feature:joystick:impl"))
    implementation(project(":feature:routes:api"))
    implementation(project(":feature:routes:impl"))
    implementation(project(":feature:favorites:api"))
    implementation(project(":feature:favorites:impl"))
    implementation(project(":feature:settings:api"))
    implementation(project(":feature:settings:impl"))
    implementation(project(":feature:widget:impl"))
    implementation(project(":feature:group:api"))
    implementation(project(":feature:group:impl"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.hilt.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    "githubImplementation"(libs.reandroid.arsclib)
    "githubImplementation"(libs.apksig)
    "githubImplementation"(libs.bouncycastle.bcpkix)

    // Play only: the GitHub APK is installed outside Play, where the review API does nothing.
    "playImplementation"(libs.play.review)
    "playImplementation"(libs.datastore.preferences)

    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(libs.androidx.compose.ui.tooling.preview)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation(libs.mockk)
    testImplementation(libs.orgjson)

    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.rules)
    androidTestImplementation(libs.hilt.android.testing)
    kspAndroidTest(libs.hilt.android.compiler)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.room.runtime)
    androidTestImplementation(libs.okhttp.mockwebserver)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
