package app.currencyconvert.pen2ars.core

import java.math.BigDecimal

/**
 * Importe que se va tecleando en el teclado propio de la app.
 * [intPart]: dígitos enteros. [frac]: null = sin separador decimal; "" = separador tecleado sin dígitos.
 */
data class AmountInput(val intPart: String = "", val frac: String? = null) {

    val isEmpty: Boolean get() = intPart.isEmpty() && frac == null

    val value: BigDecimal
        get() = BigDecimal((intPart.ifEmpty { "0" }) + "." + (frac.orEmpty().ifEmpty { "0" }))

    fun digit(d: Char): AmountInput {
        require(d in '0'..'9')
        if (frac != null) return if (frac.length < MAX_FRAC) copy(frac = frac + d) else this
        return when {
            intPart == "0" -> if (d == '0') this else copy(intPart = d.toString())
            intPart.length >= MAX_INT -> this
            else -> copy(intPart = intPart + d)
        }
    }

    fun decimalSeparator(): AmountInput =
        if (frac != null) this else copy(intPart = intPart.ifEmpty { "0" }, frac = "")

    fun backspace(): AmountInput = when {
        frac != null -> if (frac.isEmpty()) copy(frac = null) else copy(frac = frac.dropLast(1))
        else -> copy(intPart = intPart.dropLast(1))
    }

    fun clear() = AmountInput()

    /** Forma persistida: "1234.5" (punto decimal, independiente de la región). */
    fun serialize(): String = if (frac != null) "$intPart.$frac" else intPart

    companion object {
        const val MAX_INT = 9
        const val MAX_FRAC = 2

        fun parse(s: String?): AmountInput {
            if (s.isNullOrBlank() || !Regex("""\d{0,9}(\.\d{0,2})?""").matches(s)) return AmountInput()
            val parts = s.split('.', limit = 2)
            val int = parts[0].trimStart('0').let { if (it.isEmpty() && parts[0].isNotEmpty()) "0" else it }
            return AmountInput(int, parts.getOrNull(1))
        }
    }
}
