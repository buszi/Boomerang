import io.buszi.boomerang.convention.currentDesktopOs

plugins {
    id("plugins.multiplatform.library")
    id("plugins.multiplatform.compose")
    id("plugins.dokka")
    alias(libs.plugins.vanniktech.publish)
    // For the @Serializable classes in the tests
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    android {
        namespace = "io.buszi.boomerang.compose.serialization.kotlinx"
    }

    sourceSets {
        commonMain.dependencies {
            api(projects.core)
            api(projects.serializationKotlinx)
            api(projects.compose)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(projects.internalTestUtils)
            implementation(libs.compose.ui.test)
            // LocalLifecycleOwner and LifecycleRegistry, to drive the lifecycle; compose uses it as implementation
            implementation(libs.androidx.lifecycle.compose)
        }
        getByName("desktopTest").dependencies {
            // Compose Desktop's rendering runtime for this machine, e.g. desktop-jvm-macos-arm64
            val desktopJvm = libs.compose.desktop.jvm.get()
            implementation("${desktopJvm.group}:${desktopJvm.name}-$currentDesktopOs:${desktopJvm.version}")
        }
        getByName("androidHostTest").dependencies {
            implementation(libs.androidx.compose.ui.test.manifest)
            // Compose UI test brings Espresso 3.5, which crashes on Robolectric's newer Android SDKs
            implementation(libs.espresso.core)
        }
    }
}
