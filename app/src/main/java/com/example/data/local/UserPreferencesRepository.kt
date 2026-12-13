package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.OddsFormat
import com.example.ui.MarketFilter
import com.example.ui.SportFilter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "surepick_prefs")

class UserPreferencesRepository(private val context: Context) {
    private val oddsFormatKey = stringPreferencesKey("odds_format")
    private val stakeUnitKey = doublePreferencesKey("stake_unit")
    private val defaultMarketKey = stringPreferencesKey("default_market")
    private val defaultSportKey = stringPreferencesKey("default_sport")

    val oddsFormat: Flow<OddsFormat> = context.dataStore.data.map { prefs ->
        val raw = prefs[oddsFormatKey]
        OddsFormat.entries.firstOrNull { it.name == raw } ?: OddsFormat.DECIMAL
    }

    val stakeUnit: Flow<Double> = context.dataStore.data.map { prefs ->
        prefs[stakeUnitKey] ?: 20.0
    }

    val defaultMarket: Flow<MarketFilter> = context.dataStore.data.map { prefs ->
        val raw = prefs[defaultMarketKey]
        MarketFilter.entries.firstOrNull { it.name == raw } ?: MarketFilter.ALL
    }

    val defaultSport: Flow<SportFilter> = context.dataStore.data.map { prefs ->
        val raw = prefs[defaultSportKey]
        SportFilter.entries.firstOrNull { it.name == raw } ?: SportFilter.ALL
    }

    suspend fun setOddsFormat(format: OddsFormat) {
        context.dataStore.edit { prefs ->
            prefs[oddsFormatKey] = format.name
        }
    }

    suspend fun setStakeUnit(stake: Double) {
        context.dataStore.edit { prefs ->
            prefs[stakeUnitKey] = stake.coerceIn(1.0, 100000.0)
        }
    }

    suspend fun setDefaultMarket(market: MarketFilter) {
        context.dataStore.edit { prefs ->
            prefs[defaultMarketKey] = market.name
        }
    }

    suspend fun setDefaultSport(sport: SportFilter) {
        context.dataStore.edit { prefs ->
            prefs[defaultSportKey] = sport.name
        }
    }
}
