package com.northfield.crewbid.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import com.northfield.crewbid.domain.IssaProductionRates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.WeakHashMap

private val dataStoreLock = Any()
private val dataStoreByAppContext = WeakHashMap<Context, DataStore<Preferences>>()

private fun getCrewBidDataStore(context: Context): DataStore<Preferences> {
    val appContext = context.applicationContext ?: context
    return synchronized(dataStoreLock) {
        dataStoreByAppContext.getOrPut(appContext) {
            PreferenceDataStoreFactory.create(
                produceFile = { appContext.preferencesDataStoreFile("crewbid_preferences") },
            )
        }
    }
}

data class UserPreferencesState(
    val useDynamicColor: Boolean = false,
    val debugProPreview: Boolean = false,
    val activeBidId: String? = null,
    val customRates: IssaProductionRates = IssaProductionRates(),
    val lastSyncedEmail: String? = null,
    val lastSyncedEpochMs: Long = 0L,
    val widgetMonthlyPipeline: Double = 0.0,
    val widgetAvgMarginPercent: Double = 0.0,
    val widgetBidCount: Int = 0,
)

class UserPreferencesRepository(
    context: Context,
) {
    private val dataStore = getCrewBidDataStore(context)
    private val json = Json { ignoreUnknownKeys = true }

    val preferencesFlow: Flow<UserPreferencesState> = dataStore.data
        .map { prefs ->
            val rates = prefs[KEY_CUSTOM_RATES_JSON]?.let { raw ->
                runCatching { json.decodeFromString<IssaProductionRates>(raw) }.getOrNull()
            } ?: IssaProductionRates()

            UserPreferencesState(
                useDynamicColor = prefs[KEY_DYNAMIC_COLOR] ?: false,
                debugProPreview = prefs[KEY_DEBUG_PRO_PREVIEW] ?: false,
                activeBidId = prefs[KEY_ACTIVE_BID_ID],
                customRates = rates,
                lastSyncedEmail = prefs[KEY_LAST_SYNCED_EMAIL],
                lastSyncedEpochMs = prefs[KEY_LAST_SYNCED_EPOCH_MS] ?: 0L,
                widgetMonthlyPipeline = prefs[KEY_WIDGET_PIPELINE] ?: 0.0,
                widgetAvgMarginPercent = prefs[KEY_WIDGET_MARGIN] ?: 0.0,
                widgetBidCount = prefs[KEY_WIDGET_COUNT] ?: 0,
            )
        }
        .flowOn(Dispatchers.IO)

    suspend fun getSnapshot(): UserPreferencesState =
        withContext(Dispatchers.IO) {
            preferencesFlow.first()
        }

    suspend fun setUseDynamicColor(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            dataStore.edit { it[KEY_DYNAMIC_COLOR] = enabled }
        }
    }

    suspend fun setDebugProPreview(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            dataStore.edit { it[KEY_DEBUG_PRO_PREVIEW] = enabled }
        }
    }

    suspend fun setActiveBidId(bidId: String?) {
        withContext(Dispatchers.IO) {
            dataStore.edit { prefs ->
                if (bidId == null) {
                    prefs.remove(KEY_ACTIVE_BID_ID)
                } else {
                    prefs[KEY_ACTIVE_BID_ID] = bidId
                }
            }
        }
    }

    suspend fun saveCustomRates(rates: IssaProductionRates) {
        withContext(Dispatchers.IO) {
            dataStore.edit { it[KEY_CUSTOM_RATES_JSON] = json.encodeToString(rates) }
        }
    }

    suspend fun recordSyncMetadata(
        email: String?,
        epochMs: Long,
    ) {
        withContext(Dispatchers.IO) {
            dataStore.edit { prefs ->
                if (email != null) {
                    prefs[KEY_LAST_SYNCED_EMAIL] = email
                }
                prefs[KEY_LAST_SYNCED_EPOCH_MS] = epochMs
            }
        }
    }

    suspend fun saveWidgetSnapshot(
        monthlyPipeline: Double,
        avgMarginPercent: Double,
        bidCount: Int,
    ) {
        withContext(Dispatchers.IO) {
            dataStore.edit { prefs ->
                prefs[KEY_WIDGET_PIPELINE] = monthlyPipeline
                prefs[KEY_WIDGET_MARGIN] = avgMarginPercent
                prefs[KEY_WIDGET_COUNT] = bidCount
            }
        }
    }

    private companion object {
        val KEY_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val KEY_DEBUG_PRO_PREVIEW = booleanPreferencesKey("debug_pro_preview")
        val KEY_ACTIVE_BID_ID = stringPreferencesKey("active_bid_id")
        val KEY_CUSTOM_RATES_JSON = stringPreferencesKey("custom_issa_rates_json")
        val KEY_LAST_SYNCED_EMAIL = stringPreferencesKey("last_synced_email")
        val KEY_LAST_SYNCED_EPOCH_MS = longPreferencesKey("last_synced_epoch_ms")
        val KEY_WIDGET_PIPELINE = doublePreferencesKey("widget_monthly_pipeline")
        val KEY_WIDGET_MARGIN = doublePreferencesKey("widget_avg_margin")
        val KEY_WIDGET_COUNT = intPreferencesKey("widget_bid_count")
    }
}
