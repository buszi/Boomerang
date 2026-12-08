package io.buszi.boomerang.convention

import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.assign
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinAndroidProjectExtension

/** Android-only library module. Kotlin is compiled by AGP's built-in Kotlin support, no Kotlin plugin needed. */
class AndroidLibraryPlugin : Plugin<Project> {

    override fun apply(target: Project): Unit = with(target) {
        pluginManager.apply(libs.findPlugin("android-library"))

        extensions.configure<LibraryExtension> {
            compileSdk { catalogCompileSdk(libs) }

            with(defaultConfig) {
                minSdk = libs.findVersionInt("minSdk")
            }

            with(compileOptions) {
                sourceCompatibility = JDK_VERSION
                targetCompatibility = JDK_VERSION
            }
        }

        extensions.configure<KotlinAndroidProjectExtension> {
            compilerOptions.jvmTarget = JVM_TARGET
            targetConsumerKotlinVersion(this, compilerOptions)
        }
    }
}
