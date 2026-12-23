package com.ifishy.utils

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

object Date {

    private val apiDateTimeFormatter = DateTimeFormatter.ofPattern(
        "yyyy-MM-dd'T'HH:mm:ss[.SSS]'Z'",
        Locale.getDefault()
    )
    private val displayDateFormatter = DateTimeFormatter.ofPattern(
        "MMM dd, yyyy",
        Locale.getDefault()
    )

    private fun parseApiInstant(value: String?): Instant? {
        if (value.isNullOrBlank()) return null
        return try {
            Instant.parse(value)
        } catch (e: Exception) {
            try {
                LocalDateTime.parse(value, apiDateTimeFormatter).toInstant(ZoneOffset.UTC)
            } catch (e: Exception) {
                null
            }
        }
    }

    fun format(inputDate: String): String {
        val instant = parseApiInstant(inputDate) ?: return inputDate
        return displayDateFormatter.format(instant.atZone(ZoneId.systemDefault()))
    }

    fun formatHistoryDate(apiDate: String?): String? {
        val instant = parseApiInstant(apiDate) ?: return null
        return DateTimeFormatter.ISO_LOCAL_DATE.format(instant.atZone(ZoneId.systemDefault()))
    }

    fun beautifyDate(dateString: String?): String? {
        if (dateString.isNullOrBlank()) return null
        return try {
            val date = LocalDate.parse(dateString, DateTimeFormatter.ISO_LOCAL_DATE)
            displayDateFormatter.format(date)
        } catch (e: Exception) {
            null
        }
    }
}
