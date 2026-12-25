package io.github.devnadeemashraf.tapestry

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.devnadeemashraf.tapestry.nfc.CardReaderMode
import io.github.devnadeemashraf.tapestry.presentation.AppViewModel
import io.github.devnadeemashraf.tapestry.ui.TapestryApp
import io.github.devnadeemashraf.tapestry.ui.theme.TapestryTheme

class MainActivity : ComponentActivity() {

    private val model: AppViewModel by viewModels {
        viewModelFactory { initializer { (application as TapestryApplication).container.viewModel() } }
    }
    private val reader by lazy { CardReaderMode(this) { channel, close -> model.onCard(channel, close) } }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().setKeepOnScreenCondition { model.state.value.loading }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TapestryTheme {
                TapestryApp(model, openNfcSettings = { startActivity(Intent(Settings.ACTION_NFC_SETTINGS)) })
            }
        }
    }

    override fun onResume() {
        super.onResume()
        model.setNfc(reader.status)
        reader.start()
    }

    override fun onPause() {
        super.onPause()
        reader.stop()
    }
}
