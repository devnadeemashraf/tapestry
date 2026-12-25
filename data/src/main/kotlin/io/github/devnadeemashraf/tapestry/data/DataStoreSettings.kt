package io.github.devnadeemashraf.tapestry.data

import android.content.Context
import android.util.Base64
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.devnadeemashraf.tapestry.wallet.LowBalance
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

    override val lowBalance: Flow<LowBalance> = context.store.data.map { LowBalance(it[NOTIFY], it[WARN_AT] ?: LowBalance.DEFAULT_TRIPS) }

    override suspend fun setLowBalance(choice: LowBalance) {
        context.store.edit { saved ->
            choice.notify?.let { saved[NOTIFY] = it } ?: saved.remove(NOTIFY)
            saved[WARN_AT] = choice.trips.coerceIn(LowBalance.TRIPS_RANGE)
        }
    }

    override val warnings: Flow<Set<String>> = context.store.data.map { it[WARNINGS].orEmpty() }

    override suspend fun setWarnings(keys: Set<String>) {
        context.store.edit { it[WARNINGS] = keys }
    }

    override val checksForUpdates: Flow<Boolean> = context.store.data.map { it[UPDATE_CHECKS] ?: true }

    override suspend fun setChecksForUpdates(on: Boolean) {
        context.store.edit { it[UPDATE_CHECKS] = on }
    }

    override suspend fun cardSecret(): ByteArray {
        val saved = context.store.edit {
            if (it[SECRET] == null) {
                it[SECRET] = Base64.encodeToString(ByteArray(32).also(SecureRandom()::nextBytes), Base64.NO_WRAP)
            }
        }
        return Base64.decode(saved[SECRET], Base64.NO_WRAP)
    }

    internal suspend fun clear() {
        context.store.edit { it.clear() }
    }

    private companion object {
        val DISCOUNT = intPreferencesKey("discount_percent")
        val NOTIFY = booleanPreferencesKey("low_balance_notify")
        val WARN_AT = intPreferencesKey("low_balance_trips")
        val WARNINGS = stringSetPreferencesKey("low_balance_warnings")
        val UPDATE_CHECKS = booleanPreferencesKey("update_checks")
        val SECRET = stringPreferencesKey("card_secret")
    }
}
