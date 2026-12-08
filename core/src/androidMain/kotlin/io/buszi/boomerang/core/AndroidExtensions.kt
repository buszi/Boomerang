package io.buszi.boomerang.core

import android.os.Build
import android.os.Bundle
import android.os.Parcelable
import java.io.Serializable

/**
 * Converts an Android Bundle to an AndroidBoomerang.
 * 
 * This extension function is only available on the Android platform.
 * 
 * @return An AndroidBoomerang that wraps this Bundle
 */
public fun Bundle.toBoomerang(): AndroidBoomerang = AndroidBoomerang(this)

/**
 * Converts a Boomerang to an Android Bundle.
 *
 * This extension function is only available on the Android platform.
 *
 * For an [AndroidBoomerang] this is its own [Bundle], not a copy. Any other implementation (a [MapBoomerang], or
 * your own) is copied into a new Bundle, so it can be saved with the store's state.
 *
 * @return The Bundle holding this Boomerang's values
 * @throws IllegalArgumentException if a value of another implementation has a type that [Boomerang] doesn't support
 */
public fun Boomerang.toBundle(): Bundle = when (this) {
    is AndroidBoomerang -> bundle
    else -> AndroidBoomerang().also { copy -> copyTo(copy) }.bundle
}

/** Copies every entry through the typed getters; for each key exactly one of them returns a value. */
private fun Boomerang.copyTo(target: Boomerang) {
    for (key in getKeys()) {
        getString(key)?.let { target.putString(key, it); continue }
        getInt(key)?.let { target.putInt(key, it); continue }
        getLong(key)?.let { target.putLong(key, it); continue }
        getFloat(key)?.let { target.putFloat(key, it); continue }
        getDouble(key)?.let { target.putDouble(key, it); continue }
        getBoolean(key)?.let { target.putBoolean(key, it); continue }
        getByte(key)?.let { target.putByte(key, it); continue }
        getShort(key)?.let { target.putShort(key, it); continue }
        getChar(key)?.let { target.putChar(key, it); continue }
        getByteArray(key)?.let { target.putByteArray(key, it); continue }
        getBoomerang(key)?.let { target.putBoomerang(key, it); continue }
        getBoomerangsList(key)?.let { target.putBoomerangsList(key, it); continue }
        throw IllegalArgumentException("Value under key '$key' has a type that Boomerang doesn't support")
    }
}

/**
 * Stores an Android Bundle in a BoomerangStore with the given key.
 * 
 * This extension function is only available on the Android platform.
 * It converts the Bundle to an AndroidBoomerang before storing it.
 * 
 * @param key The key to store the value under
 * @param bundle The Android Bundle to store
 */
public fun BoomerangStore.storeValue(key: String, bundle: Bundle) {
    storeValue(key, bundle.toBoomerang())
}

/**
 * Stores a Parcelable object in the Boomerang with the given key.
 * 
 * This extension function is only available on the Android platform.
 * It casts the Boomerang to AndroidBoomerang and uses the underlying Bundle.
 * 
 * @param key The key to store the value under
 * @param value The Parcelable object to store
 */
public fun <T : Parcelable> Boomerang.putParcelable(key: String, value: T) {
    (this as AndroidBoomerang).bundle.putParcelable(key, value)
}

/**
 * Retrieves a Parcelable object from the Boomerang with the given key.
 * 
 * This extension function is only available on the Android platform.
 * It handles API level differences for retrieving Parcelables from a Bundle.
 * 
 * @param key The key to retrieve the value from
 * @return The Parcelable object, or null if not found or not of type T
 */
public inline fun <reified T : Parcelable> Boomerang.getParcelable(key: String): T? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        (this as AndroidBoomerang).bundle.getParcelable(key, T::class.java)
    } else {
        @Suppress("DEPRECATION")
        (this as AndroidBoomerang).bundle.getParcelable(key)
    }

/**
 * Stores a Java Serializable object in the Boomerang with the given key.
 * 
 * This extension function is only available on the Android platform.
 * It casts the Boomerang to AndroidBoomerang and uses the underlying Bundle.
 * 
 * @param key The key to store the value under
 * @param value The Serializable object to store
 */
public fun Boomerang.putJavaSerializable(key: String, value: Serializable) {
    (this as AndroidBoomerang).bundle.putSerializable(key, value)
}

/**
 * Retrieves a Java Serializable object from the Boomerang with the given key.
 * 
 * This extension function is only available on the Android platform.
 * It handles API level differences for retrieving Serializable objects from a Bundle.
 * 
 * @param key The key to retrieve the value from
 * @return The Serializable object, or null if not found or not of type T
 */
public inline fun <reified T : Serializable> Boomerang.getJavaSerializable(key: String): T? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        (this as AndroidBoomerang).bundle.getSerializable(key, T::class.java)
    } else {
        @Suppress("DEPRECATION")
        (this as AndroidBoomerang).bundle.getSerializable(key) as T?
    }

/**
 * Stores an Android Bundle in the Boomerang with the given key.
 * 
 * This extension function is only available on the Android platform.
 * It casts the Boomerang to AndroidBoomerang and uses the underlying Bundle.
 * 
 * @param key The key to store the value under
 * @param value The Android Bundle to store
 */
public fun Boomerang.putBundle(key: String, value: Bundle) {
    (this as AndroidBoomerang).bundle.putBundle(key, value)
}

/**
 * Retrieves an Android Bundle from the Boomerang with the given key.
 * 
 * This extension function is only available on the Android platform.
 * It casts the Boomerang to AndroidBoomerang and uses the underlying Bundle.
 * 
 * @param key The key to retrieve the value from
 * @return The Android Bundle, or null if not found
 */
public fun Boomerang.getBundle(key: String): Bundle? =
    (this as AndroidBoomerang).bundle.getBundle(key)
