package app.currencyconvert.pen2ars.core

import java.math.BigDecimal

data class HistoryEntry(
    val atMs: Long,
    val soles: BigDecimal,
    val penSell: BigDecimal,
    val arsSell: BigDecimal,
    val ars: BigDecimal,
)

/** Historial corto (últimas conversiones) serializado como texto simple: una línea por entrada. */
object HistoryCodec {
    const val MAX = 8

    fun encode(list: List<HistoryEntry>): String = list.joinToString("\n") {
        listOf(it.atMs, it.soles.toPlainString(), it.penSell.toPlainString(), it.arsSell.toPlainString(), it.ars.toPlainString())
            .joinToString(";")
    }

    fun decode(s: String?): List<HistoryEntry> = s.orEmpty().lines().mapNotNull { line ->
        val p = line.split(';')
        runCatching {
            if (p.size != 5) null else HistoryEntry(p[0].toLong(), BigDecimal(p[1]), BigDecimal(p[2]), BigDecimal(p[3]), BigDecimal(p[4]))
        }.getOrNull()
    }.take(MAX)

    /** Agrega al principio; si repite exactamente la última conversión (mismo importe y cotizaciones) no duplica. */
    fun push(list: List<HistoryEntry>, e: HistoryEntry): List<HistoryEntry> {
        val last = list.firstOrNull()
        if (last != null && last.soles.compareTo(e.soles) == 0 &&
            last.penSell.compareTo(e.penSell) == 0 && last.arsSell.compareTo(e.arsSell) == 0
        ) return list
        return (listOf(e) + list).take(MAX)
    }
}
