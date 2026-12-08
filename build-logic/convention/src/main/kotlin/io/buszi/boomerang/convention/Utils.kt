package io.buszi.boomerang.convention

import com.android.build.api.dsl.CompileSdkSpec
import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.plugins.PluginManager
import org.gradle.api.provider.Provider
import org.gradle.kotlin.dsl.getByType
import org.gradle.plugin.use.PluginDependency
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinCommonCompilerOptions
import org.jetbrains.kotlin.gradle.dsl.KotlinProjectExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion
import java.util.Optional

val JDK_VERSION = JavaVersion.VERSION_17
val JVM_TARGET = JvmTarget.JVM_17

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
