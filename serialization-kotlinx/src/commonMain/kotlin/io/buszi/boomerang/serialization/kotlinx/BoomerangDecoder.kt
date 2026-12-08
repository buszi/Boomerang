package io.buszi.boomerang.serialization.kotlinx

import io.buszi.boomerang.core.Boomerang
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.StructureKind
import kotlinx.serialization.encoding.AbstractDecoder
import kotlinx.serialization.encoding.CompositeDecoder
import kotlinx.serialization.modules.SerializersModule

/**
 * Reads a value from a [Boomerang] written by [BoomerangEncoder]. It mirrors the encoder: every value is
 * read from a slot ([source] plus [key]), and each nested structure gets its own child decoder.
 *
 * Reading is strict. A missing or mistyped value throws [SerializationException]; it never quietly becomes a
 * zero value. The one exception is a missing key for a nullable property, which reads as `null`, because
 * that is how the encoder stores `null`.
 */
@OptIn(ExperimentalSerializationApi::class)
internal sealed class BoomerangDecoder(
    final override val serializersModule: SerializersModule,
) : AbstractDecoder() {

    protected abstract val source: Boomerang
    protected abstract val key: String

    override fun decodeNotNullMark(): Boolean = source.contains(key)
    override fun decodeNull(): Nothing? = null

    override fun decodeString(): String = source.getString(key) ?: missing("String")
    override fun decodeInt(): Int = source.getInt(key) ?: missing("Int")
    override fun decodeLong(): Long = source.getLong(key) ?: missing("Long")
    override fun decodeFloat(): Float = source.getFloat(key) ?: missing("Float")
    override fun decodeDouble(): Double = source.getDouble(key) ?: missing("Double")
    override fun decodeBoolean(): Boolean = source.getBoolean(key) ?: missing("Boolean")
    override fun decodeByte(): Byte = source.getByte(key) ?: missing("Byte")
    override fun decodeChar(): Char = source.getChar(key) ?: missing("Char")
    override fun decodeShort(): Short = source.getShort(key) ?: missing("Short")

    override fun decodeEnum(enumDescriptor: SerialDescriptor): Int {
        val name = source.getString(key) ?: missing(enumDescriptor.serialName)
        val index = enumDescriptor.getElementIndex(name)
        if (index == CompositeDecoder.UNKNOWN_NAME) {
            throw SerializationException("'$name' under key '$key' is not a constant of ${enumDescriptor.serialName}")
        }
        return index
    }

    override fun beginStructure(descriptor: SerialDescriptor): CompositeDecoder = when (descriptor.kind) {
        StructureKind.LIST, StructureKind.MAP ->
            CollectionDecoder(serializersModule, source.getBoomerangsList(key) ?: missing(descriptor.serialName))

        else -> ObjectDecoder(serializersModule, source.getBoomerang(key) ?: missing(descriptor.serialName))
    }

    private fun missing(expected: String): Nothing =
        throw SerializationException("Expected $expected under key '$key', but it is missing or has a different type")
}

internal class RootDecoder(
    serializersModule: SerializersModule,
    override val source: Boomerang,
) : BoomerangDecoder(serializersModule) {

    override val key: String get() = ROOT_VALUE_KEY

    override fun decodeElementIndex(descriptor: SerialDescriptor): Int =
        error("The root value is not a structure; beginStructure returns a dedicated decoder")

    override fun beginStructure(descriptor: SerialDescriptor): CompositeDecoder = when (descriptor.kind) {
        StructureKind.LIST, StructureKind.MAP -> super.beginStructure(descriptor)
        else -> ObjectDecoder(serializersModule, source)
    }
}

private class ObjectDecoder(
    serializersModule: SerializersModule,
    override val source: Boomerang,
) : BoomerangDecoder(serializersModule) {

    private var nextIndex = 0
    private var currentKey: String? = null

    override val key: String
        get() = checkNotNull(currentKey) { "decodeElementIndex must be called before decoding a property" }

    override fun decodeElementIndex(descriptor: SerialDescriptor): Int {
        while (nextIndex < descriptor.elementsCount) {
            val index = nextIndex++
            val name = descriptor.getElementName(index)
            // A missing key is null for a nullable property. Otherwise the property is skipped, so the class
            // default is used, or kotlinx.serialization reports a MissingFieldException for a required one.
            if (source.contains(name) || descriptor.getElementDescriptor(index).isNullable) {
                currentKey = name
                return index
            }
        }
        return CompositeDecoder.DECODE_DONE
    }
}

private class CollectionDecoder(
    serializersModule: SerializersModule,
    private val elements: List<Boomerang>,
) : BoomerangDecoder(serializersModule) {

    private var nextIndex = 0

    override val source: Boomerang
        get() = elements[nextIndex - 1]

    override val key: String get() = ELEMENT_VALUE_KEY

    override fun decodeElementIndex(descriptor: SerialDescriptor): Int =
        if (nextIndex < elements.size) nextIndex++ else CompositeDecoder.DECODE_DONE
}
