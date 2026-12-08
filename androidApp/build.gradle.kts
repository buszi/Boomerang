plugins {
    id("plugins.android.application")
    id("plugins.multiplatform.compose")
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    implementation(projects.app)

    implementation(projects.core)
    implementation(projects.compose)
    implementation(projects.fragment)
    implementation(projects.serializationKotlinx)
    implementation(projects.fragmentSerializationKotlinx)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.fragment)
    implementation(libs.androidx.navigation.ui)
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.compose.app.material3)

    androidTestImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.compose.app.ui.test)
    androidTestImplementation(libs.compose.app.ui.test.junit4)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.espresso.contrib)
}
