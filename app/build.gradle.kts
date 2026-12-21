import io.buszi.boomerang.convention.currentDesktopOs

plugins {
    id("plugins.multiplatform.application")
    id("plugins.multiplatform.compose")
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core)
            implementation(projects.compose)
            implementation(projects.serializationKotlinx)
            implementation(projects.composeSerializationKotlinx)

            implementation(libs.androidx.navigation.multiplatform)

            implementation(libs.kotlinx.serialization.core)

            implementation(libs.compose.app.ui)
            implementation(libs.compose.app.material3)
            implementation(libs.compose.app.material.icons.extended)
        }
        // The sample's UI tests: they drive the shared screens on Desktop and iOS, without an emulator
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.compose.app.ui.test)
        }
        getByName("desktopTest").dependencies {
            // Compose Desktop's rendering runtime for this machine, e.g. desktop-jvm-macos-arm64
            val desktopJvm = libs.compose.desktop.jvm.get()
            implementation("${desktopJvm.group}:${desktopJvm.name}-$currentDesktopOs:${desktopJvm.version}")
        }
    }
}
