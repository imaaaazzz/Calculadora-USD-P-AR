package app.currencyconvert.pen2ars.data

import app.currencyconvert.pen2ars.core.CronistaParser
import app.currencyconvert.pen2ars.core.CuantoEstaElDolarParser
import app.currencyconvert.pen2ars.core.ParseException
import app.currencyconvert.pen2ars.core.Parsed
import app.currencyconvert.pen2ars.core.Rate
import app.currencyconvert.pen2ars.core.SourceId
import app.currencyconvert.pen2ars.core.SourceState
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Obtiene las dos cotizaciones de VENTA de forma independiente.
 * Regla de oro: un intento fallido NUNCA reemplaza el último valor válido; solo registra el error.
 */
class RateRepository(
    private val storage: Storage,
    private val client: OkHttpClient = defaultClient(),
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val _states = MutableStateFlow(SourceId.entries.associateWith { SourceState() })
    val states: StateFlow<Map<SourceId, SourceState>> = _states.asStateFlow()

    fun restore(rates: Map<SourceId, Rate>) {
        _states.update { cur -> cur.mapValues { (id, st) -> rates[id]?.let { st.copy(rate = it) } ?: st } }
    }

    suspend fun refreshAll() {
        coroutineScope { SourceId.entries.map { id -> async { refreshOne(id) } }.awaitAll() }
    }

    private suspend fun refreshOne(id: SourceId) {
        val parsed: Parsed = try {
            withContext(Dispatchers.IO) {
                val html = download(id.url)
                when (id) {
                    SourceId.PERU -> CuantoEstaElDolarParser.parse(html)
                    SourceId.ARGENTINA -> CronistaParser.parse(html)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _states.update { it + (id to it.getValue(id).copy(lastError = describe(id, e))) }
            return
        }
        val rate = Rate(parsed.value, clock(), parsed.sourceTimeMs)
        _states.update { it + (id to SourceState(rate, null)) }
        try {
            storage.saveRate(id, rate)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Si falla el guardado local, el valor sigue vigente en memoria.
        }
    }

    private fun download(url: String): String {
        val request = Request.Builder().url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "text/html,application/xhtml+xml")
            .header("Accept-Language", "es-AR,es;q=0.9")
            .header("Cache-Control", "no-cache")
            .build()
        client.newCall(request).execute().use { r ->
            if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
            val body = r.body ?: throw IOException("respuesta vacía")
            return body.string()
        }
    }

    private fun describe(id: SourceId, e: Exception): String = when (e) {
        is UnknownHostException, is ConnectException -> "no se pudo conectar con ${id.host}"
        is SocketTimeoutException -> "${id.host} tardó demasiado en responder"
        is ParseException -> e.message ?: "no se pudo leer la página"
        is IOException -> "${id.host}: ${e.message ?: "error de red"}"
        else -> "error inesperado (${e.javaClass.simpleName})"
    }

    companion object {
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36"

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .callTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }
}
