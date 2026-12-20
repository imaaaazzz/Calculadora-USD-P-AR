package app.currencyconvert.pen2ars.core

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * PESOS ARGENTINOS = (SOLES / VENTA USD PERÚ) × VENTA USD ARGENTINA
 *
 * Dos operaciones consecutivas con 34 dígitos significativos (DECIMAL128); solo el
 * resultado final se redondea a 2 decimales (HALF_UP).
 */
object Converter {
    private val MC = MathContext.DECIMAL128

    class Result(val usd: BigDecimal, val arsExact: BigDecimal) {
        val usdRounded: BigDecimal get() = usd.setScale(2, RoundingMode.HALF_UP)
        val ars: BigDecimal get() = arsExact.setScale(2, RoundingMode.HALF_UP)
    }

    fun convert(soles: BigDecimal, penSell: BigDecimal, arsBlueSell: BigDecimal): Result {
        require(soles.signum() >= 0) { "El importe no puede ser negativo" }
        require(penSell.signum() > 0) { "La cotización de Perú debe ser mayor que cero" }
        require(arsBlueSell.signum() > 0) { "La cotización de Argentina debe ser mayor que cero" }
        val usd = soles.divide(penSell, MC)
        val ars = usd.multiply(arsBlueSell, MC)
        return Result(usd, ars)
    }
}
