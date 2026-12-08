package io.buszi.boomerang.core

/**
 * Desktop-specific implementation of the BoomerangFactory.
 * 
 * Creates MapBoomerang instances that use a MutableMap for storage.
 */
public actual object BoomerangFactory {
    /**
     * Creates a new MapBoomerang instance.
     * 
     * @return A new MapBoomerang instance
     */
    public actual fun create(): Boomerang = MapBoomerang()
}
