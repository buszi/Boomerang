package io.buszi.boomerang.core

/**
 * A key-value store for storing and retrieving data across different parts of your application.
 * This interface is implemented by platform-specific classes to provide a consistent API across all platforms.
 *
 * Boomerang is designed to be used in multiplatform projects and works on Android, iOS, and Desktop.
 *
 * Implementations are not thread-safe. Use a Boomerang from the main thread, like the rest of your UI state.
 */
public interface Boomerang {

    /**
     * Stores a String value with the given key.
     *
     * @param key The key to store the value under
     * @param value The String value to store
     */
    public fun putString(key: String, value: String)

    /**
     * Retrieves a String value for the given key.
     *
     * @param key The key to retrieve the value for
     * @return The String value, or null if no value exists for the key
     */
    public fun getString(key: String): String?

    /**
     * Stores an Int value with the given key.
     *
     * @param key The key to store the value under
     * @param value The Int value to store
     */
    public fun putInt(key: String, value: Int)

    /**
     * Retrieves an Int value for the given key.
     *
     * @param key The key to retrieve the value for
     * @return The Int value, or null if no value exists for the key
     */
    public fun getInt(key: String): Int?

    /**
     * Stores a Long value with the given key.
     *
     * @param key The key to store the value under
     * @param value The Long value to store
     */
    public fun putLong(key: String, value: Long)

    /**
     * Retrieves a Long value for the given key.
     *
     * @param key The key to retrieve the value for
     * @return The Long value, or null if no value exists for the key
     */
    public fun getLong(key: String): Long?

    /**
     * Stores a Float value with the given key.
     *
     * @param key The key to store the value under
     * @param value The Float value to store
     */
    public fun putFloat(key: String, value: Float)

    /**
     * Retrieves a Float value for the given key.
     *
     * @param key The key to retrieve the value for
     * @return The Float value, or null if no value exists for the key
     */
    public fun getFloat(key: String): Float?

    /**
     * Stores a Double value with the given key.
     *
     * @param key The key to store the value under
     * @param value The Double value to store
     */
    public fun putDouble(key: String, value: Double)

    /**
     * Retrieves a Double value for the given key.
     *
     * @param key The key to retrieve the value for
     * @return The Double value, or null if no value exists for the key
     */
    public fun getDouble(key: String): Double?

    /**
     * Stores a Boolean value with the given key.
     *
     * @param key The key to store the value under
     * @param value The Boolean value to store
     */
    public fun putBoolean(key: String, value: Boolean)

    /**
     * Retrieves a Boolean value for the given key.
     *
     * @param key The key to retrieve the value for
     * @return The Boolean value, or null if no value exists for the key
     */
    public fun getBoolean(key: String): Boolean?

    /**
     * Stores a Boomerang instance with the given key.
     * This allows for nested data structures.
     *
     * Stores [boomerang] itself, not a copy, so don't change it afterwards.
     *
     * @param key The key to store the Boomerang under
     * @param boomerang The Boomerang instance to store
     */
    public fun putBoomerang(key: String, boomerang: Boomerang)

    /**
     * Retrieves a Boomerang instance for the given key.
     *
     * @param key The key to retrieve the Boomerang for
     * @return The Boomerang instance, or null if no Boomerang exists for the key
     */
    public fun getBoomerang(key: String): Boomerang?

    /**
     * Stores a list of Boomerang instances with the given key.
     * This allows for storing collections of nested data structures.
     *
     * Copies the list, but not the [Boomerang]s in it, so don't change them afterwards.
     *
     * @param key The key to store the list under
     * @param boomerangs The list of Boomerang instances to store
     */
    public fun putBoomerangsList(key: String, boomerangs: List<Boomerang>)

    /**
     * Retrieves a list of Boomerang instances for the given key.
     *
     * @param key The key to retrieve the list for
     * @return The list of Boomerang instances, or null if no list exists for the key
     */
    public fun getBoomerangsList(key: String): List<Boomerang>?

