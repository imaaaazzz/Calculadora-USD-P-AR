package app.currencyconvert.pen2ars.core

import java.math.BigDecimal
import java.time.LocalDateTime
import java.time.ZoneId

class ParseException(message: String) : Exception(message)

/** Cotización de VENTA extraída de una página, con la hora que declara la fuente (si la informa). */
data class Parsed(val value: BigDecimal, val sourceTimeMs: Long?)

/** Convierte HTML en una lista de líneas de texto visible (una por nodo de texto). */
object HtmlText {
    private val blocks = Regex("(?is)<(script|style|noscript|svg|template)\\b.*?</\\1\\s*>")
    private val comments = Regex("(?s)<!--.*?-->")
    private val tags = Regex("(?s)<[^>]*>")
    private val numericEntity = Regex("&#(x?)([0-9a-fA-F]+);")

    fun lines(html: String): List<String> {
        var s = blocks.replace(html, "\n")
        s = comments.replace(s, "\n")
        s = tags.replace(s, "\n")
        s = numericEntity.replace(s) { m ->
            val cp = m.groupValues[2].toIntOrNull(if (m.groupValues[1].isEmpty()) 10 else 16)
            if (cp != null && cp in 1..0x10FFFF) String(Character.toChars(cp)) else " "
        }
        s = s.replace("&nbsp;", " ").replace("&lt;", "<").replace("&gt;", ">")
            .replace("&quot;", "\"").replace("&#39;", "'").replace("&amp;", "&")
        return s.lines()
            .map { it.replace('\u00A0', ' ').replace("\u200B", "").trim() }
            .filter { it.isNotEmpty() }
    }
}

object Numbers {
    private val ar = Regex("""\d{1,3}(\.\d{3})+(,\d+)?|\d+(,\d+)?""")

    /** Formato argentino: punto = miles, coma = decimales. "1.690" → 1690 · "1.658,7" → 1658.7 */
    fun parseArgentine(raw: String): BigDecimal? {
        val t = raw.trim()
        if (!ar.matches(t)) return null
        return BigDecimal(t.replace(".", "").replace(',', '.'))
    }
}

/**
 * Dólar blue de Argentina — https://www.cronista.com/MercadosOnline/moneda/ARSB/
 * Lee SOLO el campo "Valor de venta" (no compra, no valor anterior, no otros dólares del menú).
 */
object CronistaParser {
    private val LABEL = "Valor de venta"
    private val priceLine = Regex("""^[:\s]*\$?\s*(\d[\d.,]*)\s*$""")
    private val stamp = Regex("""(\d{2})/(\d{2})/(\d{2,4})\s+(\d{2}):(\d{2})""")
    private val zone = ZoneId.of("America/Argentina/Buenos_Aires")
    private val RANGE = BigDecimal("100")..BigDecimal("100000")

    fun parse(html: String): Parsed {
        val lines = HtmlText.lines(html)
        for ((i, line) in lines.withIndex()) {
            if (!line.startsWith(LABEL, ignoreCase = true)) continue
            // El valor es el resto de la misma línea o la línea inmediatamente siguiente (nunca más lejos:
            // después vienen "Variación" y "Valor anterior", que NO son la venta).
            val next = lines.getOrNull(i + 1).orEmpty()
            val candidates = listOf(
                line.substring(LABEL.length),
                next,
                if (next == "$") "$" + lines.getOrNull(i + 2).orEmpty() else "", // "$" y número en nodos separados
            )
            for (c in candidates) {
                val num = priceLine.find(c)?.groupValues?.get(1) ?: continue
                val v = Numbers.parseArgentine(num) ?: continue
                if (v !in RANGE) throw ParseException("Valor fuera de rango esperado: $v")
                return Parsed(v, sourceTime(lines))
            }
        }
        throw ParseException("No se encontró \"Valor de venta\" (¿cambió la página?)")
    }

    private fun sourceTime(lines: List<String>): Long? {
        val l = lines.firstOrNull { it.contains("actualización", ignoreCase = true) && stamp.containsMatchIn(it) } ?: return null
        val m = stamp.find(l)!!.groupValues
        val year = m[3].toInt().let { if (it < 100) 2000 + it else it }
        return runCatching {
            LocalDateTime.of(year, m[2].toInt(), m[1].toInt(), m[4].toInt(), m[5].toInt())
                .atZone(zone).toInstant().toEpochMilli()
        }.getOrNull()
    }
}

/**
 * Dólar paralelo de Perú — https://cuantoestaeldolar.pe/
 * Busca el encabezado "Paralelo" y toma los dos primeros precios plausibles que lo siguen:
 * el primero es COMPRA y el segundo VENTA (las variaciones tipo 0.005 quedan fuera del rango).
 * Ignora la tabla de casas de cambio individuales (puede traer valores basura, p. ej. 4444.444).
 */
object CuantoEstaElDolarParser {
    private val RANGE = BigDecimal("2")..BigDecimal("10")
    private val priceLine = Regex("""^(?:S/\.?\s*)?[=+\-−▲▼↑↓\s]*(\d+(?:\.\d+)?)\s*$""")
    private const val WINDOW = 14

    fun parse(html: String): Parsed {
        val lines = HtmlText.lines(html)
        for ((i, line) in lines.withIndex()) {
            if (!line.equals("paralelo", ignoreCase = true)) continue
            val prices = lines.subList(i + 1, minOf(lines.size, i + 1 + WINDOW))
                .mapNotNull { priceLine.find(it)?.groupValues?.get(1)?.let(::BigDecimal) }
                .filter { it in RANGE }
            if (prices.size < 2) continue
            val (buy, sell) = prices
            val spread = (sell - buy).divide(sell, 6, java.math.RoundingMode.HALF_UP)
            if (buy <= sell && spread < BigDecimal("0.05")) return Parsed(sell, null)
        }
        throw ParseException("No se encontró la cotización \"Paralelo\" (¿cambió la página?)")
    }
}
