package io.buszi.boomerang.convention

import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.assign
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinAndroidProjectExtension

/**
 * The Android sample app. Since AGP 9 an Android application can't live in a Kotlin Multiplatform module, so it is
 * a separate module depending on the shared `:app` module. Kotlin is compiled by AGP's built-in Kotlin support.
 */
class AndroidApplicationPlugin : Plugin<Project> {

    override fun apply(target: Project): Unit = with(target) {
        pluginManager.apply(libs.findPlugin("android-application"))

        extensions.configure<ApplicationExtension> {
            namespace = "io.buszi.boomerang"
            compileSdk { catalogCompileSdk(libs) }

            with(defaultConfig) {
                applicationId = "io.buszi.boomerang"
                minSdk = libs.findVersionInt("sample-minSdk")
                targetSdk = libs.findVersionInt("targetSdk")
                testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
            }

            with(compileOptions) {
                sourceCompatibility = JDK_VERSION
                targetCompatibility = JDK_VERSION
            }

            with(buildFeatures) {
                compose = true
                viewBinding = true
            }
        }

        extensions.configure<KotlinAndroidProjectExtension> {
            compilerOptions.jvmTarget = JVM_TARGET
        }
    }
}
