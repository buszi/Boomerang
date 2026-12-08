package io.buszi.boomerang.convention

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.getByType
import org.jetbrains.compose.ComposeExtension
import org.jetbrains.compose.DependencyCompatibilityExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/** Library module for Android, iOS and Desktop. */
class KotlinMultiplatformLibraryPlugin : Plugin<Project> {

    override fun apply(target: Project): Unit = with(target) {
        pluginManager.apply(libs.findPlugin("kotlin-multiplatform"))
        val kotlin = extensions.getByType<KotlinMultiplatformExtension>()

        configureLibrary(kotlin)

        // Libraries depend on an older Compose line than the Compose Gradle plugin on purpose (see DEPENDENCIES.md),
        // so the plugin's "versions don't match" check doesn't apply to them; it still checks the sample app
        pluginManager.withPlugin("org.jetbrains.compose") {
            extensions.getByType<ComposeExtension>().extensions.getByType<DependencyCompatibilityExtension>()
                .enabled.set(false)
        }

        kotlin.jvm("desktop")

        kotlin.applyDefaultHierarchyTemplate()
        kotlin.iosArm64()
        kotlin.iosSimulatorArm64()
    }
}
