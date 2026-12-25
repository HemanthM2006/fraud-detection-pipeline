plugins { id("com.android.library") }

android {
    namespace = "com.scamcallguard.telecom"
    compileSdk = 37
    defaultConfig { minSdk = 30 }
    testOptions.unitTests.all { it.useJUnitPlatform() }
}
dependencies {
    api("androidx.datastore:datastore-preferences:1.3.0")
    api("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    testImplementation(platform("org.junit:junit-bom:5.14.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
