package io.buszi.boomerang.core

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleObserver
import io.buszi.boomerang.core.annotation.ExperimentalBoomerangApi
import io.buszi.boomerang.core.annotation.InternalBoomerangApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalBoomerangApi::class, InternalBoomerangApi::class, ExperimentalCoroutinesApi::class)
class ObservableBoomerangStoreTest : PlatformTest() {

    private val store = ObservableBoomerangStore()
    private val lifecycle = FakeLifecycle(Lifecycle.State.STARTED)

    // runTest's backgroundScope uses a StandardTestDispatcher, which dispatches like Dispatchers.Main
    private fun CoroutineScope.catchOnChange(key: String = KEY, catcher: BoomerangCatcher) =
        store.launchCatchingOnChange(
            scope = this,
            lifecycle = lifecycle,
            lifecycleEvent = { Lifecycle.Event.ON_START },
            key = { key },
            catcher = { catcher },
        )

    @Test
    fun catchesAValueStoredWhileStarted() = runTest {
        val caught = mutableListOf<String?>()
        backgroundScope.catchOnChange { caught += it.getString("v"); true }
        runCurrent()

        store.storeValue(KEY, boomerangOf("v" to "a"))
        runCurrent()

        assertEquals(listOf<String?>("a"), caught)
        assertNull(store.getValue(KEY))
    }

    @Test
    fun catchesAnEventStoredWhileStarted() = runTest {
        var caught = 0
        backgroundScope.catchOnChange(catcher = eventBoomerangCatcher(KEY) { caught++ })
        runCurrent()

        store.storeEvent(KEY)
        runCurrent()

        assertEquals(1, caught)
    }

    @Test
    fun catchesAfterStoreValueReturnsNotInsideIt() = runTest {
        var caught = false
        backgroundScope.catchOnChange { caught = true; true }
        runCurrent()

        store.storeValue(KEY, boomerangOf("v" to "a"))
        assertFalse(caught)

        runCurrent()
        assertTrue(caught)
    }

    @Test
    fun doesNotCatchWhileBelowTheLifecycleEventsState() = runTest {
        lifecycle.state = Lifecycle.State.CREATED
        var caught = false
        backgroundScope.catchOnChange { caught = true; true }
        runCurrent()

        store.storeValue(KEY, boomerangOf("v" to "a"))
        runCurrent()

        assertFalse(caught)
        assertNotNull(store.getValue(KEY), "Left for the lifecycle event to catch")
    }

    @Test
    fun doesNotCatchValuesStoredBeforeItStarted() = runTest {
        store.storeValue(KEY, boomerangOf("v" to "a"))
        var caught = false
        backgroundScope.catchOnChange { caught = true; true }
        runCurrent()

        assertFalse(caught)
    }

    @Test
    fun catchesAChangeMadeBeforeTheCoroutineStarted() = runTest {
        var caught = false
        backgroundScope.catchOnChange { caught = true; true }
        // Not dispatched yet
        store.storeValue(KEY, boomerangOf("v" to "a"))
        runCurrent()

        assertTrue(caught)
    }

    @Test
    fun aForwardedValueIsNotCaughtAgainByTheSameCatcher() = runTest {
        var calls = 0
        backgroundScope.catchOnChange {
            calls++
            store.storeValue(KEY, boomerangOf("v" to "forwarded"))
            true
        }
        runCurrent()

        store.storeValue(KEY, boomerangOf("v" to "a"))
        runCurrent()

        assertEquals(1, calls)
        assertEquals("forwarded", store.getValue(KEY)?.getString("v"))
    }

    @Test
    fun aValueThatIsNotCaughtIsPutBackWithoutTriggeringAgain() = runTest {
        var calls = 0
        backgroundScope.catchOnChange { calls++; false }
        runCurrent()

        store.storeValue(KEY, boomerangOf("v" to "a"))
        runCurrent()

        assertEquals(1, calls)
        assertNotNull(store.getValue(KEY))
    }

    @Test
    fun aCancelledCatcherStopsCatching() = runTest {
        var caught = false
        val job = backgroundScope.catchOnChange { caught = true; true }
        runCurrent()
        job.cancel()

        store.storeValue(KEY, boomerangOf("v" to "a"))
        runCurrent()

        assertFalse(caught)
    }

    @Test
    fun rejectsADispatcherThatDoesNotDispatch() {
        assertFailsWith<IllegalArgumentException> {
            CoroutineScope(Job() + Dispatchers.Unconfined).catchOnChange { true }
        }
    }

    @Test
    fun rejectsAScopeWithoutADispatcher() {
        assertFailsWith<IllegalArgumentException> {
            CoroutineScope(Job()).catchOnChange { true }
        }
    }

    @Test
    fun savesAndRestoresLikeTheStoreItWraps() {
        store.storeValue(KEY, boomerangOf("v" to "a"))

        val restored = ObservableBoomerangStore().apply { restoreState(store.packState()) }

        assertEquals("a", restored.getValue(KEY)?.getString("v"))
    }

    private class FakeLifecycle(var state: State) : Lifecycle() {
        override val currentState: State get() = state
        override fun addObserver(observer: LifecycleObserver) = Unit
        override fun removeObserver(observer: LifecycleObserver) = Unit
    }

    private companion object {
        const val KEY = "key"
    }
}
