package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ProviderApiConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.providerDataStore: DataStore<Preferences> by preferencesDataStore(name = "xsychofx_provider_config")

class ProviderSettingsStore(private val context: Context) {

    private object Keys {
        val TWELVE_DATA_KEY = stringPreferencesKey("twelve_data_api_key")
        val FINNHUB_KEY = stringPreferencesKey("finnhub_api_key")
        val ALPHA_VANTAGE_KEY = stringPreferencesKey("alpha_vantage_api_key")
        val NEWS_API_KEY = stringPreferencesKey("news_api_key")
        val TIMEZONE_ID = stringPreferencesKey("preferred_timezone_id")
    }

    val configFlow: Flow<ProviderApiConfig> = context.providerDataStore.data.map { prefs ->
        ProviderApiConfig(
            twelveDataApiKey = prefs[Keys.TWELVE_DATA_KEY].orEmpty(),
            finnhubApiKey = prefs[Keys.FINNHUB_KEY].orEmpty(),
            alphaVantageApiKey = prefs[Keys.ALPHA_VANTAGE_KEY].orEmpty(),
            newsApiKey = prefs[Keys.NEWS_API_KEY].orEmpty(),
            preferredTimezoneId = prefs[Keys.TIMEZONE_ID] ?: "System"
        )
    }

    suspend fun saveConfig(config: ProviderApiConfig) {
        context.providerDataStore.edit { prefs ->
            prefs[Keys.TWELVE_DATA_KEY] = config.twelveDataApiKey.trim()
            prefs[Keys.FINNHUB_KEY] = config.finnhubApiKey.trim()
            prefs[Keys.ALPHA_VANTAGE_KEY] = config.alphaVantageApiKey.trim()
            prefs[Keys.NEWS_API_KEY] = config.newsApiKey.trim()
            prefs[Keys.TIMEZONE_ID] = config.preferredTimezoneId.ifBlank { "System" }
        }
    }
}
