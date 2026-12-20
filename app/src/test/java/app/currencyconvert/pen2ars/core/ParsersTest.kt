package app.currencyconvert.pen2ars.core

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Fixtures reconstruidas a partir del contenido real de ambas páginas leído el 20/12/2026
 * (no son el HTML crudo: ver LiveSourcesTest para probar contra las páginas reales).
 */
class ParsersTest {
    private fun fallaConParseException(block: () -> Unit) {
        try { block() } catch (e: ParseException) { return }
        throw AssertionError("Debía lanzar ParseException")
    }

    // ---------- Cronista (dólar blue) ----------
    private val cronista = """
        <html><head><title>Dólar Blue - El Cronista</title><script>var x = "Valor de venta ${'$'} 9.999";</script></head><body>
        <ul class="ticker"><li><a href="/ARS/">Dólar BNA<span>${'$'} 1.650</span><span>0.30%</span></a></li>
        <li><a href="/ARSB/">Dólar Blue<span>${'$'} 1.690</span><span>-0.29%</span></a></li></ul>
        <h1>Dólar Blue</h1>
        <div class="box"><div class="lbl">Valor de venta</div><div class="val">${'$'}&nbsp;1.690</div>
        <div class="lbl">Variación</div><div>-0.29%</div>
        <div class="lbl">Valor anterior</div><div>${'$'} 1.695</div>
        <div class="lbl">Valor de compra</div><div>${'$'} 1.670</div>
        <p>Fecha y hora actualización: 18/12/26 21:25</p></div></body></html>
    """.trimIndent()

    @Test fun cronista_tomaSoloElValorDeVenta() {
        val p = CronistaParser.parse(cronista)
        assertEquals("1690", p.value.toPlainString())   // no 1670 (compra), no 1695 (anterior), no 9999 (script)
    }

    @Test fun cronista_leeLaHoraDeLaFuenteEnHoraArgentina() {
        val p = CronistaParser.parse(cronista)
        assertEquals(Instant.parse("2026-12-19T00:25:00Z").toEpochMilli(), p.sourceTimeMs)  // 21:25 ART = 00:25 UTC
    }

    @Test fun cronista_formatoConDecimalesYSimboloSeparado() {
        val h1 = "<div>Valor de venta</div><div>${'$'} 1.658,7</div>"
        assertEquals("1658.7", CronistaParser.parse(h1).value.toPlainString())
        val h2 = "<span>Valor de venta</span><span>${'$'}</span><span>1.690</span>"
        assertEquals("1690", CronistaParser.parse(h2).value.toPlainString())
        val h3 = "<p>Valor de venta: ${'$'} 1.690</p>"
        assertEquals("1690", CronistaParser.parse(h3).value.toPlainString())
    }

    @Test fun cronista_rechazaVaciosCerosYValoresAbsurdos() {
        fallaConParseException { CronistaParser.parse("<html><body>nada</body></html>") }
        fallaConParseException { CronistaParser.parse("<div>Valor de venta</div><div>${'$'} 0</div>") }
        fallaConParseException { CronistaParser.parse("<div>Valor de venta</div><div>${'$'} 17</div>") }
        fallaConParseException { CronistaParser.parse("<div>Valor de venta</div><div>s/d</div>") }
        fallaConParseException { CronistaParser.parse("") }
    }

    // ---------- cuantoestaeldolar.pe (dólar paralelo) ----------
    private val ced = """
        <html><body><h1>Precio del dólar hoy en Perú</h1>
        <div><span>Mercado</span><span>Sunat</span><span>Compra</span><span>Venta</span><span>Paralelo</span></div>
        <div><b>3.460</b><i>0.005</i><b>3.480</b><i>0.005</i></div>
        <div>Dólar digital</div><div><b>3.408</b><i>0.000</i><b>3.488</b><i>0.000</i></div>
        <h3>paralelo</h3><div><b>3.460</b><i>= 0.005</i><b>3.480</b><i>= 0.005</i></div>
        <table><tr><th>Casa de cambio</th><th>Compra (S/)</th><th>Venta (S/)</th></tr>
        <tr><td>Western Union</td><td>3.460</td><td>3.489</td></tr>
        <tr><td>Money House</td><td>3333.333</td><td>4444.444</td></tr></table>
        <p>Se conoce como dólar paralelo al dólar que consigues en las casas de cambio.</p></body></html>
    """.trimIndent()

    @Test fun ced_tomaLaVentaDelParalelo() {
        assertEquals("3.480", CuantoEstaElDolarParser.parse(ced).value.toPlainString())
    }

    @Test fun ced_variantesDeMarcado() {
        val sinVariacion = "<h3>Paralelo</h3><b>3.460</b><b>3.480</b>"
        assertEquals("3.480", CuantoEstaElDolarParser.parse(sinVariacion).value.toPlainString())
        val conSimbolos = "<h3>Paralelo</h3><b>S/ 3.455</b><i>-0.016</i><b>S/ 3.490</b><i>▲ 0.013</i>"
        assertEquals("3.490", CuantoEstaElDolarParser.parse(conSimbolos).value.toPlainString())
    }

    @Test fun ced_ignoraTablaDeCasasDeCambioYTextoSuelto() {
        fallaConParseException { CuantoEstaElDolarParser.parse("<table><tr><td>Money House</td><td>3333.333</td><td>4444.444</td></tr></table>") }
        fallaConParseException { CuantoEstaElDolarParser.parse("<h3>Paralelo</h3><b>3333.333</b><b>4444.444</b>") }   // basura tras el encabezado
        fallaConParseException { CuantoEstaElDolarParser.parse("<p>El dólar paralelo es el de las casas de cambio</p>") }
    }

    @Test fun ced_rechazaValoresIncoherentes() {
        fallaConParseException { CuantoEstaElDolarParser.parse("<h3>Paralelo</h3><b>3.900</b><b>3.400</b>") }   // compra > venta
        fallaConParseException { CuantoEstaElDolarParser.parse("<h3>Paralelo</h3><b>2.000</b><b>9.000</b>") }   // spread absurdo
        fallaConParseException { CuantoEstaElDolarParser.parse("") }
    }

    // ---------- utilidades ----------
    @Test fun numerosArgentinos() {
        assertEquals("1690", Numbers.parseArgentine("1.690")!!.toPlainString())
        assertEquals("1658.7", Numbers.parseArgentine("1.658,7")!!.toPlainString())
        assertEquals("1690", Numbers.parseArgentine("1690")!!.toPlainString())
        assertTrue(Numbers.parseArgentine("1.6") == null)       // ambiguo: se descarta
        assertTrue(Numbers.parseArgentine("abc") == null)
    }

    @Test fun htmlTextoSacaScriptsEstilosYEntidades() {
        val l = HtmlText.lines("<style>.a{}</style><script>x()</script><p>A&amp;B&#233;&nbsp;</p><!-- c --><p> </p><p>fin</p>")
        assertEquals(listOf("A&Bé", "fin"), l)
    }
}
