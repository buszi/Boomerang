package io.buszi.boomerang.serialization.kotlinx

import io.buszi.boomerang.core.Boomerang
import io.buszi.boomerang.core.BoomerangCatcher
import io.buszi.boomerang.core.BoomerangConfig
import io.buszi.boomerang.core.BoomerangConfig.logger
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.serializer

/**
 * Creates a [BoomerangCatcher] that deserializes the caught boomerang into an object of type [T] using Kotlinx Serialization.
 *
 * This function simplifies the creation of a boomerang catcher that works with serializable objects.
 * It automatically handles the deserialization process before passing the typed object to the provided catcher function.
 *
 * If the stored value can't be read as [T] (for example, it was stored as a different type, or it is an event),
 * [catcher] is not called, the catcher returns `false` and the value stays in the store. The reason is logged
 * through [BoomerangConfig.logger]. Exceptions thrown by [catcher] itself are not caught.
 *
 * @param T The type of serializable object to deserialize the boomerang into
 * @param catcher A function that processes the deserialized object and returns true if it was handled successfully
 * @return A [BoomerangCatcher] that deserializes the boomerang and delegates to the provided catcher function
 */
public inline fun <reified T : @Serializable Any> kotlinxSerializationBoomerangCatcher(
    crossinline catcher: (T) -> Boolean,
): BoomerangCatcher = BoomerangCatcher { boomerang ->
    val format = BoomerangConfig.format
    val value = format.deserializeOrNull(format.serializersModule.serializer<T>(), boomerang)
    value != null && catcher(value)
}

/**
 * Deserializes [boomerang], or returns `null` and logs the reason if it does not hold a valid value for [deserializer].
 */
@PublishedApi
internal fun <T : Any> BoomerangFormat.deserializeOrNull(
    deserializer: DeserializationStrategy<T>,
    boomerang: Boomerang,
): T? = try {
    deserialize(deserializer, boomerang)
} catch (e: SerializationException) {
    logger?.log(
        "KotlinxSerializationBoomerangCatcher",
        "Value is not a valid ${deserializer.descriptor.serialName}, leaving it in the store: ${e.message}",
    )
    null
}
