package com.example.util

private val PLACEHOLDER_NAMES = setOf("taven guest", "taven", "guest", "гость", "mehmon")
private val STRICT_NAME_REGEX = Regex("^[\\p{L}]+(?:[-'\\u02BC\\u2019][\\p{L}]+)*$")

/**
 * Filters a live name input field so users can only enter letters (Cyrillic/Latin/Uzbek),
 * hyphens, or apostrophes — stripping digits, whitespace, and arbitrary symbols.
 */
fun sanitizeNameInput(raw: String, maxLength: Int = 40): String {
    val filtered = buildString(raw.length) {
        for (ch in raw) {
            when {
                ch.isLetter() -> append(ch)
                ch == '-' || ch == '\'' || ch == '\u02BC' || ch == '\u2019' -> {
                    if (isNotEmpty() && last().isLetter()) {
                        append(ch)
                    }
                }
            }
            if (length >= maxLength) break
        }
    }
    return formatProperName(filtered)
}

/**
 * Formats a name token in proper Title Case (first letter uppercase, rest lowercase,
 * capitalizing after a hyphen like "Анна-Мария").
 */
fun formatProperName(raw: String): String {
    if (raw.isEmpty()) return ""
    val sb = StringBuilder(raw.length)
    var capitalizeNext = true
    for (ch in raw) {
        when {
            ch.isLetter() -> {
                sb.append(if (capitalizeNext) ch.titlecaseChar() else ch.lowercaseChar())
                capitalizeNext = false
            }
            ch == '-' -> {
                sb.append(ch)
                capitalizeNext = true
            }
            else -> {
                sb.append(ch)
                capitalizeNext = false
            }
        }
    }
    return sb.toString()
}

fun isValidNamePart(raw: String): Boolean {
    val trimmed = raw.trim()
    return trimmed.length in 2..40 && STRICT_NAME_REGEX.matches(trimmed)
}

/**
 * Splits a full name string into (firstName, lastName).
 * Placeholder values like "TAVEN Guest" are treated as missing.
 */
fun splitFullName(raw: String): Pair<String, String> {
    val cleaned = raw.trim().replace(Regex("\\s+"), " ")
    if (cleaned.isBlank() || cleaned.lowercase() in PLACEHOLDER_NAMES) {
        return "" to ""
    }
    val parts = cleaned.split(" ").filter { it.isNotBlank() }
    return when (parts.size) {
        0 -> "" to ""
        1 -> parts[0] to ""
        else -> parts[0] to parts.drop(1).joinToString(" ")
    }
}

/**
 * Returns true if the string contains both a valid first name and last name
 * (letters only, proper length >= 2, ignoring placeholder names like "TAVEN Guest").
 */
fun hasFirstAndLastName(raw: String): Boolean {
    val (first, last) = splitFullName(raw)
    return isValidNamePart(first) && isValidNamePart(last)
}

fun combineFirstAndLastName(firstName: String, lastName: String): String {
    return listOf(formatProperName(firstName.trim()), formatProperName(lastName.trim()))
        .filter { it.isNotBlank() }
        .joinToString(" ")
        .take(100)
}
