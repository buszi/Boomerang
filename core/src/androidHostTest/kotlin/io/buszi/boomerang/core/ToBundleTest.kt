package io.buszi.boomerang.core

import io.buszi.boomerang.internal.testutils.PlatformTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertSame

class ToBundleTest : PlatformTest() {

    @Test
    fun android_boomerang_returns_its_own_bundle() {
        val boomerang = AndroidBoomerang()
        assertSame(boomerang.bundle, boomerang.toBundle())
    }

    @Test
    fun other_implementations_are_copied_with_every_type() {
        val map = MapBoomerang().apply {
            putString("string", "s")
            putInt("int", 1)
            putLong("long", 2L)
            putFloat("float", 3f)
            putDouble("double", 4.0)
            putBoolean("boolean", true)
            putByte("byte", 5)
            putShort("short", 6)
            putChar("char", 'c')
            putByteArray("bytes", byteArrayOf(7, 8))
            putBoomerang("nested", MapBoomerang().apply { putInt("inner", 9) })
            putBoomerangsList("list", listOf(MapBoomerang().apply { putString("item", "x") }))
        }

        val copy = map.toBundle().toBoomerang()

        assertEquals(map.getKeys(), copy.getKeys())
        assertEquals("s", copy.getString("string"))
        assertEquals(1, copy.getInt("int"))
        assertEquals(2L, copy.getLong("long"))
        assertEquals(3f, copy.getFloat("float"))
        assertEquals(4.0, copy.getDouble("double"))
        assertEquals(true, copy.getBoolean("boolean"))
        assertEquals(5.toByte(), copy.getByte("byte"))
        assertEquals(6.toShort(), copy.getShort("short"))
        assertEquals('c', copy.getChar("char"))
        assertContentEquals(byteArrayOf(7, 8), copy.getByteArray("bytes"))
        assertEquals(9, copy.getBoomerang("nested")?.getInt("inner"))
        assertEquals("x", copy.getBoomerangsList("list")?.single()?.getString("item"))
    }

    @Test
    fun store_holding_another_implementation_can_be_saved_and_restored() {
        // Used to throw ClassCastException when the Activity saved its state
        val store = DefaultBoomerangStore()
        store.storeValue("result", MapBoomerang().apply { putInt("a", 1) })

        val saved = store.packState().toBundle()
        val restored = DefaultBoomerangStore().apply { restoreState(saved.toBoomerang()) }

        assertEquals(1, restored.getValue("result")?.getInt("a"))
    }
}
