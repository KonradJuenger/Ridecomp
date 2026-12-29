package com.ridecomp.core.util

/** Keep international prefixes recognizable without assuming a home country or exposing the full number. */
public object PhoneMask {
    private const val VISIBLE_DIGITS = 4
    private const val HIDDEN = "••••"

    public fun mask(phone: String): String {
        val digits = phone.filter(Char::isDigit)
        val last = digits.takeLast(VISIBLE_DIGITS)
        if (digits.length <= VISIBLE_DIGITS * 2) return "$HIDDEN $last"
        val prefix = if (phone.trimStart().startsWith('+')) "+" else ""
        return "$prefix${digits.take(VISIBLE_DIGITS)} $HIDDEN $last"
    }
}
