package io.buszi.boomerang.serialization.kotlinx

import io.buszi.boomerang.core.DefaultBoomerangStore
import io.buszi.boomerang.internal.testutils.PlatformTest
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class SerializableKeyTest : PlatformTest() {

    @Serializable data class Foo(val a: Int)
    @Serializable data class Bar(val b: Int)
    @Serializable @SerialName("custom.Name") data class Renamed(val a: Int)

    private val foo = "io.buszi.boomerang.serialization.kotlinx.SerializableKeyTest.Foo"

    @Test
    fun plain_class_key_is_its_fully_qualified_name() {
        assertEquals(foo, serializableKeyOf<Foo>())
    }

    @Test
    fun serial_name_is_respected() {
        assertEquals("custom.Name", serializableKeyOf<Renamed>())
    }

    @Test
    fun collections_include_element_types() {
        assertEquals("kotlin.collections.ArrayList<$foo>", serializableKeyOf<List<Foo>>())
        assertEquals("kotlin.collections.LinkedHashMap<kotlin.String,$foo>", serializableKeyOf<Map<String, Foo>>())
        assertEquals("kotlin.collections.ArrayList<$foo?>", serializableKeyOf<List<Foo?>>())
        assertNotEquals(serializableKeyOf<List<Foo>>(), serializableKeyOf<List<Bar>>())
        assertNotEquals(serializableKeyOf<List<List<Foo>>>(), serializableKeyOf<List<List<Bar>>>())
    }

    @Test
    fun list_and_array_list_share_a_key() {
        assertEquals(serializableKeyOf<List<Foo>>(), serializableKeyOf<ArrayList<Foo>>())
    }

    @Test
    fun local_class_gets_a_key() {
        @Serializable data class Local(val x: Int)

        val store = DefaultBoomerangStore()
        store.storeValue(Local(1))

        assertEquals(Local(1), store.getSerializable<Local>())
    }

    @Test
    fun lists_of_different_types_do_not_collide_in_the_store() {
        val store = DefaultBoomerangStore()
        store.storeValue(listOf(Foo(1)))

        assertNull(store.getSerializable<List<Bar>>())
        assertEquals(listOf(Foo(1)), store.getSerializable<List<Foo>>())
        assertEquals<List<Foo>?>(listOf(Foo(1)), store.getSerializable<ArrayList<Foo>>())
    }
}
