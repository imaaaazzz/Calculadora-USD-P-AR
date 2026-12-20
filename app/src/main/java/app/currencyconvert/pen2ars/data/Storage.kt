package app.currencyconvert.pen2ars.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.currencyconvert.pen2ars.core.Rate
import app.currencyconvert.pen2ars.core.SourceId
import java.math.BigDecimal
import kotlinx.coroutines.flow.first

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "currency_convert")

class Snapshot(val rates: Map<SourceId, Rate>, val amount: String?, val history: String?)

/** Persistencia local: últimas cotizaciones válidas, último importe e historial. */
class Storage(context: Context) {
    private val ds = context.applicationContext.dataStore

    private fun valueKey(id: SourceId) = stringPreferencesKey("${id.name}_value")
    private fun fetchedKey(id: SourceId) = longPreferencesKey("${id.name}_fetched")
    private fun sourceTimeKey(id: SourceId) = longPreferencesKey("${id.name}_source_time")
    private val amountKey = stringPreferencesKey("last_amount")
    private val historyKey = stringPreferencesKey("history")

    suspend fun load(): Snapshot {
        val p = ds.data.first()
        val rates = SourceId.entries.mapNotNull { id ->
            val v = p[valueKey(id)]?.let { runCatching { BigDecimal(it) }.getOrNull() }
            val at = p[fetchedKey(id)]
            if (v != null && v.signum() > 0 && at != null) id to Rate(v, at, p[sourceTimeKey(id)]) else null
        }.toMap()
        return Snapshot(rates, p[amountKey], p[historyKey])
    }

    suspend fun saveRate(id: SourceId, r: Rate) {
        ds.edit {
            it[valueKey(id)] = r.value.toPlainString()
            it[fetchedKey(id)] = r.fetchedAtMs
            if (r.sourceTimeMs != null) it[sourceTimeKey(id)] = r.sourceTimeMs else it.remove(sourceTimeKey(id))
        }
    }

    suspend fun saveAmount(s: String) { ds.edit { it[amountKey] = s } }
    suspend fun saveHistory(s: String) { ds.edit { it[historyKey] = s } }
}
