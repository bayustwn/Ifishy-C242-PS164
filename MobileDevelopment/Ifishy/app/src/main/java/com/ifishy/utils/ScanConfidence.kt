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

    fun toRatio(raw: String?): Float? {
        return parse(raw)?.let { (it / 100f).coerceIn(0f, 1f) }
    }

    fun formatRatio(ratio: Float): String {
        return format((ratio * 100f).coerceIn(0f, 100f))
    }

    fun isConfident(raw: String?): Boolean {
        val value = parse(raw) ?: return false
        return value >= MIN_CONFIDENCE_PERCENT
    }
}
