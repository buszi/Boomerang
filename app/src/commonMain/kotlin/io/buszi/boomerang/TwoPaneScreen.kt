package io.buszi.boomerang

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import io.buszi.boomerang.compose.LocalBoomerangStore
import io.buszi.boomerang.compose.serialization.kotlinx.ConsumeSerializableLifecycleEffect
import io.buszi.boomerang.serialization.kotlinx.storeValue
import kotlinx.serialization.Serializable

/*
 * A list and a detail pane on the same screen, like a list-detail layout on a tablet or a desktop window. The detail
 * pane stores the edited quantity and the list pane catches it. Both panes stay visible, so no lifecycle event
 * happens: with a plain store the list only gets the result the next time the screen starts, with the observable
 * store it gets it right away.
 */

@Serializable
internal data object TwoPanes

/** The result the detail pane stores. */
@Serializable
data class QuantityChanged(val item: String, val quantity: Int)

internal val TWO_PANE_ITEMS = listOf("Apples", "Pears", "Plums")

@Composable
internal fun TwoPaneScreen(navController: NavController) {
    var quantities by rememberSaveable { mutableStateOf(TWO_PANE_ITEMS.map { 0 }) }
    var resultsCaught by rememberSaveable { mutableStateOf(0) }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }

    // The list pane's catcher
    ConsumeSerializableLifecycleEffect<QuantityChanged> { change ->
        val index = TWO_PANE_ITEMS.indexOf(change.item)
        quantities = quantities.toMutableList().also { it[index] = change.quantity }
        resultsCaught++
    }

    Column {
        ScreenTitle("Two panes", navController)
        Row(modifier = Modifier.fillMaxSize()) {
            ScreenColumn(modifier = Modifier.weight(1f)) {
                Text(text = "List pane")
                Text(text = "Results caught by the list: $resultsCaught")
                TWO_PANE_ITEMS.forEachIndexed { index, item ->
                    OutlinedButton(onClick = { selected = item }) {
                        Text(text = "$item: ${quantities[index]}")
                    }
                }
            }
            VerticalDivider()
            selected?.let { item ->
                // A new pane for every item, like a detail destination
                key(item) {
                    DetailPane(item = item, modifier = Modifier.weight(1f))
                }
            } ?: ScreenColumn(modifier = Modifier.weight(1f)) {
                Text(text = "Select an item")
            }
        }
    }
}

@Composable
private fun DetailPane(item: String, modifier: Modifier) {
    val store = LocalBoomerangStore.current
    var draft by rememberSaveable { mutableStateOf(0) }
    ScreenColumn(modifier = modifier) {
        Text(text = "Detail pane: $item")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { draft-- }) { Text("-") }
            Text(text = "Draft: $draft")
            OutlinedButton(onClick = { draft++ }) { Text("+") }
        }
        Button(onClick = { store.storeValue(QuantityChanged(item, draft)) }) {
            Text(text = "Save quantity")
        }
    }
}
