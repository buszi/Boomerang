plugins {
    id("plugins.multiplatform.library")
    id("plugins.multiplatform.compose")
    id("plugins.dokka")
    alias(libs.plugins.vanniktech.publish)
}

kotlin {
    android {
        namespace = "io.buszi.boomerang.compose"
    }

    sourceSets {
        commonMain.dependencies {
            api(projects.core)
            api(libs.compose.runtime)
            implementation(libs.compose.runtime.saveable)

            implementation(libs.androidx.lifecycle.compose)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.compose.ui.test)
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
        androidMain.dependencies {
            // LocalContext, to find the hosting Activity
            implementation(libs.compose.ui)
        }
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
