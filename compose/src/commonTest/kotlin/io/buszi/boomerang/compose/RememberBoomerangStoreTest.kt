package io.buszi.boomerang.compose

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import io.buszi.boomerang.core.BoomerangStore
import io.buszi.boomerang.core.storeValue
import io.buszi.boomerang.internal.testutils.PlatformTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class RememberBoomerangStoreTest : PlatformTest() {

    /**
     * A navigation destination on the back stack leaves the composition but keeps its saveable state, like here.
     * A result stored for it in the meantime must still be there when it comes back.
     */
    @Test
    fun store_survives_leaving_and_reentering_the_composition() = runComposeUiTest {
        var visible by mutableStateOf(true)
        var store: BoomerangStore? = null
        setContent {
            val holder = rememberSaveableStateHolder()
            if (visible) {
                holder.SaveableStateProvider("destination") {
                    CompositionHostedDefaultBoomerangStoreScope { store = LocalBoomerangStore.current }
                }
            }
        }

        store!!.storeValue("result") { putInt("value", 42) }
        visible = false
        waitForIdle()
        visible = true
        waitForIdle()

        assertEquals(42, store!!.getValue("result")?.getInt("value"))
    }
}
