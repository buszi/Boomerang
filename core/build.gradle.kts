plugins {
    id("plugins.multiplatform.library")
    id("plugins.dokka")
    alias(libs.plugins.vanniktech.publish)
}

kotlin {
    android {
        namespace = "io.buszi.boomerang.core"
    }

    sourceSets {
        commonMain.dependencies {
            // Lifecycle.Event is part of the public API
            api(libs.androidx.lifecycle.common)
            // StateFlow and Job in ObservableBoomerangStore; lifecycle-common already depends on it
            api(libs.kotlinx.coroutines.core)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(projects.internalTestUtils)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
