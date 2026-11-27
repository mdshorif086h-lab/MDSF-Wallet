package com.example.data

import java.security.MessageDigest
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object SecurityUtils {
    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun formatMoney(amount: Double, currencySymbol: String, hidden: Boolean = false): String {
        if (hidden) return "$currencySymbol****"
        val absVal = abs(amount)
        val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = if (absVal % 1.0 == 0.0) 0 else 2
            maximumFractionDigits = 2
        }
        val sign = if (amount < 0) "-" else ""
        return "$sign$currencySymbol${formatter.format(absVal)}"
    }

    fun formatDateTime(epochMillis: Long): String {
        if (epochMillis <= 0L) return "Just now"
        val fmt = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
        return fmt.format(Date(epochMillis))
    }

    fun formatShortDate(epochMillis: Long): String {
        if (epochMillis <= 0L) return "Today"
        val fmt = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        return fmt.format(Date(epochMillis))
    }

    fun startOfTodayMillis(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }
}
