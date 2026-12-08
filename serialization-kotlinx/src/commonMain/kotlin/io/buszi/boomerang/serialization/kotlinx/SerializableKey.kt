package io.buszi.boomerang.serialization.kotlinx

import io.buszi.boomerang.core.BoomerangConfig
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.StructureKind
import kotlinx.serialization.serializer

/**
 * Returns the key under which the keyless helpers store and look up a value of type [T], for example
 * `storeValue(value)`, `getSerializable<T>()` and the keyless `Catch/ConsumeSerializable*` functions of the
 * Compose and Fragment modules.
 *
 * The key is the serial name of [T]'s serializer (the fully qualified class name, or the name given with
 * `@SerialName`). For lists, sets, arrays and maps it also includes the element types, so `List<Foo>` and
 * `List<Bar>` get different keys:
 * - `com.example.Foo`
 * - `kotlin.collections.ArrayList<com.example.Foo>`
 * - `kotlin.collections.LinkedHashMap<kotlin.String,com.example.Foo>`
 *
 * Your own generic classes are the exception: `Box<Foo>` and `Box<Bar>` share the key `com.example.Box`.
 * Store those with an explicit key.
 *
 * The serializer is looked up in [BoomerangConfig.format]'s serializers module, so contextual serializers work.
 * Use this function when you need the key yourself, for example `store.dropValue(serializableKeyOf<Foo>())`.
 */
public inline fun <reified T : Any> serializableKeyOf(): String =
    serializableKeyOf(BoomerangConfig.format.serializersModule.serializer<T>().descriptor)

@PublishedApi
internal fun serializableKeyOf(descriptor: SerialDescriptor): String = when (descriptor.kind) {
    StructureKind.LIST, StructureKind.MAP ->
        (0 until descriptor.elementsCount).joinToString(separator = ",", prefix = "${descriptor.serialName}<", postfix = ">") {
            serializableKeyOf(descriptor.getElementDescriptor(it))
        }

    else -> descriptor.serialName
}
