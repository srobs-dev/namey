buildscript {
    dependencies {
        // AGP compiles Kotlin itself; this keeps its Kotlin version in step with the Compose plugin.
        classpath(libs.kotlin.gradle.plugin)
        // Fixed versions of libraries that AGP uses, see libs.versions.toml.
        constraints {
            libs.bundles.toolFixes.get().forEach { "classpath"(it) }
        }
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
}
