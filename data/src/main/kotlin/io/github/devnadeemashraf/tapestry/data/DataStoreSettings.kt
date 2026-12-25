package io.github.devnadeemashraf.tapestry.data

import android.content.Context
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.devnadeemashraf.tapestry.wallet.Settings
import java.security.SecureRandom
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.store by preferencesDataStore("tapestry")

/** Keeps settings in a DataStore file inside the app's private storage. */
class DataStoreSettings(private val context: Context) : Settings {
    override val discountPercent: Flow<Int> = context.store.data.map { it[DISCOUNT] ?: Settings.DEFAULT_DISCOUNT }

    override suspend fun setDiscount(percent: Int) {
        context.store.edit { it[DISCOUNT] = percent.coerceIn(Settings.DISCOUNT_RANGE) }
    }

    override suspend fun cardSecret(): ByteArray {
        val saved = context.store.edit {
            if (it[SECRET] == null) {
                it[SECRET] = Base64.encodeToString(ByteArray(32).also(SecureRandom()::nextBytes), Base64.NO_WRAP)
            }
        }
        return Base64.decode(saved[SECRET], Base64.NO_WRAP)
    }

    private companion object {
        val DISCOUNT = intPreferencesKey("discount_percent")
        val SECRET = stringPreferencesKey("card_secret")
    }
}
