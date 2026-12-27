plugins { id("com.android.library") }

android {
    namespace = "com.scamcallguard.stt"
    compileSdk = 37
    defaultConfig { minSdk = 30 }
    testOptions.unitTests.all { it.useJUnitPlatform() }
}
dependencies {
    api(project(":capture"))
    compileOnly(files(rootProject.layout.buildDirectory.file("sherpa.aar")).builtBy(":testkit:fetchSherpa"))
    testImplementation(platform("org.junit:junit-bom:5.14.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
