package app.currencyconvert.pen2ars.core

import java.net.HttpURLConnection
import java.net.URL
import org.junit.Test

/**
 * Prueba EN VIVO contra las páginas reales, con los mismos parsers que la app.
 * Solo corre si existe la variable de entorno LIVE_CHECK=1.
 */
class LiveSourcesTest {

    private fun get(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 10_000
        c.readTimeout = 15_000
        c.instanceFollowRedirects = true
        c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/124.0 Mobile Safari/537.36")
        c.setRequestProperty("Accept-Language", "es-AR,es;q=0.9")
        try {
            check(c.responseCode in 200..299) { "HTTP ${c.responseCode} en $url" }
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    @Test fun extraeLasDosCotizacionesReales() {
        if (System.getenv("LIVE_CHECK") != "1") return
        val errores = mutableListOf<String>()
        var pen: Parsed? = null
        var ars: Parsed? = null
        try { pen = CuantoEstaElDolarParser.parse(get(SourceId.PERU.url)) } catch (e: Exception) { errores += "PERÚ: ${e.message}" }
        try { ars = CronistaParser.parse(get(SourceId.ARGENTINA.url)) } catch (e: Exception) { errores += "ARGENTINA: ${e.message}" }
        println("LIVE  Perú paralelo venta     = ${pen?.value}")
        println("LIVE  Argentina blue venta    = ${ars?.value}  (hora de la fuente: ${ars?.sourceTimeMs?.let { java.time.Instant.ofEpochMilli(it) }})")
        if (pen != null && ars != null) {
            val r = Converter.convert(java.math.BigDecimal("100"), pen.value, ars.value)
            println("LIVE  100 soles = US$ ${r.usdRounded.toPlainString()} = ARS ${r.ars.toPlainString()}")
        }
        if (errores.isNotEmpty()) throw AssertionError(errores.joinToString("; "))
    }
}
