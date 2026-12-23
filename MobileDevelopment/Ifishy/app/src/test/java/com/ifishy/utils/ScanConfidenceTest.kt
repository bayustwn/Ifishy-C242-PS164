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

    @Test
    fun toRatio_convertsPercentToZeroOneRange() {
        assertEquals(0.85f, ScanConfidence.toRatio("85%")!!, 0.001f)
        assertEquals(0.855f, ScanConfidence.toRatio("85.5")!!, 0.001f)
        assertEquals(0.4f, ScanConfidence.toRatio("40%")!!, 0.001f)
        assertEquals(1f, ScanConfidence.toRatio("100%")!!, 0.001f)
    }

    @Test
    fun toRatio_clampsOutOfRangeAndRejectsMalformedValues() {
        assertEquals(1f, ScanConfidence.toRatio("150%")!!, 0.001f)
        assertEquals(0f, ScanConfidence.toRatio("-10%")!!, 0.001f)
        assertNull(ScanConfidence.toRatio(null))
        assertNull(ScanConfidence.toRatio("abc"))
    }

    @Test
    fun formatRatio_convertsZeroOneValueToPercent() {
        assertEquals("87.50%", ScanConfidence.formatRatio(0.875f))
        assertEquals("40.00%", ScanConfidence.formatRatio(0.4f))
        assertEquals("100.00%", ScanConfidence.formatRatio(1f))
    }
}
