package io.github.devnadeemashraf.tapestry.domain

import kotlin.math.abs

/** Rupees with Indian digit grouping: 1234567 paise is ₹12,345.67. */
fun rupees(paise: Long, dropZeroPaise: Boolean = false): String {
    val whole = (abs(paise) / 100).toString()
    val grouped = if (whole.length <= 3) whole else
        whole.dropLast(3).reversed().chunked(2).joinToString(",").reversed() + "," + whole.takeLast(3)
    val sign = if (paise < 0) "−" else ""
    val rest = abs(paise) % 100
    return if (dropZeroPaise && rest == 0L) "$sign₹$grouped" else "$sign₹$grouped.%02d".format(rest)
}