    /**
     * Stores a Byte value with the given key.
     *
     * @param key The key to store the value under
     * @param value The Byte value to store
     */
    public fun putByte(key: String, value: Byte)

    /**
     * Retrieves a Byte value for the given key.
     *
     * @param key The key to retrieve the value for
     * @return The Byte value, or null if no value exists for the key
     */
    public fun getByte(key: String): Byte?

    /**
     * Stores a ByteArray value with the given key.
     *
     * Stores the array itself, not a copy, so don't change it afterwards.
     *
     * @param key The key to store the value under
     * @param value The ByteArray value to store
     */
    public fun putByteArray(key: String, value: ByteArray)

    /**
     * Retrieves a ByteArray value for the given key.
     *
     * @param key The key to retrieve the value for
     * @return The ByteArray value, or null if no value exists for the key
     */
    public fun getByteArray(key: String): ByteArray?

    /**
     * Stores a Char value with the given key.
     *
     * @param key The key to store the value under
     * @param value The Char value to store
     */
    public fun putChar(key: String, value: Char)

    /**
     * Retrieves a Char value for the given key.
     *
     * @param key The key to retrieve the value for
     * @return The Char value, or null if no value exists for the key
     */
    public fun getChar(key: String): Char?

    /**
     * Stores a Short value with the given key.
     *
     * @param key The key to store the value under
     * @param value The Short value to store
     */
    public fun putShort(key: String, value: Short)

    /**
     * Retrieves a Short value for the given key.
     *
     * @param key The key to retrieve the value for
     * @return The Short value, or null if no value exists for the key
     */
    public fun getShort(key: String): Short?

    /**
     * Checks if a value exists for the given key.
     *
     * @param key The key to check
     * @return true if a value exists for the key, false otherwise
     */
    public fun contains(key: String): Boolean

    /**
     * Gets all keys in this Boomerang instance.
     *
     * The returned set is a snapshot: it does not change when this Boomerang changes later, so it is safe to
     * call [remove] while iterating over it.
     *
     * @return A Set of all keys
     */
    public fun getKeys(): Set<String>

    /**
     * Removes the value for the given key.
     *
     * @param key The key to remove the value for
     */
    public fun remove(key: String)

    /**
     * Removes all values from this Boomerang instance.
     */
    public fun clear()
}

/**
 * Factory for creating platform-specific Boomerang instances.
 *
 * This is an expect declaration implemented differently on each platform:
 * - On Android, it creates an AndroidBoomerang backed by a Bundle
 * - On iOS and Desktop, it creates a MapBoomerang backed by a MutableMap
 */
public expect object BoomerangFactory {
    /**
     * Creates a new platform-specific Boomerang instance.
     *
     * @return A new Boomerang instance appropriate for the current platform
     */
    public fun create(): Boomerang
}

/**
 * Creates a new Boomerang instance and configures it using the provided builder function.
 *
 * This is a convenient way to create and populate a Boomerang in a single expression.
 * Works on all supported platforms (Android, iOS, Desktop).
 *
 * @param builder A function that configures the Boomerang instance
 * @return The configured Boomerang instance
 */
public inline fun buildBoomerang(builder: Boomerang.() -> Unit): Boomerang =
    BoomerangFactory.create().apply(builder)

/**
 * Creates a new Boomerang instance with the provided key-value pairs.
 *
 * This is a convenient way to create a Boomerang with initial values.
 * Works on all supported platforms (Android, iOS, Desktop).
 *
 * @param pairs Key-value pairs to store in the Boomerang
 * @return A new Boomerang instance with the provided key-value pairs
 * @throws IllegalArgumentException if any value has an unsupported type
 */
public expect fun boomerangOf(vararg pairs: Pair<String, Any>): Boomerang

/**
 * Creates a new empty Boomerang instance.
 *
 * This is a convenient way to create an empty Boomerang without any initial values.
 * Works on all supported platforms (Android, iOS, Desktop).
 *
 * @return A new empty Boomerang instance
 */
public fun emptyBoomerang(): Boomerang = BoomerangFactory.create()
