package io.github.devnadeemashraf.tapestry.updates

import java.io.File
import java.io.IOException

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val release: Release) : UpdateState
    data class NeedsApk(val release: Release, val crashed: Boolean = false) : UpdateState
    data class Downloading(val release: Release, val progress: Float) : UpdateState
    data class Downloaded(val release: Release) : UpdateState
    data class Installing(val release: Release) : UpdateState

    /** In place, and running after the next start. */
    data class Installed(val release: Release) : UpdateState
    data class Failed(val problem: Problem, val release: Release?) : UpdateState

    enum class Problem { OFFLINE, NO_ANSWER, NOT_GENUINE, NO_SPACE }
}

/** Confirms that an APK is signed by whoever signed the running app and is the version it claims to be. */
fun interface ApkCheck {
    fun isGenuine(apk: File, release: Release): Boolean
}

/** Walks one update through check, download and install. Each step waits for the rider. Calls block. */
class Updater(
    private val source: ReleaseSource,
    private val check: ApkCheck,
    private val folder: PatchFolder,
    downloads: File,
    private val running: Running,
    private val onChange: (UpdateState) -> Unit,
) {
    private val file = File(downloads, "tapestry-update.apk")

    @Volatile
    var state: UpdateState = UpdateState.Idle
        private set(value) {
            field = value
            onChange(value)
        }

    /** A [quiet] check is one the rider did not ask for, so it only speaks up with news. */
    @Synchronized
    fun check(quiet: Boolean = false) {
        if (state is UpdateState.Installed || state is UpdateState.Downloaded) return
        val before = state
        if (!quiet) state = UpdateState.Checking
        state = try {
            when (val offer = Offer.of(source.latest(), running, folder.rejected)) {
                is Offer.Patch -> UpdateState.Available(offer.release)
                is Offer.NewApk -> UpdateState.NeedsApk(offer.release, offer.crashed)
                null -> UpdateState.UpToDate
            }
        } catch (e: IOException) {
            val problem = if (e is BadFeedException) UpdateState.Problem.NO_ANSWER else UpdateState.Problem.OFFLINE
            if (quiet) before else UpdateState.Failed(problem, null)
        }
    }

    @Synchronized
    fun download() {
        val release = when (val now = state) {
            is UpdateState.Available -> now.release
            is UpdateState.Failed -> now.release
            else -> null
        } ?: return
        state = UpdateState.Downloading(release, 0f)
        state = try {
            source.download(release, file) { state = UpdateState.Downloading(release, it) }
            UpdateState.Downloaded(release)
        } catch (_: IOException) {
            UpdateState.Failed(UpdateState.Problem.OFFLINE, release)
        }
    }

    @Synchronized
    fun install() {
        val release = (state as? UpdateState.Downloaded)?.release ?: return
        state = UpdateState.Installing(release)
        state = try {
            if (check.isGenuine(file, release)) {
                folder.install(file, release.code, release.client)
                UpdateState.Installed(release)
            } else {
                UpdateState.Failed(UpdateState.Problem.NOT_GENUINE, release)
            }
        } catch (_: IOException) {
            UpdateState.Failed(UpdateState.Problem.NO_SPACE, release)
        } finally {
            file.delete()
        }
    }
}
