package io.buszi.boomerang.convention

import com.android.build.api.dsl.androidLibrary
import com.android.build.api.variant.KotlinMultiplatformAndroidComponentsExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.getByType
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
            androidLibrary {
                compilations.configureEach {
                    compileTaskProvider.configure {
                        (this as KotlinJvmCompile).compilerOptions.jvmTarget.set(JVM_TARGET)
                    }
                }
                compileSdk = libs.findVersionInt("compileSdk")
                minSdk = libs.findVersionInt("minSdk")

                // Runs commonTest on the JVM against the real Android implementations, using Robolectric
                withHostTest { isIncludeAndroidResources = true }
            }

            sourceSets.matching { it.name == "androidHostTest" }.configureEach {
                dependencies {
                    implementation(libs.findLibrary("junit").get())
                    implementation(libs.findLibrary("robolectric").get())
                }
                // The KMP Android plugin leaves android.jar off the host test runtime classpath. Robolectric
                // replaces the framework with its own at runtime, but needs the classes present to start.
                val androidComponents = target.extensions.getByType<KotlinMultiplatformAndroidComponentsExtension>()
                target.dependencies.add(runtimeOnlyConfigurationName, files(androidComponents.sdkComponents.bootClasspath))
            }

            jvm("desktop")

            applyDefaultHierarchyTemplate()
            iosX64()
            iosArm64()
            iosSimulatorArm64()
        }
    }
}
