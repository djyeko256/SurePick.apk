package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.OddsFormat
import com.example.ui.MarketFilter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "surepick_prefs")

class UserPreferencesRepository(private val context: Context) {
    private val oddsFormatKey = stringPreferencesKey("odds_format")
    private val defaultMarketKey = stringPreferencesKey("default_market")

    val oddsFormat: Flow<OddsFormat> = context.dataStore.data.map { prefs ->
        val raw = prefs[oddsFormatKey]
        OddsFormat.entries.firstOrNull { it.name == raw } ?: OddsFormat.DECIMAL
    }

    val defaultMarket: Flow<MarketFilter> = context.dataStore.data.map { prefs ->
        val raw = prefs[defaultMarketKey]
        MarketFilter.entries.firstOrNull { it.name == raw } ?: MarketFilter.ALL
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
}
