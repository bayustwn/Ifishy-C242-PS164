package com.ifishy.utils

import java.util.Locale

object ScanConfidence {

    const val MIN_CONFIDENCE_PERCENT = 40f

    fun parse(raw: String?): Float? {
        return raw?.trim()?.removeSuffix("%")?.trim()?.toFloatOrNull()
    }

    fun format(percent: Float): String {
        return String.format(Locale.US, "%.2f%%", percent)
    }

    fun isConfident(raw: String?): Boolean {
        val value = parse(raw) ?: return false
        return value >= MIN_CONFIDENCE_PERCENT
    }
}
