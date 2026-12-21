package io.buszi.boomerang.core

import io.buszi.boomerang.internal.testutils.PlatformTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertTrue

/** Results are often user data, so logs only say whether a value was found, never what it is. */
class BoomerangLoggingTest : PlatformTest() {

    private val messages = mutableListOf<String>()

    @AfterTest
    fun resetLogger() {
        BoomerangConfig.logger = null
    }

    @Test
    fun stored_values_are_not_logged() {
        BoomerangConfig.logger = object : BoomerangLogger {
            override fun log(tag: String, message: String) {
                messages += message
            }
        }
        val boomerang = buildBoomerang {
            putString("name", SECRET)
            putInt("pin", 4821)
            putChar("initial", 'Q')
        }

        boomerang.getString("name")
        boomerang.getInt("pin")
        boomerang.getChar("initial")
        DefaultBoomerangStore().apply { storeValue("result", boomerang) }.getValue("result")?.getString("name")

        assertTrue(messages.isNotEmpty(), "The logger should have been called")
        val leaked = messages.filter { SECRET in it || "4821" in it || "value: Q" in it }
        assertTrue(leaked.isEmpty(), "Logged values: $leaked")
    }

    private companion object {
        const val SECRET = "s3cret-token"
    }
}
