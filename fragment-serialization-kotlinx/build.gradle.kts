plugins {
    id("plugins.android.library")
    id("plugins.dokka")
    alias(libs.plugins.vanniktech.publish)
    // For the @Serializable classes in the tests
    alias(libs.plugins.kotlin.serialization)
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
        getByName("androidHostTest").dependencies {
            implementation(projects.internalTestUtils)
        }
    }
}
