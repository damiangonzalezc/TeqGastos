package cl.duoc.teqgastos.util

import android.content.Context
import android.location.Address
import android.location.Geocoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/** Un lugar encontrado por nombre o dirección. */
data class Lugar(val nombre: String, val latitud: Double, val longitud: Double)

/**
 * Traduce coordenadas ⇄ direcciones con el Geocoder del sistema (necesita internet).
 * Si el teléfono no tiene el servicio o no hay conexión, devuelve null / lista vacía.
 */
object Lugares {

    private fun geocoder(context: Context) = Geocoder(context, Locale("es", "CL"))

    /** "Av. Libertador Bernardo O'Higgins 1234, Santiago" para unas coordenadas. */
    @Suppress("DEPRECATION")
    suspend fun direccion(context: Context, lat: Double, lon: Double): String? = withContext(Dispatchers.IO) {
        if (!Geocoder.isPresent()) return@withContext null
        runCatching { geocoder(context).getFromLocation(lat, lon, 1)?.firstOrNull()?.let(::formatear) }.getOrNull()
    }

    /** Busca un lugar por nombre o dirección, priorizando resultados en Chile. */
    @Suppress("DEPRECATION")
    suspend fun buscar(context: Context, texto: String): List<Lugar> = withContext(Dispatchers.IO) {
        if (texto.isBlank() || !Geocoder.isPresent()) return@withContext emptyList()
        runCatching {
            val consulta = if (texto.contains("chile", ignoreCase = true)) texto else "$texto, Chile"
            geocoder(context).getFromLocationName(consulta, 5).orEmpty()
                .map { Lugar(formatear(it), it.latitude, it.longitude) }
        }.getOrDefault(emptyList())
    }

    private fun formatear(a: Address): String {
        val calle = listOfNotNull(a.thoroughfare, a.subThoroughfare).joinToString(" ")
        val partes = listOf(calle, a.locality ?: a.subAdminArea, a.adminArea).filter { !it.isNullOrBlank() }
        return partes.joinToString(", ").ifBlank { a.getAddressLine(0).orEmpty() }
    }
}
