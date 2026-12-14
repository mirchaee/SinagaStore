package com.sinagastore.app.core.util

import java.text.NumberFormat
import java.util.Locale

object CurrencyFormatter {

    private val indonesiaLocale = Locale.forLanguageTag("id-ID")

    fun format(amount: Long): String {
        val formatter = NumberFormat.getNumberInstance(indonesiaLocale)

        formatter.maximumFractionDigits = 0
        formatter.minimumFractionDigits = 0

        return "Rp ${formatter.format(amount)}"
    }

    fun formatNumber(amount: Long): String {
        val formatter = NumberFormat.getNumberInstance(indonesiaLocale)

        formatter.maximumFractionDigits = 0
        formatter.minimumFractionDigits = 0

        return formatter.format(amount)
    }

    fun formatSigned(amount: Long): String {
        val formatted = formatNumber(amount)

        return when {
            amount > 0 -> "+ Rp $formatted"
            amount < 0 -> "- Rp ${formatted.removePrefix("-")}"
            else -> "Rp 0"
        }
    }

    fun parse(value: String): Long? {
        val normalized = value
            .trim()
            .replace("Rp", "", ignoreCase = true)
            .replace(" ", "")

        val pattern = Regex("""[+-]?(\d+|\d{1,3}(\.\d{3})+)""")

        if (!pattern.matches(normalized)) return null

        return normalized
            .replace(".", "")
            .toLongOrNull()
    }
}