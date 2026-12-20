package app.currencyconvert.pen2ars.core

import java.math.BigDecimal
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyFormatterTest {
    private val ar = MoneyFormatter(Locale("es", "AR"))
    private val us = MoneyFormatter(Locale.US)

    @Test fun importesEsAR() {
        assertEquals("39.473,68", ar.money(BigDecimal("39473.68")))
        assertEquals("0,00", ar.money(BigDecimal.ZERO))
        assertEquals("485.632.183.903,19", ar.money(BigDecimal("485632183903.19")))
        assertEquals("4,86", ar.money(BigDecimal("4.855")))   // HALF_UP
    }

    @Test fun importesEnUS() {
        assertEquals("39,473.68", us.money(BigDecimal("39473.68")))
    }

    @Test fun cotizaciones() {
        assertEquals("3,480", ar.rate(BigDecimal("3.480"), 3))
        assertEquals("1.690", ar.rate(BigDecimal("1690"), 0))
        assertEquals("1.658,7", ar.rate(BigDecimal("1658.70"), 0))
    }

    @Test fun portapapelesSinMiles() {
        assertEquals("39473,68", ar.plain(BigDecimal("39473.68")))
    }

    @Test fun loQueSeTecleaConMilesYSeparadorDeLaRegion() {
        assertEquals("0", ar.input(AmountInput()))
        assertEquals("1.234,5", ar.input(AmountInput("1234", "5")))
        assertEquals("1.234.567,", ar.input(AmountInput("1234567", "")))
        assertEquals("999", ar.input(AmountInput("999")))
        assertEquals("1,234.5", us.input(AmountInput("1234", "5")))
    }
}
