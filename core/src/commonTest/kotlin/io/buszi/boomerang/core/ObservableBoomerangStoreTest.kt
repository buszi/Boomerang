package io.buszi.boomerang.core

import androidx.lifecycle.Lifecycle
import io.buszi.boomerang.core.annotation.ExperimentalBoomerangApi
import io.buszi.boomerang.core.annotation.InternalBoomerangApi
import io.buszi.boomerang.internal.testutils.PlatformTest
import io.buszi.boomerang.internal.testutils.TestLifecycleOwner
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.test.runTest
import kotlin.coroutines.CoroutineContext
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
    private val owner = TestLifecycleOwner(Lifecycle.State.STARTED)
    private val lifecycle = owner.lifecycle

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
        owner.registry.currentState = Lifecycle.State.CREATED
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
    fun aValueForwardedOnTheLifecycleEventIsNotCaughtAgainOnTheChange() = runTest {
        // A Fragment that stays alive while stopped: its change catcher runs all along
        var calls = 0
        val forwarder = BoomerangCatcher { boomerang ->
            calls++
            store.storeValue(KEY, boomerangOf("v" to "${boomerang.getString("v")} forwarded"))
            true
        }
        backgroundScope.catchOnChange(catcher = forwarder)
        owner.registry.currentState = Lifecycle.State.CREATED
        runCurrent()
        store.storeValue(KEY, boomerangOf("v" to "a"))
        runCurrent()

        // The screen starts again and catches on its lifecycle event, which forwards the value
        owner.registry.currentState = Lifecycle.State.STARTED
        store.tryConsumeValue(KEY, forwarder)
        runCurrent()

        assertEquals(1, calls)
        assertEquals("a forwarded", store.getValue(KEY)?.getString("v"))
    }

    @Test
    fun aChangeAlreadyCaughtOnTheLifecycleEventIsNotCaughtAgainOnTheChange() = runTest {
        // Like above, but the screen starts before its change catcher has seen the change: the change was stored
        // while it was stopped, and the lifecycle catch got to it first and forwarded it
        var calls = 0
        val forwarder = BoomerangCatcher { boomerang ->
            calls++
            store.storeValue(KEY, boomerangOf("v" to "${boomerang.getString("v")} forwarded"))
            true
        }
        backgroundScope.catchOnChange(catcher = forwarder)
        owner.registry.currentState = Lifecycle.State.CREATED
        runCurrent()
        store.storeValue(KEY, boomerangOf("v" to "a"))

        owner.registry.currentState = Lifecycle.State.STARTED
        store.tryConsumeValue(KEY, forwarder)
        runCurrent()

        assertEquals(1, calls)
        assertEquals("a forwarded", store.getValue(KEY)?.getString("v"))
    }

    @Test
    fun anotherCatcherOfTheSameKeyStillCatchesAfterALifecycleCatchThatLeftTheValue() = runTest {
        // Two screens catch the same key; one of them catches on its lifecycle event and leaves the value
        var caught: String? = null
        backgroundScope.catchOnChange { caught = it.getString("v"); true }
        runCurrent()

        store.storeValue(KEY, boomerangOf("v" to "a"))
        store.tryConsumeValue(KEY) { false }
        runCurrent()

        assertEquals("a", caught)
    }

    @Test
    fun aValueStoredWhileAnotherKeyIsCaughtIsCaught() = runTest {
        // Forwarding to another screen that is visible: its catcher gets the value right away
        var caught: String? = null
        backgroundScope.catchOnChange(key = OTHER_KEY) { caught = it.getString("v"); true }
        runCurrent()

        store.storeValue(KEY, boomerangOf("v" to "a"))
        store.tryConsumeValue(KEY) { store.storeValue(OTHER_KEY, boomerangOf("v" to "for the other")); true }
        runCurrent()

        assertEquals("for the other", caught)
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
    fun catchesAfterStoreValueReturnsAlsoWithADispatcherThatResumesInPlace() {
        // Like Dispatchers.Main.immediate on the main thread, or Compose's dispatcher in some phases
        val queued = ArrayDeque<Runnable>()
        val inPlace = object : CoroutineDispatcher() {
            override fun isDispatchNeeded(context: CoroutineContext) = false
            override fun dispatch(context: CoroutineContext, block: Runnable) {
                queued.addLast(block)
            }
        }
        val job = Job()
        var caught = false
        CoroutineScope(job + inPlace).catchOnChange { caught = true; true }

        store.storeValue(KEY, boomerangOf("v" to "a"))
        assertFalse(caught, "Caught inside storeValue")

        while (queued.isNotEmpty()) queued.removeFirst().run()
        assertTrue(caught)
        job.cancel()
    }

    @Test
    fun rejectsTheUnconfinedDispatcher() {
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

    private companion object {
        const val KEY = "key"
        const val OTHER_KEY = "other_key"
    }
}
