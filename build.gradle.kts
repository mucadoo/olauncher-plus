plugins {
    alias(libs.plugins.android.application) apply false
}

// AGP 9.5 defaults to Kotlin 2.2.10. Pin the current stable compiler.
buildscript {
    repositories {
        mavenCentral()
    }
    dependencies {
        classpath(libs.kotlin.gradle.plugin)
    }
}
