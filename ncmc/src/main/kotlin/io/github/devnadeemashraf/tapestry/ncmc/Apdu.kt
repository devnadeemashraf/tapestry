package io.github.devnadeemashraf.tapestry.ncmc

/** Sends one command to the card and returns its raw reply, status word included. */
fun interface CardChannel {
    fun transceive(command: ByteArray): ByteArray
}

internal class Reply(raw: ByteArray) {
    val status: Int = if (raw.size >= 2) raw.u16(raw.size - 2) else 0
    val data: ByteArray = if (raw.size >= 2) raw.copyOf(raw.size - 2) else ByteArray(0)
    val ok: Boolean get() = status == 0x9000 && data.isNotEmpty()
}

/**
 * The only commands Tapestry can send. All of them read. There is no builder for GENERATE AC,
 * UPDATE RECORD, PUT DATA or an issuer script, so the app cannot spend from or change a card.
 */
internal object Apdu {
    fun select(name: ByteArray): ByteArray =
        byteArrayOf(0x00, 0xA4.toByte(), 0x04, 0x00, name.size.toByte()) + name + 0x00

    fun readRecord(file: Int, record: Int): ByteArray =
        byteArrayOf(0x00, 0xB2.toByte(), record.toByte(), ((file shl 3) or 0x04).toByte(), 0x00)

    fun processingOptions(pdolData: ByteArray): ByteArray {
        val body = byteArrayOf(0x83.toByte(), pdolData.size.toByte()) + pdolData
        return byteArrayOf(0x80.toByte(), 0xA8.toByte(), 0x00, 0x00, body.size.toByte()) + body + 0x00
    }
}
