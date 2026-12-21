package io.buszi.boomerang.serialization.kotlinx

import io.buszi.boomerang.core.DefaultBoomerangStore
import io.buszi.boomerang.core.buildBoomerang
import io.buszi.boomerang.internal.testutils.PlatformTest
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

/** The getters return null only for a missing value; a value of another type throws, as their KDoc says. */
class GetSerializableTest : PlatformTest() {

    @Serializable
    data class Selection(val itemId: String, val quantity: Int)

    @Serializable
    data class Other(val name: String)

    private val store = DefaultBoomerangStore()

    @Test
    fun store_getters_return_null_for_a_missing_value() {
        assertNull(store.getSerializable<Selection>(KEY))
        assertNull(store.getSerializable<Selection>())
    }

    @Test
    fun store_getters_return_a_stored_value() {
        store.storeValue(KEY, Selection("abc", 2))
        store.storeValue(Selection("def", 3))

        assertEquals(Selection("abc", 2), store.getSerializable<Selection>(KEY))
        assertEquals(Selection("def", 3), store.getSerializable<Selection>())
    }

    @Test
    fun store_getter_throws_for_a_value_of_another_type() {
        store.storeValue(KEY, Other("x"))

        assertFailsWith<SerializationException> { store.getSerializable<Selection>(KEY) }
    }

    @Test
    fun boomerang_getter_returns_null_for_a_missing_value_and_throws_for_another_type() {
        val boomerang = buildBoomerang { putSerializable("other", Other("x")) }

        assertNull(boomerang.getSerializable<Selection>(KEY))
        assertFailsWith<SerializationException> { boomerang.getSerializable<Selection>("other") }
    }

    private companion object {
        const val KEY = "result"
    }
}
