plugins {
    id("plugins.multiplatform.library")
    id("plugins.multiplatform.compose")
    id("plugins.dokka")
    alias(libs.plugins.vanniktech.publish)
}

kotlin {
    androidLibrary {
        namespace = "io.buszi.boomerang.compose"
    }

    sourceSets {
        commonMain.dependencies {
            api(projects.core)
            api(libs.compose.runtime)

            implementation(libs.androidx.lifecycle.compose)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
        androidMain.dependencies {
            implementation(libs.compose.runtime.saveable)
            // LocalContext, to find the hosting Activity
            implementation(libs.compose.ui)
        }
    }
}
