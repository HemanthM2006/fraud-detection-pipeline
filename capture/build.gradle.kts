plugins { id("com.android.library") }

android {
    namespace = "com.scamcallguard.capture"
    compileSdk = 37
    defaultConfig { minSdk = 30 }
    testOptions.unitTests.all { it.useJUnitPlatform() }
}
dependencies {
    constraints {
        implementation("androidx.core:core:1.18.0")
        implementation("androidx.profileinstaller:profileinstaller:1.4.1")
    }
    api("com.flyfishxu:kadb:2.1.5")
    api("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    testImplementation(platform("org.junit:junit-bom:5.14.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
