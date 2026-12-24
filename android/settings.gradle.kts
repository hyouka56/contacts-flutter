pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("com.android.application") version "9.3.3" apply false
}
rootProject.name = "contacts"
include(":app")
