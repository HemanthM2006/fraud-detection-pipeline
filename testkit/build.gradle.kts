import java.net.URI
import java.security.MessageDigest

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    packaging.resources.merges += "META-INF/LICENSE.md"
    namespace = "com.scamcallguard.testkit"
    compileSdk = 37
    defaultConfig {
        applicationId = namespace
        minSdk = 30
        targetSdk = 37
        versionCode = 1
        versionName = "0.1"
    }
    buildFeatures { compose = true }
    testOptions.unitTests.all { it.useJUnitPlatform() }
}
androidComponents.beforeVariants { it.enable = it.buildType == "debug" }

// Official upstream AAR is distributed through GitHub releases.
val runtimeAar = rootProject.layout.buildDirectory.file("sherpa.aar")
val fetchSherpa = tasks.register("fetchSherpa") {
    outputs.file(runtimeAar)
    doLast {
        val file = runtimeAar.get().asFile
        if (!file.exists()) {
            val url = URI("https://github.com/k2-fsa/sherpa-onnx/releases/download/v2.0.4/sherpa-onnx-2.0.4.aar")
            url.toURL().openStream().use { input -> file.outputStream().use { input.copyTo(it) } }
        }
        val hash = MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") { "%02x".format(it) }
        check(hash == "1a0408dd0b315e20c2f7a340476c56e5581e923f44e0dc38e9f7750640905efc") {
            "Invalid sherpa-onnx download. Remove build/sherpa.aar and retry."
        }
    }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.02.01"))
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.compose.material3:material3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    implementation("com.flyfishxu:kadb:2.1.5")
    implementation(files(runtimeAar).builtBy(fetchSherpa))
    testImplementation(platform("org.junit:junit-bom:5.14.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
