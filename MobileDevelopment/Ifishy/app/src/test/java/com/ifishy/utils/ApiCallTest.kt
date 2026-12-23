package com.ifishy.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class ApiCallTest {

    private val fallback = "fallback-error"

    @Test
    fun parseErrorMessage_readsNestedAndRootMessages() {
        val nested = """{"success":false,"error":{"code":"X","message":"Invalid email"}}"""
        val root = """{"success":false,"message":"Akun tidak ditemukan"}"""

        assertEquals("Invalid email", ApiCall.parseErrorMessage(nested, fallback))
        assertEquals("Akun tidak ditemukan", ApiCall.parseErrorMessage(root, fallback))
    }

    @Test
    fun parseErrorMessage_handlesEmptyNullAndMalformedBodies() {
        assertEquals(fallback, ApiCall.parseErrorMessage(null, fallback))
        assertEquals(fallback, ApiCall.parseErrorMessage("", fallback))
        assertEquals(fallback, ApiCall.parseErrorMessage("   ", fallback))
        assertEquals(fallback, ApiCall.parseErrorMessage("null", fallback))
        assertEquals(fallback, ApiCall.parseErrorMessage("<html>Server error</html>", fallback))
        assertEquals(fallback, ApiCall.parseErrorMessage("{\"error\":", fallback))
    }

    @Test
    fun parseErrorMessage_emptyObjectStillReturnsNonBlankMessage() {
        val message = ApiCall.parseErrorMessage("{}", fallback)
        assertFalse(message.isBlank())
    }

    @Test
    fun parseError_readsNestedCodeAndMessage() {
        val body = """{"success":false,"error":{"code":"ALREADY_SHARED","message":"You have already shared this post"}}"""

        val parsed = ApiCall.parseError(body, fallback)

        assertEquals("You have already shared this post", parsed.message)
        assertEquals("ALREADY_SHARED", parsed.code)
    }

    @Test
    fun parseError_legacyRootMessageHasNullCode() {
        val body = """{"success":false,"message":"Akun tidak ditemukan"}"""

        val parsed = ApiCall.parseError(body, fallback)

        assertEquals("Akun tidak ditemukan", parsed.message)
        assertNull(parsed.code)
    }

    @Test
    fun parseError_malformedBodyUsesFallbackAndNullCode() {
        val parsed = ApiCall.parseError("{\"error\":", fallback)

        assertEquals(fallback, parsed.message)
        assertNull(parsed.code)
    }
}
