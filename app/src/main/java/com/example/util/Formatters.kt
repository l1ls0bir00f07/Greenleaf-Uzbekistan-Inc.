package com.example.util

import com.example.data.AppLanguage
import com.google.firebase.Timestamp
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Locale

private val uzsFormatSymbols = DecimalFormatSymbols(Locale.US).apply {
    groupingSeparator = ' '
}

fun formatUzs(amount: Long, lang: AppLanguage): String {
    val formatter = DecimalFormat("#,##0", uzsFormatSymbols)
    val formatted = formatter.format(amount)
    return if (lang == AppLanguage.UZ) "$formatted so'm" else "$formatted сум"
}

fun formatTimestamp(ts: Timestamp?): String {
    val date = ts?.toDate() ?: return "—"
    return SimpleDateFormat("dd.MM.yyyy • HH:mm", Locale.getDefault()).format(date)
}

fun isValidUzPhone(phone: String): Boolean {
    val digits = phone.filter { it.isDigit() }
    return digits.startsWith("998") && digits.length == 12
}

fun toE164UzPhone(phone: String): String {
    val digits = phone.filter { it.isDigit() }
    return when {
        digits.startsWith("998") && digits.length >= 12 -> "+${digits.take(12)}"
        digits.length == 9 -> "+998$digits"
        else -> if (digits.isNotEmpty()) "+$digits" else ""
    }
}

fun formatUzPhoneHint(raw: String): String {
    val digits = raw.filter { it.isDigit() }
    val normalized = when {
        digits.startsWith("998") -> digits.take(12)
        digits.isEmpty() -> "998"
        else -> ("998$digits").take(12)
    }
    val sb = StringBuilder("+")
    normalized.forEachIndexed { idx, c ->
        when (idx) {
            3, 5, 8, 10 -> sb.append(' ').append(c)
            else -> sb.append(c)
        }
    }
    return sb.toString()
}
