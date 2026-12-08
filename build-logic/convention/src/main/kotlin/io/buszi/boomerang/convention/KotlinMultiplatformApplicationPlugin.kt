package io.buszi.boomerang.convention

import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.ExtensionAware
import org.gradle.kotlin.dsl.configure
import org.jetbrains.compose.ComposeExtension
import org.jetbrains.compose.desktop.DesktopExtension
import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile

/** The shared sample app module: Desktop application, iOS framework and the shared code used by :androidApp. */
class KotlinMultiplatformApplicationPlugin : Plugin<Project> {

    override fun apply(target: Project) = with(target) {
        with(pluginManager) {
            apply(libs.findPlugin("kotlin-multiplatform"))
            apply(libs.findPlugin("android-library-multiplatform"))
            apply(libs.findPlugin("kotlin-compose-multiplatform"))
        }

        extensions.configure<KotlinMultiplatformExtension> {
            // Android side of the shared sample code; the Android application itself is the :androidApp module
            (this as ExtensionAware).extensions.configure<KotlinMultiplatformAndroidLibraryTarget>("android") {
                namespace = "io.buszi.boomerang.shared"
                compileSdk { catalogCompileSdk(libs) }
                minSdk = libs.findVersionInt("sample-minSdk")
                compilations.configureEach {
                    compileTaskProvider.configure {
                        (this as KotlinJvmCompile).compilerOptions.jvmTarget.set(JVM_TARGET)
                    }
                }
            }

            jvm("desktop")

            applyDefaultHierarchyTemplate()
            // No iosX64: Compose Multiplatform no longer publishes it (the libraries still support it)
            listOf(
                iosArm64(),
                iosSimulatorArm64(),
            ).forEach { target ->
                target.binaries.framework {
                    baseName = "ComposeApp"
                    isStatic = true
                }
            }
        }

        extensions.configure<ComposeExtension> {
            extensions.configure<DesktopExtension> {
                application {
                    mainClass = "io.buszi.boomerang.MainKt"

                    nativeDistributions {
                        targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
                        packageName = "Boomerang Desktop Preview"
                        packageVersion = providers.gradleProperty("VERSION_NAME").get().substringBefore('-')
                    }
                }
            }
        }
    }
}
