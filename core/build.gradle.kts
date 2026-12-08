plugins {
    id("plugins.multiplatform.library")
    id("plugins.dokka")
    alias(libs.plugins.vanniktech.publish)
}

kotlin {
    androidLibrary {
        namespace = "io.buszi.boomerang.core"
    }

    sourceSets {
        commonMain.dependencies {
            // Lifecycle.Event is part of the public API
            api(libs.androidx.lifecycle.common)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
