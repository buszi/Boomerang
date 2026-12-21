package io.buszi.boomerang.core

import io.buszi.boomerang.internal.testutils.PlatformTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * `getKeys()` returns a snapshot on every platform. Before, it returned the backing collection's live key set:
 * removing while iterating threw on iOS/Desktop and skipped keys, then crashed, on Android.
 */
class BoomerangKeysTest : PlatformTest() {

    private val boomerang = emptyBoomerang().apply {
        putInt("a", 1)
        putInt("b", 2)
        putInt("c", 3)
    }

    @Test
    fun keys_do_not_change_after_they_are_returned() {
        val keys = boomerang.getKeys()
        boomerang.putInt("d", 4)
        boomerang.remove("a")

        assertEquals(setOf("a", "b", "c"), keys)
    }

    @Test
    fun removing_while_iterating_removes_every_key() {
        for (key in boomerang.getKeys()) {
            boomerang.remove(key)
        }

        assertTrue(boomerang.getKeys().isEmpty())
    }
}
