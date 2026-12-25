pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement { repositories { google(); mavenCentral(); maven("https://jitpack.io") { content { includeModule("com.github.Flyfish233", "spake2-java") } } } }
rootProject.name = "ScamCallGuard"
include(":testkit")
include(":app", ":telecom", ":capture", ":stt", ":detect", ":guard", ":data")
