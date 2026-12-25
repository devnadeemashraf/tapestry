package io.github.devnadeemashraf.tapestry

import android.app.Application
import android.content.Context
import io.github.devnadeemashraf.tapestry.data.DataStoreSettings
import io.github.devnadeemashraf.tapestry.data.RoomCardStore
import io.github.devnadeemashraf.tapestry.domain.StationBook
import io.github.devnadeemashraf.tapestry.presentation.AppViewModel
import io.github.devnadeemashraf.tapestry.wallet.Wallet
import java.time.LocalDateTime
import java.time.ZoneId

class TapestryApplication : Application() {
    val container by lazy { AppContainer(this) }
}

/** The whole object graph, and the only place that knows which adapters are in use. */
class AppContainer(context: Context) {
    private val now: () -> LocalDateTime = { LocalDateTime.now(ZoneId.of("Asia/Kolkata")) }
    private val settings = DataStoreSettings(context)
    private val stations = context.assets.open("stations.txt").bufferedReader().useLines { StationBook.parse(it) }
    private val wallet = Wallet(RoomCardStore.open(context), settings, stations, now = now)

    fun viewModel() = AppViewModel(wallet, settings, stations, now)
}
