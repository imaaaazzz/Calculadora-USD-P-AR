package app.currencyconvert.pen2ars.core

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.util.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConverterTest {
    private fun bd(s: String) = BigDecimal(s)

    @Test fun ejemploDelEnunciado_100soles_380_1500() {
        val r = Converter.convert(bd("100"), bd("3.80"), bd("1500"))
        assertEquals("39473.68", r.ars.toPlainString())
        assertEquals("26.32", r.usdRounded.toPlainString())
    }

    @Test fun valoresReales_valoresCalculadosConRacionalesExactos() {
        // Esperados calculados aparte con fracciones exactas (Python), no con este código.
        val casos = listOf(
            Triple("100", "3.480", "1690") to "48563.22",
            Triple("1234.56", "3.480", "1690") to "599542.07",
            Triple("0.01", "3.480", "1690") to "4.86",
            Triple("999999999.99", "3.480", "1690") to "485632183903.19",
            Triple("1", "3.480", "1658.7") to "476.64",
            Triple("50", "3.478", "1690") to "24295.57",
        )
        for ((t, esperado) in casos) {
            assertEquals(esperado, Converter.convert(bd(t.first), bd(t.second), bd(t.third)).ars.toPlainString())
        }
    }

    @Test fun cero_da_cero() {
        assertEquals("0.00", Converter.convert(BigDecimal.ZERO, bd("3.48"), bd("1690")).ars.toPlainString())
    }

    @Test fun dosOperacionesCoincidenConElCalculoExactoEn2000CasosAleatorios() {
        val rnd = Random(42)
        repeat(2000) {
            val soles = BigDecimal(rnd.nextInt(100_000_000)).movePointLeft(2)
            val pen = BigDecimal(3000 + rnd.nextInt(1500)).movePointLeft(3)
            val ars = BigDecimal(1000 + rnd.nextInt(2000)).add(BigDecimal(rnd.nextInt(100)).movePointLeft(2))
            val exacto = soles.multiply(ars).divide(pen, MathContext(60)).setScale(2, RoundingMode.HALF_UP)
            assertEquals("$soles $pen $ars", exacto, Converter.convert(soles, pen, ars).ars)
        }
    }

    @Test fun rechazaCotizacionesInvalidas() {
        for (args in listOf(Triple("1", "0", "1690"), Triple("1", "3.48", "0"), Triple("-1", "3.48", "1690"))) {
            var lanzo = false
            try { Converter.convert(bd(args.first), bd(args.second), bd(args.third)) } catch (e: IllegalArgumentException) { lanzo = true }
            assertTrue("debía rechazar $args", lanzo)
        }
    }
}
