package io.buszi.boomerang.serialization.kotlinx

import io.buszi.boomerang.core.emptyBoomerang
import io.buszi.boomerang.internal.testutils.PlatformTest
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.MissingFieldException
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass
import kotlin.jvm.JvmInline
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull

/**
 * Round trips for nesting at any depth, polymorphism, collections inside collections and nulls,
 * plus the decoder's handling of missing and invalid data.
 */
class StructureRoundTripTest : PlatformTest() {

    private inline fun <reified T : Any> assertRoundTrip(value: T, format: BoomerangFormat = BoomerangFormat) {
        assertEquals(value, format.deserialize<T>(format.serialize(value)))
    }

    // Nesting

    @Serializable data class Level3(val x: Int)
    @Serializable data class Level2(val level3: Level3, val name: String)
    @Serializable data class Level1(val level2: Level2)

    @Test
    fun objects_nested_three_levels_deep() {
        val value = Level1(Level2(Level3(5), "deep"))
        assertRoundTrip(value)

        val encoded = BoomerangFormat.serialize(value)
        assertEquals(5, encoded.getBoomerang("level2")?.getBoomerang("level3")?.getInt("x"))
    }

    @Serializable data class Wrapper(val items: List<Level2>)

    @Test
    fun list_of_nested_objects_keeps_size_and_data() {
        val value = Wrapper(listOf(Level2(Level3(1), "a"), Level2(Level3(2), "b")))
        val encoded = BoomerangFormat.serialize(value)
        assertEquals(2, encoded.getBoomerangsList("items")?.size)
        assertRoundTrip(value)
    }

    @Serializable data class Registry(val byId: Map<Int, Level2>, val byKey: Map<Level3, String>)

    @Test
    fun map_with_nested_object_values_and_object_keys() {
        assertRoundTrip(
            Registry(
                byId = mapOf(1 to Level2(Level3(1), "a"), 2 to Level2(Level3(2), "b")),
                byKey = mapOf(Level3(7) to "seven"),
            )
        )
    }

    // Collections inside collections

    @Serializable data class Matrix(val rows: List<List<Int>>)
    @Serializable data class Groups(val groups: Map<String, List<String>>, val list: List<Map<String, Int>>)

    @Test
    fun nested_lists() {
        assertRoundTrip(Matrix(listOf(listOf(1, 2), emptyList(), listOf(3))))
    }

    @Test
    fun maps_and_lists_inside_each_other() {
        assertRoundTrip(
            Groups(
                groups = mapOf("a" to listOf("x", "y"), "b" to emptyList()),
                list = listOf(mapOf("one" to 1), emptyMap()),
            )
        )
    }

    // Polymorphism

    @Serializable sealed interface Shape
    @Serializable data class Circle(val radius: Int) : Shape
    @Serializable data class Rect(val width: Int, val height: Int) : Shape
    @Serializable data object Empty : Shape
    @Serializable data class Drawing(val main: Shape, val others: List<Shape>, val optional: Shape?)

    @Test
    fun sealed_class_as_property_in_list_and_nullable() {
        assertRoundTrip(Drawing(Circle(3), listOf(Rect(1, 2), Empty), optional = null))
        assertRoundTrip(Drawing(Empty, emptyList(), optional = Circle(1)))
    }

    @Test
    fun sealed_class_at_root() {
        assertRoundTrip<Shape>(Rect(4, 5))
    }

    interface Animal
    @Serializable data class Dog(val name: String) : Animal
    @Serializable data class Cat(val lives: Int) : Animal
    @Serializable data class Zoo(@Serializable(with = kotlinx.serialization.PolymorphicSerializer::class) val star: Animal, val all: List<@Serializable(with = kotlinx.serialization.PolymorphicSerializer::class) Animal>)

    @Test
    fun open_polymorphism_through_serializers_module() {
        val format = BoomerangFormat {
            serializersModule = SerializersModule {
                polymorphic(Animal::class) {
                    subclass(Dog::class)
                    subclass(Cat::class)
                }
            }
        }
        assertRoundTrip(Zoo(Dog("Rex"), listOf(Cat(9), Dog("Fido"))), format)
    }

    // Nulls and defaults

    @Serializable data class Nullables(
        val names: List<String?>,
        val lookup: Map<String, Int?>,
        val withDefault: String? = "default",
        val nested: Level3? = Level3(1),
    )

    @Test
    fun null_elements_and_null_overriding_a_default() {
        assertRoundTrip(Nullables(listOf("a", null), mapOf("x" to null, "y" to 1), withDefault = null, nested = null))
    }

    @Serializable data class Defaults(val required: Int, val optional: String = "fallback", val nullable: String?)

    @Test
    fun missing_keys_use_class_defaults_and_null() {
        val boomerang = emptyBoomerang().apply { putInt("required", 1) }
        assertEquals(Defaults(1, "fallback", null), BoomerangFormat.deserialize<Defaults>(boomerang))
    }

    @OptIn(ExperimentalSerializationApi::class) // MissingFieldException
    @Test
    fun missing_required_key_throws() {
        assertFailsWith<MissingFieldException> {
            BoomerangFormat.deserialize<Defaults>(emptyBoomerang())
        }
    }

    // Invalid data

    @Serializable enum class Color { RED, GREEN }
    @Serializable data class Paint(val color: Color)

    @Test
    fun unknown_enum_name_throws() {
        val boomerang = emptyBoomerang().apply { putString("color", "PURPLE") }
        assertFailsWith<SerializationException> { BoomerangFormat.deserialize<Paint>(boomerang) }
    }

    @Test
    fun value_of_a_different_type_throws() {
        val boomerang = emptyBoomerang().apply { putString("x", "not an int") }
        assertFailsWith<SerializationException> { BoomerangFormat.deserialize<Level3>(boomerang) }
    }

    // Other value shapes

    @JvmInline @Serializable value class UserId(val raw: Long)
    @Serializable data class Profile(val id: UserId, val friends: List<UserId>)
    @Serializable data object Marker
    @Serializable data class WithObject(val marker: Marker)

    @Test
    fun value_classes_and_objects() {
        assertRoundTrip(Profile(UserId(1), listOf(UserId(2), UserId(3))))
        assertRoundTrip(WithObject(Marker))
        assertRoundTrip(Marker)
    }

    @Test
    fun primitives_enums_and_maps_at_root() {
        assertRoundTrip(42)
        assertRoundTrip("text")
        assertRoundTrip(Color.GREEN)
        assertRoundTrip(mapOf("a" to 1, "b" to 2))

        val encoded = BoomerangFormat.serialize(42)
        assertEquals(42, encoded.getInt(ROOT_VALUE_KEY))
    }

    @Test
    fun explicit_serializer_overloads() {
        val value = Level1(Level2(Level3(9), "explicit"))
        val encoded = BoomerangFormat.serialize(Level1.serializer(), value)
        assertNotNull(encoded.getBoomerang("level2"))
        assertEquals(value, BoomerangFormat.deserialize(Level1.serializer(), encoded))
    }
}
