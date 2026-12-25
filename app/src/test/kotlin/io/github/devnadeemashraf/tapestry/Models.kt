package io.github.devnadeemashraf.tapestry

import io.github.devnadeemashraf.tapestry.domain.StationBook
import io.github.devnadeemashraf.tapestry.presentation.AppViewModel
import io.github.devnadeemashraf.tapestry.updates.PatchFolder
import io.github.devnadeemashraf.tapestry.updates.Release
import io.github.devnadeemashraf.tapestry.updates.ReleaseSource
import io.github.devnadeemashraf.tapestry.updates.Running
import io.github.devnadeemashraf.tapestry.updates.UpdateState
import io.github.devnadeemashraf.tapestry.updates.Updater
import io.github.devnadeemashraf.tapestry.wallet.InMemoryCardStore
import io.github.devnadeemashraf.tapestry.wallet.InMemorySettings
import io.github.devnadeemashraf.tapestry.wallet.Settings
import io.github.devnadeemashraf.tapestry.wallet.Wallet
import java.io.File
import java.io.IOException
import java.time.LocalDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow

/** A view model on in-memory adapters. [latest] stands in for GitHub. */
fun testModel(
    now: () -> LocalDateTime,
    settings: Settings = InMemorySettings(),
    folder: File = File("build/tmp/no-updates"),
    latest: () -> Release = { throw IOException("offline") },
): AppViewModel {
    val book = StationBook(emptyMap(), emptyMap())
    val source = object : ReleaseSource {
        override fun latest() = latest()
        override fun download(release: Release, target: File, progress: (Float) -> Unit) = target.writeText("apk")
    }
    val state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val updater = Updater(source, { _, _ -> true }, PatchFolder(folder), folder, Running(10_100, 10_100, true)) { state.value = it }
    return AppViewModel(Wallet(InMemoryCardStore(), settings, book, now = now), settings, book, now, updater, state, io = Dispatchers.Unconfined)
}
