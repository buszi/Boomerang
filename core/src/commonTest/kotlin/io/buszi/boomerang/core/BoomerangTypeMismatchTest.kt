package io.buszi.boomerang.core

import io.buszi.boomerang.internal.testutils.PlatformTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Reading a key as the wrong type must return null on every platform. On Android this tests
 * `AndroidBoomerang`, where the typed `Bundle` getters would return a default value such as `0`.
 */
class BoomerangTypeMismatchTest : PlatformTest() {

    private val boomerang = emptyBoomerang().apply {
        putString("string", "text")
        putInt("int", 1)
    }

    @Test
    fun primitive_getters_return_null_for_a_value_of_another_type() {
        assertNull(boomerang.getInt("string"))
        assertNull(boomerang.getLong("string"))
        assertNull(boomerang.getFloat("string"))
        assertNull(boomerang.getDouble("string"))
        assertNull(boomerang.getBoolean("string"))
        assertNull(boomerang.getByte("string"))
        assertNull(boomerang.getChar("string"))
        assertNull(boomerang.getShort("string"))
        assertNull(boomerang.getLong("int"))
    }

    @Test
    fun other_getters_return_null_for_a_value_of_another_type() {
        assertNull(boomerang.getString("int"))
        assertNull(boomerang.getByteArray("int"))
        assertNull(boomerang.getBoomerang("int"))
        assertNull(boomerang.getBoomerangsList("int"))
    }

    @Test
    fun getters_still_return_values_of_the_right_type() {
        assertEquals("text", boomerang.getString("string"))
        assertEquals(1, boomerang.getInt("int"))
    }
}
