package com.rupeetrack.app.util

import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

object FormatUtils {
    private val indianLocale = Locale("en", "IN")
    private val timeFormatter = DateTimeFormatter.ofPattern("h:mm a", indianLocale)
    private val dateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", indianLocale)
    private val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", indianLocale)

    fun formatCurrency(amount: Double, showDecimalsIfNonZero: Boolean = true): String {
        val absAmount = abs(amount)
        val hasFraction = showDecimalsIfNonZero && (kotlin.math.round(absAmount * 100.0) % 100.0 != 0.0)
        val formattedWholeAndFrac = if (hasFraction) {
            "%.2f".format(Locale.US, absAmount)
        } else {
            kotlin.math.round(absAmount).toLong().toString()
        }
        val dotIndex = formattedWholeAndFrac.indexOf('.')
        val integerPart = if (dotIndex >= 0) formattedWholeAndFrac.substring(0, dotIndex) else formattedWholeAndFrac
        val fractionPart = if (dotIndex >= 0) formattedWholeAndFrac.substring(dotIndex) else ""

        val groupedInteger = formatIndianGrouping(integerPart)
        return "₹$groupedInteger$fractionPart"
    }

    private fun formatIndianGrouping(digits: String): String {
        if (digits.length <= 3) return digits
        val lastThree = digits.takeLast(3)
        val rest = digits.dropLast(3)
        val pairs = rest.reversed().chunked(2).joinToString(",").reversed()
        return "$pairs,$lastThree"
    }

    fun formatSignedCurrency(amount: Double, isCredit: Boolean): String {
        val prefix = if (isCredit) "+" else "-"
        return "$prefix${formatCurrency(amount)}"
    }

    fun formatTime(timestampMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        return Instant.ofEpochMilli(timestampMillis)
            .atZone(zoneId)
            .toLocalTime()
            .format(timeFormatter)
    }

    fun formatDateHeader(
        date: LocalDate,
        today: LocalDate = LocalDate.now()
    ): String {
        return when (date) {
            today -> "Today"
            today.minusDays(1) -> "Yesterday"
            else -> date.format(dateFormatter)
        }
    }

    fun formatMonthYear(yearMonth: YearMonth): String = yearMonth.format(monthYearFormatter)

    fun toLocalDate(timestampMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): LocalDate {
        return Instant.ofEpochMilli(timestampMillis)
            .atZone(zoneId)
            .toLocalDate()
    }

    fun monthRangeMillis(
        yearMonth: YearMonth,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Pair<Long, Long> {
        val start = yearMonth.atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val end = yearMonth.plusMonths(1).atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        return start to end
    }
}
