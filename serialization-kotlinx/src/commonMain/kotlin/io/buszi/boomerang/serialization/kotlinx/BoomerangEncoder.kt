package io.buszi.boomerang.serialization.kotlinx

import io.buszi.boomerang.core.Boomerang
import io.buszi.boomerang.core.emptyBoomerang
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.StructureKind
import kotlinx.serialization.encoding.AbstractEncoder
import kotlinx.serialization.encoding.CompositeEncoder
import kotlinx.serialization.modules.SerializersModule

/**
 * Writes a value into a [Boomerang]. The layout is described in `documentation/SERIALIZATION-FORMAT.md`.
 *
 * Every value is written into a *slot*: a [target] Boomerang plus the [key] it is stored under.
 * Each encoder type only decides where its slots are:
 * - [RootEncoder]: the top-level value. An object writes its properties straight into the root Boomerang;
 *   any other value is stored under [ROOT_VALUE_KEY].
 * - [ObjectEncoder]: properties of a class, object or polymorphic wrapper. The slot key is the property name.
 * - [CollectionEncoder]: elements of a list or map. Each element gets its own Boomerang and the value goes
 *   under [ELEMENT_VALUE_KEY].
 *
 * Starting a nested structure always creates a new child encoder, and that child hands its result back to
 * the parent's slot exactly once, when its own structure ends. This is what keeps any depth of nesting intact.
 */
@OptIn(ExperimentalSerializationApi::class)
internal sealed class BoomerangEncoder(
    final override val serializersModule: SerializersModule,
) : AbstractEncoder() {

    protected abstract val target: Boomerang
    protected abstract val key: String

    override fun encodeString(value: String) = target.putString(key, value)
    override fun encodeInt(value: Int) = target.putInt(key, value)
    override fun encodeLong(value: Long) = target.putLong(key, value)
    override fun encodeFloat(value: Float) = target.putFloat(key, value)
    override fun encodeDouble(value: Double) = target.putDouble(key, value)
    override fun encodeBoolean(value: Boolean) = target.putBoolean(key, value)
    override fun encodeByte(value: Byte) = target.putByte(key, value)
    override fun encodeChar(value: Char) = target.putChar(key, value)
    override fun encodeShort(value: Short) = target.putShort(key, value)

    override fun encodeEnum(enumDescriptor: SerialDescriptor, index: Int) =
        target.putString(key, enumDescriptor.getElementName(index))

    /** A null value is stored as a missing key. */
    override fun encodeNull() = Unit

    override fun beginStructure(descriptor: SerialDescriptor): CompositeEncoder {
        val parent = target
        val parentKey = key
        return when (descriptor.kind) {
            StructureKind.LIST, StructureKind.MAP ->
                CollectionEncoder(serializersModule) { elements -> parent.putBoomerangsList(parentKey, elements) }

            else -> ObjectEncoder(serializersModule, emptyBoomerang()) { child -> parent.putBoomerang(parentKey, child) }
        }
    }
}

internal class RootEncoder(serializersModule: SerializersModule) : BoomerangEncoder(serializersModule) {

    val boomerang: Boomerang = emptyBoomerang()

    override val target: Boomerang get() = boomerang
    override val key: String get() = ROOT_VALUE_KEY

    override fun beginStructure(descriptor: SerialDescriptor): CompositeEncoder = when (descriptor.kind) {
        StructureKind.LIST, StructureKind.MAP -> super.beginStructure(descriptor)
        else -> ObjectEncoder(serializersModule, boomerang) { /* written in place */ }
    }
}

private class ObjectEncoder(
    serializersModule: SerializersModule,
    override val target: Boomerang,
    private val onEnd: (Boomerang) -> Unit,
) : BoomerangEncoder(serializersModule) {

    private var currentKey: String? = null

    override val key: String
        get() = checkNotNull(currentKey) { "encodeElement must be called before encoding a property" }

    override fun encodeElement(descriptor: SerialDescriptor, index: Int): Boolean {
        currentKey = descriptor.getElementName(index)
        return true
    }

    override fun endStructure(descriptor: SerialDescriptor) = onEnd(target)
}

private class CollectionEncoder(
    serializersModule: SerializersModule,
    private val onEnd: (List<Boomerang>) -> Unit,
) : BoomerangEncoder(serializersModule) {

    private val elements = mutableListOf<Boomerang>()

    override val target: Boomerang
        get() = checkNotNull(elements.lastOrNull()) { "encodeElement must be called before encoding an element" }

    override val key: String get() = ELEMENT_VALUE_KEY

    override fun encodeElement(descriptor: SerialDescriptor, index: Int): Boolean {
        // Map entries arrive as alternating key and value elements; each one gets its own Boomerang.
        elements += emptyBoomerang()
        return true
    }

    override fun endStructure(descriptor: SerialDescriptor) = onEnd(elements)
}
