package io.github.devnadeemashraf.tapestry.ncmc

/** One BER-TLV node. Constructed nodes also carry their parsed [children]. */
class Tlv(val tag: Int, val value: ByteArray, val children: List<Tlv>) {

    fun find(wanted: Int): Tlv? =
        if (tag == wanted) this else children.firstNotNullOfOrNull { it.find(wanted) }

    companion object {
        /**
         * Parses as much as it can. Cards in the field pad and truncate records, so malformed
         * trailing bytes end the parse and never throw.
         */
        fun parse(bytes: ByteArray): List<Tlv> {
            val out = mutableListOf<Tlv>()
            var i = 0
            while (i < bytes.size) {
                if (bytes[i].u() == 0x00 || bytes[i].u() == 0xFF) { i++; continue }
                val constructed = bytes[i].u() and 0x20 != 0
                var tag = bytes[i].u()
                var tagBytes = 1
                if (tag and 0x1F == 0x1F) {
                    do {
                        i++
                        if (i >= bytes.size || tagBytes == 4) return out
                        tag = (tag shl 8) or bytes[i].u()
                        tagBytes++
                    } while (bytes[i].u() and 0x80 != 0)
                }
                i++
                if (i >= bytes.size) return out
                val (length, start) = length(bytes, i) ?: return out
                i = start
                if (length > bytes.size - i) return out
                val value = bytes.copyOfRange(i, i + length)
                out += Tlv(tag, value, if (constructed) parse(value) else emptyList())
                i += length
            }
            return out
        }

        /** Reads the length at [at]. Returns it with the position just after it, or null if it is malformed. */
        private fun length(bytes: ByteArray, at: Int): Pair<Int, Int>? {
            val first = bytes[at].u()
            if (first and 0x80 == 0) return first to at + 1
            val count = first and 0x7F
            if (count !in 1..3 || at + 1 + count > bytes.size) return null
            return (1..count).fold(0) { length, i -> (length shl 8) or bytes[at + i].u() } to at + 1 + count
        }
    }
}

fun List<Tlv>.find(tag: Int): Tlv? = firstNotNullOfOrNull { it.find(tag) }
