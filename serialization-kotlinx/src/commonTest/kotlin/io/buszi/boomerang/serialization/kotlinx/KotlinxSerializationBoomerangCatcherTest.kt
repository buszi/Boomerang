package io.buszi.boomerang.serialization.kotlinx

import io.buszi.boomerang.core.BoomerangConfig
import io.buszi.boomerang.core.BoomerangLogger
import io.buszi.boomerang.core.DefaultBoomerangStore
import io.buszi.boomerang.core.boomerangOf
import io.buszi.boomerang.internal.testutils.PlatformTest
import kotlinx.serialization.Serializable
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class KotlinxSerializationBoomerangCatcherTest : PlatformTest() {

    @Serializable data class Selection(val itemId: String, val quantity: Int)
    @Serializable data class Other(val count: Long)

    private val store = DefaultBoomerangStore()

    @AfterTest
    fun resetLogger() {
        BoomerangConfig.logger = null
    }

    @Test
    fun matching_value_is_delivered_and_consumed() {
        store.storeValue("key", Selection("a", 2))
        var received: Selection? = null

        store.tryConsumeValue("key", kotlinxSerializationBoomerangCatcher<Selection> { received = it; true })

        assertEquals(Selection("a", 2), received)
        assertNull(store.getValue("key"))
    }

    @Test
    fun value_of_another_type_is_left_in_the_store() {
        store.storeValue("key", Other(5))
        var called = false

        store.tryConsumeValue("key", kotlinxSerializationBoomerangCatcher<Selection> { called = true; true })

        assertFalse(called)
        assertEquals(Other(5), store.getSerializable<Other>("key"))
    }

    @Test
    fun event_and_plain_values_are_left_in_the_store() {
        store.storeEvent("event")
        store.storeValue("plain", boomerangOf("itemId" to 1))
        val catcher = kotlinxSerializationBoomerangCatcher<Selection> { error("must not be called") }

        store.tryConsumeValue("event", catcher)
        store.tryConsumeValue("plain", catcher)

        assertNotNull(store.getValue("event"))
        assertNotNull(store.getValue("plain"))
    }

    @Test
    fun failure_is_logged() {
        val messages = mutableListOf<String>()
        BoomerangConfig.logger = object : BoomerangLogger {
            override fun log(tag: String, message: String) {
                messages += "$tag: $message"
            }
        }
        store.storeValue("key", Other(5))

        store.tryConsumeValue("key", kotlinxSerializationBoomerangCatcher<Selection> { true })

        assertTrue(messages.any { it.startsWith("KotlinxSerializationBoomerangCatcher") && "Selection" in it }, "$messages")
    }

    @Test
    fun exception_from_the_catcher_itself_is_not_swallowed() {
        store.storeValue("key", Selection("a", 2))

        assertFailsWith<IllegalStateException> {
            store.tryConsumeValue("key", kotlinxSerializationBoomerangCatcher<Selection> { error("app bug") })
        }
    }
}
