package io.buszi.boomerang.core

import android.content.Intent
import android.os.Bundle
import android.os.Parcel
import io.buszi.boomerang.internal.testutils.PlatformTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * A list put into the Bundle directly can hold anything. `getBoomerangsList` returns null for it unless every element
 * is a Bundle, like `MapBoomerang` does for a list that isn't all Boomerangs.
 */
class AndroidBoomerangListTest : PlatformTest() {

    @Test
    fun a_list_of_strings_is_not_a_list_of_boomerangs() {
        val boomerang = Bundle().apply { putStringArrayList(KEY, arrayListOf("a", "b")) }.toBoomerang()

        assertNull(boomerang.getBoomerangsList(KEY))
    }

    @Test
    fun a_list_with_one_element_that_is_not_a_bundle_is_not_a_list_of_boomerangs() {
        val boomerang = Bundle().apply { putParcelableArrayList(KEY, arrayListOf(Bundle(), Intent())) }.toBoomerang()

        assertNull(boomerang.getBoomerangsList(KEY))
    }

    @Test
    fun a_list_of_bundles_is_returned() {
        val element = Bundle().apply { putString("v", "a") }
        val boomerang = Bundle().apply { putParcelableArrayList(KEY, arrayListOf(element)) }.toBoomerang()

        assertEquals("a", boomerang.getBoomerangsList(KEY)?.single()?.getString("v"))
    }

    @Test
    fun a_list_of_bundles_is_returned_after_the_bundle_was_parceled() {
        val element = Bundle().apply { putString("v", "a") }
        val original = Bundle().apply { putParcelableArrayList(KEY, arrayListOf(element)) }

        val parcel = Parcel.obtain()
        val restored = try {
            parcel.writeBundle(original)
            parcel.setDataPosition(0)
            checkNotNull(parcel.readBundle(javaClass.classLoader))
        } finally {
            parcel.recycle()
        }

        assertEquals("a", restored.toBoomerang().getBoomerangsList(KEY)?.single()?.getString("v"))
    }

    private companion object {
        const val KEY = "list"
    }
}
