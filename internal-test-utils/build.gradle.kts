// Test helpers for Boomerang's own tests. Not published: no publishing plugin, not in Dokka or the release workflow.
// It must not depend on Boomerang's modules, because their tests depend on it.
plugins {
    id("plugins.multiplatform.internal-test-utils")
}

kotlin {
    android {
        namespace = "io.buszi.boomerang.internal.testutils"
    }

    sourceSets {
        commonMain.dependencies {
            // LifecycleRegistry, for TestLifecycleOwner
            api(libs.androidx.lifecycle.runtime)
        }
        androidMain.dependencies {
            // @RunWith(RobolectricTestRunner::class) on PlatformTest; every module's androidHostTest has both
            implementation(libs.junit)
            implementation(libs.robolectric)
            // CatchingFragment; only the Fragment modules use it, and they have Fragment already
            compileOnly(libs.androidx.fragment)
        }
    }
}
