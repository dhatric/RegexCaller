// Top-level build file. AGP 9 compiles Kotlin itself (built-in Kotlin); the Compose compiler
// plugin version below also pins the Kotlin Gradle plugin version for the whole build.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.room) apply false
}
