package app.currencyconvert.pen2ars.core

import java.math.BigDecimal
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceStateTest {
    private val rate = Rate(BigDecimal("3.48"), fetchedAtMs = 1_000_000L)

    @Test fun sinValorEsDesactualizada() = assertTrue(SourceState().isStale(0))
    @Test fun frescaNoEsDesactualizada() = assertFalse(SourceState(rate).isStale(1_000_000L + 60_000))
    @Test fun conMuchaAntiguedadEsDesactualizada() = assertTrue(SourceState(rate).isStale(1_000_000L + 151_000))
    @Test fun siFalloElUltimoIntentoEsDesactualizadaAunqueSeaReciente() =
        assertTrue(SourceState(rate, lastError = "timeout").isStale(1_000_000L + 1_000))
}
