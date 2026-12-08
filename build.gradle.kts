plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.android.library.multiplatform) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.compose.multiplatform) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.vanniktech.publish) apply false
    alias(libs.plugins.kotlin.dokka)
}

dokka {
    dokkaPublications.html {
        // Generated into build/dokka/html; .github/workflows/docs.yml publishes it to GitHub Pages on each release
        // Landing page of the generated site (index.html)
        includes.from(layout.projectDirectory.file("documentation/INDEX.md"))
    }
}

dependencies {
    dokka(projects.core)
    dokka(projects.compose)
    dokka(projects.fragment)
    dokka(projects.serializationKotlinx)
    dokka(projects.composeSerializationKotlinx)
    dokka(projects.fragmentSerializationKotlinx)
}
