package io.buszi.boomerang

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** The launcher: opens the Compose sample, or the Fragment demo with either store. */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Column(
                    modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button({ startActivity(Intent(this@MainActivity, FullComposePreviewActivity::class.java)) }) {
                        Text("Compose sample")
                    }
                    Button({ startActivity(FullFragmentPreviewActivity.intent(this@MainActivity, false)) }) {
                        Text("Fragment sample, plain store")
                    }
                    Button({ startActivity(FullFragmentPreviewActivity.intent(this@MainActivity, true)) }) {
                        Text("Fragment sample, observable store (experimental)")
                    }
                }
            }
        }
    }
}
