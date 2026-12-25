package io.github.devnadeemashraf.tapestry.ncmc

internal fun Byte.u(): Int = toInt() and 0xFF
internal fun ByteArray.u16(at: Int): Int = (this[at].u() shl 8) or this[at + 1].u()
internal fun ByteArray.u24(at: Int): Int = (u16(at) shl 8) or this[at + 2].u()

fun ByteArray.hex(): String = joinToString("") { "%02X".format(it) }

fun String.unhex(): ByteArray {
    val clean = filterNot { it.isWhitespace() }
    require(clean.length % 2 == 0) { "Hex needs an even number of digits" }
    return ByteArray(clean.length / 2) { clean.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
}
