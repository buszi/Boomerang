package io.buszi.boomerang.convention

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.getByType
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * Test helpers shared by Boomerang's own tests (`:internal-test-utils`), not for apps. Same targets and compiler
 * setup as a multiplatform library, so every library's tests can use it, but it isn't published: no ABI dump, no
 * explicit API mode.
 */
class KotlinMultiplatformInternalTestUtilsPlugin : Plugin<Project> {

    override fun apply(target: Project): Unit = with(target) {
        pluginManager.apply(libs.findPlugin("kotlin-multiplatform"))
        val kotlin = extensions.getByType<KotlinMultiplatformExtension>()

        configureMultiplatformModule(kotlin)
        addLibraryTargets(kotlin)
    }
}
