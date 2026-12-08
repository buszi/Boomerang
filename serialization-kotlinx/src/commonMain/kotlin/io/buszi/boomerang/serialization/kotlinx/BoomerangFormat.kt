package io.buszi.boomerang.serialization.kotlinx

import io.buszi.boomerang.core.Boomerang
import io.buszi.boomerang.core.BoomerangConfig
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerializationException
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.modules.EmptySerializersModule
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.serializer

/**
 * A small adapter that bridges Kotlinx Serialization with Boomerang.
 *
 * `BoomerangFormat` provides `serialize`/`deserialize` helpers that convert between
 * arbitrary `@Serializable` objects and the `Boomerang` key–value container used
 * throughout the Boomerang ecosystem (core, fragment, compose, etc.).
 *
 * Configuration
 * - You can pass a custom [serializersModule] to register polymorphic serializers,
 *   custom serializers, and context-aware serialization.
 * - A singleton, lazily configurable instance is exposed via [companion object].
 *   You can globally replace it using [BoomerangConfig.format].
 *
 * Thread-safety
 * - Instances are immutable and can be safely shared across threads.
 *
 * Typical usage
 * ```kotlin
 * @Serializable data class User(val id: String)
 *
 * // Serialize to a Boomerang
 * val b: Boomerang = BoomerangFormat.serialize(User("42"))
 *
 * // Deserialize back
 * val u: User = BoomerangFormat.deserialize(b)
 *
 * // Or configure globally for extension functions in this module
 * BoomerangConfig.format = BoomerangFormat {
 *     serializersModule = SerializersModule { /* polymorphic {} etc. */ }
 * }
 * ```
 */
public open class BoomerangFormat(
    /**
     * The Kotlinx Serialization [SerializersModule] used for resolving contextual,
     * polymorphic, and custom serializers during encode/decode. Defaults to
     * [EmptySerializersModule].
     */
    public val serializersModule: SerializersModule = EmptySerializersModule(),
) {

    /**
     * Serializes the given value of type [T] into a [Boomerang].
     *
     * - The reified type [T] must be `@Serializable` or have a serializer registered in [serializersModule]
     *   (for example a contextual one).
     * - Objects keep their structure at any depth through nested `Boomerang` instances and lists.
     *   The layout is described in `documentation/SERIALIZATION-FORMAT.md`.
     */
    public inline fun <reified T : Any> serialize(value: T): Boomerang =
        serialize(serializersModule.serializer<T>(), value)

    /**
     * Serializes [value] into a [Boomerang] using an explicit [serializer].
     */
    public fun <T> serialize(serializer: SerializationStrategy<T>, value: T): Boomerang {
        val encoder = RootEncoder(serializersModule)
        encoder.encodeSerializableValue(serializer, value)
        return encoder.boomerang
    }

    /**
     * Deserializes a value of type [T] from the provided [boomerang].
     *
     * - A missing key reads as `null` for nullable properties, and as the class default for properties that
     *   have one.
     * - Throws [SerializationException] if a required value is missing, has a different type, or names an
     *   unknown enum constant.
     */
    public inline fun <reified T : Any> deserialize(boomerang: Boomerang): T =
        deserialize(serializersModule.serializer<T>(), boomerang)

    /**
     * Deserializes a value from [boomerang] using an explicit [deserializer].
     *
     * @throws SerializationException if [boomerang] does not hold a valid value for [deserializer].
     */
    public fun <T> deserialize(deserializer: DeserializationStrategy<T>, boomerang: Boomerang): T =
        RootDecoder(serializersModule, boomerang).decodeSerializableValue(deserializer)

    /**
     * Default singleton-format and a lightweight builder API.
     *
     * You can configure a custom instance via `BoomerangFormat { ... }` and assign it
     * to [BoomerangConfig.format] to affect the extension helpers in this module.
     */
    public companion object : BoomerangFormat() {

        internal var INSTANCE: BoomerangFormat = this

        /**
         * Builder used by `BoomerangFormat { ... }` for configuring a custom instance.
         */
        public class Builder {
            /**
             * Serializers module to be used by the created [BoomerangFormat] instance.
             * Defaults to [EmptySerializersModule].
             */
            public var serializersModule: SerializersModule = EmptySerializersModule()
        }

        /**
         * Creates a new [BoomerangFormat] using the provided [block] to configure
         * [Builder] options.
         */
        public operator fun invoke(block: Builder.() -> Unit): BoomerangFormat {
            val builder = Builder().apply(block)
            return BoomerangFormat(
                serializersModule = builder.serializersModule,
            )
        }
    }
}

/**
 * Global `BoomerangFormat` accessor used by the Kotlinx integration helpers in this module.
 *
 * Assigning this property allows applications to plug a custom serializers module or an
 * entirely custom `BoomerangFormat` implementation, affecting helpers like
 * `BoomerangStore.storeValue`, `Boomerang.getSerializable`, etc.
 */
@Suppress("UnusedReceiverParameter")
public var BoomerangConfig.format: BoomerangFormat
    get() = BoomerangFormat.INSTANCE
    set(value) {
        BoomerangFormat.INSTANCE = value
    }
