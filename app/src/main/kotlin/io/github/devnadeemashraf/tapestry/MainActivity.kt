package io.github.devnadeemashraf.tapestry

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.remember
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.devnadeemashraf.tapestry.companion.BalanceWatch
import io.github.devnadeemashraf.tapestry.companion.KiteCompanion
import io.github.devnadeemashraf.tapestry.nfc.CardReaderMode
import io.github.devnadeemashraf.tapestry.presentation.AppViewModel
import io.github.devnadeemashraf.tapestry.ui.TapestryApp
import io.github.devnadeemashraf.tapestry.ui.theme.TapestryTheme
import io.github.devnadeemashraf.tapestry.update.Patches
import io.github.devnadeemashraf.tapestry.update.RestartActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private val container get() = (application as TapestryApplication).container
    private val model: AppViewModel by viewModels {
        viewModelFactory { initializer { container.viewModel() } }
    }
    private val reader by lazy { CardReaderMode(this) { channel, close -> model.onCard(channel, close) } }

    private val askToNotify = registerForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        model.setMayNotify(KiteCompanion.mayNotify(this))
        val refusedForGood = !allowed && !shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
        if (refusedForGood && model.state.value.lowBalance.notify != null) openNotificationSettings() else model.setAlerts(allowed)
    }

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        Patches.attach(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().setKeepOnScreenCondition { model.state.value.loading }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TapestryTheme {
                TapestryApp(
                    model,
                    openNfcSettings = { startActivity(Intent(Settings.ACTION_NFC_SETTINGS)) },
                    setAlerts = ::setAlerts,
                    addWidget = remember { KiteCompanion.widgetOffer(this) },
                    restart = { RestartActivity.restart(this) },
                    justUpdated = intent.getBooleanExtra(JUST_UPDATED, false) && Patches.running,
                )
            }
        }
        BalanceWatch.schedule(this)
        lifecycleScope.launch {
            // A new version counts as working once it has been on screen for a moment.
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                delay(SETTLED_AFTER_MILLIS)
                withContext(Dispatchers.IO) { container.patches.settled() }
            }
        }
        lifecycleScope.launch {
            model.state.filter { !it.loading }.distinctUntilChangedBy { it.cards to it.lowBalance }.collect { container.companion.refreshWidgets() }
        }
    }

    private fun setAlerts(on: Boolean) = when {
        !on || KiteCompanion.mayNotify(this) -> model.setAlerts(on)
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> askToNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
        else -> openNotificationSettings()
    }

    /** Only here can the rider undo an earlier refusal. The switch follows what they choose when they come back. */
    private fun openNotificationSettings() {
        model.setAlerts(true)
        startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
    }

    override fun onResume() {
        super.onResume()
        model.setMayNotify(KiteCompanion.mayNotify(this))
        model.lookForUpdateQuietly()
        model.setNfc(reader.status)
        reader.start()
    }

    override fun onPause() {
        super.onPause()
        reader.stop()
    }

    companion object {
        const val JUST_UPDATED = "just_updated"
        private const val SETTLED_AFTER_MILLIS = 2_000L
    }
}
