package cl.duoc.teqgastos.util

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Fotos de comprobantes en el almacenamiento interno privado: otras apps no pueden leerlas.
 * Sirve tanto para la cámara como para una foto elegida desde la galería.
 */
object ImageStorage {

    private fun nuevoArchivo(context: Context): File {
        val dir = File(context.filesDir, "comprobantes").apply { mkdirs() }
        return File.createTempFile("boleta_${System.currentTimeMillis()}_", ".jpg", dir)
    }

    private fun uriDe(context: Context, archivo: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", archivo)

    /** Archivo vacío donde la cámara guardará la foto. */
    fun crearUriComprobante(context: Context): Uri = uriDe(context, nuevoArchivo(context))

    /**
     * Copia a la carpeta privada la imagen elegida en la galería. Así la foto sigue
     * disponible aunque el usuario la borre de su galería o se revoque el permiso temporal.
     */
    suspend fun copiarDesdeGaleria(context: Context, origen: Uri): Uri? = withContext(Dispatchers.IO) {
        runCatching {
            val destino = nuevoArchivo(context)
            context.contentResolver.openInputStream(origen)?.use { entrada ->
                destino.outputStream().use { salida -> entrada.copyTo(salida) }
            } ?: return@runCatching null
            uriDe(context, destino)
        }.getOrNull()
    }
}
