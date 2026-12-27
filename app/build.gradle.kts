plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    packaging.resources.merges += "META-INF/LICENSE.md"
    namespace = "com.scamcallguard"
    compileSdk = 37
    defaultConfig {
        applicationId = "com.scamcallguard"
        minSdk = 30
        targetSdk = 37
        versionCode = 9
        versionName = "0.6.3"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildTypes { getByName("debug") { applicationIdSuffix = ".demo" } }
    buildFeatures { buildConfig = true; compose = true }
    testOptions.unitTests.all { it.useJUnitPlatform() }
    // Share scoring between JVM tests and the instrumented test APK only.
    sourceSets.getByName("androidTest").kotlin.srcDir("src/replayTest/kotlin")
    sourceSets.maybeCreate("testDebug").kotlin.srcDir("src/replayTest/kotlin")
}

dependencies {
    implementation(files(rootProject.layout.buildDirectory.file("sherpa.aar")).builtBy(":testkit:fetchSherpa"))
    listOf("telecom", "capture", "stt", "detect", "guard", "data").forEach {
        implementation(project(":$it"))
    }
    val bom = platform("androidx.compose:compose-bom:2026.02.01")
    implementation(bom)
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.compose.material3:material3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    testImplementation(platform("org.junit:junit-bom:5.14.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    constraints {
        androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0") {
            because("Older transitive test runners call InputManager.getInstance on Android 17")
        }
    }
    androidTestImplementation(bom)
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
}
