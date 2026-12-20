package app.currencyconvert.pen2ars.core

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/** Formatos numéricos según la región del dispositivo (es-AR: 1.234,56). */
class MoneyFormatter(locale: Locale = Locale.getDefault()) {
    private val sym = DecimalFormatSymbols.getInstance(locale)
    val decimalSeparator: Char = sym.decimalSeparator
    val groupingSeparator: Char = sym.groupingSeparator

    private fun df(pattern: String, minFrac: Int, maxFrac: Int) = DecimalFormat(pattern, sym).apply {
        roundingMode = RoundingMode.HALF_UP
        minimumFractionDigits = minFrac
        maximumFractionDigits = maxFrac
    }

    /** Importe con miles y 2 decimales: 39.473,68 */
    fun money(v: BigDecimal): String = df("#,##0.00", 2, 2).format(v)

    /** Cotización: mínimo [minFrac] y máximo 4 decimales. PEN 3,480 · ARS 1.690 */
    fun rate(v: BigDecimal, minFrac: Int): String = df("#,##0.####", minFrac, 4).format(v)

    /** Para el portapapeles: sin separador de miles, con la coma/punto decimal de la región. */
    fun plain(v: BigDecimal): String = df("0.00", 2, 2).format(v)

    /** Lo que se está tecleando: miles agrupados + decimales tal cual se escribieron. */
    fun input(a: AmountInput): String {
        val grouped = a.intPart.ifEmpty { "0" }.reversed().chunked(3).joinToString(groupingSeparator.toString()).reversed()
        return if (a.frac != null) grouped + decimalSeparator + a.frac else grouped
    }
}
