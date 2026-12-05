pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "pocketvdr-lite"
include(":app")
include(":core")
include(":play")

include(":reliability")
project(":reliability").projectDir = file("trozovka-android-toolkit/reliability")
