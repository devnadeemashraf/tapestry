package io.github.devnadeemashraf.tapestry.updates

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URI
import java.security.MessageDigest

/** Where new versions come from. Calls block. */
interface ReleaseSource {
    fun latest(): Release

    /** Leaves a complete, checksum-matching file at [target], or nothing and an exception. */
    fun download(release: Release, target: File, progress: (Float) -> Unit)
}

/** The only code in Tapestry that uses the network. It sends nothing but the request itself. */
class GitHubReleases(private val base: String = PROJECT_URL) : ReleaseSource {

    override fun latest(): Release = open("/releases/latest/download/update.properties") { body ->
        val text = ByteArrayOutputStream()
        body.copyWithin(FEED_LIMIT) { bytes, count -> text.write(bytes, 0, count) }
        Release.parse(text.toString("UTF-8"))
    }

    override fun download(release: Release, target: File, progress: (Float) -> Unit) {
        try {
            val digest = MessageDigest.getInstance("SHA-256")
            var done = 0L
            open(release.path) { body ->
                target.outputStream().use { out ->
                    body.copyWithin(release.size) { bytes, count ->
                        out.write(bytes, 0, count)
                        digest.update(bytes, 0, count)
                        done += count
                        progress(done.toFloat() / release.size)
                    }
                }
            }
            val sha256 = digest.digest().joinToString("") { "%02x".format(it) }
            if (done != release.size || sha256 != release.sha256) throw IOException("The download is damaged")
        } catch (e: IOException) {
            target.delete()
            throw e
        }
    }

    private fun InputStream.copyWithin(limit: Long, write: (ByteArray, Int) -> Unit) {
        val buffer = ByteArray(BUFFER)
        var total = 0L
        while (true) {
            val count = read(buffer)
            if (count < 0) return
            total += count
            if (total > limit) throw IOException("More data than expected")
            write(buffer, count)
        }
    }

    private fun <T> open(path: String, use: (InputStream) -> T): T {
        val connection = URI(base + path).toURL().openConnection() as HttpURLConnection
        connection.connectTimeout = TIMEOUT_MILLIS
        connection.readTimeout = TIMEOUT_MILLIS
        connection.useCaches = false
        // Android's default names the phone's model, which GitHub has no need to know.
        connection.setRequestProperty("User-Agent", "Tapestry")
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) throw IOException("The server answered ${connection.responseCode}")
            return connection.inputStream.use(use)
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val TIMEOUT_MILLIS = 15_000
        const val BUFFER = 32 * 1024
        const val FEED_LIMIT = 64L * 1024
    }
}
