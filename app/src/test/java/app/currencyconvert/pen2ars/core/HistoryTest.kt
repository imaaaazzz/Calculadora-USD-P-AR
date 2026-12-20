package app.currencyconvert.pen2ars.core

import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryTest {
    private fun e(t: Long, soles: String, ars: String = "1690") =
        HistoryEntry(t, BigDecimal(soles), BigDecimal("3.480"), BigDecimal(ars), BigDecimal("1.00"))

    @Test fun idaYVuelta() {
        val l = listOf(e(2, "100"), e(1, "5.5"))
        assertEquals(l, HistoryCodec.decode(HistoryCodec.encode(l)))
    }

    @Test fun ignoraLineasCorruptas() {
        assertEquals(1, HistoryCodec.decode("basura\n1;2;3\n" + HistoryCodec.encode(listOf(e(1, "9")))).size)
        assertEquals(0, HistoryCodec.decode(null).size)
    }

    @Test fun noDuplicaLaMismaConversionPeroSiSiCambianLasCotizaciones() {
        val a = HistoryCodec.push(emptyList(), e(1, "100"))
        assertEquals(1, HistoryCodec.push(a, e(2, "100.00")).size)
        assertEquals(2, HistoryCodec.push(a, e(2, "100", ars = "1700")).size)
    }

    @Test fun guardaSoloLasUltimas() {
        var l = emptyList<HistoryEntry>()
        for (i in 1..20) l = HistoryCodec.push(l, e(i.toLong(), "$i"))
        assertEquals(HistoryCodec.MAX, l.size)
        assertEquals(20L, l.first().atMs)
    }
}
