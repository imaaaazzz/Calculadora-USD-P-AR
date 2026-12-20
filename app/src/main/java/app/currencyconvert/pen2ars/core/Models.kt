package app.currencyconvert.pen2ars.core

import java.math.BigDecimal

/** Las dos fuentes de cotización. Siempre se usa el valor de VENTA. */
enum class SourceId(val label: String, val host: String, val url: String) {
    PERU("USD venta Perú", "cuantoestaeldolar.pe", "https://cuantoestaeldolar.pe/"),
    ARGENTINA("USD venta Argentina", "cronista.com", "https://www.cronista.com/MercadosOnline/moneda/ARSB/"),
}

/**
 * Cotización válida.
 * [fetchedAtMs]: cuándo la obtuvo la app. [sourceTimeMs]: hora que declara la fuente (si la informa).
 */
data class Rate(val value: BigDecimal, val fetchedAtMs: Long, val sourceTimeMs: Long? = null)

/** Último valor válido + resultado del último intento de actualización. */
data class SourceState(val rate: Rate? = null, val lastError: String? = null) {
    /** Desactualizada si nunca hubo valor, si el último intento falló o si pasó demasiado tiempo. */
    fun isStale(nowMs: Long, maxAgeMs: Long = STALE_AFTER_MS): Boolean =
        rate == null || lastError != null || nowMs - rate.fetchedAtMs > maxAgeMs

    companion object {
        /** 2,5 ciclos de actualización (60 s): tolera un intento fallido antes de avisar. */
        const val STALE_AFTER_MS = 150_000L
    }
}
