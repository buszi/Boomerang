package io.buszi.boomerang

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

/** Hosts the shared Compose sample, [ComposePreviewApp], whose recreate button recreates this Activity. */
class FullComposePreviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            ComposePreviewApp(recreateApp = { recreate() })
        }
    }
}
