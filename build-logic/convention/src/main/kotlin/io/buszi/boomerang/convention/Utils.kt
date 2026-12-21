package io.buszi.boomerang.convention

import com.android.build.api.dsl.CompileSdkSpec
import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.plugins.PluginManager
import org.gradle.api.plugins.ExtensionAware
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.testing.Test
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.jvm.toolchain.JavaToolchainService
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.withType
import org.gradle.plugin.use.PluginDependency
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinCommonCompilerOptions
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinProjectExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion
import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile
import java.util.Optional

val JDK_VERSION = JavaVersion.VERSION_17
val JVM_TARGET = JvmTarget.JVM_17

/** Java version for Robolectric host tests: they run on Android SDK 37 (compileSdk), which needs Java 21 */
const val ROBOLECTRIC_JAVA_VERSION = 21

val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

fun VersionCatalog.findVersionString(name: String): String =
    findVersion(name).get().requiredVersion

fun VersionCatalog.findVersionInt(name: String): Int =
    findVersion(name).get().requiredVersion.toInt()

fun PluginManager.apply(plugin: Optional<Provider<PluginDependency>>) {
    apply(plugin.get().get().pluginId)
}

/**
 * Makes a published library usable from the oldest Kotlin version in the catalog's `kotlin-consumers` entry,
 * even though it is built with a newer compiler: language and API version are lowered to that version, and the
 * library depends on that version of the standard library.
 */
fun Project.targetConsumerKotlinVersion(kotlin: KotlinProjectExtension, compilerOptions: KotlinCommonCompilerOptions) {
    val consumers = libs.findVersionString("kotlin-consumers")
    val version = KotlinVersion.fromVersion(consumers.substringBeforeLast('.'))
    compilerOptions.languageVersion.set(version)
    compilerOptions.apiVersion.set(version)
    kotlin.coreLibrariesVersion = consumers
}

/** Sets the catalog's `compileSdk`, which may include a minor API level, e.g. `37.1`. */
fun CompileSdkSpec.catalogCompileSdk(libs: VersionCatalog) {
    val (major, minor) = libs.findVersionString("compileSdk").split('.').map(String::toInt).let { it[0] to it.getOrNull(1) }
    version = release(major) { minorApiLevel = minor }
}

/**
 * Tracks the public API in `<module>/api/` dumps, which are committed. `check` fails when the API differs from
 * the dump; `updateKotlinAbi` rewrites it after an intended change.
 */
@OptIn(ExperimentalAbiValidation::class)
fun Project.enableAbiValidation(kotlin: KotlinProjectExtension) {
    kotlin.abiValidation {
        // Set explicitly: AGP's built-in Kotlin (Android-only modules) leaves it without a default
        referenceDumpDir.set(layout.projectDirectory.dir("api"))
    }
}

/**
 * Common setup of a published Kotlin Multiplatform library: [configureMultiplatformModule], plus ABI validation and
 * explicit API mode. Other targets are added by the calling plugin.
 */
fun Project.configureLibrary(kotlin: KotlinMultiplatformExtension, android: KotlinMultiplatformAndroidLibraryTarget.() -> Unit = {}) {
    configureMultiplatformModule(kotlin, android)
    enableAbiValidation(kotlin)
    // Every public declaration states its visibility and return type, so nothing becomes public API by accident
    kotlin.explicitApi()
}

/** The targets of the multiplatform libraries besides Android: Desktop (JVM) and iOS. */
fun addLibraryTargets(kotlin: KotlinMultiplatformExtension) {
    kotlin.jvm("desktop")

    kotlin.applyDefaultHierarchyTemplate()
    kotlin.iosArm64()
    kotlin.iosSimulatorArm64()
}

/**
 * Setup shared by every Kotlin Multiplatform module the libraries are built or tested with: the Android target
 * (`kotlin { android { } }`), the consumer Kotlin version, compiler flags and the Android host tests.
 */
fun Project.configureMultiplatformModule(kotlin: KotlinMultiplatformExtension, android: KotlinMultiplatformAndroidLibraryTarget.() -> Unit = {}) {
    // kotlin-multiplatform is applied by the caller, which needs its extension to call this
    pluginManager.apply(libs.findPlugin("android-library-multiplatform"))

    targetConsumerKotlinVersion(kotlin, kotlin.compilerOptions)
    kotlin.compilerOptions.freeCompilerArgs.addAll(
        // expect/actual classes are Beta, but stable enough for us (Boomerang, PlatformTest)
        "-Xexpect-actual-classes",
        // The old languageVersion is intentional (see targetConsumerKotlinVersion), so don't warn about it
        "-Xsuppress-version-warnings",
    )

    kotlin.sourceSets.matching { it.name == "androidHostTest" }.configureEach {
        dependencies {
            implementation(libs.findLibrary("junit").get())
            implementation(libs.findLibrary("robolectric").get())
        }
    }

    // Robolectric runs the host tests on compileSdk (37), and that Android SDK needs Java 21. Run only those
    // tests on a Java 21 toolchain (downloaded if missing), so the build itself and the libraries stay on Java 17
    val hostTestJava = extensions.getByType<JavaToolchainService>().launcherFor {
        languageVersion.set(JavaLanguageVersion.of(ROBOLECTRIC_JAVA_VERSION))
    }
    tasks.withType<Test>().matching { it.name.endsWith("AndroidHostTest") }.configureEach {
        javaLauncher.set(hostTestJava)
    }

    (kotlin as ExtensionAware).extensions.configure<KotlinMultiplatformAndroidLibraryTarget>("android") {
        compilations.configureEach {
            compileTaskProvider.configure {
                (this as KotlinJvmCompile).compilerOptions.jvmTarget.set(JVM_TARGET)
            }
        }
        compileSdk { catalogCompileSdk(libs) }
        minSdk = libs.findVersionInt("minSdk")
        // Android unit tests on the JVM (androidHostTest, and commonTest where there are other targets), with Robolectric
        withHostTest { isIncludeAndroidResources = true }
        android()
    }
}

/** The OS part of Compose Desktop's platform-specific artifacts, like `macos-arm64` or `linux-x64`. */
val currentDesktopOs: String
    get() {
        val os = System.getProperty("os.name").lowercase()
        val name = when {
            "mac" in os -> "macos"
            "windows" in os -> "windows"
            else -> "linux"
        }
        val arch = if (System.getProperty("os.arch") in setOf("aarch64", "arm64")) "arm64" else "x64"
        return "$name-$arch"
    }
