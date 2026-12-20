package app.currencyconvert.pen2ars.core

import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import org.junit.Test

/**
 * Prueba EN VIVO contra las páginas reales, usando los mismos parsers que la app.
 * No corre salvo que exista la variable de entorno LIVE_CHECK=1 (así no rompe compilaciones sin Internet):
 *
 *   LIVE_CHECK=1 ./gradlew testDebugUnitTest --tests "*LiveSourcesTest*" -i
 *
 * Falla (con el motivo) si alguna fuente no responde o cambió su estructura.
 */
class LiveSourcesTest {
    private val http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10))
        .followRedirects(HttpClient.Redirect.NORMAL).build()

    private fun get(url: String): String {
        val req = HttpRequest.newBuilder(URI(url)).timeout(Duration.ofSeconds(15))
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/124.0 Mobile Safari/537.36")
            .header("Accept-Language", "es-AR,es;q=0.9").build()
        val resp = http.send(req, HttpResponse.BodyHandlers.ofString())
        check(resp.statusCode() in 200..299) { "HTTP ${resp.statusCode()} en $url" }
        return resp.body()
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
