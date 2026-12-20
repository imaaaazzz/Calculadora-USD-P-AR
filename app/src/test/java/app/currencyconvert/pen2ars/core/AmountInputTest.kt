package app.currencyconvert.pen2ars.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AmountInputTest {
    private fun type(vararg keys: String): AmountInput {
        var a = AmountInput()
        for (k in keys) a = when (k) {
            "," -> a.decimalSeparator()
            "<" -> a.backspace()
            "C" -> a.clear()
            else -> a.digit(k[0])
        }
        return a
    }

    @Test fun vacioValeCero() {
        assertTrue(AmountInput().isEmpty)
        assertEquals(0, AmountInput().value.compareTo(java.math.BigDecimal.ZERO))
    }

    @Test fun ingresoNormalYDecimales() {
        assertEquals("1234.5", type("1", "2", "3", "4", ",", "5").serialize())
        assertEquals("0.5", type(",", "5").serialize())
    }

    @Test fun ceroInicialNoSeAcumula() {
        assertEquals("0", type("0", "0", "0").serialize())
        assertEquals("5", type("0", "5").serialize())
        assertEquals("0.05", type("0", ",", "0", "5").serialize())
    }

    @Test fun maximoDosDecimalesYNueveEnteros() {
        assertEquals("1.23", type("1", ",", "2", "3", "4").serialize())
        assertEquals("123456789", type("1", "2", "3", "4", "5", "6", "7", "8", "9", "0").serialize())
    }

    @Test fun unSoloSeparadorDecimal() {
        assertEquals("1.5", type("1", ",", ",", "5").serialize())
    }

    @Test fun borrarUltimoDigitoYLimpiarTodo() {
        assertEquals("12", type("1", "2", "3", "<").serialize())
        assertEquals("12", type("1", "2", ",", "<").serialize())        // borra el separador
        assertEquals("12.3", type("1", "2", ",", "3", "4", "<").serialize())
        assertTrue(type("1", "2", "<", "<").isEmpty)
        assertTrue(type("1", "2", ",", "5", "C").isEmpty)
    }

    @Test fun persistenciaIdaYVuelta() {
        for (s in listOf("", "0", "7", "1234.5", "99.99", "0.5", "12.")) {
            assertEquals(s, AmountInput.parse(s).serialize())
        }
        assertTrue(AmountInput.parse("abc").isEmpty)
        assertTrue(AmountInput.parse("1.234").isEmpty)  // 3 decimales: valor corrupto, se descarta
        assertEquals("7", AmountInput.parse("007").serialize())
    }
}
