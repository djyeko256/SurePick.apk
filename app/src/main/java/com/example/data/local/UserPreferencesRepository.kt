package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.OddsFormat
import com.example.ui.MarketFilter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "surepick_prefs")

class UserPreferencesRepository(private val context: Context) {
    private val oddsFormatKey = stringPreferencesKey("odds_format")
    private val defaultMarketKey = stringPreferencesKey("default_market")
    private val vipNotificationsEnabledKey = booleanPreferencesKey("vip_notifications_enabled")
    private val notifiedSettledKeysKey = stringSetPreferencesKey("notified_settled_keys")

    val oddsFormat: Flow<OddsFormat> = context.dataStore.data.map { prefs ->
        val raw = prefs[oddsFormatKey]
        OddsFormat.entries.firstOrNull { it.name == raw } ?: OddsFormat.DECIMAL
    }

    val defaultMarket: Flow<MarketFilter> = context.dataStore.data.map { prefs ->
        val raw = prefs[defaultMarketKey]
        MarketFilter.entries.firstOrNull { it.name == raw } ?: MarketFilter.ALL
    }

    val vipNotificationsEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[vipNotificationsEnabledKey] ?: true
    }

    val notifiedSettledKeys: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[notifiedSettledKeysKey] ?: emptySet()
    }

    suspend fun setOddsFormat(format: OddsFormat) {
        context.dataStore.edit { prefs ->
            prefs[oddsFormatKey] = format.name
        }
    }

    suspend fun setDefaultMarket(market: MarketFilter) {
        context.dataStore.edit { prefs ->
            prefs[defaultMarketKey] = market.name
        }
    }

    suspend fun setVipNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[vipNotificationsEnabledKey] = enabled
        }
    }

    suspend fun markSettledNotified(keys: Set<String>) {
        if (keys.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = prefs[notifiedSettledKeysKey] ?: emptySet()
            prefs[notifiedSettledKeysKey] = (current + keys).toList().takeLast(60).toSet()
        }
    }
}
