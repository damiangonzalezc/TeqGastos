package cl.duoc.teqgastos.domain

import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/** Conversión de montos en pesos a UF y dólares con los valores del día. */
object Conversor {

    private val simbolos = DecimalFormatSymbols(Locale.US).apply {
        decimalSeparator = ','
        groupingSeparator = '.'
    }

    private fun formato(patron: String) = DecimalFormat(patron, simbolos).apply { roundingMode = RoundingMode.HALF_UP }

    fun aUf(montoClp: Int, valorUf: Double): Double =
        if (valorUf <= 0) 0.0 else montoClp / valorUf

    fun aDolar(montoClp: Int, valorDolar: Double): Double =
        if (valorDolar <= 0) 0.0 else montoClp / valorDolar

    /** 0,0812 UF */
    fun formatoUf(valor: Double): String = formato("#,##0.0000").format(valor) + " UF"

    /** US$ 3,41 */
    fun formatoUsd(valor: Double): String = "US$ " + formato("#,##0.00").format(valor)

    /** $39.527,12 (valor de un indicador) */
    fun formatoIndicador(valor: Double): String = "$" + formato("#,##0.00").format(valor)

    fun equivalencias(montoClp: Int, ind: Indicadores): String =
        "≈ ${formatoUf(aUf(montoClp, ind.uf))} · ${formatoUsd(aDolar(montoClp, ind.dolar))}"
}

/** Validación del campo "servidor" (IP o nombre del computador con los microservicios). */
object ServidorValidator {
    private val HOST = Regex("^[A-Za-z0-9]([A-Za-z0-9.-]{0,251}[A-Za-z0-9])?$")

    fun validar(host: String): String? {
        val h = host.trim()
        return when {
            h.isEmpty() -> "Ingresa la IP del servidor"
            h.startsWith("http", ignoreCase = true) -> "Escribe solo la IP, sin http://"
            h.contains(' ') -> "La IP no puede tener espacios"
            !HOST.matches(h) -> "IP o nombre no válido (ej: 192.168.1.20)"
            else -> null
        }
    }
}
