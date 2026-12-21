plugins {
    id("plugins.android.library")
    id("plugins.dokka")
    alias(libs.plugins.vanniktech.publish)
}

kotlin {
    android {
        namespace = "io.buszi.boomerang.fragment"
    }

    sourceSets {
        androidMain.dependencies {
            api(projects.core)
            api(libs.androidx.fragment)
            // Dispatchers.Main for catching on store changes; the Fragment library already brings it
            implementation(libs.kotlinx.coroutines.android)
        }
        getByName("androidHostTest").dependencies {
            implementation(projects.internalTestUtils)
        }
    }
}
