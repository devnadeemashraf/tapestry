package io.github.devnadeemashraf.tapestry.updates

import java.io.IOException
import java.io.StringReader
import java.util.Properties

const val PROJECT_URL = "https://github.com/devnadeemashraf/tapestry"

/** The answer was not a usable update feed. */
class BadFeedException(message: String) : IOException(message)

/**
 * A published version. The same APK is a patch for phones already running [client], and a normal
 * install for everyone else.
 */
data class Release(val version: String, val code: Int, val client: Int, val size: Long, val sha256: String, val notes: List<String>) {
    val path get() = "/releases/download/v$version/tapestry.apk"
    val url get() = PROJECT_URL + path

    companion object {
        private val VERSION = Regex("""\d{1,3}\.\d{1,2}\.\d{1,2}""")
        private val SHA256 = Regex("[0-9a-f]{64}")
        private const val LARGEST = 50_000_000L

        fun parse(text: String): Release {
            val feed = Properties()
            try {
                feed.load(StringReader(text))
            } catch (e: IllegalArgumentException) {
                throw BadFeedException("Unreadable feed: ${e.message}")
            }
            fun <T : Any> read(key: String, convert: (String) -> T?): T =
                feed.getProperty(key)?.trim()?.let(convert) ?: throw BadFeedException("Missing or wrong: $key")

            val version = read("version") { it.takeIf(VERSION::matches) }
            val code = read("code") { value -> value.toIntOrNull().takeIf { it == codeOf(version) } }
            return Release(
                version = version,
                code = code,
                client = read("client") { value -> value.toIntOrNull()?.takeIf { it in 1..code } },
                size = read("size") { value -> value.toLongOrNull()?.takeIf { it in 1..LARGEST } },
                sha256 = read("sha256") { it.takeIf(SHA256::matches) },
                notes = feed.getProperty("notes").orEmpty().lines().map(String::trim).filter(String::isNotEmpty),
            )
        }

        private const val MAJOR = 10_000
        private const val MINOR = 100

        fun codeOf(version: String): Int = version.split('.').map(String::toInt).let { (major, minor, patch) -> major * MAJOR + minor * MINOR + patch }

        fun versionOf(code: Int): String = "${code / MAJOR}.${code / MINOR % MINOR}.${code % MINOR}"
    }
}

/** What this phone runs now. [client] is the APK Android installed, [code] includes any patch. */
data class Running(val client: Int, val code: Int, val canPatch: Boolean)

/** What a release means for this phone. */
sealed interface Offer {
    val release: Release

    data class Patch(override val release: Release) : Offer

    /** [crashed]: it was patched in, did not start properly and was dropped again. */
    data class NewApk(override val release: Release, val crashed: Boolean = false) : Offer

    companion object {
        fun of(release: Release, running: Running, rejected: Int?): Offer? = when {
            release.code <= running.code -> null
            release.code == rejected -> NewApk(release, crashed = true)
            running.canPatch && release.client == running.client -> Patch(release)
            else -> NewApk(release)
        }
    }
}
