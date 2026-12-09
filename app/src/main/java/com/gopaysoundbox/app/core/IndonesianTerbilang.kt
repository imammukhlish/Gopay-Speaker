package com.gopaysoundbox.app.core

import java.text.NumberFormat
import java.util.Locale

/**
 * Converts numeric Rupiah amounts into natural Indonesian spoken words ("terbilang")
 * and formats currency strings cleanly.
 */
object IndonesianTerbilang {

    private val basicUnits = arrayOf(
        "", "satu", "dua", "tiga", "empat", "lima",
        "enam", "tujuh", "delapan", "sembilan", "sepuluh", "sebelas"
    )

    private val indonesianLocale = Locale("id", "ID")

    fun convert(amount: Long): String {
        if (amount == 0L) return "nol"
        if (amount < 0L) return "minus ${convert(-amount)}"
        return convertPositive(amount).trim().replace(Regex("\\s+"), " ")
    }

    private fun convertPositive(n: Long): String {
        return when {
            n == 0L -> ""
            n < 12L -> basicUnits[n.toInt()]
            n < 20L -> "${basicUnits[(n - 10L).toInt()]} belas"
            n < 100L -> {
                val tens = basicUnits[(n / 10L).toInt()]
                val rem = n % 10L
                if (rem == 0L) "$tens puluh" else "$tens puluh ${convertPositive(rem)}"
            }
            n < 200L -> {
                val rem = n - 100L
                if (rem == 0L) "seratus" else "seratus ${convertPositive(rem)}"
            }
            n < 1000L -> {
                val hundreds = basicUnits[(n / 100L).toInt()]
                val rem = n % 100L
                if (rem == 0L) "$hundreds ratus" else "$hundreds ratus ${convertPositive(rem)}"
            }
            n < 2000L -> {
                val rem = n - 1000L
                if (rem == 0L) "seribu" else "seribu ${convertPositive(rem)}"
            }
            n < 1_000_000L -> {
                val thousands = convertPositive(n / 1000L)
                val rem = n % 1000L
                if (rem == 0L) "$thousands ribu" else "$thousands ribu ${convertPositive(rem)}"
            }
            n < 1_000_000_000L -> {
                val millions = convertPositive(n / 1_000_000L)
                val rem = n % 1_000_000L
                if (rem == 0L) "$millions juta" else "$millions juta ${convertPositive(rem)}"
            }
            n < 1_000_000_000_000L -> {
                val billions = convertPositive(n / 1_000_000_000L)
                val rem = n % 1_000_000_000L
                if (rem == 0L) "$billions miliar" else "$billions miliar ${convertPositive(rem)}"
            }
            else -> {
                val trillions = convertPositive(n / 1_000_000_000_000L)
                val rem = n % 1_000_000_000_000L
                if (rem == 0L) "$trillions triliun" else "$trillions triliun ${convertPositive(rem)}"
            }
        }
    }

    fun formatCurrency(amount: Long): String {
        val formatter = NumberFormat.getIntegerInstance(indonesianLocale)
        return "Rp ${formatter.format(amount)}"
    }

    fun buildSpokenText(amount: Long, shortMode: Boolean = false): String {
        val words = convert(amount)
        return if (shortMode) {
            "Masuk, $words rupiah."
        } else {
            "Pembayaran GoPay masuk, $words rupiah."
        }
    }
}
