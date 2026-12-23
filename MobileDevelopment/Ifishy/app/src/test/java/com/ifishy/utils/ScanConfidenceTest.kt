package com.ifishy.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScanConfidenceTest {

    @Test
    fun parse_readsPercentAndPlainValues() {
        assertEquals(85f, ScanConfidence.parse("85%")!!, 0.001f)
        assertEquals(85.5f, ScanConfidence.parse("85.5%")!!, 0.001f)
        assertEquals(40f, ScanConfidence.parse("40")!!, 0.001f)
    }

    @Test
    fun parse_returnsNullForMissingOrMalformedValues() {
        assertNull(ScanConfidence.parse(null))
        assertNull(ScanConfidence.parse(""))
        assertNull(ScanConfidence.parse("abc"))
        assertNull(ScanConfidence.parse("%"))
    }

    @Test
    fun isConfident_usesFortyPercentThreshold() {
        assertTrue(ScanConfidence.isConfident("40%"))
        assertTrue(ScanConfidence.isConfident("97.43%"))
        assertFalse(ScanConfidence.isConfident("39.9%"))
        assertFalse(ScanConfidence.isConfident(null))
        assertFalse(ScanConfidence.isConfident("not-a-number"))
    }

    @Test
    fun format_usesTwoDecimalsAndPercentSuffix() {
        assertEquals("99.42%", ScanConfidence.format(99.421f))
        assertEquals("40.00%", ScanConfidence.format(40f))
    }
}
