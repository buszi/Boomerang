package io.buszi.boomerang.convention

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.getByType
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/** Library module for Android, iOS and Desktop. */
class KotlinMultiplatformLibraryPlugin : Plugin<Project> {

    override fun apply(target: Project): Unit = with(target) {
        pluginManager.apply(libs.findPlugin("kotlin-multiplatform"))
        val kotlin = extensions.getByType<KotlinMultiplatformExtension>()

        configureLibrary(kotlin)

        kotlin.jvm("desktop")

        kotlin.applyDefaultHierarchyTemplate()
        kotlin.iosX64()
        kotlin.iosArm64()
        kotlin.iosSimulatorArm64()
    }
}
