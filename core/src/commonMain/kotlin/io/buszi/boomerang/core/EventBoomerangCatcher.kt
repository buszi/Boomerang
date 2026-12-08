package io.buszi.boomerang.core

/**
 * Key of the single entry in an event's [Boomerang]; its value is the event key. Reserved, don't store under it.
 * `@PublishedApi` because the inline [eventBoomerangCatcher] reads it; users can't reference it.
 */
@PublishedApi
internal const val EVENT_KEY: String = "boomerang_event_internal"

/**
 * Creates a BoomerangCatcher specifically for handling event notifications.
 * This catcher checks if the Boomerang contains an event with the specified key
 * and calls the provided callback when the event is caught.
 *
 * This is useful when you only need to be notified that something happened,
 * without needing to pass any additional data.
 *
 * @param key The event key to match against
 * @param onEvent Callback function to execute when the event is caught
 * @return A BoomerangCatcher that handles the specified event
 */
public inline fun eventBoomerangCatcher(
    key: String,
    crossinline onEvent: () -> Unit,
): BoomerangCatcher = BoomerangCatcher { boomerang ->
    val event = boomerang.getString(EVENT_KEY)
    if (event == key && boomerang.getKeys().size == 1) {
        onEvent()
        true
    } else {
        false
    }
}
