plugins {
    id("plugins.multiplatform.library")
    id("plugins.dokka")
    alias(libs.plugins.vanniktech.publish)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    android {
        namespace = "io.buszi.boomerang.serialization.kotlinx"
    }

    sourceSets {
        commonMain.dependencies {
            api(projects.core)

            api(libs.kotlinx.serialization.core)
        }
        
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(projects.internalTestUtils)
        }
    }
}
