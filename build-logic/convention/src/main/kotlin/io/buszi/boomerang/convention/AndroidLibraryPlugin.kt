package io.buszi.boomerang.convention

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.getByType
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * Android-only library module, built as Kotlin Multiplatform with only the Android target (code in `androidMain`).
 * This keeps every library on the same toolchain; Kotlin's ABI validation doesn't support AGP's built-in Kotlin.
 */
class AndroidLibraryPlugin : Plugin<Project> {

    override fun apply(target: Project): Unit = with(target) {
        pluginManager.apply(libs.findPlugin("kotlin-multiplatform"))
        configureLibrary(extensions.getByType<KotlinMultiplatformExtension>())
    }
}
