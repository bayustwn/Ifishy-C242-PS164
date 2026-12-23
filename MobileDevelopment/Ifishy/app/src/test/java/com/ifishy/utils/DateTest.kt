package com.ifishy.utils

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.util.Locale
import java.util.TimeZone

class DateTest {

    private lateinit var originalTimeZone: TimeZone
    private lateinit var originalLocale: Locale

    @Before
    fun setUp() {
        originalTimeZone = TimeZone.getDefault()
        originalLocale = Locale.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        Locale.setDefault(Locale.US)
    }

    @After
    fun tearDown() {
        TimeZone.setDefault(originalTimeZone)
        Locale.setDefault(originalLocale)
    }

    @Test
    fun format_validUtcTimestamp_formatsDate() {
        assertEquals("Jan 02, 2025", Date.format("2025-01-02T15:04:05.000Z"))
    }

    @Test
    fun format_malformedTimestamp_returnsOriginalValue() {
        assertEquals("not-a-date", Date.format("not-a-date"))
        assertEquals("", Date.format(""))
    }

    @Test
    fun formatHistoryDate_validAndInvalidValues() {
        assertEquals("2025-01-02", Date.formatHistoryDate("2025-01-02T15:04:05.000Z"))
        assertNull(Date.formatHistoryDate(null))
        assertNull(Date.formatHistoryDate("not-a-date"))
    }

    @Test
    fun beautifyDate_validAndInvalidValues() {
        assertEquals("Jan 02, 2025", Date.beautifyDate("2025-01-02"))
        assertNull(Date.beautifyDate(null))
        assertNull(Date.beautifyDate("not-a-date"))
    }
}
