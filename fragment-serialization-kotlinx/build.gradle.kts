plugins {
    id("plugins.android.library")
    id("plugins.dokka")
    alias(libs.plugins.vanniktech.publish)
}

kotlin {
    android {
        namespace = "io.buszi.boomerang.fragment.serialization.kotlinx"
    }

    sourceSets {
        androidMain.dependencies {
            api(projects.core)
            api(projects.fragment)
            api(projects.serializationKotlinx)
        }
    }
}
