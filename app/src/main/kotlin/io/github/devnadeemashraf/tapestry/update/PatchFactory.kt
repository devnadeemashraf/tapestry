package io.github.devnadeemashraf.tapestry.update

import android.app.AppComponentFactory
import android.app.Application
import android.content.pm.ApplicationInfo
import android.content.res.loader.ResourcesProvider
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.Process
import android.util.Log
import androidx.annotation.RequiresApi
import dalvik.system.DelegateLastClassLoader
import io.github.devnadeemashraf.tapestry.BuildConfig
import io.github.devnadeemashraf.tapestry.updates.PatchFolder
import java.io.File

/**
 * Android asks this class for the app's class loader before running any other code of the app. When a
 * patch is installed, the answer is a loader that looks in the patch first. This class always comes
 * from the installed APK, so a patch can't change it.
 */
@RequiresApi(Build.VERSION_CODES.P)
class PatchFactory : AppComponentFactory() {

    override fun instantiateClassLoader(base: ClassLoader, app: ApplicationInfo): ClassLoader {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || BuildConfig.DEBUG) return base
        // The short-lived restart process runs none of the app's own code.
        if (Application.getProcessName() != app.packageName) return base
        return chosen ?: choose(base, app).also { chosen = it }
    }

    /** Whatever goes wrong here, the installed app must still open. */
    @Suppress("TooGenericExceptionCaught")
    @RequiresApi(Build.VERSION_CODES.R)
    private fun choose(base: ClassLoader, app: ApplicationInfo): ClassLoader {
        System.setProperty(PatchSpot.ACTIVE, "")
        return try {
            val apk = PatchFolder(PatchSpot.folder(File(app.dataDir, "no_backup"))).start(BuildConfig.CLIENT_CODE, BuildConfig.VERSION_CODE) ?: return base
            ParcelFileDescriptor.open(apk, ParcelFileDescriptor.MODE_READ_ONLY).use { ResourcesProvider.loadFromApk(it).close() }
            val abi = if (Process.is64Bit()) Build.SUPPORTED_64_BIT_ABIS.first() else Build.SUPPORTED_32_BIT_ABIS.first()
            // Native code always comes from the installed APK. A patch is never allowed to change it.
            val libraries = listOf(app.nativeLibraryDir, "${app.sourceDir}!/lib/$abi").joinToString(File.pathSeparator)
            val loader = DelegateLastClassLoader(apk.path, libraries, base)
            check(loader.loadClass(app.className ?: Application::class.java.name).classLoader === loader) { "The patch has no app in it" }
            System.setProperty(PatchSpot.ACTIVE, apk.path)
            loader
        } catch (e: Throwable) {
            Log.e("Tapestry", "Patch not loaded", e)
            base
        }
    }

    private companion object {
        var chosen: ClassLoader? = null
    }
}

/** Kept apart from [PatchFactory], which Android 8 can't load because its base class doesn't exist there. */
object PatchSpot {
    /** Set in this process only. Empty when no patch runs, and missing when Android never asked. */
    const val ACTIVE = "tapestry.patch"

    fun folder(noBackup: File) = File(noBackup, "updates")
}
