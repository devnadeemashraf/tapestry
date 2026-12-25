package io.github.devnadeemashraf.tapestry.update

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.res.loader.ResourcesLoader
import android.content.res.loader.ResourcesProvider
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.annotation.RequiresApi
import io.github.devnadeemashraf.tapestry.updates.ApkCheck
import io.github.devnadeemashraf.tapestry.updates.Release
import java.io.File

/** The app's side of a running patch: its text, pictures and fonts. */
object Patches {
    private val active: String? get() = System.getProperty(PatchSpot.ACTIVE)

    /** False on older phones and debug builds, which update through a new APK instead. */
    val supported: Boolean get() = active != null

    /** Whether this is a patched version. */
    val running: Boolean get() = !active.isNullOrEmpty()

    private val loader by lazy @RequiresApi(Build.VERSION_CODES.R) {
        val apk = File(active.orEmpty())
        ResourcesLoader().apply {
            ParcelFileDescriptor.open(apk, ParcelFileDescriptor.MODE_READ_ONLY).use { addProvider(ResourcesProvider.loadFromApk(it)) }
        }
    }

    /** Puts the patch's resources over the installed ones. Adding them twice changes nothing. */
    fun attach(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && running) context.resources.addLoaders(loader)
    }
}

/** Asks Android who signed the APK, which also verifies its contents, and compares that with this app. */
class SignatureCheck(private val context: Context) : ApkCheck {
    override fun isGenuine(apk: File, release: Release): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
        val packages = context.packageManager
        val wanted = PackageManager.GET_SIGNING_CERTIFICATES
        val offered = packages.getPackageArchiveInfo(apk.path, wanted or PackageManager.GET_META_DATA) ?: return false
        val installed = packages.getPackageInfo(context.packageName, wanted)
        return offered.packageName == installed.packageName &&
            offered.longVersionCode == release.code.toLong() &&
            offered.applicationInfo?.metaData?.getInt(CLIENT) == release.client &&
            signers(offered).isNotEmpty() && signers(offered) == signers(installed)
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun signers(info: PackageInfo) = info.signingInfo?.apkContentsSigners.orEmpty().map { it.toCharsString() }.toSet()

    private companion object { const val CLIENT = "tapestry.client" }
}
