package io.github.devnadeemashraf.tapestry

import android.app.Application
import android.content.Context
import io.github.devnadeemashraf.tapestry.companion.KiteCompanion
import io.github.devnadeemashraf.tapestry.data.DataStoreSettings
import io.github.devnadeemashraf.tapestry.data.RoomCardStore
import io.github.devnadeemashraf.tapestry.domain.StationBook
import io.github.devnadeemashraf.tapestry.presentation.AppViewModel
import io.github.devnadeemashraf.tapestry.update.PatchSpot
import io.github.devnadeemashraf.tapestry.update.Patches
import io.github.devnadeemashraf.tapestry.update.SignatureCheck
import io.github.devnadeemashraf.tapestry.updates.GitHubReleases
import io.github.devnadeemashraf.tapestry.updates.PatchFolder
import io.github.devnadeemashraf.tapestry.updates.Running
import io.github.devnadeemashraf.tapestry.updates.UpdateState
import io.github.devnadeemashraf.tapestry.updates.Updater
import io.github.devnadeemashraf.tapestry.wallet.Wallet
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow

class TapestryApplication : Application() {
    val container by lazy { AppContainer(this) }

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        Patches.attach(this)
    }

    /** Everything the app does while nobody is looking at it. */
    suspend fun wakeUp() {
        container.companion.refreshWidgets()
        container.companion.warnIfLow()
        container.patches.settled()
    }
}

/** The whole object graph, and the only place that knows which adapters are in use. */
class AppContainer(context: Context) {
    private val now: () -> LocalDateTime = { LocalDateTime.now(ZoneId.of("Asia/Kolkata")) }
    private val settings = DataStoreSettings(context)
    private val stations = context.assets.open("stations.txt").bufferedReader().useLines { StationBook.parse(it) }
    private val wallet = Wallet(RoomCardStore.open(context), settings, stations, now = now)

    val companion = KiteCompanion(context, wallet, settings, now)
    val patches = PatchFolder(PatchSpot.folder(context.noBackupFilesDir))
    private val update = MutableStateFlow<UpdateState>(UpdateState.Idle)
    private val updater = Updater(
        GitHubReleases(),
        SignatureCheck(context),
        patches,
        context.cacheDir,
        Running(BuildConfig.CLIENT_CODE, BuildConfig.VERSION_CODE, Patches.supported),
    ) { update.value = it }

    fun viewModel() = AppViewModel(wallet, settings, stations, now, updater, update)
}
