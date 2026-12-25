package io.github.devnadeemashraf.tapestry.updates

import java.io.File
import java.io.IOException
import java.util.Properties

/**
 * The patch to run, kept in the app's private storage. [start] is asked before any other code of the
 * app runs. A patch that fails to settle [MAX_STARTS] times in a row is dropped for good.
 */
class PatchFolder(val directory: File) {
    private val stateFile = File(directory, "state.properties")

    private data class State(val code: Int?, val client: Int?, val starts: Int, val rejected: Int?)

    val installedCode: Int? get() = read().code
    val rejected: Int? get() = read().rejected

    /** Puts a checked APK in place. It is used from the next start. */
    @Synchronized
    fun install(apk: File, code: Int, client: Int) {
        if (!directory.isDirectory && !directory.mkdirs()) throw IOException("Can't create $directory")
        val target = file(code)
        discard(target)
        apk.copyTo(target)
        // Android refuses to load code from a file that could still be changed.
        if (!target.setReadOnly()) throw IOException("Can't protect $target")
        write(State(code, client, 0, null))
    }

    /** Returns the patch to load, or null to run the installed app. [base] is the installed app's own version. */
    @Synchronized
    fun start(client: Int, base: Int): File? {
        val state = read()
        val code = state.code
        val apk = code?.let(::file)
        val usable = apk != null && apk.isFile && state.client == client && code > base
        val crashing = usable && state.starts >= MAX_STARTS
        clean(keep = apk.takeIf { usable && !crashing })
        return when {
            crashing -> null.also { write(State(null, null, 0, code)) }
            usable -> apk.also { write(state.copy(starts = state.starts + 1)) }
            else -> null.also { if (code != null) write(State(null, null, 0, state.rejected)) }
        }
    }

    /** The app came up and stayed up. */
    @Synchronized
    fun settled() {
        val state = read()
        if (state.starts > 0) write(state.copy(starts = 0))
    }

    private fun file(code: Int) = File(directory, "$code.apk")

    private fun clean(keep: File?) = directory.listFiles().orEmpty().filter { it.extension == "apk" && it != keep }.forEach(::discard)

    private fun discard(file: File) {
        if (file.exists()) {
            file.setWritable(true)
            file.delete()
        }
    }

    private fun read(): State {
        val saved = Properties()
        try {
            if (stateFile.isFile) stateFile.reader().use(saved::load)
        } catch (_: IOException) {
            saved.clear()
        } catch (_: IllegalArgumentException) {
            saved.clear()
        }
        fun number(key: String) = saved.getProperty(key)?.toIntOrNull()
        return State(number("code"), number("client"), number("starts") ?: 0, number("rejected"))
    }

    /** Written aside and renamed, so a phone that dies halfway never leaves half a file. */
    private fun write(state: State) {
        val saved = Properties()
        fun put(key: String, value: Int?) { if (value != null) saved[key] = value.toString() }
        put("code", state.code)
        put("client", state.client)
        put("starts", state.starts)
        put("rejected", state.rejected)
        val next = File(directory, "state.next")
        next.writer().use { saved.store(it, null) }
        if (!next.renameTo(stateFile)) {
            stateFile.delete()
            if (!next.renameTo(stateFile)) throw IOException("Can't save $stateFile")
        }
    }

    private companion object { const val MAX_STARTS = 3 }
}
