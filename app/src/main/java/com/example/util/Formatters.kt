package com.example.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object KhataFormatters {
  private val monthNames = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
  )

  fun currencySymbol(code: String): String = when (code.uppercase(Locale.US)) {
    "BDT" -> "৳"
    "SAR" -> "SAR "
    "USD" -> "$"
    "EUR" -> "€"
    else -> "$code "
  }

  fun countryFlag(countryCode: String): String = when (countryCode.uppercase(Locale.US)) {
    "BD" -> "🇧🇩"
    "SA" -> "🇸🇦"
    "AE" -> "🇦🇪"
    "US" -> "🇺🇸"
    else -> "🌍"
  }

  fun formatMoney(
    amount: Double,
    currencyCode: String,
    shortAmounts: Boolean = false,
    showSign: Boolean = false,
  ): String {
    val prefix = when {
      amount < 0 -> "-"
      showSign && amount > 0 -> "+"
      else -> ""
    }
    val absVal = abs(amount)
    val sym = currencySymbol(currencyCode)
    val formatted = if (shortAmounts && absVal >= 1000.0) {
      when {
        absVal >= 1_000_000.0 -> {
          val m = absVal / 1_000_000.0
          if (m % 1.0 == 0.0) "${m.toInt()}M" else String.format(Locale.US, "%.2fM", m).trimEnd('0').trimEnd('.')
        }
        absVal >= 10_000.0 -> {
          val k = absVal / 1_000.0
          if (absVal % 1000.0 == 0.0) "${k.toInt()}k" else String.format(Locale.US, "%.1fk", k).replace(".0k", "k")
        }
        else -> {
          val k = absVal / 1_000.0
          String.format(Locale.US, "%.2fk", k).trimEnd('0').trimEnd('.')
        }
      }
    } else {
      val nf = NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = if (absVal % 1.0 == 0.0) 0 else 2
        maximumFractionDigits = 2
      }
      nf.format(absVal)
    }
    return "$prefix$sym$formatted"
  }

  fun formatExactMoney(amount: Double, currencyCode: String): String {
    val nf = NumberFormat.getNumberInstance(Locale.US).apply {
      minimumFractionDigits = 2
      maximumFractionDigits = 2
    }
    val sign = if (amount < 0) "-" else ""
    return "$sign${currencySymbol(currencyCode)}${nf.format(abs(amount))}"
  }

  fun formatDateDisplay(isoDate: String): String {
    val parts = isoDate.take(10).split("-")
    if (parts.size != 3) return isoDate
    val year = parts[0]
    val monthIdx = (parts[1].toIntOrNull() ?: 1) - 1
    val day = parts[2].toIntOrNull() ?: return isoDate
    val month = monthNames.getOrNull(monthIdx) ?: parts[1]
    return "$day $month $year"
  }

  fun formatMonthShort(yearMonth: String): String {
    val parts = yearMonth.split("-")
    if (parts.size != 2) return yearMonth
    val monthIdx = (parts[1].toIntOrNull() ?: 1) - 1
    return monthNames.getOrNull(monthIdx) ?: yearMonth
  }

  fun todayIso(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

  fun nowTimestamp(): String =
    SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())

  fun advanceMonthIso(isoDate: String): String = advanceMonthsIso(isoDate, 1)

  fun advanceMonthsIso(isoDate: String, months: Int): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val parsed = runCatching { sdf.parse(isoDate.take(10)) }.getOrNull() ?: Date()
    val cal = Calendar.getInstance().apply {
      time = parsed
      add(Calendar.MONTH, months)
    }
    return sdf.format(cal.time)
  }

  fun maskAccountNo(accountNo: String): String {
    val clean = accountNo.trim()
    if (clean.length <= 6) return clean
    return "•••• ${clean.takeLast(4)}"
  }
}
