package io.buszi.boomerang.convention

import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.ExtensionAware
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile

@Suppress("UnstableApiUsage")
class KotlinMultiplatformLibraryPlugin : Plugin<Project> {

    override fun apply(target: Project) = with(target) {
        with(pluginManager) {
            apply(libs.findPlugin("kotlin-multiplatform"))
            apply(libs.findPlugin("android-library-multiplatform"))
        }

        extensions.configure<KotlinMultiplatformExtension> {
            targetConsumerKotlinVersion(this, compilerOptions)

            (this as ExtensionAware).extensions.configure<KotlinMultiplatformAndroidLibraryTarget>("android") {
                compilations.configureEach {
                    compileTaskProvider.configure {
                        (this as KotlinJvmCompile).compilerOptions.jvmTarget.set(JVM_TARGET)
                    }
                }
                compileSdk { catalogCompileSdk(libs) }
                minSdk = libs.findVersionInt("minSdk")

                // Runs commonTest on the JVM against the real Android implementations, using Robolectric
                withHostTest { isIncludeAndroidResources = true }
            }

            sourceSets.matching { it.name == "androidHostTest" }.configureEach {
                dependencies {
                    implementation(libs.findLibrary("junit").get())
                    implementation(libs.findLibrary("robolectric").get())
                }
            }

            jvm("desktop")

            applyDefaultHierarchyTemplate()
            iosX64()
            iosArm64()
            iosSimulatorArm64()
        }
    }
}
