plugins {
    id("plugins.multiplatform.application")
    id("plugins.multiplatform.compose")
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core)
            implementation(projects.compose)
            implementation(projects.serializationKotlinx)
            implementation(projects.composeSerializationKotlinx)

            implementation(libs.androidx.navigation.multiplatform)

            implementation(libs.kotlinx.serialization.core)

            implementation(libs.compose.app.ui)
            implementation(libs.compose.app.material3)
            implementation(libs.compose.app.material.icons.extended)
        }
        getByName("desktopMain").dependencies {
            implementation(compose.desktop.currentOs)
        }
    }
}
