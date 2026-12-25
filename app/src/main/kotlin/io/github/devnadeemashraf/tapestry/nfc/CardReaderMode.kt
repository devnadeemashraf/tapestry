package io.github.devnadeemashraf.tapestry.nfc

import android.app.Activity
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.IsoDep
import io.github.devnadeemashraf.tapestry.ncmc.CardChannel
import io.github.devnadeemashraf.tapestry.ncmc.NotNcmcException
import io.github.devnadeemashraf.tapestry.presentation.NfcStatus

/** The phone's NFC reader, offered to the rest of the app as a plain [CardChannel]. */
class CardReaderMode(private val activity: Activity, private val onCard: (channel: CardChannel, close: () -> Unit) -> Unit) {
    private val adapter: NfcAdapter? by lazy { NfcAdapter.getDefaultAdapter(activity) }

    val status: NfcStatus
        get() = when (adapter?.isEnabled) {
            null -> NfcStatus.MISSING
            true -> NfcStatus.READY
            false -> NfcStatus.OFF
        }

    /** While Tapestry is on screen it owns the reader, so payment apps do not pop up over a scan. */
    fun start() {
        val flags = NfcAdapter.FLAG_READER_NFC_A or NfcAdapter.FLAG_READER_NFC_B or NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK
        adapter?.enableReaderMode(activity, ::found, flags, null)
    }

    fun stop() { adapter?.disableReaderMode(activity) }

    private fun found(tag: Tag) {
        val card = IsoDep.get(tag)
        onCard(
            { command ->
                if (card == null) throw NotNcmcException("Not a smart card", emptyList())
                if (!card.isConnected) {
                    card.connect()
                    card.timeout = TIMEOUT_MILLIS
                }
                card.transceive(command)
            },
            { runCatching { card?.close() } },
        )
    }

    private companion object { const val TIMEOUT_MILLIS = 3_000 }
}
