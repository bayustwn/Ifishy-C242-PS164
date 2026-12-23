package com.ifishy.utils

object ScanConfidence {

    const val MIN_CONFIDENCE_PERCENT = 40f

    fun parse(raw: String?): Float? {
        return raw?.trim()?.removeSuffix("%")?.trim()?.toFloatOrNull()
    }

    fun isConfident(raw: String?): Boolean {
        val value = parse(raw) ?: return false
        return value >= MIN_CONFIDENCE_PERCENT
    }
}
